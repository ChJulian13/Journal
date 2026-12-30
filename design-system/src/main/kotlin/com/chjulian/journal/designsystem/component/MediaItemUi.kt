package com.chjulian.journal.designsystem.component

data class MediaItemUi(
    val id: String,
    val path: String,
    val thumbnailPath: String?,
    val isVideo: Boolean,
)

enum class MediaStripMode {
    COMPACT,
    FULL,
}
