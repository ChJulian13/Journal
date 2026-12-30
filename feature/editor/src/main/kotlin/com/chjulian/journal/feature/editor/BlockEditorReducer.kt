package com.chjulian.journal.feature.editor

import com.chjulian.journal.core.richtext.InlineStyle
import com.chjulian.journal.core.richtext.RichBlock
import com.chjulian.journal.core.richtext.RichBlockType
import com.chjulian.journal.core.richtext.RichMarkdownCodec
import com.chjulian.journal.core.richtext.RichSpanEditor

data class BlockFocusRequest(
    val blockId: String,
    val selectionStart: Int,
    val selectionEnd: Int,
    val token: Long,
)

// No @Immutable / @Stable annotation because this state holds List and Set collections.
data class BlockEditorState(
    val blocks: List<RichBlock>,
    val focusedBlockId: String,
    val selectionStart: Int = 0,
    val selectionEnd: Int = 0,
    val activeInlineStyles: Set<InlineStyle> = emptySet(),
    val focusRequest: BlockFocusRequest? = null,
)

/**
 * Pure state reducer for the block-based WYSIWYG journal editor.
 */
object BlockEditorReducer {

    fun fromMarkdown(
        markdown: String,
        idProvider: () -> String,
        focusEnd: Boolean = false,
        token: Long = 0L,
    ): BlockEditorState {
        val parsed = RichMarkdownCodec.parseMarkdownToBlocks(markdown) { idProvider() }
        val blocks = parsed.ifEmpty { listOf(RichBlock(id = idProvider())) }
        val target = if (focusEnd) blocks.last() else blocks.first()
        val cursor = if (focusEnd) target.text.length else 0
        val activeStyles = RichSpanEditor.activeStylesAt(target.spans, cursor, cursor)
        val focusRequest = if (focusEnd) {
            BlockFocusRequest(
                blockId = target.id,
                selectionStart = cursor,
                selectionEnd = cursor,
                token = token,
            )
        } else {
            null
        }
        return BlockEditorState(
            blocks = blocks,
            focusedBlockId = target.id,
            selectionStart = cursor,
            selectionEnd = cursor,
            activeInlineStyles = activeStyles,
            focusRequest = focusRequest,
        )
    }

    fun onBlockFocused(
        state: BlockEditorState,
        blockId: String,
        selectionStart: Int,
        selectionEnd: Int,
    ): BlockEditorState {
        val block = state.blocks.firstOrNull { it.id == blockId } ?: return state
        val start = selectionStart.coerceIn(0, block.text.length)
        val end = selectionEnd.coerceIn(0, block.text.length)
        val activeStyles = RichSpanEditor.activeStylesAt(block.spans, start, end)
        return state.copy(
            focusedBlockId = blockId,
            selectionStart = start,
            selectionEnd = end,
            activeInlineStyles = activeStyles,
        )
    }

    fun onBlockTextChanged(
        state: BlockEditorState,
        blockId: String,
        newText: String,
        selectionStart: Int,
        selectionEnd: Int,
        nextToken: Long,
    ): BlockEditorState {
        val index = state.blocks.indexOfFirst { it.id == blockId }
        if (index < 0) return state
        val block = state.blocks[index]
        val activeForEdit = if (state.focusedBlockId == blockId) {
            state.activeInlineStyles
        } else {
            emptySet()
        }
        val adjustedSpans = RichSpanEditor.adjustSpansForTextEdit(
            oldText = block.text,
            newText = newText,
            oldSpans = block.spans,
            activeStyles = activeForEdit,
        )

        if (block.type == RichBlockType.PARAGRAPH) {
            val shortcut = RichSpanEditor.detectBlockShortcut(newText, adjustedSpans)
            if (shortcut != null) {
                val (targetType, strippedText, shiftedSpans) = shortcut
                val prefixLen = newText.length - strippedText.length
                val nextStart = (selectionStart - prefixLen).coerceIn(0, strippedText.length)
                val nextEnd = (selectionEnd - prefixLen).coerceIn(0, strippedText.length)
                val updatedBlock = block.copy(
                    type = targetType,
                    text = strippedText,
                    spans = shiftedSpans,
                    checked = false,
                )
                val updatedBlocks = state.blocks.replaceAt(index, updatedBlock)
                val nextStyles = if (nextStart == nextEnd && shiftedSpans.isEmpty()) {
                    activeForEdit
                } else {
                    RichSpanEditor.activeStylesAt(shiftedSpans, nextStart, nextEnd)
                }
                return state.copy(
                    blocks = updatedBlocks,
                    focusedBlockId = blockId,
                    selectionStart = nextStart,
                    selectionEnd = nextEnd,
                    activeInlineStyles = nextStyles,
                    focusRequest = BlockFocusRequest(
                        blockId = blockId,
                        selectionStart = nextStart,
                        selectionEnd = nextEnd,
                        token = nextToken,
                    ),
                )
            }
        }

        val updatedBlock = block.copy(
            text = newText,
            spans = adjustedSpans,
        )
        val updatedBlocks = state.blocks.replaceAt(index, updatedBlock)
        val nextStart = selectionStart.coerceIn(0, newText.length)
        val nextEnd = selectionEnd.coerceIn(0, newText.length)
        val nextStyles = if (nextStart == nextEnd && newText.length >= block.text.length) {
            activeForEdit
        } else {
            RichSpanEditor.activeStylesAt(adjustedSpans, nextStart, nextEnd)
        }
        return state.copy(
            blocks = updatedBlocks,
            focusedBlockId = blockId,
            selectionStart = nextStart,
            selectionEnd = nextEnd,
            activeInlineStyles = nextStyles,
        )
    }

