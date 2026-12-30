package com.chjulian.journal.feature.habits.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.ui.graphics.vector.ImageVector
import com.chjulian.journal.designsystem.component.ExpressiveShapeToken
import com.chjulian.journal.domain.model.HabitDirection
import com.chjulian.journal.domain.model.HabitIconKey
import com.chjulian.journal.domain.model.ProfileAvatarShape
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private val SpanishLocale: Locale = Locale.forLanguageTag("es-ES")
private val DayMonthFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d 'de' MMMM", SpanishLocale)
private val FullDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEEE · d 'de' MMMM", SpanishLocale)

internal val HabitWeekdays: List<Pair<Int, String>> = listOf(
    1 to "L",
    2 to "M",
    3 to "X",
    4 to "J",
    5 to "V",
    6 to "S",
    7 to "D",
)

internal val CuratedHabitColorSeeds: List<Pair<Long, String>> = listOf(
    0xFF82D5C7L to "Menta",
    0xFFFFB5A7L to "Coral",
    0xFFA9C7FFL to "Cielo",
    0xFFD4BBFFL to "Lavanda",
    0xFFFFDF8EL to "Ámbar",
    0xFFA7E0A3L to "Salvia",
    0xFFFFB3D1L to "Rosa",
    0xFFFFC68AL to "Durazno",
)

internal fun HabitIconKey.toImageVector(): ImageVector = when (this) {
    HabitIconKey.SELF_IMPROVEMENT -> Icons.Rounded.SelfImprovement
    HabitIconKey.MENU_BOOK -> Icons.Rounded.MenuBook
    HabitIconKey.FITNESS_CENTER -> Icons.Rounded.FitnessCenter
    HabitIconKey.WATER_DROP -> Icons.Rounded.WaterDrop
    HabitIconKey.BEDTIME -> Icons.Rounded.Bedtime
    HabitIconKey.EDIT_NOTE -> Icons.Rounded.EditNote
    HabitIconKey.DIRECTIONS_RUN -> Icons.Rounded.DirectionsRun
    HabitIconKey.MUSIC_NOTE -> Icons.Rounded.MusicNote
    HabitIconKey.PALETTE -> Icons.Rounded.Palette
    HabitIconKey.CHECK_CIRCLE -> Icons.Rounded.CheckCircle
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

internal fun weekdayInitialFor(dayOfWeekValue: Int): String =
    HabitWeekdays.firstOrNull { it.first == dayOfWeekValue }?.second ?: ""

internal fun weekEpochDaysFor(selectedEpochDay: Long): List<Long> {
    val selectedDate = LocalDate.ofEpochDay(selectedEpochDay)
    val weekStart = selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    return (0..6L).map { offset -> weekStart.plusDays(offset).toEpochDay() }
}

internal fun formatHabitDateHeader(
    epochDay: Long,
    todayEpochDay: Long,
): String {
    val date = LocalDate.ofEpochDay(epochDay)
    return when (epochDay) {
        todayEpochDay -> "Hoy · ${date.format(DayMonthFormatter)}"
        todayEpochDay - 1L -> "Ayer · ${date.format(DayMonthFormatter)}"
        todayEpochDay + 1L -> "Mañana · ${date.format(DayMonthFormatter)}"
        else -> date.format(FullDateFormatter).replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(SpanishLocale) else ch.toString()
        }
    }
}

internal fun formatStreakLabel(days: Int): String = if (days == 1) "1 día" else "$days días"

internal fun formatQuantitativeProgress(
    completedValue: Int,
    targetCount: Int,
    unit: String,
    direction: HabitDirection = HabitDirection.BUILD,
): String {
    val unitSuffix = if (unit.isNotBlank()) " $unit" else ""
    return if (direction == HabitDirection.QUIT) {
        "$completedValue / máx. $targetCount$unitSuffix"
    } else {
        "$completedValue / $targetCount$unitSuffix"
    }
}

internal fun formatScheduledDaysSummary(scheduledDays: Set<Int>): String {
    if (scheduledDays.size == 7) return "Todos los días"
    if (scheduledDays == setOf(1, 2, 3, 4, 5)) return "Entre semana"
    if (scheduledDays == setOf(6, 7)) return "Fines de semana"
    return HabitWeekdays
        .filter { (day, _) -> day in scheduledDays }
        .joinToString(separator = " · ") { (_, label) -> label }
}
