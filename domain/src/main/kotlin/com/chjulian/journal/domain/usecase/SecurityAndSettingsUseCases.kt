package com.chjulian.journal.domain.usecase

import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.domain.model.AppColorScheme
import com.chjulian.journal.domain.model.AppFontFamily
import com.chjulian.journal.domain.model.AppLanguage
import com.chjulian.journal.domain.model.AppStartDestination
import com.chjulian.journal.domain.model.AppThemeMode
import com.chjulian.journal.domain.model.AutoLockTimeout
import com.chjulian.journal.domain.model.EntriesLayoutMode
import com.chjulian.journal.domain.model.ExportOptions
import com.chjulian.journal.domain.model.ExportProgress
import com.chjulian.journal.domain.model.MediaAttachment
import com.chjulian.journal.domain.model.MediaLayoutMode
import com.chjulian.journal.domain.model.PinVerificationResult
import com.chjulian.journal.domain.model.SecurityConfig
import com.chjulian.journal.domain.model.UserGoal
import com.chjulian.journal.domain.model.UserPreferences
import com.chjulian.journal.domain.repository.ExportRepository
import com.chjulian.journal.domain.repository.MediaRepository
import com.chjulian.journal.domain.repository.PreferencesRepository
import com.chjulian.journal.domain.repository.SecurityRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ImportMediaUseCase @Inject constructor(
    private val mediaRepository: MediaRepository,
) {
    suspend operator fun invoke(
        entryId: String,
        sourceUriString: String,
        displayOrder: Int,
    ): Try<MediaAttachment> = mediaRepository.importMedia(entryId, sourceUriString, displayOrder)
}

class ObserveSecurityConfigUseCase @Inject constructor(
    private val securityRepository: SecurityRepository,
) {
    operator fun invoke(): Flow<SecurityConfig> = securityRepository.observeSecurityConfig()
}

class SetupPinUseCase @Inject constructor(
    private val securityRepository: SecurityRepository,
) {
    suspend operator fun invoke(pin: String, confirmation: String): Try<Unit> {
        if (pin.length !in 4..6 || pin.any { !it.isDigit() }) {
            return Try.Failure(AppError.Validation("El PIN debe tener entre 4 y 6 dígitos."))
        }
        if (pin != confirmation) {
            return Try.Failure(AppError.Validation("Los PIN no coinciden."))
        }
        return when (val saved = securityRepository.savePin(pin)) {
            is Try.Success -> {
                securityRepository.updateFailedAttempts(0, 0L)
                securityRepository.setAppLockEnabled(true)
            }

            is Try.Failure -> saved
        }
    }
}

class VerifyPinUseCase @Inject constructor(
    private val securityRepository: SecurityRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(pin: String): Try<PinVerificationResult> {
        val now = clock.nowEpochMillis()
        val config = securityRepository.getSecurityConfig()
        if (config.lockoutUntilEpochMs > now) {
            return Try.Success(PinVerificationResult.LockedOut(config.lockoutUntilEpochMs))
        }

        return when (val result = securityRepository.verifyPin(pin)) {
            is Try.Success -> {
                if (result.value) {
                    securityRepository.updateFailedAttempts(0, 0L)
                    Try.Success(PinVerificationResult.Success)
                } else {
                    val attempts = config.failedAttempts + 1
                    if (attempts >= MAX_ATTEMPTS_BEFORE_LOCKOUT) {
                        val lockoutMs = if (attempts >= MAX_ATTEMPTS_BEFORE_LOCKOUT * 2) {
                            LONG_LOCKOUT_MS
                        } else {
                            SHORT_LOCKOUT_MS
                        }
                        val until = now + lockoutMs
                        securityRepository.updateFailedAttempts(attempts, until)
                        Try.Success(PinVerificationResult.LockedOut(until))
                    } else {
                        securityRepository.updateFailedAttempts(attempts, 0L)
                        Try.Success(PinVerificationResult.Invalid(MAX_ATTEMPTS_BEFORE_LOCKOUT - attempts))
                    }
                }
            }

            is Try.Failure -> result
        }
    }

    companion object {
        const val MAX_ATTEMPTS_BEFORE_LOCKOUT = 5
        const val SHORT_LOCKOUT_MS = 30_000L
        const val LONG_LOCKOUT_MS = 60_000L
    }
}

class UpdateSecurityConfigUseCase @Inject constructor(
    private val securityRepository: SecurityRepository,
) {
    suspend fun setAppLockEnabled(enabled: Boolean): Try<Unit> =
        securityRepository.setAppLockEnabled(enabled)

    suspend fun setBiometricEnabled(enabled: Boolean): Try<Unit> =
        securityRepository.setBiometricEnabled(enabled)

    suspend fun setAutoLockTimeout(timeout: AutoLockTimeout): Try<Unit> =
        securityRepository.setAutoLockTimeout(timeout)

    suspend fun setFlagSecureEnabled(enabled: Boolean): Try<Unit> =
        securityRepository.setFlagSecureEnabled(enabled)

    suspend fun disableAndClearPin(): Try<Unit> {
        securityRepository.setBiometricEnabled(false)
        securityRepository.setAppLockEnabled(false)
        return securityRepository.clearPin()
    }
}

class ExportJournalUseCase @Inject constructor(
    private val exportRepository: ExportRepository,
) {
    operator fun invoke(options: ExportOptions): Flow<ExportProgress> =
        exportRepository.exportJournal(options)
}

class ObserveUserPreferencesUseCase @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
) {
    operator fun invoke(): Flow<UserPreferences> = preferencesRepository.observePreferences()
}

class CompleteOnboardingUseCase @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
) {
    suspend operator fun invoke(goals: Set<UserGoal>): Try<Unit> =
        preferencesRepository.completeOnboarding(goals)
}

class UpdateMediaLayoutUseCase @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
) {
    suspend operator fun invoke(mode: MediaLayoutMode): Try<Unit> =
        preferencesRepository.setMediaLayoutMode(mode)
}

class UpdateAppearancePreferencesUseCase @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
) {
    suspend fun setThemeMode(mode: AppThemeMode): Try<Unit> =
        preferencesRepository.setThemeMode(mode)

    suspend fun setColorScheme(scheme: AppColorScheme): Try<Unit> =
        preferencesRepository.setColorScheme(scheme)

    suspend fun setPureBlackDark(enabled: Boolean): Try<Unit> =
        preferencesRepository.setPureBlackDark(enabled)

    suspend fun setAppFontFamily(fontFamily: AppFontFamily): Try<Unit> =
        preferencesRepository.setAppFontFamily(fontFamily)

    suspend fun setAppLanguage(language: AppLanguage): Try<Unit> =
        preferencesRepository.setAppLanguage(language)

    suspend fun setStartDestination(destination: AppStartDestination): Try<Unit> =
        preferencesRepository.setStartDestination(destination)

    suspend fun setEntriesLayoutMode(mode: EntriesLayoutMode): Try<Unit> =
        preferencesRepository.setEntriesLayoutMode(mode)
}

class UpdateSaveCapturedPhotosToGalleryUseCase @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): Try<Unit> =
        preferencesRepository.setSaveCapturedPhotosToGallery(enabled)
}
