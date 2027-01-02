package com.chjulian.journal.feature.progress.ui

import android.content.res.Resources
import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chjulian.journal.designsystem.component.ExpressiveSectionCard
import com.chjulian.journal.domain.model.DayMoodSummary
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.resources.R as StringsR
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun EmotionalCalendarCard(
    displayedMonth: YearMonth,
    calendarDays: List<DayMoodSummary>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDaySelected: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val configuration = LocalConfiguration.current
    val locale = remember(configuration) {
        configuration.locales.get(0) ?: Locale.getDefault()
    }
    val monthFormatter = remember(locale) {
        val pattern = DateFormat.getBestDateTimePattern(locale, "yyyyMMMM")
        DateTimeFormatter.ofPattern(pattern, locale)
    }
    val monthTitle = remember(displayedMonth, monthFormatter, locale) {
        displayedMonth.atDay(1).format(monthFormatter).replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(locale) else it.toString()
        }
    }
    val weekdayLabels = remember(locale) {
        (1..7).map { day -> DayOfWeek.of(day).getDisplayName(TextStyle.NARROW, locale) }
    }
    val currentMonth = remember { YearMonth.now() }
    val today = remember { LocalDate.now() }
    val summariesByDay = remember(calendarDays) {
        calendarDays.associateBy { it.epochDay }
    }
    val weeks = remember(displayedMonth) {
        buildMonthWeeks(displayedMonth)
    }

    ExpressiveSectionCard(
        modifier = modifier,
        title = stringResource(StringsR.string.progress_calendar_title),
        subtitle = stringResource(StringsR.string.progress_calendar_subtitle),
        icon = Icons.Rounded.CalendarMonth,
    ) {
        CalendarMonthHeader(
            title = monthTitle,
            canGoNext = displayedMonth < currentMonth,
            onPreviousMonth = onPreviousMonth,
            onNextMonth = onNextMonth,
        )
        CalendarWeekdayRow(weekdayLabels = weekdayLabels)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            weeks.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    week.forEach { date ->
                        if (date == null) {
                            Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                        } else {
                            val epochDay = date.toEpochDay()
                            CalendarDayCell(
                                date = date,
                                summary = summariesByDay[epochDay],
                                isToday = date == today,
                                onDaySelected = onDaySelected,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarMonthHeader(
    title: String,
    canGoNext: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        FilledTonalIconButton(
            onClick = onPreviousMonth,
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = stringResource(StringsR.string.progress_calendar_cd_previous_month),
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        FilledTonalIconButton(
            onClick = onNextMonth,
            enabled = canGoNext,
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = stringResource(StringsR.string.progress_calendar_cd_next_month),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun CalendarWeekdayRow(weekdayLabels: List<String>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        weekdayLabels.forEach { label ->
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    summary: DayMoodSummary?,
    isToday: Boolean,
    onDaySelected: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (summary != null) {
        moodContainerColor(summary.dominantMood)
    } else {
        Color.Transparent
    }
    val borderModifier = if (isToday) {
        Modifier.border(
            width = 1.5.dp,
            color = MaterialTheme.colorScheme.primary,
            shape = CircleShape,
        )
    } else {
        Modifier
    }
    val resources = LocalContext.current.resources
    val description = buildDayDescription(resources, date.dayOfMonth, summary)
    val interactionModifier = if (summary != null) {
        Modifier
            .clickable { onDaySelected(summary.epochDay) }
            .semantics { contentDescription = description }
    } else {
        Modifier.semantics { contentDescription = description }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(containerColor)
            .then(borderModifier)
            .then(interactionModifier),
    ) {
        val dominantMood = summary?.dominantMood
        if (dominantMood != null) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = dominantMood.emoji,
                    fontSize = 14.sp,
                )
                Text(
                    text = date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        lineHeight = 10.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = if (summary != null) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else if (isToday) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                if (summary != null) {
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
            }
        }
    }
}

@Composable
private fun moodContainerColor(mood: Mood?): Color = when (mood) {
    Mood.GREAT -> MaterialTheme.colorScheme.primaryContainer
    Mood.GOOD -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
    Mood.NEUTRAL -> MaterialTheme.colorScheme.surfaceContainerHighest
    Mood.BAD -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.8f)
    Mood.VERY_BAD -> MaterialTheme.colorScheme.secondaryContainer
    null -> MaterialTheme.colorScheme.surfaceContainerHigh
}

private fun buildDayDescription(
    resources: Resources,
    dayOfMonth: Int,
    summary: DayMoodSummary?,
): String {
    if (summary == null) {
        return resources.getString(StringsR.string.progress_calendar_day_empty_cd, dayOfMonth)
    }
    val mood = summary.dominantMood
    return if (mood != null) {
        resources.getQuantityString(
            StringsR.plurals.progress_calendar_day_entries_mood_cd,
            summary.entryCount,
            dayOfMonth,
            summary.entryCount,
            resources.getString(mood.labelRes()),
        )
    } else {
        resources.getQuantityString(
            StringsR.plurals.progress_calendar_day_entries_cd,
            summary.entryCount,
            dayOfMonth,
            summary.entryCount,
        )
    }
}

private fun Mood.labelRes(): Int = when (this) {
    Mood.VERY_BAD -> StringsR.string.progress_mood_very_bad
    Mood.BAD -> StringsR.string.progress_mood_bad
    Mood.NEUTRAL -> StringsR.string.progress_mood_neutral
    Mood.GOOD -> StringsR.string.progress_mood_good
    Mood.GREAT -> StringsR.string.progress_mood_great
}

private fun buildMonthWeeks(month: YearMonth): List<List<LocalDate?>> {
    val firstDayOffset = month.atDay(1).dayOfWeek.value - 1
    val daysInMonth = month.lengthOfMonth()
    val cells = mutableListOf<LocalDate?>()
    repeat(firstDayOffset) { cells.add(null) }
    for (day in 1..daysInMonth) {
        cells.add(month.atDay(day))
    }
    while (cells.size % 7 != 0) {
        cells.add(null)
    }
    return cells.chunked(7)
}
