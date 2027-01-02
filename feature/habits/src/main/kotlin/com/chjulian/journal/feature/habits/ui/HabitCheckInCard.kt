package com.chjulian.journal.feature.habits.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.toMaterialShape
import com.chjulian.journal.designsystem.theme.buildSeededColorScheme
import com.chjulian.journal.domain.model.Habit
import com.chjulian.journal.domain.model.HabitDailyItem
import com.chjulian.journal.domain.model.HabitDirection
import com.chjulian.journal.domain.model.HabitType
import com.chjulian.journal.resources.R as StringsR
import java.time.LocalDate

private val HabitCardShape = RoundedCornerShape(24.dp)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun HabitCheckInCard(
    item: HabitDailyItem,
    selectedEpochDay: Long,
    isDark: Boolean,
    onOpenDetail: () -> Unit,
    onCompletionHaptic: () -> Unit,
    onToggleBinary: () -> Unit,
    onToggleQuantitativeComplete: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onDeleteRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val habit = item.habit
    val seededScheme = remember(habit.colorSeedArgb, isDark) {
        buildSeededColorScheme(seedColor = Color(habit.colorSeedArgb), darkTheme = isDark)
    }

    val containerColor by animateColorAsState(
        targetValue = when {
            item.isLimitExceeded -> MaterialTheme.colorScheme.errorContainer.copy(alpha = if (isDark) 0.45f else 0.55f)
            item.isCompleted -> seededScheme.primaryContainer.copy(alpha = if (isDark) 0.52f else 0.62f)
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "habit_card_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            item.isLimitExceeded -> MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
            item.isCompleted -> seededScheme.primary.copy(alpha = 0.28f)
            else -> Color.Transparent
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "habit_card_border",
    )

    Surface(
        onClick = onOpenDetail,
        modifier = modifier.fillMaxWidth(),
        shape = HabitCardShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HabitShapeBadge(
                    habit = habit,
                    completed = item.isCompleted,
                    seededScheme = seededScheme,
                )

                HabitCardMeta(
                    item = item,
                    selectedEpochDay = selectedEpochDay,
                    seededScheme = seededScheme,
                    modifier = Modifier.weight(1f),
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    HabitCompleteCheckButton(
                        completed = item.isCompleted,
                        habitName = habit.name,
                        seededScheme = seededScheme,
                        onClick = {
                            if (!item.isCompleted) onCompletionHaptic()
                            if (habit.type == HabitType.BINARY) {
                                onToggleBinary()
                            } else {
                                onToggleQuantitativeComplete()
                            }
                        },
                    )

                    HabitOverflowMenu(
                        onEdit = onEdit,
                        onArchive = onArchive,
                        onDeleteRequest = onDeleteRequest,
                    )
                }
            }

            if (habit.type == HabitType.QUANTITATIVE) {
                QuantitativeStepperRow(
                    item = item,
                    seededScheme = seededScheme,
                    onIncrement = {
                        val next = item.completedValue + 1
                        val target = habit.targetCount.coerceAtLeast(1)
                        val willComplete = !item.isCompleted && if (habit.direction == HabitDirection.QUIT) {
                            next <= target
                        } else {
                            next >= target
                        }
                        if (willComplete) onCompletionHaptic()
                        onIncrement()
                    },
                    onDecrement = onDecrement,
                )
            }
        }
    }
}

