package com.chjulian.journal.feature.memories.ui

import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.SentimentDissatisfied
import androidx.compose.material.icons.rounded.SentimentNeutral
import androidx.compose.material.icons.rounded.SentimentSatisfied
import androidx.compose.material.icons.rounded.SentimentVeryDissatisfied
import androidx.compose.material.icons.rounded.SentimentVerySatisfied
import androidx.compose.material.icons.rounded.Star
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.chjulian.journal.designsystem.component.ExpressiveShapeToken
import com.chjulian.journal.domain.model.CollectionIconKey
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.resources.R as StringsR
import java.io.File
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val CuratedCollectionColors: List<Long> = listOf(
    0xFFB0C6FFL, // Lavender blue
    0xFFFFB2BDL, // Soft rose
    0xFFD7BBFCL, // Lilac
    0xFF86D1EAL, // Sky
    0xFF82D5C7L, // Mint
    0xFF9CD59FL, // Sage
    0xFFE8C16CL, // Amber
    0xFFFFB68DL, // Peach
)

internal fun CollectionIconKey.toImageVector(): ImageVector = when (this) {
    CollectionIconKey.BOOK -> Icons.Rounded.AutoStories
    CollectionIconKey.FLIGHT -> Icons.Rounded.Flight
    CollectionIconKey.FAVORITE -> Icons.Rounded.Favorite
    CollectionIconKey.LIGHTBULB -> Icons.Rounded.Lightbulb
    CollectionIconKey.NATURE -> Icons.Rounded.Forest
    CollectionIconKey.HOME -> Icons.Rounded.Home
    CollectionIconKey.CAMERA -> Icons.Rounded.CameraAlt
    CollectionIconKey.STAR -> Icons.Rounded.Star
}

@StringRes
internal fun CollectionIconKey.labelRes(): Int = when (this) {
    CollectionIconKey.BOOK -> StringsR.string.memories_collection_icon_book
    CollectionIconKey.FLIGHT -> StringsR.string.memories_collection_icon_flight
    CollectionIconKey.FAVORITE -> StringsR.string.memories_collection_icon_favorite
    CollectionIconKey.LIGHTBULB -> StringsR.string.memories_collection_icon_lightbulb
    CollectionIconKey.NATURE -> StringsR.string.memories_collection_icon_nature
    CollectionIconKey.HOME -> StringsR.string.memories_collection_icon_home
    CollectionIconKey.CAMERA -> StringsR.string.memories_collection_icon_camera
    CollectionIconKey.STAR -> StringsR.string.memories_collection_icon_star
}

internal fun ProfileAvatarShape.toExpressiveShapeToken(): ExpressiveShapeToken = when (this) {
    ProfileAvatarShape.COOKIE_9 -> ExpressiveShapeToken.COOKIE_9
    ProfileAvatarShape.CLOVER_4 -> ExpressiveShapeToken.CLOVER_4
    ProfileAvatarShape.SUNNY -> ExpressiveShapeToken.SUNNY
    ProfileAvatarShape.FLOWER -> ExpressiveShapeToken.FLOWER
    ProfileAvatarShape.SOFT_BURST -> ExpressiveShapeToken.SOFT_BURST
    ProfileAvatarShape.ARCH -> ExpressiveShapeToken.ARCH
    ProfileAvatarShape.CIRCLE -> ExpressiveShapeToken.CIRCLE
    ProfileAvatarShape.HEART -> ExpressiveShapeToken.HEART
}

@StringRes
internal fun ProfileAvatarShape.labelRes(): Int = when (this) {
    ProfileAvatarShape.COOKIE_9 -> StringsR.string.memories_shape_cookie
    ProfileAvatarShape.CLOVER_4 -> StringsR.string.memories_shape_clover
    ProfileAvatarShape.SUNNY -> StringsR.string.memories_shape_sunny
    ProfileAvatarShape.FLOWER -> StringsR.string.memories_shape_flower
    ProfileAvatarShape.SOFT_BURST -> StringsR.string.memories_shape_soft_burst
    ProfileAvatarShape.ARCH -> StringsR.string.memories_shape_arch
    ProfileAvatarShape.CIRCLE -> StringsR.string.memories_shape_circle
    ProfileAvatarShape.HEART -> StringsR.string.memories_shape_heart
}

