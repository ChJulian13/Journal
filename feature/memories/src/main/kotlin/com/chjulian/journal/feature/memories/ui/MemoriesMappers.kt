package com.chjulian.journal.feature.memories.ui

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import com.chjulian.journal.designsystem.component.ExpressiveShapeToken
import com.chjulian.journal.domain.model.CollectionIconKey
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.model.ProfileAvatarShape
import java.io.File
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val SpanishLocale: Locale = Locale.forLanguageTag("es")
private val MonthYearFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMMM yyyy", SpanishLocale)
private val ShortDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy", SpanishLocale)
private val DayMonthFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM", SpanishLocale)

internal val CuratedCollectionColors: List<Long> = listOf(
    0xFFB0C6FFL, // Azul lavanda
    0xFFFFB2BDL, // Rosa suave
    0xFFD7BBFCL, // Lila
    0xFF86D1EAL, // Cielo
    0xFF82D5C7L, // Menta
    0xFF9CD59FL, // Salvia
    0xFFE8C16CL, // Ámbar
    0xFFFFB68DL, // Durazno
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

internal fun Mood.toIcon(): ImageVector = when (this) {
    Mood.VERY_BAD -> Icons.Rounded.SentimentVeryDissatisfied
    Mood.BAD -> Icons.Rounded.SentimentDissatisfied
    Mood.NEUTRAL -> Icons.Rounded.SentimentNeutral
    Mood.GOOD -> Icons.Rounded.SentimentSatisfied
    Mood.GREAT -> Icons.Rounded.SentimentVerySatisfied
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

internal fun formatMonthYear(yearMonth: YearMonth): String {
    val raw = yearMonth.format(MonthYearFormatter).replace(".", "")
    return raw.replaceFirstChar { ch ->
        if (ch.isLowerCase()) ch.titlecase(SpanishLocale) else ch.toString()
    }
}

internal fun formatShortDate(epochMs: Long): String {
    val date = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).toLocalDate()
    return date.format(ShortDateFormatter).replace(".", "")
}

internal fun formatDayMonth(epochMs: Long): String {
    val date = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).toLocalDate()
    return date.format(DayMonthFormatter).replace(".", "")
}

internal fun formatCapsuleCountdown(
    unlockAtEpochMs: Long,
    nowEpochMs: Long,
): String {
    val remainingMs = unlockAtEpochMs - nowEpochMs
    if (remainingMs <= 0L) return "Lista para abrir"

    val duration = Duration.ofMillis(remainingMs)
    val days = duration.toDays()
    val hours = duration.toHours()
    val minutes = duration.toMinutes().coerceAtLeast(1L)

    return when {
        days >= 2L -> "Se abre en $days días"
        days == 1L -> "Se abre en 1 día"
        hours >= 2L -> "Se abre en $hours horas"
        hours == 1L -> "Se abre en 1 hora"
        minutes >= 2L -> "Se abre en $minutes min"
        else -> "Se abre en menos de 1 min"
    }
}

internal fun formatEntryCount(count: Int): String = when (count) {
    0 -> "Sin entradas"
    1 -> "1 entrada"
    else -> "$count entradas"
}

internal fun localDateToUnlockEpochMs(localDate: LocalDate): Long =
    localDate.atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
