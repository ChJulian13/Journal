package com.chjulian.journal.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.chjulian.journal.core.richtext.RichBlock
import com.chjulian.journal.core.richtext.RichBlockType
import com.chjulian.journal.designsystem.theme.LocalJournalFonts

private val QuoteCardShape = RoundedCornerShape(16.dp)
private val QuoteBarShape = RoundedCornerShape(2.dp)
private val ChecklistRowShape = RoundedCornerShape(12.dp)

@Composable
fun RichJournalContent(
    blocks: List<RichBlock>,
    modifier: Modifier = Modifier,
    centered: Boolean = false,
    onToggleChecklistItem: ((blockIndex: Int, checked: Boolean) -> Unit)? = null,
) {
    val fonts = LocalJournalFonts.current
    val colorScheme = MaterialTheme.colorScheme
    val headingStyle = MaterialTheme.typography.titleLarge
    val textAlign = if (centered) TextAlign.Center else TextAlign.Start
    val lastVisibleIndex = remember(blocks) {
        blocks.indexOfLast { it.isVisibleContentBlock() }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        var hasVisibleBefore = false
        var lastWasSpacer = false

        for (index in blocks.indices) {
            val block = blocks[index]
            when (block.type) {
                RichBlockType.PARAGRAPH -> {
                    if (block.text.isBlank()) {
                        if (hasVisibleBefore && !lastWasSpacer && index < lastVisibleIndex) {
                            Spacer(modifier = Modifier.height(4.dp))
                            lastWasSpacer = true
                        }
                    } else {
                        RichParagraphBlock(
                            block = block,
                            style = fonts.entryBody,
                            textColor = colorScheme.onSurface,
                            textAlign = textAlign,
                        )
                        hasVisibleBefore = true
                        lastWasSpacer = false
                    }
                }

                RichBlockType.HEADING -> {
                    if (block.text.isNotBlank()) {
                        RichHeadingBlock(
                            block = block,
                            style = headingStyle,
                            textColor = colorScheme.onSurface,
                            textAlign = textAlign,
                        )
                        hasVisibleBefore = true
                        lastWasSpacer = false
                    }
                }

                RichBlockType.BULLET -> {
                    RichBulletBlock(
                        block = block,
                        style = fonts.entryBody,
                        textColor = colorScheme.onSurface,
                        bulletColor = colorScheme.primary,
                    )
                    hasVisibleBefore = true
                    lastWasSpacer = false
                }

                RichBlockType.CHECKLIST -> {
                    RichChecklistBlock(
                        block = block,
                        index = index,
                        style = fonts.entryBody,
                        textColor = colorScheme.onSurface,
                        checkedColor = colorScheme.onSurfaceVariant,
                        onToggleChecklistItem = onToggleChecklistItem,
                    )
                    hasVisibleBefore = true
                    lastWasSpacer = false
                }

                RichBlockType.QUOTE -> {
                    if (block.text.isNotBlank()) {
                        RichQuoteBlock(
                            block = block,
                            style = fonts.entryBody,
                            textColor = colorScheme.onSurfaceVariant,
                            accentColor = colorScheme.primary,
                            containerColor = colorScheme.surfaceContainerLow,
                            textAlign = textAlign,
                        )
                        hasVisibleBefore = true
                        lastWasSpacer = false
                    }
                }
            }
        }
    }
}

private fun RichBlock.isVisibleContentBlock(): Boolean = when (type) {
    RichBlockType.PARAGRAPH,
    RichBlockType.HEADING,
    RichBlockType.QUOTE,
    -> text.isNotBlank()

    RichBlockType.BULLET,
    RichBlockType.CHECKLIST,
    -> true
}

@Composable
private fun rememberRichText(
    block: RichBlock,
    strikethrough: Boolean = false,
    dimmedColor: Color = Color.Unspecified,
) = remember(block.text, block.spans, block.checked, dimmedColor) {
    buildRichAnnotatedString(
        text = block.text,
        spans = block.spans,
        strikethrough = strikethrough,
        dimmedColor = dimmedColor,
    )
}

@Composable
private fun RichParagraphBlock(
    block: RichBlock,
    style: TextStyle,
    textColor: Color,
    textAlign: TextAlign,
) {
    val annotated = rememberRichText(block)
    Text(
        text = annotated,
        style = style.copy(textAlign = textAlign),
        color = textColor,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun RichHeadingBlock(
    block: RichBlock,
    style: TextStyle,
    textColor: Color,
    textAlign: TextAlign,
) {
    val annotated = rememberRichText(block)
    Text(
        text = annotated,
        style = style.copy(textAlign = textAlign),
        color = textColor,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
    )
}

@Composable
private fun RichBulletBlock(
    block: RichBlock,
    style: TextStyle,
    textColor: Color,
    bulletColor: Color,
) {
    val annotated = rememberRichText(block)
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .padding(top = 10.dp)
                .size(6.dp)
                .background(color = bulletColor, shape = CircleShape),
        )
        Text(
            text = annotated,
            style = style,
            color = textColor,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun RichChecklistBlock(
    block: RichBlock,
    index: Int,
    style: TextStyle,
    textColor: Color,
    checkedColor: Color,
    onToggleChecklistItem: ((blockIndex: Int, checked: Boolean) -> Unit)?,
) {
    val annotated = rememberRichText(
        block = block,
        strikethrough = block.checked,
        dimmedColor = checkedColor,
    )
    val rowModifier = Modifier
        .fillMaxWidth()
        .then(
            if (onToggleChecklistItem != null) {
                Modifier
                    .clip(ChecklistRowShape)
                    .minimumInteractiveComponentSize()
                    .clickable(role = Role.Checkbox) {
                        onToggleChecklistItem(index, !block.checked)
                    }
            } else {
                Modifier
            },
        )

    Row(
        verticalAlignment = Alignment.Top,
        modifier = rowModifier,
    ) {
        Checkbox(
            checked = block.checked,
            onCheckedChange = onToggleChecklistItem?.let { cb ->
                { nextChecked -> cb(index, nextChecked) }
            },
        )
        Text(
            text = annotated,
            style = style,
            color = if (block.checked) checkedColor else textColor,
            modifier = Modifier
                .weight(1f)
                .padding(top = 12.dp),
        )
    }
}

@Composable
private fun RichQuoteBlock(
    block: RichBlock,
    style: TextStyle,
    textColor: Color,
    accentColor: Color,
    containerColor: Color,
    textAlign: TextAlign,
) {
    val annotated = rememberRichText(block)
    Surface(
        shape = QuoteCardShape,
        color = containerColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .height(IntrinsicSize.Min)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .clip(QuoteBarShape)
                    .background(accentColor),
            )
            Text(
                text = annotated,
                style = style.copy(fontStyle = FontStyle.Italic, textAlign = textAlign),
                color = textColor,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
