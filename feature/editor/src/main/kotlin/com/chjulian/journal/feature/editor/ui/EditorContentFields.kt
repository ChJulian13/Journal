package com.chjulian.journal.feature.editor.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.chjulian.journal.core.richtext.RichBlock
import com.chjulian.journal.core.richtext.RichBlockType
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import com.chjulian.journal.feature.editor.BlockFocusRequest
import com.chjulian.journal.resources.R as StringsR

@Composable
fun EditorContentFields(
    title: String,
    createdAtEpochMs: Long,
    blocks: List<RichBlock>,
    pendingFocusRequest: BlockFocusRequest?,
    onTitleChange: (String) -> Unit,
    onBlockFocused: (blockId: String, selectionStart: Int, selectionEnd: Int) -> Unit,
    onBlockTextChanged: (blockId: String, newText: String, selectionStart: Int, selectionEnd: Int) -> Unit,
    onBlockSelectionChanged: (blockId: String, selectionStart: Int, selectionEnd: Int) -> Unit,
    onSplitBlock: (blockId: String, textWithoutNewline: String, splitPosition: Int) -> Unit,
    onPasteMultiline: (blockId: String, pastedText: String) -> Unit,
    onBackspaceAtStart: (blockId: String) -> Unit,
    onToggleChecklistChecked: (blockId: String, checked: Boolean) -> Unit,
    onConsumeFocusRequest: (token: Long) -> Unit,
    modifier: Modifier = Modifier,
    centeredHeader: Boolean = false,
) {
    val fonts = LocalJournalFonts.current
    val cursorBrush = SolidColor(MaterialTheme.colorScheme.primary)
    val titleAlign = if (centeredHeader) TextAlign.Center else TextAlign.Start
    val titleStyle = fonts.entryTitle.copy(
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = titleAlign,
    )
    val placeholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    val showEmptyHint = blocks.size == 1 &&
        blocks[0].text.isEmpty() &&
        blocks[0].type == RichBlockType.PARAGRAPH

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        BasicTextField(
            value = title,
            onValueChange = onTitleChange,
            textStyle = titleStyle,
            cursorBrush = cursorBrush,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
            ),
            singleLine = false,
            maxLines = 3,
            decorationBox = { innerTextField ->
                if (title.isEmpty()) {
                    Text(
                        text = stringResource(StringsR.string.editor_title_placeholder),
                        style = fonts.entryTitle,
                        color = placeholderColor,
                        textAlign = titleAlign,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                innerTextField()
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 4.dp),
        )

        EditorHeaderMeta(
            createdAtEpochMs = createdAtEpochMs,
            centered = centeredHeader,
            modifier = Modifier.padding(bottom = 12.dp),
        )

        Spacer(modifier = Modifier.height(4.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            blocks.forEachIndexed { index, block ->
                key(block.id) {
                    EditableBlockRow(
                        block = block,
                        pendingFocusRequest = pendingFocusRequest,
                        placeholder = if (showEmptyHint && index == 0) {
                            stringResource(StringsR.string.editor_body_placeholder)
                        } else {
                            null
                        },
                        onFocused = onBlockFocused,
                        onTextChanged = onBlockTextChanged,
                        onSelectionChanged = onBlockSelectionChanged,
                        onSplitBlock = onSplitBlock,
                        onPasteMultiline = onPasteMultiline,
                        onBackspaceAtStart = onBackspaceAtStart,
                        onToggleChecked = onToggleChecklistChecked,
                        onConsumeFocusRequest = onConsumeFocusRequest,
                        centered = centeredHeader,
                    )
                }
            }
        }
    }
}
