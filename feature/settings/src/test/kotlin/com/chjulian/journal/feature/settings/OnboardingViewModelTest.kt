package com.chjulian.journal.feature.settings

import com.chjulian.journal.core.config.JournalFeatureFlags
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.domain.model.AppColorScheme
import com.chjulian.journal.domain.model.AppStartDestination
import com.chjulian.journal.domain.model.AppThemeMode
import com.chjulian.journal.domain.model.AvatarMode
import com.chjulian.journal.domain.model.BackupImportSummary
import com.chjulian.journal.domain.model.CloudBackupConfig
import com.chjulian.journal.domain.model.CloudBackupFrequency
import com.chjulian.journal.domain.model.EntriesLayoutMode
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.domain.model.ReminderConfig
import com.chjulian.journal.domain.model.UserGoal
import com.chjulian.journal.domain.model.UserPreferences
import com.chjulian.journal.domain.usecase.BackupToDriveUseCase
import com.chjulian.journal.domain.usecase.ClearProfileAvatarUseCase
import com.chjulian.journal.domain.usecase.CompleteOnboardingUseCase
import com.chjulian.journal.domain.usecase.ImportLocalZipUseCase
import com.chjulian.journal.domain.usecase.ImportProfileAvatarUseCase
import com.chjulian.journal.domain.usecase.ObserveCloudBackupConfigUseCase
import com.chjulian.journal.domain.usecase.ObserveUserPreferencesUseCase
import com.chjulian.journal.domain.usecase.RestoreFromDriveUseCase
import com.chjulian.journal.domain.usecase.SaveReminderConfigUseCase
import com.chjulian.journal.domain.usecase.SetupPinUseCase
import com.chjulian.journal.domain.usecase.UpdateAppearancePreferencesUseCase
import com.chjulian.journal.domain.usecase.UpdateCloudBackupConfigUseCase
import com.chjulian.journal.domain.usecase.UpdateProfileIdentityUseCase
import com.chjulian.journal.domain.usecase.UpdateSecurityConfigUseCase
import com.chjulian.journal.domain.usecase.UpdateWeeklyGoalUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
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
class OnboardingViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val preferencesFlow = MutableStateFlow(UserPreferences())
    private val cloudBackupConfigFlow = MutableStateFlow(CloudBackupConfig())

    private val observeUserPreferences: ObserveUserPreferencesUseCase = mockk()
    private val updateAppearancePreferences: UpdateAppearancePreferencesUseCase = mockk()
    private val updateProfileIdentity: UpdateProfileIdentityUseCase = mockk()
    private val importProfileAvatar: ImportProfileAvatarUseCase = mockk()
    private val clearProfileAvatar: ClearProfileAvatarUseCase = mockk()
    private val updateWeeklyGoal: UpdateWeeklyGoalUseCase = mockk()
    private val saveReminderConfig: SaveReminderConfigUseCase = mockk()
    private val setupPin: SetupPinUseCase = mockk()
    private val updateSecurityConfig: UpdateSecurityConfigUseCase = mockk()
    private val backupToDriveUseCase: BackupToDriveUseCase = mockk()
    private val restoreFromDriveUseCase: RestoreFromDriveUseCase = mockk()
    private val importLocalZip: ImportLocalZipUseCase = mockk()
    private val observeCloudBackupConfig: ObserveCloudBackupConfigUseCase = mockk()
    private val updateCloudBackupConfig: UpdateCloudBackupConfigUseCase = mockk()
    private val completeOnboarding: CompleteOnboardingUseCase = mockk()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { observeUserPreferences() } returns preferencesFlow
        every { observeCloudBackupConfig() } returns cloudBackupConfigFlow
        coEvery { updateAppearancePreferences.setThemeMode(any()) } returns Try.Success(Unit)
        coEvery { updateAppearancePreferences.setColorScheme(any()) } returns Try.Success(Unit)
        coEvery { updateAppearancePreferences.setPureBlackDark(any()) } returns Try.Success(Unit)
        coEvery { updateAppearancePreferences.setEntriesLayoutMode(any()) } returns Try.Success(Unit)
        coEvery { updateAppearancePreferences.setStartDestination(any()) } returns Try.Success(Unit)
        coEvery { updateProfileIdentity(any(), any(), any(), any(), any()) } returns Try.Success(Unit)
        coEvery { updateWeeklyGoal(any()) } returns Try.Success(Unit)
        coEvery { saveReminderConfig(any()) } returns Try.Success(Unit)
        coEvery { updateSecurityConfig.setFlagSecureEnabled(any()) } returns Try.Success(Unit)
        coEvery { updateSecurityConfig.setAppLockEnabled(any()) } returns Try.Success(Unit)
        coEvery { updateSecurityConfig.setBiometricEnabled(any()) } returns Try.Success(Unit)
        coEvery { updateCloudBackupConfig(any()) } returns Try.Success(Unit)
        coEvery { completeOnboarding(any()) } returns Try.Success(Unit)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(cloudBackupEnabled: Boolean = true): OnboardingViewModel = OnboardingViewModel(
        observeUserPreferences = observeUserPreferences,
        updateAppearancePreferences = updateAppearancePreferences,
        updateProfileIdentity = updateProfileIdentity,
        importProfileAvatar = importProfileAvatar,
        clearProfileAvatar = clearProfileAvatar,
        updateWeeklyGoal = updateWeeklyGoal,
        saveReminderConfig = saveReminderConfig,
        setupPin = setupPin,
        updateSecurityConfig = updateSecurityConfig,
        backupToDriveUseCase = backupToDriveUseCase,
        restoreFromDriveUseCase = restoreFromDriveUseCase,
        importLocalZip = importLocalZip,
        observeCloudBackupConfig = observeCloudBackupConfig,
        updateCloudBackupConfig = updateCloudBackupConfig,
        completeOnboarding = completeOnboarding,
        featureFlags = JournalFeatureFlags(cloudBackupEnabled = cloudBackupEnabled),
    )

    @Test
    fun `initial state defaults and step navigation clamps within 0 to 4`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        runCurrent()

        assertEquals(0, viewModel.uiState.value.step)
        viewModel.previousStep()
        assertEquals(0, viewModel.uiState.value.step)

        repeat(7) { viewModel.nextStep() }
        assertEquals(OnboardingViewModel.LAST_STEP, viewModel.uiState.value.step)

        viewModel.previousStep()
        assertEquals(3, viewModel.uiState.value.step)
    }

    @Test
    fun `appearance updates apply immediately and persist via use case`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        runCurrent()

        viewModel.setThemeMode(AppThemeMode.DARK)
        viewModel.setColorScheme(AppColorScheme.TEAL)
        viewModel.setPureBlackDark(true)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(AppThemeMode.DARK, state.themeMode)
        assertEquals(AppColorScheme.TEAL, state.colorScheme)
        assertTrue(state.pureBlackDark)
        coVerify(exactly = 1) { updateAppearancePreferences.setThemeMode(AppThemeMode.DARK) }
        coVerify(exactly = 1) { updateAppearancePreferences.setColorScheme(AppColorScheme.TEAL) }
        coVerify(exactly = 1) { updateAppearancePreferences.setPureBlackDark(true) }
    }

    @Test
    fun `setStartDestination updates state and persists via use case`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        runCurrent()

        viewModel.setStartDestination(AppStartDestination.NEW_ENTRY)
        advanceUntilIdle()

        assertEquals(AppStartDestination.NEW_ENTRY, viewModel.uiState.value.startDestination)
        coVerify(exactly = 1) { updateAppearancePreferences.setStartDestination(AppStartDestination.NEW_ENTRY) }
    }

    @Test
    fun `identity updates handle name shape import and clear photo`() = runTest(testDispatcher) {
        coEvery { importProfileAvatar("content://media/photo.jpg") } returns Try.Success("profile/avatar.jpg")
        coEvery { clearProfileAvatar() } returns Try.Success(Unit)

        val viewModel = createViewModel()
        runCurrent()

        viewModel.updateDisplayName("Julián")
        viewModel.selectAvatarShape(ProfileAvatarShape.CLOVER_4)
        viewModel.importAvatarPhoto("content://media/photo.jpg")
        advanceUntilIdle()

        assertEquals("Julián", viewModel.uiState.value.displayName)
        assertEquals(ProfileAvatarShape.CLOVER_4, viewModel.uiState.value.avatarShape)
        assertEquals(AvatarMode.PHOTO, viewModel.uiState.value.avatarMode)
        assertEquals("profile/avatar.jpg", viewModel.uiState.value.avatarPhotoRelativePath)
        assertFalse(viewModel.uiState.value.isImportingAvatar)

        viewModel.clearAvatarPhoto()
        advanceUntilIdle()

        assertEquals(AvatarMode.INITIALS, viewModel.uiState.value.avatarMode)
        assertNull(viewModel.uiState.value.avatarPhotoRelativePath)
    }

    @Test
    fun `importAvatarPhoto surfaces error message on failure`() = runTest(testDispatcher) {
        coEvery { importProfileAvatar("content://media/bad.jpg") } returns
            Try.Failure(AppError.Storage("No se pudo cargar la foto."))

        val viewModel = createViewModel()
        runCurrent()

        viewModel.importAvatarPhoto("content://media/bad.jpg")
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isImportingAvatar)
        assertEquals("No se pudo cargar la foto.", viewModel.uiState.value.statusMessage)
    }

    @Test
    fun `goals weekly target clamping and reminder toggling update state`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        runCurrent()

        viewModel.toggleGoal(UserGoal.GRATITUDE)
        viewModel.toggleGoal(UserGoal.GOALS)
        viewModel.setWeeklyGoalDays(9)
        assertEquals(7, viewModel.uiState.value.weeklyGoalDays)
        viewModel.setWeeklyGoalDays(0)
        assertEquals(1, viewModel.uiState.value.weeklyGoalDays)

        viewModel.selectReminderSlot(ReminderConfig.SLOT_EVENING)
        assertEquals(ReminderConfig.SLOT_EVENING, viewModel.uiState.value.selectedReminderSlotId)

        viewModel.selectReminderSlot(ReminderConfig.SLOT_EVENING)
        assertNull(viewModel.uiState.value.selectedReminderSlotId)
    }

    @Test
    fun `finishOnboarding persists profile goal reminder security and completes`() = runTest(testDispatcher) {
        coEvery { setupPin("1234", "1234") } returns Try.Success(Unit)

        val viewModel = createViewModel()
        runCurrent()

        viewModel.updateDisplayName("Julián")
        viewModel.selectAvatarShape(ProfileAvatarShape.SUNNY)
        viewModel.toggleGoal(UserGoal.MINDFULNESS)
        viewModel.setWeeklyGoalDays(5)
        viewModel.selectReminderSlot(ReminderConfig.SLOT_MORNING)
        viewModel.onPinConfigured("1234", "1234")
        viewModel.setBiometricEnabled(true)
        viewModel.setEnableFlagSecure(true)
        viewModel.setEnableAutoBackupWifi(true)
        advanceUntilIdle()

        viewModel.finishOnboarding()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.completed)
        coVerify(exactly = 1) {
            updateProfileIdentity(
                displayName = "Julián",
                motto = "",
                avatarMode = AvatarMode.INITIALS,
                avatarIconKey = UpdateProfileIdentityUseCase.DEFAULT_ICON_KEY,
                avatarShape = ProfileAvatarShape.SUNNY,
            )
        }
        coVerify(exactly = 1) { updateWeeklyGoal(5) }
        coVerify(exactly = 1) {
            saveReminderConfig(
                match { config ->
                    config.slots.first { it.id == ReminderConfig.SLOT_MORNING }.enabled &&
                        !config.slots.first { it.id == ReminderConfig.SLOT_EVENING }.enabled
                },
            )
        }
        coVerify(exactly = 1) { updateSecurityConfig.setFlagSecureEnabled(true) }
        coVerify(exactly = 1) { updateSecurityConfig.setAppLockEnabled(true) }
        coVerify(exactly = 1) { updateSecurityConfig.setBiometricEnabled(true) }
        coVerify(exactly = 1) {
            updateCloudBackupConfig(
                CloudBackupConfig(frequency = CloudBackupFrequency.DAILY, wifiOnly = true),
            )
        }
        coVerify(exactly = 1) { completeOnboarding(setOf(UserGoal.MINDFULNESS)) }
    }

    @Test
    fun `restoreFromDrive updates summary on success and error on failure`() = runTest(testDispatcher) {
        val summary = BackupImportSummary(importedCount = 8, updatedCount = 2, skippedCount = 0, mediaCount = 4)
        coEvery { restoreFromDriveUseCase("tok-1", "secret12") } returns Try.Success(summary)
        coEvery { restoreFromDriveUseCase("tok-2", "wrong123") } returns
            Try.Failure(AppError.Security("Contraseña incorrecta."))

        val viewModel = createViewModel()
        runCurrent()

        viewModel.openRestoreSheet()
        assertTrue(viewModel.uiState.value.showRestoreSheet)

        viewModel.restoreFromDrive("tok-1", "secret12")
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isRestoringBackup)
        assertEquals(summary, viewModel.uiState.value.restoreSuccessSummary)
        assertNull(viewModel.uiState.value.restoreErrorMessage)

        viewModel.restoreFromDrive("tok-2", "wrong123")
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isRestoringBackup)
        assertEquals("Contraseña incorrecta.", viewModel.uiState.value.restoreErrorMessage)
    }

    @Test
    fun `importLocalBackup and completeAfterRestore update state and complete onboarding`() = runTest(testDispatcher) {
        val summary = BackupImportSummary(importedCount = 5, updatedCount = 0, skippedCount = 1, mediaCount = 2)
        coEvery { importLocalZip("content://backup/journal.zip") } returns Try.Success(summary)

        val viewModel = createViewModel()
        runCurrent()

        viewModel.openRestoreSheet()
        viewModel.importLocalBackup("content://backup/journal.zip")
        advanceUntilIdle()

        assertEquals(summary, viewModel.uiState.value.restoreSuccessSummary)

        viewModel.completeAfterRestore()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showRestoreSheet)
        assertTrue(viewModel.uiState.value.completed)
        coVerify(exactly = 1) { completeOnboarding(emptySet()) }
    }

    @Test
    fun `backupToDrive persists profile and goal first then saves connected config`() = runTest(testDispatcher) {
        val backupTimestamp = 1_760_000_000_000L
        coEvery { backupToDriveUseCase("tok-up", "secret12") } returns Try.Success(backupTimestamp)

        val viewModel = createViewModel()
        runCurrent()

        viewModel.updateDisplayName("Julián")
        viewModel.selectAvatarShape(ProfileAvatarShape.CLOVER_4)
        viewModel.setWeeklyGoalDays(6)

        viewModel.backupToDrive("tok-up", "secret12")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isBackingUpToDrive)
        assertNull(state.cloudBackupError)
        assertTrue(state.cloudBackupConfig.connected)
        assertEquals(backupTimestamp, state.cloudBackupConfig.lastBackupEpochMs)
        assertTrue(state.enableAutoBackupWifi)

        coVerify(exactly = 1) {
            updateProfileIdentity(
                displayName = "Julián",
                motto = "",
                avatarMode = AvatarMode.INITIALS,
                avatarIconKey = UpdateProfileIdentityUseCase.DEFAULT_ICON_KEY,
                avatarShape = ProfileAvatarShape.CLOVER_4,
            )
        }
        coVerify(exactly = 1) { updateWeeklyGoal(6) }
        coVerify(exactly = 1) { backupToDriveUseCase("tok-up", "secret12") }
        coVerify(exactly = 1) {
            updateCloudBackupConfig(
                CloudBackupConfig(
                    connected = true,
                    lastBackupEpochMs = backupTimestamp,
                    frequency = CloudBackupFrequency.DAILY,
                    wifiOnly = true,
                ),
            )
        }
    }

    @Test
    fun `backupToDrive failure surfaces cloudBackupError and clears on dismiss`() = runTest(testDispatcher) {
        coEvery { backupToDriveUseCase("tok-fail", "secret12") } returns
            Try.Failure(AppError.Storage("Sin conexión a Google Drive."))

        val viewModel = createViewModel()
        runCurrent()

        viewModel.backupToDrive("tok-fail", "secret12")
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isBackingUpToDrive)
        assertEquals("Sin conexión a Google Drive.", viewModel.uiState.value.cloudBackupError)
        assertFalse(viewModel.uiState.value.cloudBackupConfig.connected)

        viewModel.clearCloudBackupError()
        assertNull(viewModel.uiState.value.cloudBackupError)
    }

    @Test
    fun `finishOnboarding preserves connected backup metadata and timestamp`() = runTest(testDispatcher) {
        val existingConfig = CloudBackupConfig(
            connected = true,
            lastBackupEpochMs = 1_760_000_000_000L,
            lastBackupSizeBytes = 2048L,
            frequency = CloudBackupFrequency.DAILY,
            wifiOnly = true,
        )
        cloudBackupConfigFlow.value = existingConfig

        val viewModel = createViewModel()
        runCurrent()

        viewModel.setEnableAutoBackupWifi(false)
        viewModel.finishOnboarding()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.completed)
        coVerify(exactly = 1) {
            updateCloudBackupConfig(
                existingConfig.copy(frequency = CloudBackupFrequency.MANUAL_ONLY, wifiOnly = true),
            )
        }
    }

    @Test
    fun `skipOnboarding completes directly without forcing profile or pin`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        runCurrent()

        viewModel.skipOnboarding()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.completed)
        coVerify(exactly = 1) { completeOnboarding(emptySet()) }
        coVerify(exactly = 0) { updateProfileIdentity(any(), any(), any(), any(), any()) }
        coVerify(exactly = 0) { saveReminderConfig(any()) }
    }

    @Test
    fun `when cloudBackupEnabled is false Drive actions are disabled while local restore works`() = runTest(testDispatcher) {
        val summary = BackupImportSummary(importedCount = 3, updatedCount = 0, skippedCount = 0, mediaCount = 1)
        coEvery { importLocalZip("content://backup/local.zip") } returns Try.Success(summary)

        val viewModel = createViewModel(cloudBackupEnabled = false)
        runCurrent()

        assertFalse(viewModel.uiState.value.cloudBackupEnabled)

        viewModel.backupToDrive("tok-up", "secret12")
        viewModel.restoreFromDrive("tok-down", "secret12")
        viewModel.importLocalBackup("content://backup/local.zip")
        viewModel.setEnableAutoBackupWifi(true)
        viewModel.finishOnboarding()
        advanceUntilIdle()

        assertEquals(summary, viewModel.uiState.value.restoreSuccessSummary)
        assertTrue(viewModel.uiState.value.completed)
        coVerify(exactly = 0) { observeCloudBackupConfig() }
        coVerify(exactly = 0) { backupToDriveUseCase(any(), any()) }
        coVerify(exactly = 0) { restoreFromDriveUseCase(any(), any()) }
        coVerify(exactly = 0) { updateCloudBackupConfig(any()) }
    }

    @Test
    fun `setEntriesLayoutMode updates state and delegates to use case`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        runCurrent()

        assertEquals(EntriesLayoutMode.CARDS, viewModel.uiState.value.entriesLayoutMode)

        viewModel.setEntriesLayoutMode(EntriesLayoutMode.MASONRY)
        advanceUntilIdle()

        assertEquals(EntriesLayoutMode.MASONRY, viewModel.uiState.value.entriesLayoutMode)
        coVerify(exactly = 1) { updateAppearancePreferences.setEntriesLayoutMode(EntriesLayoutMode.MASONRY) }
    }
}