@Composable
private fun HabitShapeBadge(
    habit: Habit,
    completed: Boolean,
    seededScheme: ColorScheme,
) {
    val shape = habit.shapeToken.toExpressiveShapeToken().toMaterialShape()
    val icon: ImageVector = habit.iconKey.toImageVector()

    Surface(
        shape = shape,
        color = if (completed) seededScheme.primary else seededScheme.primaryContainer,
        contentColor = if (completed) seededScheme.onPrimary else seededScheme.onPrimaryContainer,
        modifier = Modifier.size(48.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HabitCardMeta(
    item: HabitDailyItem,
    selectedEpochDay: Long,
    seededScheme: ColorScheme,
    modifier: Modifier = Modifier,
) {
    val habit = item.habit
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = habit.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = when {
                    item.isLimitExceeded -> MaterialTheme.colorScheme.onErrorContainer
                    item.isCompleted -> seededScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (habit.direction == HabitDirection.QUIT) {
                Surface(
                    shape = CircleShape,
                    color = if (item.isLimitExceeded) {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (item.isLimitExceeded) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                ) {
                    Text(
                        text = stringResource(
                            if (habit.type == HabitType.BINARY) {
                                StringsR.string.habits_badge_quit
                            } else {
                                StringsR.string.habits_badge_reduce
                            },
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
            }
            AnimatedVisibility(
                visible = item.currentStreakDays > 0,
                enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                    scaleIn(MaterialTheme.motionScheme.fastSpatialSpec(), initialScale = 0.85f),
                exit = fadeOut(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                    scaleOut(MaterialTheme.motionScheme.fastSpatialSpec(), targetScale = 0.85f),
            ) {
                StreakPill(
                    streakDays = item.currentStreakDays.coerceAtLeast(1),
                    completed = item.isCompleted,
                    seededScheme = seededScheme,
                )
            }
        }

        val subtitleText = remember(habit.description, habit.actionPlan, habit.direction) {
            habit.description.ifBlank { habit.actionPlan.cardReminderHint(habit.direction).orEmpty() }
        }
        if (subtitleText.isNotBlank()) {
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodySmall,
                color = when {
                    item.isLimitExceeded -> MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                    item.isCompleted -> seededScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        val context = LocalContext.current
        val selectedDayReminderTime = remember(habit.reminderSchedule, habit.scheduledDays, selectedEpochDay) {
            val isoDay = LocalDate.ofEpochDay(selectedEpochDay).dayOfWeek.value
            habit.reminderSchedule.timeForDay(isoDay, habit.scheduledDays)
        }
        val formattedReminderTime = remember(selectedDayReminderTime, context) {
            selectedDayReminderTime?.let { formatHabitReminderTime(context, it) }
        }

        if (formattedReminderTime != null || !item.isScheduledForDate) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (formattedReminderTime != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsNone,
                            contentDescription = null,
                            tint = when {
                                item.isLimitExceeded -> MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.78f)
                                item.isCompleted -> seededScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                else -> MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = formattedReminderTime,
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                item.isLimitExceeded -> MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.78f)
                                item.isCompleted -> seededScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                else -> MaterialTheme.colorScheme.primary
                            },
                            maxLines = 1,
                        )
                    }
                }
                if (!item.isScheduledForDate) {
                    val resources = context.resources
                    val locale = rememberActiveLocale()
                    val scheduleSummary = remember(habit.scheduledDays, locale, resources) {
                        formatScheduledDaysSummary(resources, habit.scheduledDays, locale)
                    }
                    Text(
                        text = scheduleSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.isCompleted) {
                            seededScheme.onPrimaryContainer.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun StreakPill(
    streakDays: Int,
    completed: Boolean,
    seededScheme: ColorScheme,
) {
    Surface(
        shape = CircleShape,
        color = if (completed) {
            seededScheme.surface.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        contentColor = if (completed) {
            seededScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.LocalFireDepartment,
                contentDescription = null,
                modifier = Modifier.size(13.dp),
            )
            val resources = LocalContext.current.resources
            val locale = rememberActiveLocale()
            val streakLabel = remember(streakDays, locale, resources) {
                formatStreakLabel(resources, streakDays)
            }
            Text(
                text = streakLabel,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HabitCompleteCheckButton(
    completed: Boolean,
    habitName: String,
    seededScheme: ColorScheme,
    onClick: () -> Unit,
) {
    FilledIconButton(
        onClick = onClick,
        shape = CircleShape,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = if (completed) {
                seededScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            contentColor = if (completed) {
                seededScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        ),
        modifier = Modifier.size(42.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = stringResource(
                if (completed) StringsR.string.habits_cd_uncheck else StringsR.string.habits_cd_complete,
                habitName,
            ),
            modifier = Modifier.size(20.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun QuantitativeStepperRow(
    item: HabitDailyItem,
    seededScheme: ColorScheme,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
) {
    val habit = item.habit
    val target = habit.targetCount.coerceAtLeast(1)
    val fraction = (item.completedValue.toFloat() / target.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = fraction,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "habit_quant_progress",
    )
    val resources = LocalContext.current.resources
    val locale = rememberActiveLocale()
    val progressText = remember(item.completedValue, target, habit.unit, habit.direction, locale, resources) {
        formatQuantitativeProgress(resources, item.completedValue, target, habit.unit, habit.direction)
    }
    val barColor = if (item.isLimitExceeded) {
        MaterialTheme.colorScheme.error
    } else {
        seededScheme.primary
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FilledTonalIconButton(
            onClick = onDecrement,
            enabled = item.completedValue > 0,
            shape = CircleShape,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = if (item.isCompleted) {
                    seededScheme.surface.copy(alpha = 0.72f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Remove,
                contentDescription = stringResource(StringsR.string.habits_cd_decrement, habit.name),
                modifier = Modifier.size(18.dp),
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = progressText,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = when {
                        item.isLimitExceeded -> MaterialTheme.colorScheme.onErrorContainer
                        item.isCompleted -> seededScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                )
                Text(
                    text = if (item.isLimitExceeded) {
                        stringResource(StringsR.string.habits_limit_exceeded)
                    } else {
                        stringResource(StringsR.string.habits_percent_value, (fraction * 100).toInt())
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        item.isLimitExceeded -> MaterialTheme.colorScheme.error
                        item.isCompleted -> seededScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                color = barColor,
                trackColor = if (item.isCompleted) {
                    seededScheme.surface.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                strokeCap = StrokeCap.Round,
            )
        }

        FilledIconButton(
            onClick = onIncrement,
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = seededScheme.primary,
                contentColor = seededScheme.onPrimary,
            ),
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(StringsR.string.habits_cd_increment, habit.name),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun HabitOverflowMenu(
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onDeleteRequest: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(StringsR.string.habits_cd_more_options),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(StringsR.string.habits_menu_edit)) },
                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                onClick = {
                    expanded = false
                    onEdit()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(StringsR.string.habits_menu_archive)) },
                leadingIcon = { Icon(Icons.Rounded.Archive, contentDescription = null) },
                onClick = {
                    expanded = false
                    onArchive()
                },
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(StringsR.string.habits_menu_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                },
                onClick = {
                    expanded = false
                    onDeleteRequest()
                },
            )
        }
    }
}
