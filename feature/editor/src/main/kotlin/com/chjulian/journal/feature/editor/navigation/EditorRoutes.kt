package com.chjulian.journal.feature.editor.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
enum class EditorQuickStartAction {
    CHECKLIST,
    AUDIO,
    DRAWING,
    CAMERA,
}

@Serializable
data class EditorRoute(
    val entryId: String? = null,
    val openPrompts: Boolean = false,
    val initialMoodLevel: Int? = null,
    val initialTitle: String? = null,
    val initialBodyMarkdown: String? = null,
    val quickStartAction: EditorQuickStartAction? = null,
    val launchNonce: Long = 0L,
) : NavKey
