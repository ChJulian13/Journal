package com.chjulian.journal.feature.security

import com.chjulian.journal.domain.model.AutoLockTimeout
import com.chjulian.journal.domain.model.SecurityConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * In-memory session state tracking whether the app lock overlay should be shown.
 */
@Singleton
class AppLockSessionManager @Inject constructor() {

    private val _isLocked = MutableStateFlow(true)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private var backgroundedAtEpochMs: Long? = null
    private var hasEvaluatedInitialState: Boolean = false

    fun onAppBackgrounded(nowMs: Long, securityConfig: SecurityConfig? = null) {
        hasEvaluatedInitialState = true
        backgroundedAtEpochMs = nowMs
        if (securityConfig != null &&
            securityConfig.appLockEnabled &&
            securityConfig.hasPinConfigured &&
            securityConfig.autoLockTimeout == AutoLockTimeout.IMMEDIATE
        ) {
            _isLocked.value = true
        }
    }

    fun onAppForegrounded(nowMs: Long, securityConfig: SecurityConfig) {
        if (!securityConfig.appLockEnabled || !securityConfig.hasPinConfigured) {
            hasEvaluatedInitialState = true
            backgroundedAtEpochMs = null
            _isLocked.value = false
            return
        }

        if (!hasEvaluatedInitialState) {
            hasEvaluatedInitialState = true
            backgroundedAtEpochMs = null
            _isLocked.value = true
            return
        }

        val backgroundedAt = backgroundedAtEpochMs
        backgroundedAtEpochMs = null
        if (backgroundedAt == null) {
            return
        }

        val elapsedMs = (nowMs - backgroundedAt).coerceAtLeast(0L)
        val shouldLock = securityConfig.autoLockTimeout == AutoLockTimeout.IMMEDIATE ||
            elapsedMs >= securityConfig.autoLockTimeout.durationMs

        if (shouldLock) {
            _isLocked.value = true
        }
    }

    fun unlock() {
        hasEvaluatedInitialState = true
        backgroundedAtEpochMs = null
        _isLocked.value = false
    }

    fun lockNow() {
        hasEvaluatedInitialState = true
        backgroundedAtEpochMs = null
        _isLocked.value = true
    }
}
