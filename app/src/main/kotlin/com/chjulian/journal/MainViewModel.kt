package com.chjulian.journal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.domain.model.AppColorScheme
import com.chjulian.journal.domain.model.AppFontFamily
import com.chjulian.journal.domain.model.AppStartDestination
import com.chjulian.journal.domain.model.AppThemeMode
import com.chjulian.journal.domain.model.SecurityConfig
import com.chjulian.journal.domain.model.UserPreferences
import com.chjulian.journal.domain.usecase.ObserveSecurityConfigUseCase
import com.chjulian.journal.domain.usecase.ObserveUserPreferencesUseCase
import com.chjulian.journal.feature.security.AppLockSessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MainAppState(
    val isReady: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val isLocked: Boolean = false,
    val flagSecureEnabled: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val colorScheme: AppColorScheme = AppColorScheme.DYNAMIC,
    val pureBlackDark: Boolean = false,
    val appFontFamily: AppFontFamily = AppFontFamily.GOOGLE_SANS_FLEX,
    val startDestination: AppStartDestination = AppStartDestination.HOME,
)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val observePreferencesUseCase: ObserveUserPreferencesUseCase,
    private val observeSecurityConfigUseCase: ObserveSecurityConfigUseCase,
    private val appLockSessionManager: AppLockSessionManager,
    private val clock: Clock,
) : ViewModel() {

    private var latestSecurityConfig: SecurityConfig? = null

    val appState: StateFlow<MainAppState> = combine(
        observePreferencesUseCase(),
        observeSecurityConfigUseCase(),
        appLockSessionManager.isLocked,
    ) { prefs: UserPreferences, security: SecurityConfig, isLocked: Boolean ->
        latestSecurityConfig = security
        MainAppState(
            isReady = true,
            onboardingCompleted = prefs.onboardingCompleted,
            isLocked = isLocked && security.appLockEnabled && security.hasPinConfigured,
            flagSecureEnabled = security.flagSecureEnabled,
            themeMode = prefs.themeMode,
            colorScheme = prefs.colorScheme,
            pureBlackDark = prefs.pureBlackDark,
            appFontFamily = prefs.appFontFamily,
            startDestination = prefs.startDestination,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = MainAppState(),
    )

    fun onAppStart() {
        val cached = latestSecurityConfig
        if (cached != null) {
            appLockSessionManager.onAppForegrounded(clock.nowEpochMillis(), cached)
        } else {
            viewModelScope.launch {
                val security = observeSecurityConfigUseCase().first()
                latestSecurityConfig = security
                appLockSessionManager.onAppForegrounded(clock.nowEpochMillis(), security)
            }
        }
    }

    fun onAppStop() {
        appLockSessionManager.onAppBackgrounded(clock.nowEpochMillis(), latestSecurityConfig)
    }

    fun onUnlocked() {
        appLockSessionManager.unlock()
    }
}