    fun onBlockSelectionChanged(
        state: BlockEditorState,
        blockId: String,
        selectionStart: Int,
        selectionEnd: Int,
    ): BlockEditorState {
        val block = state.blocks.firstOrNull { it.id == blockId } ?: return state
        val start = selectionStart.coerceIn(0, block.text.length)
        val end = selectionEnd.coerceIn(0, block.text.length)
        val activeStyles = RichSpanEditor.activeStylesAt(block.spans, start, end)
        return state.copy(
            focusedBlockId = blockId,
            selectionStart = start,
            selectionEnd = end,
            activeInlineStyles = activeStyles,
        )
    }

    fun onSplitBlock(
        state: BlockEditorState,
        blockId: String,
        textWithoutNewline: String,
        splitPos: Int,
        newBlockId: String,
        nextToken: Long,
    ): BlockEditorState {
        val index = state.blocks.indexOfFirst { it.id == blockId }
        if (index < 0) return state
        val block = state.blocks[index]
        val activeForEdit = if (state.focusedBlockId == blockId) {
            state.activeInlineStyles
        } else {
            emptySet()
        }
        val workingBlock = if (textWithoutNewline != block.text) {
            val adjustedSpans = RichSpanEditor.adjustSpansForTextEdit(
                oldText = block.text,
                newText = textWithoutNewline,
                oldSpans = block.spans,
                activeStyles = activeForEdit,
            )
            block.copy(text = textWithoutNewline, spans = adjustedSpans)
        } else {
            block
        }

        if (workingBlock.type != RichBlockType.PARAGRAPH && textWithoutNewline.isEmpty()) {
            val reverted = workingBlock.copy(
                type = RichBlockType.PARAGRAPH,
                text = "",
                spans = emptyList(),
                checked = false,
            )
            return state.copy(
                blocks = state.blocks.replaceAt(index, reverted),
                focusedBlockId = blockId,
                selectionStart = 0,
                selectionEnd = 0,
                activeInlineStyles = emptySet(),
                focusRequest = BlockFocusRequest(
                    blockId = blockId,
                    selectionStart = 0,
                    selectionEnd = 0,
                    token = nextToken,
                ),
            )
        }

        val (first, second) = RichSpanEditor.splitBlockAt(workingBlock, splitPos, newBlockId)
        val updatedBlocks = state.blocks.toMutableList().apply {
            set(index, first)
            add(index + 1, second)
        }
        val nextStyles = RichSpanEditor.activeStylesAt(second.spans, 0, 0)
        return state.copy(
            blocks = updatedBlocks,
            focusedBlockId = second.id,
            selectionStart = 0,
            selectionEnd = 0,
            activeInlineStyles = nextStyles,
            focusRequest = BlockFocusRequest(
                blockId = second.id,
                selectionStart = 0,
                selectionEnd = 0,
                token = nextToken,
            ),
        )
    }

