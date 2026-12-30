package com.chjulian.journal.core.richtext

/**
 * Pure Kotlin bidirectional codec between standard Markdown strings and structured [RichBlock]s.
 */
object RichMarkdownCodec {

    private val checklistRegex = Regex("^\\s*[-*+]\\s+\\[([ xX])]\\s?(.*)$")
    private val bulletRegex = Regex("^\\s*[-*+]\\s+(.*)$")
    private val quoteRegex = Regex("^\\s*>\\s?(.*)$")
    private val headingRegex = Regex("^\\s*#{1,6}\\s+(.*)$")

    private val markdownImageRegex = Regex("!\\[[^]]*]\\([^)]*\\)")
    private val markdownLinkRegex = Regex("\\[([^]]+)]\\([^)]*\\)")
    private val whitespaceRegex = Regex("\\s+")

    fun parseMarkdownToBlocks(
        markdown: String,
        idProvider: (Int) -> String = { "block-$it" },
    ): List<RichBlock> {
        if (markdown.isEmpty()) {
            return listOf(RichBlock(id = idProvider(0)))
        }
        val normalized = markdown.replace("\r\n", "\n").replace("\r", "\n")
        val lines = normalized.split('\n')
        return lines.mapIndexed { index, line ->
            parseLine(line = line, id = idProvider(index))
        }
    }

    fun serializeBlocksToMarkdown(blocks: List<RichBlock>): String {
        if (blocks.isEmpty()) return ""
        return blocks.joinToString("\n") { block ->
            val inlineMd = serializeInlineMarkdown(block.text, block.spans)
            when (block.type) {
                RichBlockType.PARAGRAPH -> inlineMd
                RichBlockType.HEADING -> "## $inlineMd"
                RichBlockType.BULLET -> "- $inlineMd"
                RichBlockType.CHECKLIST -> if (block.checked) "- [x] $inlineMd" else "- [ ] $inlineMd"
                RichBlockType.QUOTE -> if (inlineMd.isEmpty()) ">" else "> $inlineMd"
            }
        }
    }

