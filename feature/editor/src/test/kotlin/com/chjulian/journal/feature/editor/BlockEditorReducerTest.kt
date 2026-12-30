package com.chjulian.journal.feature.editor

import com.chjulian.journal.core.richtext.InlineSpan
import com.chjulian.journal.core.richtext.InlineStyle
import com.chjulian.journal.core.richtext.RichBlock
import com.chjulian.journal.core.richtext.RichBlockType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockEditorReducerTest {

    @Test
    fun `shortcut prefixes convert paragraph to bullet checklist quote and heading`() {
        val cases = listOf(
            "- comprar pan" to Pair(RichBlockType.BULLET, "comprar pan"),
            "[] hacer ejercicio" to Pair(RichBlockType.CHECKLIST, "hacer ejercicio"),
            "> una gran idea" to Pair(RichBlockType.QUOTE, "una gran idea"),
            "## Mi día" to Pair(RichBlockType.HEADING, "Mi día"),
        )

        cases.forEachIndexed { idx, (input, expected) ->
            val initial = BlockEditorState(
                blocks = listOf(RichBlock(id = "b1", type = RichBlockType.PARAGRAPH, text = "")),
                focusedBlockId = "b1",
            )
            val result = BlockEditorReducer.onBlockTextChanged(
                state = initial,
                blockId = "b1",
                newText = input,
                selectionStart = input.length,
                selectionEnd = input.length,
                nextToken = idx + 1L,
            )

            assertEquals("input=$input", expected.first, result.blocks[0].type)
            assertEquals("input=$input", expected.second, result.blocks[0].text)
            assertEquals(
                BlockFocusRequest(
                    blockId = "b1",
                    selectionStart = expected.second.length,
                    selectionEnd = expected.second.length,
                    token = idx + 1L,
                ),
                result.focusRequest,
            )
        }
    }

    @Test
    fun `onSplitBlock splits paragraph preserving spans and focuses new block`() {
        val initial = BlockEditorState(
            blocks = listOf(
                RichBlock(
                    id = "b1",
                    type = RichBlockType.PARAGRAPH,
                    text = "Hola mundo",
                    spans = listOf(InlineSpan(0, 10, InlineStyle.BOLD)),
                ),
            ),
            focusedBlockId = "b1",
            selectionStart = 5,
            selectionEnd = 5,
        )

        val result = BlockEditorReducer.onSplitBlock(
            state = initial,
            blockId = "b1",
            textWithoutNewline = "Hola mundo",
            splitPos = 5,
            newBlockId = "b2",
            nextToken = 10L,
        )

        assertEquals(2, result.blocks.size)
        assertEquals(RichBlockType.PARAGRAPH, result.blocks[0].type)
        assertEquals("Hola ", result.blocks[0].text)
        assertEquals(listOf(InlineSpan(0, 5, InlineStyle.BOLD)), result.blocks[0].spans)
        assertEquals("b2", result.blocks[1].id)
        assertEquals(RichBlockType.PARAGRAPH, result.blocks[1].type)
        assertEquals("mundo", result.blocks[1].text)
        assertEquals(listOf(InlineSpan(0, 5, InlineStyle.BOLD)), result.blocks[1].spans)
        assertEquals(BlockFocusRequest("b2", 0, 0, 10L), result.focusRequest)
    }

    @Test
    fun `onSplitBlock continues bullet and checklist types`() {
        val bulletState = BlockEditorState(
            blocks = listOf(RichBlock(id = "b1", type = RichBlockType.BULLET, text = "Uno")),
            focusedBlockId = "b1",
        )
        val afterBullet = BlockEditorReducer.onSplitBlock(
            state = bulletState,
            blockId = "b1",
            textWithoutNewline = "Uno",
            splitPos = 3,
            newBlockId = "b2",
            nextToken = 1L,
        )
        assertEquals(2, afterBullet.blocks.size)
        assertEquals(RichBlockType.BULLET, afterBullet.blocks[1].type)

        val checklistState = BlockEditorState(
            blocks = listOf(
                RichBlock(id = "c1", type = RichBlockType.CHECKLIST, text = "Tarea", checked = true),
            ),
            focusedBlockId = "c1",
        )
        val afterChecklist = BlockEditorReducer.onSplitBlock(
            state = checklistState,
            blockId = "c1",
            textWithoutNewline = "Tarea",
            splitPos = 5,
            newBlockId = "c2",
            nextToken = 2L,
        )
        assertEquals(2, afterChecklist.blocks.size)
        assertEquals(RichBlockType.CHECKLIST, afterChecklist.blocks[1].type)
        assertFalse(afterChecklist.blocks[1].checked)
    }

    @Test
    fun `onSplitBlock on empty non-paragraph reverts to paragraph without adding block`() {
        val initial = BlockEditorState(
            blocks = listOf(RichBlock(id = "b1", type = RichBlockType.BULLET, text = "")),
            focusedBlockId = "b1",
        )

        val result = BlockEditorReducer.onSplitBlock(
            state = initial,
            blockId = "b1",
            textWithoutNewline = "",
            splitPos = 0,
            newBlockId = "b2",
            nextToken = 7L,
        )

        assertEquals(1, result.blocks.size)
        assertEquals(RichBlockType.PARAGRAPH, result.blocks[0].type)
        assertEquals("b1", result.focusedBlockId)
        assertEquals(BlockFocusRequest("b1", 0, 0, 7L), result.focusRequest)
    }

    @Test
    fun `onBackspaceAtStart reverts non-paragraph type preserving text and spans`() {
        val spans = listOf(InlineSpan(0, 4, InlineStyle.ITALIC))
        val initial = BlockEditorState(
            blocks = listOf(
                RichBlock(
                    id = "b1",
                    type = RichBlockType.CHECKLIST,
                    text = "Nota",
                    spans = spans,
                    checked = true,
                ),
            ),
            focusedBlockId = "b1",
        )

        val result = BlockEditorReducer.onBackspaceAtStart(
            state = initial,
            blockId = "b1",
            nextToken = 3L,
        )

        assertEquals(1, result.blocks.size)
        assertEquals(RichBlockType.PARAGRAPH, result.blocks[0].type)
        assertEquals("Nota", result.blocks[0].text)
        assertEquals(spans, result.blocks[0].spans)
        assertFalse(result.blocks[0].checked)
        assertEquals(BlockFocusRequest("b1", 0, 0, 3L), result.focusRequest)
    }

    @Test
    fun `onBackspaceAtStart merges two paragraphs preserving shifted spans`() {
        val initial = BlockEditorState(
            blocks = listOf(
                RichBlock(
                    id = "b1",
                    type = RichBlockType.PARAGRAPH,
                    text = "Hola ",
                    spans = listOf(InlineSpan(0, 4, InlineStyle.BOLD)),
                ),
                RichBlock(
                    id = "b2",
                    type = RichBlockType.PARAGRAPH,
                    text = "mundo",
                    spans = listOf(InlineSpan(0, 5, InlineStyle.ITALIC)),
                ),
            ),
            focusedBlockId = "b2",
        )

        val result = BlockEditorReducer.onBackspaceAtStart(
            state = initial,
            blockId = "b2",
            nextToken = 9L,
        )

        assertEquals(1, result.blocks.size)
        assertEquals("b1", result.blocks[0].id)
        assertEquals("Hola mundo", result.blocks[0].text)
        assertEquals(
            listOf(
                InlineSpan(0, 4, InlineStyle.BOLD),
                InlineSpan(5, 10, InlineStyle.ITALIC),
            ),
            result.blocks[0].spans,
        )
        assertEquals(BlockFocusRequest("b1", 5, 5, 9L), result.focusRequest)
    }

    @Test
    fun `onToggleInlineStyle toggles bold and italic on selection and collapsed cursor`() {
        val withSelection = BlockEditorState(
            blocks = listOf(RichBlock(id = "b1", text = "Hola mundo")),
            focusedBlockId = "b1",
            selectionStart = 5,
            selectionEnd = 10,
        )

        val boldOn = BlockEditorReducer.onToggleInlineStyle(withSelection, InlineStyle.BOLD, 1L)
        assertEquals(listOf(InlineSpan(5, 10, InlineStyle.BOLD)), boldOn.blocks[0].spans)
        assertTrue(InlineStyle.BOLD in boldOn.activeInlineStyles)
        assertEquals(BlockFocusRequest("b1", 5, 10, 1L), boldOn.focusRequest)

        val boldAndItalic = BlockEditorReducer.onToggleInlineStyle(boldOn, InlineStyle.ITALIC, 2L)
        assertEquals(setOf(InlineStyle.BOLD, InlineStyle.ITALIC), boldAndItalic.activeInlineStyles)

        val boldOff = BlockEditorReducer.onToggleInlineStyle(boldAndItalic, InlineStyle.BOLD, 3L)
        assertEquals(listOf(InlineSpan(5, 10, InlineStyle.ITALIC)), boldOff.blocks[0].spans)
        assertEquals(setOf(InlineStyle.ITALIC), boldOff.activeInlineStyles)

        val collapsed = BlockEditorState(
            blocks = listOf(RichBlock(id = "b1", text = "Hola")),
            focusedBlockId = "b1",
            selectionStart = 4,
            selectionEnd = 4,
        )
        val pendingBold = BlockEditorReducer.onToggleInlineStyle(collapsed, InlineStyle.BOLD, 4L)
        assertEquals(setOf(InlineStyle.BOLD), pendingBold.activeInlineStyles)
        assertTrue(pendingBold.blocks[0].spans.isEmpty())

        val pendingBoldCleared = BlockEditorReducer.onToggleInlineStyle(pendingBold, InlineStyle.BOLD, 5L)
        assertTrue(pendingBoldCleared.activeInlineStyles.isEmpty())
    }

    @Test
    fun `onToggleBlockType toggles target type on and off and resets checked state`() {
        val initial = BlockEditorState(
            blocks = listOf(
                RichBlock(
                    id = "b1",
                    type = RichBlockType.PARAGRAPH,
                    text = "Idea",
                ),
            ),
            focusedBlockId = "b1",
            selectionStart = 2,
            selectionEnd = 2,
        )

        val asChecklist = BlockEditorReducer.onToggleBlockType(initial, RichBlockType.CHECKLIST, 1L)
        assertEquals(RichBlockType.CHECKLIST, asChecklist.blocks[0].type)
        assertEquals(BlockFocusRequest("b1", 2, 2, 1L), asChecklist.focusRequest)

        val checkedState = BlockEditorReducer.onToggleChecklistChecked(asChecklist, "b1", true)
        assertTrue(checkedState.blocks[0].checked)

        val asParagraph = BlockEditorReducer.onToggleBlockType(checkedState, RichBlockType.CHECKLIST, 2L)
        assertEquals(RichBlockType.PARAGRAPH, asParagraph.blocks[0].type)
        assertFalse(asParagraph.blocks[0].checked)
        assertEquals(BlockFocusRequest("b1", 2, 2, 2L), asParagraph.focusRequest)
    }

    @Test
    fun `onPasteMultiline parses markdown blocks preserving first block id and focuses end of last`() {
        val initial = BlockEditorState(
            blocks = listOf(RichBlock(id = "orig-1", type = RichBlockType.QUOTE, text = "")),
            focusedBlockId = "orig-1",
        )
        var counter = 0
        val result = BlockEditorReducer.onPasteMultiline(
            state = initial,
            blockId = "orig-1",
            pastedFullText = "Cita pegada\n- **Uno**\n- [x] Hecho",
            idProvider = { "new-${++counter}" },
            nextToken = 11L,
        )

        assertEquals(3, result.blocks.size)
        assertEquals("orig-1", result.blocks[0].id)
        assertEquals(RichBlockType.QUOTE, result.blocks[0].type)
        assertEquals("Cita pegada", result.blocks[0].text)

        assertEquals(RichBlockType.BULLET, result.blocks[1].type)
        assertEquals("Uno", result.blocks[1].text)
        assertEquals(listOf(InlineSpan(0, 3, InlineStyle.BOLD)), result.blocks[1].spans)

        assertEquals(RichBlockType.CHECKLIST, result.blocks[2].type)
        assertEquals("Hecho", result.blocks[2].text)
        assertTrue(result.blocks[2].checked)

        assertEquals(result.blocks[2].id, result.focusedBlockId)
        assertEquals(
            BlockFocusRequest(result.blocks[2].id, 5, 5, 11L),
            result.focusRequest,
        )
    }

    @Test
    fun `onFocusTrailingParagraph appends paragraph after non-empty special block or focuses existing`() {
        val nonEmptyBullet = BlockEditorState(
            blocks = listOf(RichBlock(id = "b1", type = RichBlockType.BULLET, text = "Item")),
            focusedBlockId = "b1",
        )
        val appended = BlockEditorReducer.onFocusTrailingParagraph(
            state = nonEmptyBullet,
            idProvider = { "b2" },
            nextToken = 1L,
        )
        assertEquals(2, appended.blocks.size)
        assertEquals("b2", appended.blocks[1].id)
        assertEquals(RichBlockType.PARAGRAPH, appended.blocks[1].type)
        assertEquals(BlockFocusRequest("b2", 0, 0, 1L), appended.focusRequest)

        val trailingParagraph = BlockEditorState(
            blocks = listOf(RichBlock(id = "p1", type = RichBlockType.PARAGRAPH, text = "Hola")),
            focusedBlockId = "p1",
        )
        val focusedEnd = BlockEditorReducer.onFocusTrailingParagraph(
            state = trailingParagraph,
            idProvider = { "unused" },
            nextToken = 2L,
        )
        assertEquals(1, focusedEnd.blocks.size)
        assertEquals(BlockFocusRequest("p1", 4, 4, 2L), focusedEnd.focusRequest)

        val fromEmpty = BlockEditorReducer.fromMarkdown("", { "e1" }, focusEnd = false)
        assertNull(fromEmpty.focusRequest)
        assertNotNull(fromEmpty.blocks.single())
    }
}
