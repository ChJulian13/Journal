package com.chjulian.journal.core.richtext

/**
 * Pure Kotlin operations for normalizing and editing inline spans and rich blocks.
 */
object RichSpanEditor {

    private val blockShortcuts: List<Pair<String, RichBlockType>> = listOf(
        "- [ ] " to RichBlockType.CHECKLIST,
        "[ ] " to RichBlockType.CHECKLIST,
        "[] " to RichBlockType.CHECKLIST,
        "## " to RichBlockType.HEADING,
        "# " to RichBlockType.HEADING,
        "- " to RichBlockType.BULLET,
        "* " to RichBlockType.BULLET,
        "> " to RichBlockType.QUOTE,
    )

    fun normalizeSpans(
        spans: List<InlineSpan>,
        textLength: Int,
    ): List<InlineSpan> {
        if (spans.isEmpty() || textLength <= 0) return emptyList()
        val result = mutableListOf<InlineSpan>()
        for (style in InlineStyle.entries) {
            val sorted = spans
                .asSequence()
                .filter { it.style == style }
                .map { it.copy(start = it.start.coerceIn(0, textLength), end = it.end.coerceIn(0, textLength)) }
                .filter { it.start < it.end }
                .sortedWith(compareBy({ it.start }, { it.end }))
                .toList()
            if (sorted.isEmpty()) continue
            var currentStart = sorted[0].start
            var currentEnd = sorted[0].end
            for (i in 1 until sorted.size) {
                val next = sorted[i]
                if (next.start <= currentEnd) {
                    currentEnd = maxOf(currentEnd, next.end)
                } else {
                    result.add(InlineSpan(currentStart, currentEnd, style))
                    currentStart = next.start
                    currentEnd = next.end
                }
            }
            result.add(InlineSpan(currentStart, currentEnd, style))
        }
        return result.sortedWith(compareBy({ it.start }, { it.end }, { it.style.ordinal }))
    }

    fun adjustSpansForTextEdit(
        oldText: String,
        newText: String,
        oldSpans: List<InlineSpan>,
        activeStyles: Set<InlineStyle>,
    ): List<InlineSpan> {
        if (oldText == newText) return normalizeSpans(oldSpans, newText.length)

        val minLen = minOf(oldText.length, newText.length)
        var prefixLen = 0
        while (prefixLen < minLen && oldText[prefixLen] == newText[prefixLen]) {
            prefixLen++
        }

        var suffixLen = 0
        val maxSuffix = minLen - prefixLen
        while (suffixLen < maxSuffix &&
            oldText[oldText.length - 1 - suffixLen] == newText[newText.length - 1 - suffixLen]
        ) {
            suffixLen++
        }

        val changeStart = prefixLen
        val oldChangeEnd = oldText.length - suffixLen
        val newChangeEnd = newText.length - suffixLen
        val delta = newText.length - oldText.length

        val updated = mutableListOf<InlineSpan>()
        for (span in oldSpans) {
            if (span.start < changeStart) {
                val keptEnd = minOf(span.end, changeStart)
                if (span.start < keptEnd) {
                    updated.add(InlineSpan(span.start, keptEnd, span.style))
                }
            }
            if (span.end > oldChangeEnd) {
                val shiftedStart = maxOf(span.start, oldChangeEnd) + delta
                val shiftedEnd = span.end + delta
                if (shiftedStart < shiftedEnd) {
                    updated.add(InlineSpan(shiftedStart, shiftedEnd, span.style))
                }
            }
        }

        if (newChangeEnd > changeStart) {
            for (style in activeStyles) {
                updated.add(InlineSpan(changeStart, newChangeEnd, style))
            }
        }

        return normalizeSpans(updated, newText.length)
    }

    fun toggleStyleOnRange(
        spans: List<InlineSpan>,
        textLength: Int,
        start: Int,
        end: Int,
        style: InlineStyle,
    ): List<InlineSpan> {
        val (s, e) = normalizeRange(textLength, start, end)
        val normalized = normalizeSpans(spans, textLength)
        if (s == e) return normalized

        val covered = isRangeCoveredByStyle(normalized, s, e, style)
        val updated = mutableListOf<InlineSpan>()
        if (covered) {
            for (span in normalized) {
                if (span.style != style || span.end <= s || span.start >= e) {
                    updated.add(span)
                } else {
                    if (span.start < s) {
                        updated.add(InlineSpan(span.start, s, style))
                    }
                    if (span.end > e) {
                        updated.add(InlineSpan(e, span.end, style))
                    }
                }
            }
        } else {
            updated.addAll(normalized)
            updated.add(InlineSpan(s, e, style))
        }
        return normalizeSpans(updated, textLength)
    }