    fun toPlainText(markdown: String): String {
        if (markdown.isBlank()) return ""
        val cleaned = markdown
            .replace(markdownImageRegex, "")
            .replace(markdownLinkRegex, "$1")
        return parseMarkdownToBlocks(cleaned)
            .map { it.text.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(" ")
            .replace(whitespaceRegex, " ")
            .trim()
    }

    fun countWords(markdown: String): Int {
        val plain = toPlainText(markdown)
        if (plain.isEmpty()) return 0
        return plain.split(whitespaceRegex).count { it.isNotBlank() }
    }

    fun countWords(blocks: List<RichBlock>): Int {
        if (blocks.isEmpty()) return 0
        var total = 0
        for (block in blocks) {
            val trimmed = block.text.trim()
            if (trimmed.isNotEmpty()) {
                total += trimmed.split(whitespaceRegex).count { it.isNotBlank() }
            }
        }
        return total
    }

    private fun parseLine(
        line: String,
        id: String,
    ): RichBlock {
        checklistRegex.matchEntire(line)?.let { match ->
            val checked = match.groupValues[1].equals("x", ignoreCase = true)
            val (text, spans) = parseInlineMarkdown(match.groupValues[2])
            return RichBlock(
                id = id,
                type = RichBlockType.CHECKLIST,
                text = text,
                spans = spans,
                checked = checked,
            )
        }
        bulletRegex.matchEntire(line)?.let { match ->
            val (text, spans) = parseInlineMarkdown(match.groupValues[1])
            return RichBlock(
                id = id,
                type = RichBlockType.BULLET,
                text = text,
                spans = spans,
            )
        }
        quoteRegex.matchEntire(line)?.let { match ->
            val (text, spans) = parseInlineMarkdown(match.groupValues[1])
            return RichBlock(
                id = id,
                type = RichBlockType.QUOTE,
                text = text,
                spans = spans,
            )
        }
        headingRegex.matchEntire(line)?.let { match ->
            val (text, spans) = parseInlineMarkdown(match.groupValues[1])
            return RichBlock(
                id = id,
                type = RichBlockType.HEADING,
                text = text,
                spans = spans,
            )
        }
        val (text, spans) = parseInlineMarkdown(line)
        return RichBlock(
            id = id,
            type = RichBlockType.PARAGRAPH,
            text = text,
            spans = spans,
        )
    }

    internal fun parseInlineMarkdown(raw: String): Pair<String, List<InlineSpan>> {
        if (raw.isEmpty() || !raw.contains('*')) return raw to emptyList()

        val out = StringBuilder(raw.length)
        val spans = mutableListOf<InlineSpan>()
        var boldStart: Int? = null
        var italicStart: Int? = null
        var i = 0

        while (i < raw.length) {
            if (raw[i] != '*') {
                out.append(raw[i])
                i++
                continue
            }

            var runEnd = i
            while (runEnd < raw.length && raw[runEnd] == '*') {
                runEnd++
            }
            val runLen = runEnd - i
            var remaining = runLen

            // Handle triple+ star runs opening or closing both styles together when possible.
            if (remaining >= 3) {
                if (boldStart != null && italicStart != null) {
                    if (out.length > boldStart) spans.add(InlineSpan(boldStart, out.length, InlineStyle.BOLD))
                    if (out.length > italicStart) spans.add(InlineSpan(italicStart, out.length, InlineStyle.ITALIC))
                    boldStart = null
                    italicStart = null
                    remaining -= 3
                } else if (boldStart == null && italicStart == null && hasClosingStars(raw, i + 3, 3)) {
                    boldStart = out.length
                    italicStart = out.length
                    remaining -= 3
                }
            }

            while (remaining >= 2) {
                val markerPos = runEnd - remaining
                if (boldStart != null) {
                    if (out.length > boldStart) spans.add(InlineSpan(boldStart, out.length, InlineStyle.BOLD))
                    boldStart = null
                    remaining -= 2
                } else if (hasClosingStars(raw, markerPos + 2, 2)) {
                    boldStart = out.length
                    remaining -= 2
                } else {
                    break
                }
            }

            if (remaining == 1) {
                val markerPos = runEnd - 1
                if (italicStart != null) {
                    if (out.length > italicStart) spans.add(InlineSpan(italicStart, out.length, InlineStyle.ITALIC))
                    italicStart = null
                    remaining = 0
                } else if (hasClosingItalicStar(raw, markerPos + 1)) {
                    italicStart = out.length
                    remaining = 0
                }
            }

            repeat(remaining) { out.append('*') }
            i = runEnd
        }

        val plainText = out.toString()
        return plainText to RichSpanEditor.normalizeSpans(spans, plainText.length)
    }

    private fun hasClosingStars(
        raw: String,
        fromIndex: Int,
        minRunLength: Int,
    ): Boolean {
        var i = fromIndex
        while (i < raw.length) {
            if (raw[i] == '*') {
                var runEnd = i
                while (runEnd < raw.length && raw[runEnd] == '*') runEnd++
                if (runEnd - i >= minRunLength) return true
                i = runEnd
            } else {
                i++
            }
        }
        return false
    }

    private fun hasClosingItalicStar(
        raw: String,
        fromIndex: Int,
    ): Boolean {
        var i = fromIndex
        while (i < raw.length) {
            if (raw[i] == '*') {
                var runEnd = i
                while (runEnd < raw.length && raw[runEnd] == '*') runEnd++
                if ((runEnd - i) % 2 == 1) return true
                i = runEnd
            } else {
                i++
            }
        }
        return false
    }

    private fun serializeInlineMarkdown(
        text: String,
        spans: List<InlineSpan>,
    ): String {
        if (text.isEmpty()) return ""
        val normalized = RichSpanEditor.normalizeSpans(spans, text.length)
        if (normalized.isEmpty()) return text

        val boldFlags = BooleanArray(text.length)
        val italicFlags = BooleanArray(text.length)
        for (span in normalized) {
            val target = when (span.style) {
                InlineStyle.BOLD -> boldFlags
                InlineStyle.ITALIC -> italicFlags
            }
            for (i in span.start until span.end) {
                target[i] = true
            }
        }

        val out = StringBuilder(text.length + normalized.size * 4)
        var segStart = 0
        while (segStart < text.length) {
            val isBold = boldFlags[segStart]
            val isItalic = italicFlags[segStart]
            var segEnd = segStart + 1
            while (segEnd < text.length && boldFlags[segEnd] == isBold && italicFlags[segEnd] == isItalic) {
                segEnd++
            }
            val segment = text.substring(segStart, segEnd)
            val delimiter = when {
                isBold && isItalic -> "***"
                isBold -> "**"
                isItalic -> "*"
                else -> ""
            }
            if (delimiter.isEmpty()) {
                out.append(segment)
            } else {
                var lead = 0
                while (lead < segment.length && segment[lead].isWhitespace()) lead++
                var trail = segment.length
                while (trail > lead && segment[trail - 1].isWhitespace()) trail--
                if (lead == trail) {
                    out.append(segment)
                } else {
                    out.append(segment, 0, lead)
                    out.append(delimiter)
                    out.append(segment, lead, trail)
                    out.append(delimiter)
                    out.append(segment, trail, segment.length)
                }
            }
            segStart = segEnd
        }
        return out.toString()
    }
}
