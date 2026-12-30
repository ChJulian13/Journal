package com.chjulian.journal.feature.entries.ui

import com.chjulian.journal.core.richtext.RichBlockType
import com.chjulian.journal.core.richtext.RichMarkdownCodec
import com.chjulian.journal.designsystem.component.MediaItemUi
import com.chjulian.journal.designsystem.component.MediaStripMode
import com.chjulian.journal.domain.model.MediaAttachment
import com.chjulian.journal.domain.model.MediaLayoutMode
import com.chjulian.journal.domain.model.MediaType
import com.chjulian.journal.domain.usecase.PurgeExpiredTrashUseCase
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil

private val SpanishLocale: Locale = Locale.forLanguageTag("es")
private val DayNumberFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd", SpanishLocale)
private val MonthShortFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM", SpanishLocale)
private val WeekdayShortFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE", SpanishLocale)
private val EpochDayShortFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM", SpanishLocale)
private val TimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", SpanishLocale)
private val FullDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy · HH:mm", SpanishLocale)

internal fun formatDayNumber(epochMs: Long): String {
    val dateTime = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
    return DayNumberFormatter.format(dateTime)
}

internal fun formatMonthAndWeekday(epochMs: Long): String {
    val dateTime = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
    val month = MonthShortFormatter.format(dateTime).replace(".", "").uppercase(SpanishLocale)
    val weekday = WeekdayShortFormatter.format(dateTime).replace(".", "").uppercase(SpanishLocale)
    return "$weekday · $month"
}

internal fun formatMonthShort(epochMs: Long): String {
    val dateTime = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
    return MonthShortFormatter.format(dateTime).replace(".", "").uppercase(SpanishLocale)
}

internal fun formatDayMonthShort(epochMs: Long): String {
    val dateTime = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
    return EpochDayShortFormatter.format(dateTime).replace(".", "")
}

internal data class ChecklistPreviewItem(
    val text: String,
    val checked: Boolean,
)

internal fun extractChecklistPreview(
    markdown: String,
    maxItems: Int = 5,
): Pair<List<ChecklistPreviewItem>, Int> {
    if (markdown.isBlank()) return emptyList<ChecklistPreviewItem>() to 0
    val items = RichMarkdownCodec.parseMarkdownToBlocks(markdown)
        .filter { it.type == RichBlockType.CHECKLIST && it.text.isNotBlank() }
        .map { ChecklistPreviewItem(text = it.text.trim(), checked = it.checked) }
    if (items.isEmpty()) return emptyList<ChecklistPreviewItem>() to 0
    val remaining = (items.size - maxItems).coerceAtLeast(0)
    return items.take(maxItems) to remaining
}

internal fun formatTimeShort(epochMs: Long): String {
    val dateTime = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
    return TimeFormatter.format(dateTime)
}

internal fun formatFullEditorialDate(epochMs: Long): String {
    val dateTime = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
    return FullDateFormatter.format(dateTime)
        .replaceFirstChar { it.titlecase(SpanishLocale) }
}

internal fun stripMarkdown(markdown: String): String =
    RichMarkdownCodec.toPlainText(markdown)

internal fun formatEpochDayShort(epochDay: Long): String {
    val date = LocalDate.ofEpochDay(epochDay)
    return EpochDayShortFormatter.format(date).replace(".", "")
}

internal fun resolveMediaFilePath(filesDirPath: String, relativePath: String): String {
    val clean = relativePath.trimStart('/')
    val fullRelative = if (clean.startsWith("media/")) clean else "media/$clean"
    return File(filesDirPath, fullRelative).absolutePath
}

internal fun resolveMediaItems(
    attachments: List<MediaAttachment>,
    filesDirPath: String,
): List<MediaItemUi> {
    if (attachments.isEmpty()) return emptyList()
    return attachments
        .filter { it.type == MediaType.IMAGE || it.type == MediaType.VIDEO }
        .map { attachment ->
            MediaItemUi(
                id = attachment.id,
                path = resolveMediaFilePath(filesDirPath, attachment.relativePath),
                thumbnailPath = attachment.thumbnailPath?.let {
                    resolveMediaFilePath(filesDirPath, it)
                },
                isVideo = attachment.type == MediaType.VIDEO,
            )
        }
}

internal fun resolveAudioAttachments(
    attachments: List<MediaAttachment>,
): List<MediaAttachment> {
    if (attachments.isEmpty()) return emptyList()
    return attachments.filter { it.type == MediaType.AUDIO }
}

internal fun MediaLayoutMode.toMediaStripMode(): MediaStripMode = when (this) {
    MediaLayoutMode.COMPACT -> MediaStripMode.COMPACT
    MediaLayoutMode.FULL -> MediaStripMode.FULL
}

internal fun computeRemainingTrashDays(
    deletedAtEpochMs: Long?,
    nowEpochMs: Long,
    retentionDays: Int = PurgeExpiredTrashUseCase.DEFAULT_RETENTION_DAYS,
): Int {
    if (deletedAtEpochMs == null) return retentionDays
    val elapsedMs = (nowEpochMs - deletedAtEpochMs).coerceAtLeast(0L)
    val totalRetentionMs = retentionDays * PurgeExpiredTrashUseCase.MILLIS_PER_DAY
    val remainingMs = (totalRetentionMs - elapsedMs).coerceAtLeast(0L)
    return ceil(remainingMs.toDouble() / PurgeExpiredTrashUseCase.MILLIS_PER_DAY.toDouble())
        .toInt()
        .coerceIn(0, retentionDays)
}

internal fun formatWordCountLabel(wordCount: Int): String = when (wordCount) {
    1 -> "1 palabra"
    else -> "$wordCount palabras"
}

internal fun formatRemainingDaysLabel(days: Int): String = when {
    days <= 0 -> "Se elimina hoy"
    days == 1 -> "Se elimina en 1 día"
    else -> "Se elimina en $days días"
}
