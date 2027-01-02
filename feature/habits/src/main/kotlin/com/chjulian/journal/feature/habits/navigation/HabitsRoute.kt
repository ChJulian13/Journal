package com.chjulian.journal.feature.habits.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object HabitsRoute : NavKey

@Serializable
data class HabitDetailRoute(val habitId: String) : NavKey

@Serializable
data class HabitEditorRoute(val habitId: String? = null) : NavKey