    fun onPasteMultiline(
        state: BlockEditorState,
        blockId: String,
        pastedFullText: String,
        idProvider: () -> String,
        nextToken: Long,
    ): BlockEditorState {
        val index = state.blocks.indexOfFirst { it.id == blockId }
        if (index < 0) return state
        val original = state.blocks[index]
        val parsed = RichMarkdownCodec.parseMarkdownToBlocks(pastedFullText) { idProvider() }
            .ifEmpty { listOf(RichBlock(id = idProvider())) }

        val firstParsed = parsed.first()
        val preservedFirst = firstParsed.copy(
            id = original.id,
            type = if (original.type != RichBlockType.PARAGRAPH && firstParsed.type == RichBlockType.PARAGRAPH) {
                original.type
            } else {
                firstParsed.type
            },
            checked = if (original.type == RichBlockType.CHECKLIST && firstParsed.type == RichBlockType.PARAGRAPH) {
                original.checked
            } else {
                firstParsed.checked
            },
        )
        val inserted = buildList(parsed.size) {
            add(preservedFirst)
            for (i in 1 until parsed.size) {
                add(parsed[i])
            }
        }
        val updatedBlocks = buildList(state.blocks.size - 1 + inserted.size) {
            for (i in 0 until index) add(state.blocks[i])
            addAll(inserted)
            for (i in index + 1 until state.blocks.size) add(state.blocks[i])
        }
        val lastInserted = inserted.last()
        val cursor = lastInserted.text.length
        return state.copy(
            blocks = updatedBlocks,
            focusedBlockId = lastInserted.id,
            selectionStart = cursor,
            selectionEnd = cursor,
            activeInlineStyles = RichSpanEditor.activeStylesAt(lastInserted.spans, cursor, cursor),
            focusRequest = BlockFocusRequest(
                blockId = lastInserted.id,
                selectionStart = cursor,
                selectionEnd = cursor,
                token = nextToken,
            ),
        )
    }

    fun onBackspaceAtStart(
        state: BlockEditorState,
        blockId: String,
        nextToken: Long,
    ): BlockEditorState {
        val index = state.blocks.indexOfFirst { it.id == blockId }
        if (index < 0) return state
        val block = state.blocks[index]

        if (block.type != RichBlockType.PARAGRAPH) {
            val reverted = block.copy(
                type = RichBlockType.PARAGRAPH,
                checked = false,
            )
            return state.copy(
                blocks = state.blocks.replaceAt(index, reverted),
                focusedBlockId = blockId,
                selectionStart = 0,
                selectionEnd = 0,
                activeInlineStyles = RichSpanEditor.activeStylesAt(reverted.spans, 0, 0),
                focusRequest = BlockFocusRequest(
                    blockId = blockId,
                    selectionStart = 0,
                    selectionEnd = 0,
                    token = nextToken,
                ),
            )
        }

        if (index == 0) return state

        val previous = state.blocks[index - 1]
        val (merged, joinCursor) = RichSpanEditor.mergeBlocks(previous, block)
        val updatedBlocks = state.blocks.toMutableList().apply {
            set(index - 1, merged)
            removeAt(index)
        }
        return state.copy(
            blocks = updatedBlocks,
            focusedBlockId = merged.id,
            selectionStart = joinCursor,
            selectionEnd = joinCursor,
            activeInlineStyles = RichSpanEditor.activeStylesAt(merged.spans, joinCursor, joinCursor),
            focusRequest = BlockFocusRequest(
                blockId = merged.id,
                selectionStart = joinCursor,
                selectionEnd = joinCursor,
                token = nextToken,
            ),
        )
    }

