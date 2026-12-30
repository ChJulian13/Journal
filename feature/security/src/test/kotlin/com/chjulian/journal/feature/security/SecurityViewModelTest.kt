package com.chjulian.journal.feature.security

import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.domain.model.AutoLockTimeout
import com.chjulian.journal.domain.model.PinVerificationResult
import com.chjulian.journal.domain.model.SecurityConfig
import com.chjulian.journal.domain.usecase.ObserveSecurityConfigUseCase
import com.chjulian.journal.domain.usecase.VerifyPinUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SecurityViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val configFlow = MutableStateFlow(
        SecurityConfig(
            appLockEnabled = true,
            hasPinConfigured = true,
            biometricEnabled = true,
        ),
    )
    private val observeSecurityConfig: ObserveSecurityConfigUseCase = mockk()
    private val verifyPin: VerifyPinUseCase = mockk()
    private var currentEpochMs = 1_000L
    private val clock = object : Clock {
        override fun nowEpochMillis(): Long = currentEpochMs
    }
    private lateinit var sessionManager: AppLockSessionManager

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { observeSecurityConfig() } returns configFlow
        sessionManager = AppLockSessionManager().apply { lockNow() }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): SecurityViewModel = SecurityViewModel(
        observeSecurityConfig = observeSecurityConfig,
        verifyPin = verifyPin,
        clock = clock,
        sessionManager = sessionManager,
    )

    @Test
    fun `auto verifies and unlocks when six digits match`() = runTest(testDispatcher) {
        coEvery { verifyPin("123456") } returns Try.Success(PinVerificationResult.Success)
        val viewModel = createViewModel()
        runCurrent()

        "123456".forEach(viewModel::onDigitPressed)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.unlocked)
        assertFalse(sessionManager.isLocked.value)
        assertNull(viewModel.uiState.value.errorMessage)
        coVerify(exactly = 1) { verifyPin("123456") }
    }

    @Test
    fun `shows remaining attempts and clears pin on invalid verification`() = runTest(testDispatcher) {
        coEvery { verifyPin("1234") } returns Try.Success(
            PinVerificationResult.Invalid(remainingAttemptsBeforeLockout = 3),
        )
        val viewModel = createViewModel()
        runCurrent()

        "1234".forEach(viewModel::onDigitPressed)
        viewModel.submitPin()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("", state.enteredPin)
        assertFalse(state.unlocked)
        assertTrue(state.errorMessage.orEmpty().contains("3"))
        assertTrue(sessionManager.isLocked.value)
    }

    @Test
    fun `runs lockout countdown and re-enables input after expiration`() = runTest(testDispatcher) {
        val lockoutUntil = currentEpochMs + 3_000L
        coEvery { verifyPin("0000") } returns Try.Success(
            PinVerificationResult.LockedOut(lockoutUntilEpochMs = lockoutUntil),
        )
        val viewModel = createViewModel()
        runCurrent()

        "0000".forEach(viewModel::onDigitPressed)
        viewModel.submitPin()
        runCurrent()

        assertTrue(viewModel.uiState.value.isLockedOut)
        assertEquals(3, viewModel.uiState.value.lockoutRemainingSeconds)

        currentEpochMs += 1_000L
        advanceTimeBy(1_000L)
        runCurrent()
        assertEquals(2, viewModel.uiState.value.lockoutRemainingSeconds)

        currentEpochMs += 2_500L
        advanceTimeBy(2_500L)
        runCurrent()
        assertFalse(viewModel.uiState.value.isLockedOut)
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `biometric success unlocks session immediately`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        runCurrent()

        viewModel.onBiometricSuccess()

        assertTrue(viewModel.uiState.value.unlocked)
        assertFalse(sessionManager.isLocked.value)
    }

    @Test
    fun `session manager respects auto lock timeout`() {
        val manager = AppLockSessionManager()
        val config = SecurityConfig(
            appLockEnabled = true,
            hasPinConfigured = true,
            autoLockTimeout = AutoLockTimeout.ONE_MINUTE,
        )

        manager.unlock()
        manager.onAppBackgrounded(10_000L)
        manager.onAppForegrounded(40_000L, config)
        assertFalse(manager.isLocked.value)

        manager.onAppBackgrounded(40_000L)
        manager.onAppForegrounded(101_000L, config)
        assertTrue(manager.isLocked.value)
    }

    @Test
    fun `re-locking session resets unlocked state so subsequent lock cannot bypass`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        runCurrent()

        viewModel.onBiometricSuccess()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.unlocked)
        assertFalse(sessionManager.isLocked.value)

        sessionManager.lockNow()
        advanceUntilIdle()

        assertTrue(sessionManager.isLocked.value)
        assertFalse(viewModel.uiState.value.unlocked)
        assertEquals("", viewModel.uiState.value.enteredPin)
    }

    @Test
    fun `session manager starts fail-closed and locks immediately on background when IMMEDIATE`() {
        val manager = AppLockSessionManager()
        assertTrue(manager.isLocked.value)

        val immediateConfig = SecurityConfig(
            appLockEnabled = true,
            hasPinConfigured = true,
            autoLockTimeout = AutoLockTimeout.IMMEDIATE,
        )
        manager.unlock()
        assertFalse(manager.isLocked.value)

        manager.onAppBackgrounded(10_000L, immediateConfig)
        assertTrue(manager.isLocked.value)

        val disabledConfig = SecurityConfig(appLockEnabled = false, hasPinConfigured = false)
        manager.onAppForegrounded(10_500L, disabledConfig)
        assertFalse(manager.isLocked.value)
    }

    @Test
    fun `unlockEvents emits only on explicit authentication success and not on re-lock`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        var emittedCount = 0
        val collector = launch {
            viewModel.unlockEvents.collect { emittedCount++ }
        }
        runCurrent()

        assertEquals(0, emittedCount)

        viewModel.onBiometricSuccess()
        runCurrent()
        assertEquals(1, emittedCount)

        sessionManager.lockNow()
        runCurrent()
        assertEquals(1, emittedCount)
        assertFalse(viewModel.uiState.value.unlocked)

        collector.cancel()
    }
}
