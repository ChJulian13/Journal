package com.chjulian.journal.feature.editor.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.chjulian.journal.core.richtext.RichBlock
import com.chjulian.journal.core.richtext.RichBlockType
import com.chjulian.journal.designsystem.component.InlineSpanVisualTransformation
import com.chjulian.journal.designsystem.theme.JournalFonts
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import com.chjulian.journal.feature.editor.BlockFocusRequest
import com.chjulian.journal.resources.R as StringsR

@Composable
fun EditableBlockRow(
    block: RichBlock,
    pendingFocusRequest: BlockFocusRequest?,
    placeholder: String?,
    onFocused: (blockId: String, selectionStart: Int, selectionEnd: Int) -> Unit,
    onTextChanged: (blockId: String, newText: String, selectionStart: Int, selectionEnd: Int) -> Unit,
    onSelectionChanged: (blockId: String, selectionStart: Int, selectionEnd: Int) -> Unit,
    onSplitBlock: (blockId: String, textWithoutNewline: String, splitPosition: Int) -> Unit,
    onPasteMultiline: (blockId: String, pastedText: String) -> Unit,
    onBackspaceAtStart: (blockId: String) -> Unit,
    onToggleChecked: (blockId: String, checked: Boolean) -> Unit,
    onConsumeFocusRequest: (token: Long) -> Unit,
    modifier: Modifier = Modifier,
    centered: Boolean = false,
) {
    val fonts = LocalJournalFonts.current
    val colorScheme = MaterialTheme.colorScheme
    val focusRequester = remember(block.id) { FocusRequester() }
    var textFieldValue by remember(block.id) {
        mutableStateOf(
            TextFieldValue(
                text = block.text,
                selection = TextRange(block.text.length),
            ),
        )
    }

    LaunchedEffect(block.text) {
        if (textFieldValue.text != block.text) {
            val safeStart = textFieldValue.selection.start.coerceIn(0, block.text.length)
            val safeEnd = textFieldValue.selection.end.coerceIn(0, block.text.length)
            textFieldValue = TextFieldValue(
                text = block.text,
                selection = TextRange(safeStart, safeEnd),
            )
        }
    }

    val focusTarget = pendingFocusRequest?.takeIf { it.blockId == block.id }
    LaunchedEffect(focusTarget?.token) {
        val request = focusTarget ?: return@LaunchedEffect
        val safeStart = request.selectionStart.coerceIn(0, block.text.length)
        val safeEnd = request.selectionEnd.coerceIn(0, block.text.length)
        textFieldValue = TextFieldValue(
            text = block.text,
            selection = TextRange(safeStart, safeEnd),
        )
        focusRequester.requestFocus()
        onConsumeFocusRequest(request.token)
    }

    val isChecked = block.type == RichBlockType.CHECKLIST && block.checked
    val dimmedColor = if (isChecked) {
        colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    } else {
        Color.Unspecified
    }
    val visualTransformation = remember(block.spans, isChecked, dimmedColor) {
        InlineSpanVisualTransformation(
            spans = block.spans,
            strikethrough = isChecked,
            dimmedColor = dimmedColor,
        )
    }
    val placeholderColor = colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    val textStyle = resolveBlockTextStyle(block.type, isChecked, fonts, centered)
    val effectivePlaceholder = placeholder ?: defaultPlaceholderFor(block.type)

    val fieldContent: @Composable (Modifier) -> Unit = { fieldModifier ->
        BlockTextField(
            value = textFieldValue,
            textStyle = textStyle,
            cursorColor = colorScheme.primary,
            placeholder = effectivePlaceholder,
            placeholderColor = placeholderColor,
            visualTransformation = visualTransformation,
            onValueChange = { newValue ->
                val newlineCount = newValue.text.count { it == '\n' }
                when {
                    newlineCount == 1 -> {
                        val splitPos = newValue.text.indexOf('\n')
                        val cleaned = newValue.text.removeRange(splitPos, splitPos + 1)
                        onSplitBlock(block.id, cleaned, splitPos)
                    }
                    newlineCount > 1 -> {
                        onPasteMultiline(block.id, newValue.text)
                    }
                    newValue.text != block.text -> {
                        textFieldValue = newValue
                        onTextChanged(
                            block.id,
                            newValue.text,
                            newValue.selection.start,
                            newValue.selection.end,
                        )
                    }
                    newValue.selection != textFieldValue.selection -> {
                        textFieldValue = newValue
                        onSelectionChanged(
                            block.id,
                            newValue.selection.start,
                            newValue.selection.end,
                        )
                    }
                    newValue.composition != textFieldValue.composition -> {
                        textFieldValue = newValue
                    }
                }
            },
            modifier = fieldModifier
                .focusRequester(focusRequester)
                .onFocusChanged { focusState ->
                    if (focusState.isFocused) {
                        onFocused(
                            block.id,
                            textFieldValue.selection.start,
                            textFieldValue.selection.end,
                        )
                    }
                }
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown &&
                        event.key == Key.Backspace &&
                        textFieldValue.selection.collapsed &&
                        textFieldValue.selection.start == 0
                    ) {
                        onBackspaceAtStart(block.id)
                        true
                    } else {
                        false
                    }
                },
        )
    }

    when (block.type) {
        RichBlockType.PARAGRAPH,
        RichBlockType.HEADING,
        -> fieldContent(modifier.fillMaxWidth())

        RichBlockType.BULLET -> Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp)
                    .size(6.dp)
                    .background(color = colorScheme.primary, shape = CircleShape),
            )
            fieldContent(Modifier.weight(1f))
        }

        RichBlockType.CHECKLIST -> Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Checkbox(
                checked = block.checked,
                onCheckedChange = { checked -> onToggleChecked(block.id, checked) },
            )
            fieldContent(
                Modifier
                    .weight(1f)
                    .padding(top = 12.dp),
            )
        }

        RichBlockType.QUOTE -> Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = colorScheme.surfaceContainerLow,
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
                        .background(
                            color = colorScheme.primary,
                            shape = RoundedCornerShape(999.dp),
                        ),
                )
                fieldContent(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BlockTextField(
    value: TextFieldValue,
    textStyle: TextStyle,
    cursorColor: Color,
    placeholder: String?,
    placeholderColor: Color,
    visualTransformation: InlineSpanVisualTransformation,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        textStyle = textStyle,
        cursorBrush = SolidColor(cursorColor),
        visualTransformation = visualTransformation,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
        ),
        decorationBox = { innerTextField ->
            Box(modifier = Modifier.fillMaxWidth()) {
                if (value.text.isEmpty() && placeholder != null) {
                    Text(
                        text = placeholder,
                        style = textStyle,
                        color = placeholderColor,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                innerTextField()
            }
        },
        modifier = modifier,
    )
}

@Composable
private fun resolveBlockTextStyle(
    type: RichBlockType,
    isChecked: Boolean,
    fonts: JournalFonts,
    centered: Boolean,
): TextStyle {
    val colorScheme = MaterialTheme.colorScheme
    val bodyAlign = if (centered) TextAlign.Center else TextAlign.Start
    return when (type) {
        RichBlockType.PARAGRAPH -> fonts.entryBody.copy(
            color = colorScheme.onSurface,
            textAlign = bodyAlign,
        )

        RichBlockType.BULLET -> fonts.entryBody.copy(color = colorScheme.onSurface)

        RichBlockType.CHECKLIST -> fonts.entryBody.copy(
            color = if (isChecked) {
                colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            } else {
                colorScheme.onSurface
            },
        )

        RichBlockType.HEADING -> MaterialTheme.typography.titleLarge.copy(
            color = colorScheme.onSurface,
            textAlign = bodyAlign,
        )

        RichBlockType.QUOTE -> fonts.entryBody.copy(
            color = colorScheme.onSurfaceVariant,
            fontStyle = FontStyle.Italic,
            textAlign = bodyAlign,
        )
    }
}

@Composable
private fun defaultPlaceholderFor(type: RichBlockType): String? = when (type) {
    RichBlockType.PARAGRAPH -> null
    RichBlockType.HEADING -> stringResource(StringsR.string.editor_block_placeholder_heading)
    RichBlockType.BULLET -> stringResource(StringsR.string.editor_block_placeholder_bullet)
    RichBlockType.CHECKLIST -> stringResource(StringsR.string.editor_block_placeholder_checklist)
    RichBlockType.QUOTE -> stringResource(StringsR.string.editor_block_placeholder_quote)
}