    fun onToggleInlineStyle(
        state: BlockEditorState,
        style: InlineStyle,
        nextToken: Long,
    ): BlockEditorState {
        val index = state.blocks.indexOfFirst { it.id == state.focusedBlockId }
            .takeIf { it >= 0 }
            ?: state.blocks.lastIndex
        if (index < 0) return state
        val block = state.blocks[index]
        val start = state.selectionStart.coerceIn(0, block.text.length)
        val end = state.selectionEnd.coerceIn(0, block.text.length)

        return if (start != end) {
            val updatedSpans = RichSpanEditor.toggleStyleOnRange(
                spans = block.spans,
                textLength = block.text.length,
                start = start,
                end = end,
                style = style,
            )
            val updatedBlock = block.copy(spans = updatedSpans)
            val activeStyles = RichSpanEditor.activeStylesAt(updatedSpans, start, end)
            state.copy(
                blocks = state.blocks.replaceAt(index, updatedBlock),
                focusedBlockId = block.id,
                selectionStart = start,
                selectionEnd = end,
                activeInlineStyles = activeStyles,
                focusRequest = BlockFocusRequest(
                    blockId = block.id,
                    selectionStart = start,
                    selectionEnd = end,
                    token = nextToken,
                ),
            )
        } else {
            val nextStyles = if (style in state.activeInlineStyles) {
                state.activeInlineStyles - style
            } else {
                state.activeInlineStyles + style
            }
            state.copy(
                focusedBlockId = block.id,
                selectionStart = start,
                selectionEnd = end,
                activeInlineStyles = nextStyles,
                focusRequest = BlockFocusRequest(
                    blockId = block.id,
                    selectionStart = start,
                    selectionEnd = end,
                    token = nextToken,
                ),
            )
        }
    }

    fun onToggleBlockType(
        state: BlockEditorState,
        targetType: RichBlockType,
        nextToken: Long,
    ): BlockEditorState {
        val index = state.blocks.indexOfFirst { it.id == state.focusedBlockId }
            .takeIf { it >= 0 }
            ?: state.blocks.lastIndex
        if (index < 0) return state
        val block = state.blocks[index]
        val nextType = if (block.type == targetType) RichBlockType.PARAGRAPH else targetType
        val nextChecked = if (nextType == RichBlockType.CHECKLIST) block.checked else false
        val updatedBlock = block.copy(
            type = nextType,
            checked = nextChecked,
        )
        val start = state.selectionStart.coerceIn(0, block.text.length)
        val end = state.selectionEnd.coerceIn(0, block.text.length)
        return state.copy(
            blocks = state.blocks.replaceAt(index, updatedBlock),
            focusedBlockId = block.id,
            selectionStart = start,
            selectionEnd = end,
            focusRequest = BlockFocusRequest(
                blockId = block.id,
                selectionStart = start,
                selectionEnd = end,
                token = nextToken,
            ),
        )
    }

    fun onToggleChecklistChecked(
        state: BlockEditorState,
        blockId: String,
        checked: Boolean,
    ): BlockEditorState {
        val index = state.blocks.indexOfFirst { it.id == blockId }
        if (index < 0) return state
        val block = state.blocks[index]
        if (block.type != RichBlockType.CHECKLIST || block.checked == checked) return state
        return state.copy(
            blocks = state.blocks.replaceAt(index, block.copy(checked = checked)),
        )
    }

    fun onFocusTrailingParagraph(
        state: BlockEditorState,
        idProvider: () -> String,
        nextToken: Long,
    ): BlockEditorState {
        if (state.blocks.isEmpty()) {
            val newBlock = RichBlock(id = idProvider(), type = RichBlockType.PARAGRAPH)
            return state.copy(
                blocks = listOf(newBlock),
                focusedBlockId = newBlock.id,
                selectionStart = 0,
                selectionEnd = 0,
                activeInlineStyles = emptySet(),
                focusRequest = BlockFocusRequest(newBlock.id, 0, 0, nextToken),
            )
        }
        val last = state.blocks.last()
        return if (last.type != RichBlockType.PARAGRAPH && last.text.isNotEmpty()) {
            val trailing = RichBlock(id = idProvider(), type = RichBlockType.PARAGRAPH)
            state.copy(
                blocks = state.blocks + trailing,
                focusedBlockId = trailing.id,
                selectionStart = 0,
                selectionEnd = 0,
                activeInlineStyles = emptySet(),
                focusRequest = BlockFocusRequest(trailing.id, 0, 0, nextToken),
            )
        } else {
            val cursor = last.text.length
            state.copy(
                focusedBlockId = last.id,
                selectionStart = cursor,
                selectionEnd = cursor,
                activeInlineStyles = RichSpanEditor.activeStylesAt(last.spans, cursor, cursor),
                focusRequest = BlockFocusRequest(last.id, cursor, cursor, nextToken),
            )
        }
    }

    private fun <T> List<T>.replaceAt(index: Int, value: T): List<T> =
        toMutableList().apply { set(index, value) }
}