internal fun Mood.toIcon(): ImageVector = when (this) {
    Mood.VERY_BAD -> Icons.Rounded.SentimentVeryDissatisfied
    Mood.BAD -> Icons.Rounded.SentimentDissatisfied
    Mood.NEUTRAL -> Icons.Rounded.SentimentNeutral
    Mood.GOOD -> Icons.Rounded.SentimentSatisfied
    Mood.GREAT -> Icons.Rounded.SentimentVerySatisfied
}

@StringRes
internal fun Mood.labelRes(): Int = when (this) {
    Mood.VERY_BAD -> StringsR.string.memories_mood_very_bad
    Mood.BAD -> StringsR.string.memories_mood_bad
    Mood.NEUTRAL -> StringsR.string.memories_mood_neutral
    Mood.GOOD -> StringsR.string.memories_mood_good
    Mood.GREAT -> StringsR.string.memories_mood_great
}

internal fun collectionContentColor(containerColor: Color): Color =
    if (containerColor.luminance() > 0.45f) Color(0xFF1A1C22) else Color.White

internal fun resolveMediaFilePath(filesDir: File, path: String?): String? {
    if (path.isNullOrBlank()) return null
    val candidate = File(path)
    return if (candidate.isAbsolute) {
        candidate.absolutePath
    } else {
        File(filesDir, "media/$path").absolutePath
    }
}

internal fun toYearMonth(epochMs: Long): YearMonth =
    Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).let { YearMonth.from(it) }

internal fun formatMonthYear(yearMonth: YearMonth, locale: Locale = Locale.getDefault()): String {
    val pattern = DateFormat.getBestDateTimePattern(locale, "MMMMyyyy")
    val raw = yearMonth.format(DateTimeFormatter.ofPattern(pattern, locale)).replace(".", "")
    return raw.replaceFirstChar { ch ->
        if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
    }
}

internal fun formatShortDate(epochMs: Long, locale: Locale = Locale.getDefault()): String {
    val date = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).toLocalDate()
    val pattern = DateFormat.getBestDateTimePattern(locale, "dMMMyyyy")
    return date.format(DateTimeFormatter.ofPattern(pattern, locale)).replace(".", "")
}

@Composable
internal fun formatCapsuleCountdownText(
    unlockAtEpochMs: Long,
    nowEpochMs: Long,
): String {
    val remainingMs = unlockAtEpochMs - nowEpochMs
    if (remainingMs <= 0L) return stringResource(StringsR.string.memories_capsule_countdown_ready)

    val duration = Duration.ofMillis(remainingMs)
    val days = duration.toDays().toInt()
    val hours = duration.toHours().toInt()
    val minutes = duration.toMinutes().coerceAtLeast(1L).toInt()

    return when {
        days >= 1 -> pluralStringResource(StringsR.plurals.memories_capsule_countdown_days, days, days)
        hours >= 1 -> pluralStringResource(StringsR.plurals.memories_capsule_countdown_hours, hours, hours)
        minutes >= 2 -> pluralStringResource(StringsR.plurals.memories_capsule_countdown_minutes, minutes, minutes)
        else -> stringResource(StringsR.string.memories_capsule_countdown_less_minute)
    }
}

@Composable
internal fun formatEntryCountText(count: Int): String = if (count == 0) {
    stringResource(StringsR.string.memories_collection_entries_zero)
} else {
    pluralStringResource(StringsR.plurals.memories_collection_entry_count, count, count)
}

internal fun localDateToUnlockEpochMs(localDate: LocalDate): Long =
    localDate.atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
