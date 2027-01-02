package com.chjulian.journal.feature.habits.ui

import android.content.Context
import android.content.res.Resources
import android.text.format.DateFormat
import androidx.annotation.StringRes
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import com.chjulian.journal.designsystem.component.ExpressiveShapeToken
import com.chjulian.journal.domain.model.Habit
import com.chjulian.journal.domain.model.HabitDirection
import com.chjulian.journal.domain.model.HabitIconKey
import com.chjulian.journal.domain.model.HabitReminderTime
import com.chjulian.journal.domain.model.HabitType
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.resources.R as StringsR
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Date
import java.util.Locale

internal val CuratedHabitColorSeeds: List<Pair<Long, Int>> = listOf(
    0xFF82D5C7L to StringsR.string.habits_color_mint,
    0xFFFFB5A7L to StringsR.string.habits_color_coral,
    0xFFA9C7FFL to StringsR.string.habits_color_sky,
    0xFFD4BBFFL to StringsR.string.habits_color_lavender,
    0xFFFFDF8EL to StringsR.string.habits_color_amber,
    0xFFA7E0A3L to StringsR.string.habits_color_sage,
    0xFFFFB3D1L to StringsR.string.habits_color_rose,
    0xFFFFC68AL to StringsR.string.habits_color_peach,
)

@Composable
internal fun rememberActiveLocale(): Locale {
    val configuration = LocalConfiguration.current
    return remember(configuration) {
        configuration.locales.get(0) ?: Locale.getDefault()
    }
}

@StringRes
internal fun HabitDirection.labelRes(): Int = when (this) {
    HabitDirection.BUILD -> StringsR.string.habits_direction_build
    HabitDirection.QUIT -> StringsR.string.habits_direction_quit
}

@StringRes
internal fun HabitType.labelRes(): Int = when (this) {
    HabitType.BINARY -> StringsR.string.habits_type_binary
    HabitType.QUANTITATIVE -> StringsR.string.habits_type_quantitative
}

@StringRes
internal fun HabitIconKey.labelRes(): Int = when (this) {
    HabitIconKey.SELF_IMPROVEMENT -> StringsR.string.habits_icon_meditate
    HabitIconKey.MENU_BOOK -> StringsR.string.habits_icon_read
    HabitIconKey.FITNESS_CENTER -> StringsR.string.habits_icon_exercise
    HabitIconKey.WATER_DROP -> StringsR.string.habits_icon_water
    HabitIconKey.BEDTIME -> StringsR.string.habits_icon_sleep
    HabitIconKey.EDIT_NOTE -> StringsR.string.habits_icon_write
    HabitIconKey.DIRECTIONS_RUN -> StringsR.string.habits_icon_run
    HabitIconKey.MUSIC_NOTE -> StringsR.string.habits_icon_music
    HabitIconKey.PALETTE -> StringsR.string.habits_icon_art
    HabitIconKey.CHECK_CIRCLE -> StringsR.string.habits_icon_habit
}

@StringRes
internal fun ProfileAvatarShape.labelRes(): Int = when (this) {
    ProfileAvatarShape.COOKIE_9 -> StringsR.string.habits_shape_cookie
    ProfileAvatarShape.CLOVER_4 -> StringsR.string.habits_shape_clover
    ProfileAvatarShape.SUNNY -> StringsR.string.habits_shape_sunny
    ProfileAvatarShape.FLOWER -> StringsR.string.habits_shape_flower
    ProfileAvatarShape.SOFT_BURST -> StringsR.string.habits_shape_soft_burst
    ProfileAvatarShape.ARCH -> StringsR.string.habits_shape_arch
    ProfileAvatarShape.CIRCLE -> StringsR.string.habits_shape_circle
    ProfileAvatarShape.HEART -> StringsR.string.habits_shape_heart
}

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

internal fun weekdayInitialFor(dayOfWeekValue: Int, locale: Locale): String {
    if (dayOfWeekValue !in 1..7) return ""
    return DayOfWeek.of(dayOfWeekValue).getDisplayName(TextStyle.NARROW, locale)
}

internal fun habitWeekdayLabels(locale: Locale): List<Pair<Int, String>> =
    (1..7).map { day -> day to weekdayInitialFor(day, locale) }

