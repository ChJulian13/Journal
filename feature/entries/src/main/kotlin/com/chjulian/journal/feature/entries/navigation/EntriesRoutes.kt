package com.chjulian.journal.feature.entries.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object EntriesRoute : NavKey

@Serializable
data object SearchRoute : NavKey

@Serializable
data class EntryDetailRoute(val entryId: String) : NavKey

@Serializable
data object TrashRoute : NavKey
