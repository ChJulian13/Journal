package com.chjulian.journal.designsystem.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import com.chjulian.journal.core.richtext.InlineSpan
import com.chjulian.journal.core.richtext.InlineStyle

fun buildRichAnnotatedString(
    text: String,
    spans: List<InlineSpan>,
    strikethrough: Boolean = false,
    dimmedColor: Color = Color.Unspecified,
): AnnotatedString = buildAnnotatedString {
    append(text)
    val length = text.length
    if (length == 0) return@buildAnnotatedString

    for (span in spans) {
        val start = span.start.coerceIn(0, length)
        val end = span.end.coerceIn(0, length)
        if (start >= end) continue

        val style = when (span.style) {
            InlineStyle.BOLD -> SpanStyle(fontWeight = FontWeight.Bold)
            InlineStyle.ITALIC -> SpanStyle(fontStyle = FontStyle.Italic)
        }
        addStyle(style = style, start = start, end = end)
    }

    if (strikethrough) {
        addStyle(
            style = SpanStyle(
                textDecoration = TextDecoration.LineThrough,
                color = dimmedColor,
            ),
            start = 0,
            end = length,
        )
    }
}

class InlineSpanVisualTransformation(
    private val spans: List<InlineSpan>,
    private val strikethrough: Boolean = false,
    private val dimmedColor: Color = Color.Unspecified,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText = TransformedText(
        text = buildRichAnnotatedString(
            text = text.text,
            spans = spans,
            strikethrough = strikethrough,
            dimmedColor = dimmedColor,
        ),
        offsetMapping = OffsetMapping.Identity,
    )

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is InlineSpanVisualTransformation) return false
        return spans == other.spans &&
            strikethrough == other.strikethrough &&
            dimmedColor == other.dimmedColor
    }

    override fun hashCode(): Int {
        var result = spans.hashCode()
        result = 31 * result + strikethrough.hashCode()
        result = 31 * result + dimmedColor.hashCode()
        return result
    }
}