internal fun weekdayFullLabelFor(dayOfWeekValue: Int, locale: Locale): String {
    if (dayOfWeekValue !in 1..7) return ""
    val raw = DayOfWeek.of(dayOfWeekValue).getDisplayName(TextStyle.FULL, locale)
    return raw.replaceFirstChar { ch ->
        if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
    }
}

internal fun formatHabitReminderTime(context: Context, time: HabitReminderTime): String {
    val instant = LocalDate.now()
        .atTime(LocalTime.of(time.normalizedHour, time.normalizedMinute))
        .atZone(ZoneId.systemDefault())
        .toInstant()
    return DateFormat.getTimeFormat(context).format(Date.from(instant))
}

internal fun formatHabitReminderSummary(
    context: Context,
    habit: Habit,
): String? {
    val schedule = habit.reminderSchedule
    if (!schedule.enabled || !schedule.hasAnyActiveReminder(habit.scheduledDays)) return null
    if (!schedule.perDayCustomized) {
        return formatHabitReminderTime(context, schedule.defaultTime)
    }
    val activeTimes = habit.scheduledDays.sorted().mapNotNull { day ->
        schedule.timeForDay(day, habit.scheduledDays)
    }
    val distinctTimes = activeTimes.distinct()
    val allDaysHaveSameTime = activeTimes.size == habit.scheduledDays.size && distinctTimes.size == 1
    return if (allDaysHaveSameTime) {
        formatHabitReminderTime(context, distinctTimes.first())
    } else {
        context.getString(StringsR.string.habits_reminder_custom_summary)
    }
}

internal fun weekEpochDaysFor(selectedEpochDay: Long): List<Long> {
    val selectedDate = LocalDate.ofEpochDay(selectedEpochDay)
    val weekStart = selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    return (0..6L).map { offset -> weekStart.plusDays(offset).toEpochDay() }
}

internal fun formatHabitDateHeader(
    resources: Resources,
    epochDay: Long,
    todayEpochDay: Long,
    locale: Locale,
): String {
    val date = LocalDate.ofEpochDay(epochDay)
    val dayMonthPattern = DateFormat.getBestDateTimePattern(locale, "MMMMd")
    val dayMonthFormatter = DateTimeFormatter.ofPattern(dayMonthPattern, locale)
    return when (epochDay) {
        todayEpochDay -> resources.getString(
            StringsR.string.habits_date_today,
            date.format(dayMonthFormatter),
        )
        todayEpochDay - 1L -> resources.getString(
            StringsR.string.habits_date_yesterday,
            date.format(dayMonthFormatter),
        )
        todayEpochDay + 1L -> resources.getString(
            StringsR.string.habits_date_tomorrow,
            date.format(dayMonthFormatter),
        )
        else -> {
            val fullPattern = DateFormat.getBestDateTimePattern(locale, "EEEEMMMMd")
            val fullFormatter = DateTimeFormatter.ofPattern(fullPattern, locale)
            date.format(fullFormatter).replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
            }
        }
    }
}

internal fun formatStreakLabel(resources: Resources, days: Int): String =
    resources.getQuantityString(StringsR.plurals.habits_streak_days, days, days)

internal fun formatQuantitativeProgress(
    resources: Resources,
    completedValue: Int,
    targetCount: Int,
    unit: String,
    direction: HabitDirection = HabitDirection.BUILD,
): String {
    val unitSuffix = if (unit.isNotBlank()) " $unit" else ""
    val resId = if (direction == HabitDirection.QUIT) {
        StringsR.string.habits_quant_progress_quit
    } else {
        StringsR.string.habits_quant_progress
    }
    return resources.getString(resId, completedValue, targetCount, unitSuffix)
}

internal fun formatScheduledDaysSummary(
    resources: Resources,
    scheduledDays: Set<Int>,
    locale: Locale,
): String {
    if (scheduledDays.size == 7) {
        return resources.getString(StringsR.string.habits_schedule_every_day)
    }
    if (scheduledDays == setOf(1, 2, 3, 4, 5)) {
        return resources.getString(StringsR.string.habits_schedule_weekdays)
    }
    if (scheduledDays == setOf(6, 7)) {
        return resources.getString(StringsR.string.habits_schedule_weekends)
    }
    return habitWeekdayLabels(locale)
        .filter { (day, _) -> day in scheduledDays }
        .joinToString(separator = " · ") { (_, label) -> label }
}
