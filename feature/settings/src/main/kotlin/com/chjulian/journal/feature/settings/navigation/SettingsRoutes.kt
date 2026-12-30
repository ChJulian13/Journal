package com.chjulian.journal.feature.settings.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object SettingsRoute : NavKey

@Serializable
enum class SettingsCategory {
    APPEARANCE,
    REMINDERS,
    PRIVACY_SECURITY,
    DATA_EXPORT,
    CLOUD_BACKUP,
    LOCAL_AI,
    APP_UPDATES,
}

@Serializable
data class SettingsDetailRoute(val category: SettingsCategory) : NavKey

@Serializable
data object OnboardingRoute : NavKey
