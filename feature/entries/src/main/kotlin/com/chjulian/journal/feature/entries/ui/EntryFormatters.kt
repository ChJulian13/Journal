package com.chjulian.journal.feature.entries.ui

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.chjulian.journal.core.richtext.RichBlockType
import com.chjulian.journal.core.richtext.RichMarkdownCodec
import com.chjulian.journal.designsystem.component.MediaItemUi
import com.chjulian.journal.designsystem.component.MediaStripMode
import com.chjulian.journal.domain.model.MediaAttachment
import com.chjulian.journal.domain.model.MediaLayoutMode
import com.chjulian.journal.domain.model.MediaType
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.usecase.PurgeExpiredTrashUseCase
import com.chjulian.journal.resources.R as StringsR
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.ceil

private fun activeLocale(): Locale = Locale.getDefault()

internal fun formatDayNumber(epochMs: Long): String {
    val locale = activeLocale()
    val dateTime = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
    return DateTimeFormatter.ofPattern("dd", locale).format(dateTime)
}

internal fun formatMonthAndWeekday(epochMs: Long): String {
    val locale = activeLocale()
    val dateTime = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
    val month = DateTimeFormatter.ofPattern("MMM", locale)
        .format(dateTime).replace(".", "").uppercase(locale)
    val weekday = DateTimeFormatter.ofPattern("EEE", locale)
        .format(dateTime).replace(".", "").uppercase(locale)
    return "$weekday · $month"
}

internal fun formatMonthShort(epochMs: Long): String {
    val locale = activeLocale()
    val dateTime = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
    return DateTimeFormatter.ofPattern("MMM", locale)
        .format(dateTime).replace(".", "").uppercase(locale)
}

internal fun formatDayMonthShort(epochMs: Long): String {
    val locale = activeLocale()
    val pattern = DateFormat.getBestDateTimePattern(locale, "dMMM")
    val dateTime = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
    return DateTimeFormatter.ofPattern(pattern, locale)
        .format(dateTime).replace(".", "")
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
    val locale = activeLocale()
    val dateTime = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
    return DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
        .withLocale(locale)
        .format(dateTime)
}

internal fun formatFullEditorialDate(epochMs: Long): String {
    val locale = activeLocale()
    val dateTime = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
    val datePart = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)
        .withLocale(locale)
        .format(dateTime)
        .replaceFirstChar { it.titlecase(locale) }
    val timePart = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
        .withLocale(locale)
        .format(dateTime)
    return "$datePart · $timePart"
}

internal fun stripMarkdown(markdown: String): String =
    RichMarkdownCodec.toPlainText(markdown)

internal fun formatEpochDayShort(epochDay: Long): String {
    val locale = activeLocale()
    val pattern = DateFormat.getBestDateTimePattern(locale, "dMMM")
    val date = LocalDate.ofEpochDay(epochDay)
    return DateTimeFormatter.ofPattern(pattern, locale)
        .format(date).replace(".", "")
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

@Composable
internal fun Mood.localizedLabel(): String = stringResource(
    when (this) {
        Mood.VERY_BAD -> StringsR.string.entries_mood_very_bad
        Mood.BAD -> StringsR.string.entries_mood_bad
        Mood.NEUTRAL -> StringsR.string.entries_mood_neutral
        Mood.GOOD -> StringsR.string.entries_mood_good
        Mood.GREAT -> StringsR.string.entries_mood_great
    },
)

@Composable
internal fun formatWordCountLabel(wordCount: Int): String =
    pluralStringResource(StringsR.plurals.entries_word_count, wordCount, wordCount)

@Composable
internal fun formatRemainingDaysLabel(days: Int): String = if (days <= 0) {
    stringResource(StringsR.string.entries_trash_deletes_today)
} else {
    pluralStringResource(StringsR.plurals.entries_trash_deletes_in_days, days, days)
}
