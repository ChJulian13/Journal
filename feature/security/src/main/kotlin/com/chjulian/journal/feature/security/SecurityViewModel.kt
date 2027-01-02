package com.chjulian.journal.feature.security

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.domain.model.PinVerificationResult
import com.chjulian.journal.domain.model.SecurityConfig
import com.chjulian.journal.domain.usecase.ObserveSecurityConfigUseCase
import com.chjulian.journal.domain.usecase.VerifyPinUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface LockError {
    data class InvalidPin(val remainingAttempts: Int) : LockError
    data class LockedOut(val remainingSeconds: Int) : LockError
    data class VerificationFailed(val appError: AppError) : LockError
    data class BiometricError(val message: String) : LockError
}

data class LockUiState(
    val enteredPin: String = "",
    val maxPinLength: Int = MAX_PIN_LENGTH,
    val minPinLength: Int = MIN_PIN_LENGTH,
    val isVerifying: Boolean = false,
    val biometricEnabled: Boolean = false,
    val error: LockError? = null,
    val lockoutRemainingSeconds: Int = 0,
    val unlocked: Boolean = false,
    val pinShakeTrigger: Int = 0,
) {
    val isLockedOut: Boolean get() = lockoutRemainingSeconds > 0
    val canSubmit: Boolean get() = enteredPin.length >= minPinLength && !isVerifying && !isLockedOut

    companion object {
        const val MIN_PIN_LENGTH = 4
        const val MAX_PIN_LENGTH = 6
    }
}

@HiltViewModel
class SecurityViewModel @Inject constructor(
    private val observeSecurityConfig: ObserveSecurityConfigUseCase,
    private val verifyPin: VerifyPinUseCase,
    private val clock: Clock,
    private val sessionManager: AppLockSessionManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LockUiState())
    val uiState: StateFlow<LockUiState> = _uiState.asStateFlow()

    private val _unlockEvents = Channel<Unit>(Channel.BUFFERED)
    val unlockEvents: Flow<Unit> = _unlockEvents.receiveAsFlow()

    private var countdownJob: Job? = null

    init {
        viewModelScope.launch {
            observeSecurityConfig().collect(::applySecurityConfig)
        }
        viewModelScope.launch {
            sessionManager.isLocked.collect { locked ->
                if (locked) {
                    _uiState.update { current ->
                        current.copy(
                            enteredPin = "",
                            isVerifying = false,
                            error = if (current.isLockedOut) current.error else null,
                            unlocked = false,
                        )
                    }
                }
            }
        }
    }

    fun onDigitPressed(digit: Char) {
        if (!digit.isDigit()) return
        val current = _uiState.value
        if (current.isVerifying || current.isLockedOut || current.enteredPin.length >= current.maxPinLength) {
            return
        }
        val updatedPin = current.enteredPin + digit
        _uiState.update {
            it.copy(
                enteredPin = updatedPin,
                error = null,
            )
        }
        if (updatedPin.length == current.maxPinLength) {
            submitPin()
        }
    }

    fun onBackspacePressed() {
        val current = _uiState.value
        if (current.isVerifying || current.isLockedOut || current.enteredPin.isEmpty()) return
        _uiState.update {
            it.copy(
                enteredPin = it.enteredPin.dropLast(1),
                error = null,
            )
        }
    }

    fun submitPin() {
        val current = _uiState.value
        if (!current.canSubmit) return
        val candidatePin = current.enteredPin
        _uiState.update { it.copy(isVerifying = true, error = null) }

        viewModelScope.launch {
            when (val result = verifyPin(candidatePin)) {
                is Try.Success -> handleVerificationResult(result.value)
                is Try.Failure -> _uiState.update {
                    it.copy(
                        enteredPin = "",
                        isVerifying = false,
                        error = LockError.VerificationFailed(result.error),
                        pinShakeTrigger = it.pinShakeTrigger + 1,
                    )
                }
            }
        }
    }

    fun onBiometricSuccess() {
        countdownJob?.cancel()
        sessionManager.unlock()
        _uiState.update {
            it.copy(
                enteredPin = "",
                isVerifying = false,
                error = null,
                lockoutRemainingSeconds = 0,
                unlocked = true,
            )
        }
        _unlockEvents.trySend(Unit)
    }

    fun onBiometricError(message: String) {
        if (_uiState.value.isLockedOut) return
        _uiState.update { it.copy(error = LockError.BiometricError(message)) }
    }

    private fun applySecurityConfig(config: SecurityConfig) {
        _uiState.update { it.copy(biometricEnabled = config.biometricEnabled) }
        val remainingMs = config.lockoutUntilEpochMs - clock.nowEpochMillis()
        if (remainingMs > 0L) {
            startLockoutCountdown(config.lockoutUntilEpochMs)
        } else {
            countdownJob?.cancel()
            _uiState.update {
                if (it.lockoutRemainingSeconds > 0) {
                    it.copy(lockoutRemainingSeconds = 0, error = null)
                } else {
                    it
                }
            }
        }
    }

    private fun handleVerificationResult(result: PinVerificationResult) {
        when (result) {
            PinVerificationResult.Success -> {
                countdownJob?.cancel()
                sessionManager.unlock()
                _uiState.update {
                    it.copy(
                        enteredPin = "",
                        isVerifying = false,
                        error = null,
                        lockoutRemainingSeconds = 0,
                        unlocked = true,
                    )
                }
                _unlockEvents.trySend(Unit)
            }

            is PinVerificationResult.Invalid -> {
                _uiState.update {
                    it.copy(
                        enteredPin = "",
                        isVerifying = false,
                        error = LockError.InvalidPin(result.remainingAttemptsBeforeLockout),
                        pinShakeTrigger = it.pinShakeTrigger + 1,
                    )
                }
            }

            is PinVerificationResult.LockedOut -> {
                _uiState.update {
                    it.copy(
                        enteredPin = "",
                        isVerifying = false,
                        pinShakeTrigger = it.pinShakeTrigger + 1,
                    )
                }
                startLockoutCountdown(result.lockoutUntilEpochMs)
            }
        }
    }

    private fun startLockoutCountdown(lockoutUntilEpochMs: Long) {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            while (true) {
                val remainingMs = lockoutUntilEpochMs - clock.nowEpochMillis()
                if (remainingMs <= 0L) {
                    _uiState.update {
                        it.copy(
                            lockoutRemainingSeconds = 0,
                            error = null,
                        )
                    }
                    break
                }
                val seconds = ((remainingMs + 999L) / 1000L).toInt()
                _uiState.update {
                    it.copy(
                        lockoutRemainingSeconds = seconds,
                        error = LockError.LockedOut(seconds),
                    )
                }
                delay(COUNTDOWN_TICK_MS)
            }
        }
    }

    companion object {
        private const val COUNTDOWN_TICK_MS = 1_000L
    }
}
