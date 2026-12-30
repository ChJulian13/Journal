package com.chjulian.journal.core.richtext

enum class RichBlockType {
    PARAGRAPH,
    HEADING,
    BULLET,
    CHECKLIST,
    QUOTE,
}

enum class InlineStyle {
    BOLD,
    ITALIC,
}

data class InlineSpan(
    val start: Int,
    val end: Int,
    val style: InlineStyle,
)

data class RichBlock(
    val id: String,
    val type: RichBlockType = RichBlockType.PARAGRAPH,
    val text: String = "",
    val spans: List<InlineSpan> = emptyList(),
    val checked: Boolean = false,
)
