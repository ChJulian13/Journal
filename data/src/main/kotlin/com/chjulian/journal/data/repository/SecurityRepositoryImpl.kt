package com.chjulian.journal.data.repository

import com.chjulian.journal.core.coroutines.DispatcherProvider
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.result.tryCatching
import com.chjulian.journal.data.preferences.PreferencesDataStore
import com.chjulian.journal.data.security.PinHasher
import com.chjulian.journal.domain.model.AutoLockTimeout
import com.chjulian.journal.domain.model.SecurityConfig
import com.chjulian.journal.domain.repository.SecurityRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SecurityRepositoryImpl @Inject constructor(
    private val preferencesDataStore: PreferencesDataStore,
    private val pinHasher: PinHasher,
    private val dispatcherProvider: DispatcherProvider,
) : SecurityRepository {

    override fun observeSecurityConfig(): Flow<SecurityConfig> =
        preferencesDataStore.securityConfigFlow

    override suspend fun getSecurityConfig(): SecurityConfig =
        preferencesDataStore.getSecurityConfig()

    override suspend fun savePin(pin: String): Try<Unit> =
        withContext(dispatcherProvider.default) {
            tryCatching(
                errorMapper = { AppError.Security("No se pudo guardar el PIN de seguridad.") },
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
                errorMapper = { AppError.Security("No se pudo verificar el PIN.") },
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
        tryCatching(errorMapper = { AppError.Security("No se pudo actualizar el bloqueo.") }) {
            preferencesDataStore.setAppLockEnabled(enabled)
        }

    override suspend fun setBiometricEnabled(enabled: Boolean): Try<Unit> =
        tryCatching(errorMapper = { AppError.Security("No se pudo actualizar la biometría.") }) {
            preferencesDataStore.setBiometricEnabled(enabled)
        }

    override suspend fun setAutoLockTimeout(timeout: AutoLockTimeout): Try<Unit> =
        tryCatching(errorMapper = { AppError.Security("No se pudo actualizar el tiempo de bloqueo.") }) {
            preferencesDataStore.setAutoLockTimeout(timeout)
        }

    override suspend fun setFlagSecureEnabled(enabled: Boolean): Try<Unit> =
        tryCatching(errorMapper = { AppError.Security("No se pudo actualizar la privacidad de pantalla.") }) {
            preferencesDataStore.setFlagSecureEnabled(enabled)
        }

    override suspend fun updateFailedAttempts(
        failedAttempts: Int,
        lockoutUntilEpochMs: Long,
    ): Try<Unit> = tryCatching(
        errorMapper = { AppError.Security("No se pudo registrar el intento de acceso.") },
    ) {
        preferencesDataStore.updateFailedAttempts(failedAttempts, lockoutUntilEpochMs)
    }

    override suspend fun clearPin(): Try<Unit> =
        tryCatching(errorMapper = { AppError.Security("No se pudo eliminar el PIN.") }) {
            preferencesDataStore.clearPin()
        }
}
