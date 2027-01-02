package com.chjulian.journal.data.repository

import android.content.Context
import com.chjulian.journal.core.coroutines.DispatcherProvider
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.result.tryCatching
import com.chjulian.journal.data.i18n.LocalizedContextHelper
import com.chjulian.journal.data.preferences.PreferencesDataStore
import com.chjulian.journal.data.security.PinHasher
import com.chjulian.journal.domain.model.AutoLockTimeout
import com.chjulian.journal.domain.model.SecurityConfig
import com.chjulian.journal.domain.repository.SecurityRepository
import com.chjulian.journal.resources.R as StringsR
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SecurityRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesDataStore: PreferencesDataStore,
    private val pinHasher: PinHasher,
    private val dispatcherProvider: DispatcherProvider,
) : SecurityRepository {

    private fun localized(): Context = LocalizedContextHelper.wrap(context)

    override fun observeSecurityConfig(): Flow<SecurityConfig> =
        preferencesDataStore.securityConfigFlow

    override suspend fun getSecurityConfig(): SecurityConfig =
        preferencesDataStore.getSecurityConfig()

    override suspend fun savePin(pin: String): Try<Unit> =
        withContext(dispatcherProvider.default) {
            tryCatching(
                errorMapper = { AppError.Security(localized().getString(StringsR.string.data_security_err_save_pin)) },
            ) {
                val hashed = pinHasher.hash(pin)
                preferencesDataStore.savePin(
                    hashBase64 = hashed.hashBase64,
                    saltBase64 = hashed.saltBase64,
                )
            }
        }

    override suspend fun verifyPin(pin: String): Try<Boolean> =
        withContext(dispatcherProvider.default) {
            tryCatching(
                errorMapper = { AppError.Security(localized().getString(StringsR.string.data_security_err_verify_pin)) },
            ) {
                val stored = preferencesDataStore.getStoredPin() ?: return@tryCatching false
                pinHasher.verify(
                    pin = pin,
                    expectedHashBase64 = stored.hashBase64,
                    saltBase64 = stored.saltBase64,
                )
            }
        }

    override suspend fun setAppLockEnabled(enabled: Boolean): Try<Unit> =
        tryCatching(errorMapper = { AppError.Security(localized().getString(StringsR.string.data_security_err_app_lock)) }) {
            preferencesDataStore.setAppLockEnabled(enabled)
        }

    override suspend fun setBiometricEnabled(enabled: Boolean): Try<Unit> =
        tryCatching(errorMapper = { AppError.Security(localized().getString(StringsR.string.data_security_err_biometric)) }) {
            preferencesDataStore.setBiometricEnabled(enabled)
        }

    override suspend fun setAutoLockTimeout(timeout: AutoLockTimeout): Try<Unit> =
        tryCatching(errorMapper = { AppError.Security(localized().getString(StringsR.string.data_security_err_timeout)) }) {
            preferencesDataStore.setAutoLockTimeout(timeout)
        }

    override suspend fun setFlagSecureEnabled(enabled: Boolean): Try<Unit> =
        tryCatching(errorMapper = { AppError.Security(localized().getString(StringsR.string.data_security_err_screen_privacy)) }) {
            preferencesDataStore.setFlagSecureEnabled(enabled)
        }

    override suspend fun updateFailedAttempts(
        failedAttempts: Int,
        lockoutUntilEpochMs: Long,
    ): Try<Unit> = tryCatching(
        errorMapper = { AppError.Security(localized().getString(StringsR.string.data_security_err_failed_attempts)) },
    ) {
        preferencesDataStore.updateFailedAttempts(failedAttempts, lockoutUntilEpochMs)
    }

    override suspend fun clearPin(): Try<Unit> =
        tryCatching(errorMapper = { AppError.Security(localized().getString(StringsR.string.data_security_err_clear_pin)) }) {
            preferencesDataStore.clearPin()
        }
}
