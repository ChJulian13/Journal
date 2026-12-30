package com.chjulian.journal.core.richtext

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RichMarkdownCodecTest {

    @Test
    fun `parses screenshot sample without raw markdown tokens and round trips cleanly`() {
        val sample = """
            Ahora mas que nunca puedo observar las diferentes maneras en que la gente puede conservar sus habitos. **Mirando siempre**. *Pero nunca algo mas*

            - Ahora veras siempre
            - [ ] Nada ahora

            >
        """.trimIndent()

        val blocks = RichMarkdownCodec.parseMarkdownToBlocks(sample)

        assertEquals(6, blocks.size)

        // Paragraph 0 with bold and italic
        val p0 = blocks[0]
        assertEquals(RichBlockType.PARAGRAPH, p0.type)
        assertFalse(p0.text.contains("**"))
        assertFalse(p0.text.contains("*"))
        assertEquals(
            "Ahora mas que nunca puedo observar las diferentes maneras en que la gente puede conservar sus habitos. Mirando siempre. Pero nunca algo mas",
            p0.text,
        )
        assertEquals(
            listOf(
                InlineSpan(103, 118, InlineStyle.BOLD),
                InlineSpan(120, 139, InlineStyle.ITALIC),
            ),
            p0.spans,
        )

        // Empty separator line
        assertEquals(RichBlockType.PARAGRAPH, blocks[1].type)
        assertEquals("", blocks[1].text)

        // Bullet
        assertEquals(RichBlockType.BULLET, blocks[2].type)
        assertEquals("Ahora veras siempre", blocks[2].text)

        // Checklist unchecked
        assertEquals(RichBlockType.CHECKLIST, blocks[3].type)
        assertFalse(blocks[3].checked)
        assertEquals("Nada ahora", blocks[3].text)

        // Empty separator line
        assertEquals(RichBlockType.PARAGRAPH, blocks[4].type)
        assertEquals("", blocks[4].text)

        // Empty quote
        assertEquals(RichBlockType.QUOTE, blocks[5].type)
        assertEquals("", blocks[5].text)

        // Round-trip
        val serialized = RichMarkdownCodec.serializeBlocksToMarkdown(blocks)
        assertEquals(sample, serialized)
    }

    @Test
    fun `supports bold italic combined and nested styles`() {
        val triple = RichMarkdownCodec.parseMarkdownToBlocks("***ambos***")
        assertEquals("ambos", triple[0].text)
        assertEquals(
            listOf(
                InlineSpan(0, 5, InlineStyle.BOLD),
                InlineSpan(0, 5, InlineStyle.ITALIC),
            ),
            triple[0].spans,
        )
        assertEquals("***ambos***", RichMarkdownCodec.serializeBlocksToMarkdown(triple))

        val nested = RichMarkdownCodec.parseMarkdownToBlocks("**hola *mundo*!**")
        assertEquals("hola mundo!", nested[0].text)
        assertEquals(
            listOf(
                InlineSpan(0, 11, InlineStyle.BOLD),
                InlineSpan(5, 10, InlineStyle.ITALIC),
            ),
            nested[0].spans,
        )
    }

    @Test
    fun `keeps solitary asterisks literal and drops empty bold pairs`() {
        val math = RichMarkdownCodec.parseMarkdownToBlocks("2 * 3 = 6")
        assertEquals("2 * 3 = 6", math[0].text)
        assertTrue(math[0].spans.isEmpty())

        val mathInBold = RichMarkdownCodec.parseMarkdownToBlocks("**2 * 3**")
        assertEquals("2 * 3", mathInBold[0].text)
        assertEquals(listOf(InlineSpan(0, 5, InlineStyle.BOLD)), mathInBold[0].spans)

        val emptyBold = RichMarkdownCodec.parseMarkdownToBlocks("Hola ****mundo")
        assertEquals("Hola mundo", emptyBold[0].text)
        assertTrue(emptyBold[0].spans.isEmpty())
    }

    @Test
    fun `parses headings and checked checklists cleanly`() {
        val md = "## Título de sección\n- [x] Tarea completada\n- [X] Otra tarea"
        val blocks = RichMarkdownCodec.parseMarkdownToBlocks(md)

        assertEquals(RichBlockType.HEADING, blocks[0].type)
        assertEquals("Título de sección", blocks[0].text)
        assertEquals(RichBlockType.CHECKLIST, blocks[1].type)
        assertTrue(blocks[1].checked)
        assertEquals("Tarea completada", blocks[1].text)
        assertEquals(RichBlockType.CHECKLIST, blocks[2].type)
        assertTrue(blocks[2].checked)
        assertEquals("Otra tarea", blocks[2].text)

        assertEquals(
            "## Título de sección\n- [x] Tarea completada\n- [x] Otra tarea",
            RichMarkdownCodec.serializeBlocksToMarkdown(blocks),
        )
    }

    @Test
    fun `countWords and toPlainText ignore markdown tokens`() {
        val md = "## Mi día\n- [ ] Hacer **ejercicio**\n> *Respirar* hondo\n>"
        assertEquals("Mi día Hacer ejercicio Respirar hondo", RichMarkdownCodec.toPlainText(md))
        assertEquals(6, RichMarkdownCodec.countWords(md))
        assertEquals(6, RichMarkdownCodec.countWords(RichMarkdownCodec.parseMarkdownToBlocks(md)))
    }

    @Test
    fun `serializeInlineMarkdown keeps edge spaces outside delimiters`() {
        val block = RichBlock(
            id = "b1",
            type = RichBlockType.PARAGRAPH,
            text = "hola mundo hoy",
            spans = listOf(InlineSpan(4, 11, InlineStyle.BOLD)),
        )
        assertEquals("hola **mundo** hoy", RichMarkdownCodec.serializeBlocksToMarkdown(listOf(block)))
    }

    @Test
    fun `adjustSpansForTextEdit shifts inserts deletes and applies active styles`() {
        // Typing at end with active bold extends/creates bold span
        val appended = RichSpanEditor.adjustSpansForTextEdit(
            oldText = "Hola",
            newText = "Hola mundo",
            oldSpans = emptyList(),
            activeStyles = setOf(InlineStyle.BOLD),
        )
        assertEquals(listOf(InlineSpan(4, 10, InlineStyle.BOLD)), appended)

        // Inserting before existing span shifts span right
        val insertedBefore = RichSpanEditor.adjustSpansForTextEdit(
            oldText = "mundo",
            newText = "Hola mundo",
            oldSpans = listOf(InlineSpan(0, 5, InlineStyle.ITALIC)),
            activeStyles = emptySet(),
        )
        assertEquals(listOf(InlineSpan(5, 10, InlineStyle.ITALIC)), insertedBefore)

        // Deleting inside a span shrinks it
        val deletedInside = RichSpanEditor.adjustSpansForTextEdit(
            oldText = "Hola mundo",
            newText = "Hola mdo",
            oldSpans = listOf(InlineSpan(5, 10, InlineStyle.BOLD)),
            activeStyles = emptySet(),
        )
        assertEquals(listOf(InlineSpan(5, 8, InlineStyle.BOLD)), deletedInside)

        // Replacing middle text with active italic applies italic only to replacement
        val replaced = RichSpanEditor.adjustSpansForTextEdit(
            oldText = "uno dos tres",
            newText = "uno DOS tres",
            oldSpans = listOf(InlineSpan(0, 3, InlineStyle.BOLD), InlineSpan(8, 12, InlineStyle.BOLD)),
            activeStyles = setOf(InlineStyle.ITALIC),
        )
        assertEquals(
            listOf(
                InlineSpan(0, 3, InlineStyle.BOLD),
                InlineSpan(4, 7, InlineStyle.ITALIC),
                InlineSpan(8, 12, InlineStyle.BOLD),
            ),
            replaced,
        )
    }

    @Test
    fun `toggleStyleOnRange enables and removes full or partial style coverage`() {
        val added = RichSpanEditor.toggleStyleOnRange(
            spans = emptyList(),
            textLength = 10,
            start = 2,
            end = 7,
            style = InlineStyle.BOLD,
        )
        assertEquals(listOf(InlineSpan(2, 7, InlineStyle.BOLD)), added)

        val splitRemoved = RichSpanEditor.toggleStyleOnRange(
            spans = added,
            textLength = 10,
            start = 4,
            end = 5,
            style = InlineStyle.BOLD,
        )
        assertEquals(
            listOf(
                InlineSpan(2, 4, InlineStyle.BOLD),
                InlineSpan(5, 7, InlineStyle.BOLD),
            ),
            splitRemoved,
        )

        val extended = RichSpanEditor.toggleStyleOnRange(
            spans = splitRemoved,
            textLength = 10,
            start = 2,
            end = 7,
            style = InlineStyle.BOLD,
        )
        assertEquals(listOf(InlineSpan(2, 7, InlineStyle.BOLD)), extended)

        val cleared = RichSpanEditor.toggleStyleOnRange(
            spans = extended,
            textLength = 10,
            start = 2,
            end = 7,
            style = InlineStyle.BOLD,
        )
        assertTrue(cleared.isEmpty())
    }

    @Test
    fun `splitBlockAt and mergeBlocks preserve spans and block continuation rules`() {
        val checklist = RichBlock(
            id = "b1",
            type = RichBlockType.CHECKLIST,
            text = "Comprar pan",
            spans = listOf(InlineSpan(0, 11, InlineStyle.BOLD)),
            checked = true,
        )
        val (first, second) = RichSpanEditor.splitBlockAt(checklist, cursorPos = 8, newBlockId = "b2")
        assertEquals("Comprar ", first.text)
        assertEquals(listOf(InlineSpan(0, 8, InlineStyle.BOLD)), first.spans)
        assertTrue(first.checked)
        assertEquals(RichBlockType.CHECKLIST, second.type)
        assertFalse(second.checked)
        assertEquals("pan", second.text)
        assertEquals(listOf(InlineSpan(0, 3, InlineStyle.BOLD)), second.spans)

        val (merged, joinCursor) = RichSpanEditor.mergeBlocks(first, second)
        assertEquals(8, joinCursor)
        assertEquals("Comprar pan", merged.text)
        assertEquals(listOf(InlineSpan(0, 11, InlineStyle.BOLD)), merged.spans)

        val quote = RichBlock(id = "q1", type = RichBlockType.QUOTE, text = "Cita")
        val (_, afterQuote) = RichSpanEditor.splitBlockAt(quote, cursorPos = 4, newBlockId = "q2")
        assertEquals(RichBlockType.PARAGRAPH, afterQuote.type)
    }

    @Test
    fun `detectBlockShortcut converts prefixes and shifts spans`() {
        val bullet = RichSpanEditor.detectBlockShortcut("- hola", listOf(InlineSpan(2, 6, InlineStyle.BOLD)))
        assertEquals(Triple(RichBlockType.BULLET, "hola", listOf(InlineSpan(0, 4, InlineStyle.BOLD))), bullet)

        val checklist = RichSpanEditor.detectBlockShortcut("[] tarea", emptyList())
        assertEquals(Triple(RichBlockType.CHECKLIST, "tarea", emptyList<InlineSpan>()), checklist)

        val fullChecklist = RichSpanEditor.detectBlockShortcut("- [ ] tarea", emptyList())
        assertEquals(Triple(RichBlockType.CHECKLIST, "tarea", emptyList<InlineSpan>()), fullChecklist)

        val quote = RichSpanEditor.detectBlockShortcut("> cita", emptyList())
        assertEquals(Triple(RichBlockType.QUOTE, "cita", emptyList<InlineSpan>()), quote)

        val heading = RichSpanEditor.detectBlockShortcut("## titulo", emptyList())
        assertEquals(Triple(RichBlockType.HEADING, "titulo", emptyList<InlineSpan>()), heading)

        assertNull(RichSpanEditor.detectBlockShortcut("texto normal", emptyList()))
    }
}
