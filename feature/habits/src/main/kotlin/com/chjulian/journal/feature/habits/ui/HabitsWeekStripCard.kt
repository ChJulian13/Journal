package com.chjulian.journal.feature.habits.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chjulian.journal.resources.R as StringsR
import java.time.LocalDate

private val WeekStripCardShape = RoundedCornerShape(28.dp)
private val DayCellShape = RoundedCornerShape(18.dp)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun HabitsWeekStripCard(
    selectedEpochDay: Long,
    todayEpochDay: Long,
    completedCount: Int,
    scheduledCount: Int,
    weeklyCompletionByDay: Map<Long, Float>,
    onSelectDate: (Long) -> Unit,
    onSummarizeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resources = LocalContext.current.resources
    val locale = rememberActiveLocale()
    val weekDays = remember(selectedEpochDay) { weekEpochDaysFor(selectedEpochDay) }
    val dateLabel = remember(selectedEpochDay, todayEpochDay, locale, resources) {
        formatHabitDateHeader(resources, selectedEpochDay, todayEpochDay, locale)
    }
    val progressTarget = if (scheduledCount <= 0) {
        0f
    } else {
        (completedCount.toFloat() / scheduledCount.toFloat()).coerceIn(0f, 1f)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "habits_daily_progress",
    )
    val allDone = scheduledCount > 0 && completedCount >= scheduledCount

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = WeekStripCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            WeekStripHeader(
                dateLabel = dateLabel,
                completedCount = completedCount,
                scheduledCount = scheduledCount,
                allDone = allDone,
                onPreviousWeek = { onSelectDate(selectedEpochDay - 7L) },
                onNextWeek = { onSelectDate(selectedEpochDay + 7L) },
            )

            WeekDaySelectorRow(
                weekDays = weekDays,
                selectedEpochDay = selectedEpochDay,
                todayEpochDay = todayEpochDay,
                weeklyCompletionByDay = weeklyCompletionByDay,
                onSelectDate = onSelectDate,
            )

            LinearWavyProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier.fillMaxWidth(),
                color = if (allDone) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.primary
                },
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            )

            FilledTonalButton(
                onClick = onSummarizeClick,
                shapes = ButtonDefaults.shapes(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.EditNote,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(StringsR.string.habits_summarize_action),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WeekStripHeader(
    dateLabel: String,
    completedCount: Int,
    scheduledCount: Int,
    allDone: Boolean,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                modifier = Modifier.heightIn(min = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = pluralStringResource(
                        StringsR.plurals.habits_daily_progress_count,
                        scheduledCount,
                        completedCount,
                        scheduledCount,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AnimatedVisibility(
                    visible = allDone,
                    enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                        scaleIn(MaterialTheme.motionScheme.fastSpatialSpec(), initialScale = 0.85f),
                    exit = fadeOut(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                        scaleOut(MaterialTheme.motionScheme.fastSpatialSpec(), targetScale = 0.85f),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = stringResource(StringsR.string.habits_status_all_done),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onPreviousWeek,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = stringResource(StringsR.string.habits_cd_previous_week),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onNextWeek,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = stringResource(StringsR.string.habits_cd_next_week),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun WeekDaySelectorRow(
    weekDays: List<Long>,
    selectedEpochDay: Long,
    todayEpochDay: Long,
    weeklyCompletionByDay: Map<Long, Float>,
    onSelectDate: (Long) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        weekDays.forEach { epochDay ->
            val ratio = weeklyCompletionByDay[epochDay] ?: 0f
            WeekDayPill(
                epochDay = epochDay,
                isSelected = epochDay == selectedEpochDay,
                isToday = epochDay == todayEpochDay,
                completionRatio = ratio,
                onClick = { onSelectDate(epochDay) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WeekDayPill(
    epochDay: Long,
    isSelected: Boolean,
    isToday: Boolean,
    completionRatio: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = rememberActiveLocale()
    val date = remember(epochDay) { LocalDate.ofEpochDay(epochDay) }
    val initial = remember(date, locale) { weekdayInitialFor(date.dayOfWeek.value, locale) }
    val dayNumber = remember(date) { date.dayOfMonth.toString() }
    val dayContentDescription = stringResource(
        StringsR.string.habits_cd_day_completion,
        initial,
        dayNumber,
        (completionRatio * 100).toInt(),
    )

    val backgroundColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            Color.Transparent
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "week_day_bg",
    )
    val animatedRatio by animateFloatAsState(
        targetValue = completionRatio.coerceIn(0f, 1f),
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "week_day_ring",
    )
    val ringColor = if (completionRatio >= 1f) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val trackColor = if (isSelected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }
    val labelColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
        isToday -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val dayTextColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
        isToday -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        shape = DayCellShape,
        color = backgroundColor,
        modifier = modifier
            .clip(DayCellShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = dayContentDescription
            },
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = initial,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                ),
                color = labelColor,
                maxLines = 1,
            )

            Box(
                modifier = Modifier.size(34.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 3.dp.toPx()
                    val inset = strokeWidth / 2f
                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                    val topLeft = Offset(inset, inset)
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                    if (animatedRatio > 0.01f) {
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = animatedRatio * 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                    }
                }
                Text(
                    text = dayNumber,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = dayTextColor,
                    maxLines = 1,
                )
            }
        }
    }
}