    fun activeStylesAt(
        spans: List<InlineSpan>,
        selectionStart: Int,
        selectionEnd: Int,
    ): Set<InlineStyle> {
        if (spans.isEmpty()) return emptySet()
        val rawStart = minOf(selectionStart, selectionEnd).coerceAtLeast(0)
        val rawEnd = maxOf(selectionStart, selectionEnd).coerceAtLeast(0)
        return if (rawStart == rawEnd) {
            val probeIndex = if (rawStart > 0) rawStart - 1 else 0
            spans.asSequence()
                .filter { probeIndex >= it.start && probeIndex < it.end }
                .map { it.style }
                .toSet()
        } else {
            InlineStyle.entries.filterTo(mutableSetOf()) { style ->
                isRangeCoveredByStyle(spans, rawStart, rawEnd, style)
            }
        }
    }

    fun splitBlockAt(
        block: RichBlock,
        cursorPos: Int,
        newBlockId: String,
    ): Pair<RichBlock, RichBlock> {
        val pos = cursorPos.coerceIn(0, block.text.length)
        val firstText = block.text.substring(0, pos)
        val secondText = block.text.substring(pos)

        val firstSpans = normalizeSpans(
            block.spans.mapNotNull { span ->
                val clippedEnd = minOf(span.end, pos)
                if (span.start < clippedEnd) span.copy(end = clippedEnd) else null
            },
            firstText.length,
        )
        val secondSpans = normalizeSpans(
            block.spans.mapNotNull { span ->
                val clippedStart = maxOf(span.start, pos)
                if (clippedStart < span.end) {
                    span.copy(start = clippedStart - pos, end = span.end - pos)
                } else {
                    null
                }
            },
            secondText.length,
        )

        val nextType = when (block.type) {
            RichBlockType.BULLET -> RichBlockType.BULLET
            RichBlockType.CHECKLIST -> RichBlockType.CHECKLIST
            RichBlockType.PARAGRAPH,
            RichBlockType.HEADING,
            RichBlockType.QUOTE,
            -> RichBlockType.PARAGRAPH
        }

        val firstBlock = block.copy(text = firstText, spans = firstSpans)
        val secondBlock = RichBlock(
            id = newBlockId,
            type = nextType,
            text = secondText,
            spans = secondSpans,
            checked = false,
        )
        return firstBlock to secondBlock
    }

    fun mergeBlocks(
        previous: RichBlock,
        current: RichBlock,
    ): Pair<RichBlock, Int> {
        val joinCursor = previous.text.length
        val mergedText = previous.text + current.text
        val shiftedCurrentSpans = current.spans.map { span ->
            span.copy(start = span.start + joinCursor, end = span.end + joinCursor)
        }
        val mergedSpans = normalizeSpans(previous.spans + shiftedCurrentSpans, mergedText.length)
        return previous.copy(text = mergedText, spans = mergedSpans) to joinCursor
    }

    fun detectBlockShortcut(
        text: String,
        spans: List<InlineSpan>,
    ): Triple<RichBlockType, String, List<InlineSpan>>? {
        for ((prefix, targetType) in blockShortcuts) {
            if (text.startsWith(prefix)) {
                val strippedText = text.removePrefix(prefix)
                val shift = prefix.length
                val shiftedSpans = normalizeSpans(
                    spans.mapNotNull { span ->
                        val nextStart = maxOf(span.start - shift, 0)
                        val nextEnd = span.end - shift
                        if (nextStart < nextEnd) span.copy(start = nextStart, end = nextEnd) else null
                    },
                    strippedText.length,
                )
                return Triple(targetType, strippedText, shiftedSpans)
            }
        }
        return null
    }

    private fun isRangeCoveredByStyle(
        normalizedSpans: List<InlineSpan>,
        start: Int,
        end: Int,
        style: InlineStyle,
    ): Boolean {
        val matching = normalizedSpans.filter { it.style == style }
        if (matching.isEmpty()) return false
        var coveredUntil = start
        for (span in matching) {
            if (span.end <= coveredUntil) continue
            if (span.start > coveredUntil) return false
            coveredUntil = maxOf(coveredUntil, span.end)
            if (coveredUntil >= end) return true
        }
        return coveredUntil >= end
    }

    private fun normalizeRange(
        length: Int,
        rawStart: Int,
        rawEnd: Int,
    ): Pair<Int, Int> {
        val s = rawStart.coerceIn(0, length)
        val e = rawEnd.coerceIn(0, length)
        return if (s <= e) s to e else e to s
    }
}
