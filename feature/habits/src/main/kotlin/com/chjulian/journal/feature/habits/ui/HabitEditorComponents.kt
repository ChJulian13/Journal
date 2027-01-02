package com.chjulian.journal.feature.habits.ui

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.chjulian.journal.designsystem.component.toMaterialShape
import com.chjulian.journal.designsystem.theme.buildSeededColorScheme
import com.chjulian.journal.domain.model.HabitDirection
import com.chjulian.journal.domain.model.HabitIconKey
import com.chjulian.journal.domain.model.HabitReminderSchedule
import com.chjulian.journal.domain.model.HabitReminderTime
import com.chjulian.journal.domain.model.HabitType
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.domain.usecase.SaveHabitUseCase
import com.chjulian.journal.resources.R as StringsR

private val PickerOptionShape = RoundedCornerShape(16.dp)
private val ShapeOptionCardShape = RoundedCornerShape(18.dp)

@Composable
internal fun HabitEditorSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
            )
            content()
        }
    }
}

@Composable
internal fun HabitLivePreview(
    name: String,
    direction: HabitDirection,
    type: HabitType,
    targetCount: Int,
    unit: String,
    scheduledDays: Set<Int>,
    reminderSchedule: HabitReminderSchedule,
    shapeToken: ProfileAvatarShape,
    colorSeedArgb: Long,
    iconKey: HabitIconKey,
    isDark: Boolean,
) {
    val context = LocalContext.current
    val seeded = remember(colorSeedArgb, isDark) {
        buildSeededColorScheme(seedColor = Color(colorSeedArgb), darkTheme = isDark)
    }
    val previewTitle = name.trim().ifEmpty {
        stringResource(StringsR.string.habits_editor_preview_placeholder)
    }
    val previewSubtitle = when {
        type == HabitType.QUANTITATIVE && direction == HabitDirection.QUIT -> {
            val unitText = if (unit.isNotBlank()) " ${unit.trim()}" else ""
            stringResource(StringsR.string.habits_editor_goal_max_limit, targetCount, unitText)
        }
        type == HabitType.QUANTITATIVE -> {
            val unitText = if (unit.isNotBlank()) " ${unit.trim()}" else ""
            stringResource(StringsR.string.habits_editor_goal_daily, targetCount, unitText)
        }
        direction == HabitDirection.QUIT -> stringResource(StringsR.string.habits_editor_goal_daily_quit_binary)
        else -> stringResource(StringsR.string.habits_editor_goal_daily_binary)
    }
    val reminderLabel = remember(reminderSchedule, scheduledDays, context) {
        if (!reminderSchedule.enabled || !reminderSchedule.hasAnyActiveReminder(scheduledDays)) {
            null
        } else if (!reminderSchedule.perDayCustomized) {
            formatHabitReminderTime(context, reminderSchedule.defaultTime)
        } else {
            val activeTimes = scheduledDays.sorted().mapNotNull { day ->
                reminderSchedule.timeForDay(day, scheduledDays)
            }
            val distinct = activeTimes.distinct()
            if (activeTimes.size == scheduledDays.size && distinct.size == 1) {
                formatHabitReminderTime(context, distinct.first())
            } else {
                context.getString(StringsR.string.habits_reminder_custom_summary)
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = seeded.primaryContainer.copy(alpha = if (isDark) 0.55f else 0.72f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = shapeToken.toExpressiveShapeToken().toMaterialShape(),
                color = seeded.primary,
                contentColor = seeded.onPrimary,
                modifier = Modifier.size(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = iconKey.toImageVector(),
                        contentDescription = null,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = previewTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = seeded.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = previewSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = seeded.onPrimaryContainer.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (reminderLabel != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsNone,
                            contentDescription = null,
                            tint = seeded.primary,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = reminderLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = seeded.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun HabitTextFields(
    name: String,
    description: String,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text(stringResource(StringsR.string.habits_editor_field_name)) },
            placeholder = { Text(stringResource(StringsR.string.habits_editor_field_name_placeholder)) },
            singleLine = true,
            supportingText = {
                Text("${name.length} / ${SaveHabitUseCase.MAX_NAME_LENGTH}")
            },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = description,
            onValueChange = onDescriptionChange,
            label = { Text(stringResource(StringsR.string.habits_editor_field_description)) },
            placeholder = { Text(stringResource(StringsR.string.habits_editor_field_description_placeholder)) },
            maxLines = 2,
            supportingText = {
                Text("${description.length} / ${SaveHabitUseCase.MAX_DESCRIPTION_LENGTH}")
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun HabitDirectionSelector(
    selectedDirection: HabitDirection,
    onSelectDirection: (HabitDirection) -> Unit,
) {
    val options = remember { listOf(HabitDirection.BUILD, HabitDirection.QUIT) }
    val colors = ToggleButtonDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        checkedContainerColor = if (selectedDirection == HabitDirection.QUIT) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer
        },
        checkedContentColor = if (selectedDirection == HabitDirection.QUIT) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onPrimaryContainer
        },
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(StringsR.string.habits_editor_focus_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEachIndexed { index, direction ->
                val shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    else -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                }
                ToggleButton(
                    checked = selectedDirection == direction,
                    onCheckedChange = { checked -> if (checked) onSelectDirection(direction) },
                    shapes = shapes,
                    colors = colors,
                    contentPadding = PaddingValues(start = 12.dp, top = 10.dp, end = 12.dp, bottom = 10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = stringResource(direction.labelRes()),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun HabitTypeSelector(
    selectedType: HabitType,
    onSelectType: (HabitType) -> Unit,
) {
    val options = remember { listOf(HabitType.BINARY, HabitType.QUANTITATIVE) }
    val colors = ToggleButtonDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(StringsR.string.habits_editor_type_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEachIndexed { index, type ->
                val shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    else -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                }
                ToggleButton(
                    checked = selectedType == type,
                    onCheckedChange = { checked -> if (checked) onSelectType(type) },
                    shapes = shapes,
                    colors = colors,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = stringResource(type.labelRes()),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
internal fun QuantitativeGoalFields(
    isQuit: Boolean,
    targetText: String,
    unit: String,
    onTargetTextChange: (String) -> Unit,
    onStepDown: () -> Unit,
    onStepUp: () -> Unit,
    onUnitChange: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(
            onClick = onStepDown,
            shape = CircleShape,
            modifier = Modifier.size(40.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Remove,
                contentDescription = stringResource(
                    if (isQuit) {
                        StringsR.string.habits_editor_cd_decrease_limit
                    } else {
                        StringsR.string.habits_editor_cd_decrease_goal
                    },
                ),
                modifier = Modifier.size(18.dp),
            )
        }

        OutlinedTextField(
            value = targetText,
            onValueChange = onTargetTextChange,
            label = {
                Text(
                    stringResource(
                        if (isQuit) {
                            StringsR.string.habits_editor_field_limit
                        } else {
                            StringsR.string.habits_editor_field_goal
                        },
                    ),
                )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
        )

        FilledTonalIconButton(
            onClick = onStepUp,
            shape = CircleShape,
            modifier = Modifier.size(40.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(StringsR.string.habits_editor_cd_increase_goal),
                modifier = Modifier.size(18.dp),
            )
        }

        OutlinedTextField(
            value = unit,
            onValueChange = onUnitChange,
            label = { Text(stringResource(StringsR.string.habits_editor_field_unit)) },
            placeholder = { Text(stringResource(StringsR.string.habits_editor_field_unit_placeholder)) },
            singleLine = true,
            modifier = Modifier.weight(1.1f),
        )
    }
}

@Composable
internal fun ScheduledDaysPicker(
    selectedDays: Set<Int>,
    onToggleDay: (Int) -> Unit,
) {
    val locale = rememberActiveLocale()
    val weekdays = remember(locale) { habitWeekdayLabels(locale) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(StringsR.string.habits_editor_scheduled_days),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            weekdays.forEach { (day, label) ->
                val selected = day in selectedDays
                FilterChip(
                    selected = selected,
                    onClick = { onToggleDay(day) },
                    label = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (selectedDays.isEmpty()) {
            Text(
                text = stringResource(StringsR.string.habits_editor_days_error),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
internal fun HabitReminderSection(
    scheduledDays: Set<Int>,
    reminderSchedule: HabitReminderSchedule,
    onSetEnabled: (Boolean) -> Unit,
    onSetDefaultTime: (hour: Int, minute: Int) -> Unit,
    onSetPerDayCustomized: (Boolean) -> Unit,
    onSetDayTime: (isoDay: Int, hour: Int, minute: Int) -> Unit,
    onToggleDayMuted: (isoDay: Int) -> Unit,
) {
    val context = LocalContext.current
    val locale = rememberActiveLocale()
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasRequestedPermission by rememberSaveable { mutableStateOf(false) }
    var isPermissionPermanentlyDenied by remember { mutableStateOf(false) }
    var editingTimeForDay by remember { mutableStateOf<Int?>(null) }
    var editingDefaultTime by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            isPermissionPermanentlyDenied = false
            onSetEnabled(true)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val activity = context.findActivity()
            isPermissionPermanentlyDenied = activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.POST_NOTIFICATIONS,
                )
        }
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && hasHabitNotificationPermission(context)) {
                isPermissionPermanentlyDenied = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(StringsR.string.habits_reminder_toggle_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(StringsR.string.habits_reminder_toggle_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = reminderSchedule.enabled,
                onCheckedChange = { enable ->
                    if (!enable) {
                        onSetEnabled(false)
                    } else if (hasHabitNotificationPermission(context)) {
                        onSetEnabled(true)
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val activity = context.findActivity()
                        val showRationale = activity != null &&
                            ActivityCompat.shouldShowRequestPermissionRationale(
                                activity,
                                Manifest.permission.POST_NOTIFICATIONS,
                            )
                        if (hasRequestedPermission && !showRationale) {
                            isPermissionPermanentlyDenied = true
                        } else {
                            hasRequestedPermission = true
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    } else {
                        onSetEnabled(true)
                    }
                },
            )
        }

        if (isPermissionPermanentlyDenied && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(StringsR.string.habits_reminder_permission_denied),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                    )
                    TextButton(onClick = { openHabitNotificationSettings(context) }) {
                        Text(text = stringResource(StringsR.string.habits_reminder_open_settings))
                    }
                }
            }
        }

        AnimatedVisibility(visible = reminderSchedule.enabled) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                    ) {
                        Text(
                            text = stringResource(StringsR.string.habits_reminder_default_time_title),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(StringsR.string.habits_reminder_default_time_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    ReminderTimePill(
                        label = formatHabitReminderTime(context, reminderSchedule.defaultTime),
                        muted = false,
                        onClick = { editingDefaultTime = true },
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                    ) {
                        Text(
                            text = stringResource(StringsR.string.habits_reminder_per_day_title),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(StringsR.string.habits_reminder_per_day_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = reminderSchedule.perDayCustomized,
                        onCheckedChange = onSetPerDayCustomized,
                    )
                }

                AnimatedVisibility(visible = reminderSchedule.perDayCustomized && scheduledDays.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        scheduledDays.sorted().forEach { isoDay ->
                            val dayTime = if (isoDay in reminderSchedule.customTimesByDay) {
                                reminderSchedule.customTimesByDay[isoDay]
                            } else {
                                reminderSchedule.defaultTime
                            }
                            val isMuted = dayTime == null
                            val dayLabel = remember(isoDay, locale) {
                                weekdayFullLabelFor(isoDay, locale)
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = dayLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isMuted) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    ReminderTimePill(
                                        label = if (dayTime != null) {
                                            formatHabitReminderTime(context, dayTime)
                                        } else {
                                            stringResource(StringsR.string.habits_reminder_day_muted)
                                        },
                                        muted = isMuted,
                                        onClick = { editingTimeForDay = isoDay },
                                    )
                                    IconButton(onClick = { onToggleDayMuted(isoDay) }) {
                                        Icon(
                                            imageVector = if (isMuted) {
                                                Icons.Rounded.NotificationsOff
                                            } else {
                                                Icons.Rounded.NotificationsActive
                                            },
                                            contentDescription = stringResource(
                                                if (isMuted) {
                                                    StringsR.string.habits_reminder_cd_unmute_day
                                                } else {
                                                    StringsR.string.habits_reminder_cd_mute_day
                                                },
                                            ),
                                            tint = if (isMuted) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            },
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (editingDefaultTime) {
        HabitTimePickerDialog(
            initialTime = reminderSchedule.defaultTime,
            onConfirm = { hour, minute ->
                editingDefaultTime = false
                onSetDefaultTime(hour, minute)
            },
            onDismiss = { editingDefaultTime = false },
        )
    }

    val dayToEdit = editingTimeForDay
    if (dayToEdit != null) {
        val currentDayTime = if (dayToEdit in reminderSchedule.customTimesByDay) {
            reminderSchedule.customTimesByDay[dayToEdit]
        } else {
            reminderSchedule.defaultTime
        } ?: reminderSchedule.defaultTime
        HabitTimePickerDialog(
            initialTime = currentDayTime,
            onConfirm = { hour, minute ->
                editingTimeForDay = null
                onSetDayTime(dayToEdit, hour, minute)
            },
            onDismiss = { editingTimeForDay = null },
        )
    }
}

@Composable
private fun ReminderTimePill(
    label: String,
    muted: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (muted) {
            MaterialTheme.colorScheme.surfaceContainerHighest
        } else {
            MaterialTheme.colorScheme.primaryContainer
        },
        contentColor = if (muted) {
            MaterialTheme.colorScheme.onSurfaceVariant
        } else {
            MaterialTheme.colorScheme.onPrimaryContainer
        },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (!muted) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HabitTimePickerDialog(
    initialTime: HabitReminderTime,
    onConfirm: (hour: Int, minute: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val timePickerState = rememberTimePickerState(
        initialHour = initialTime.normalizedHour,
        initialMinute = initialTime.normalizedMinute,
        is24Hour = DateFormat.is24HourFormat(context),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(StringsR.string.habits_reminder_time_picker_title))
        },
        text = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                TimePicker(state = timePickerState)
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(timePickerState.hour, timePickerState.minute) }) {
                Text(text = stringResource(StringsR.string.common_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(StringsR.string.common_cancel))
            }
        },
    )
}

@Composable
internal fun HabitIconPickerRow(
    selectedIcon: HabitIconKey,
    onSelectIcon: (HabitIconKey) -> Unit,
) {
    val icons = remember { HabitIconKey.entries }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(StringsR.string.habits_editor_icon_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
        ) {
            items(
                items = icons,
                key = { it.name },
                contentType = { "habit_icon_option" },
            ) { iconKey ->
                val selected = selectedIcon == iconKey
                Surface(
                    shape = PickerOptionShape,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    border = if (selected) {
                        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                    } else {
                        null
                    },
                    modifier = Modifier
                        .size(50.dp)
                        .clip(PickerOptionShape)
                        .clickable { onSelectIcon(iconKey) },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = iconKey.toImageVector(),
                            contentDescription = stringResource(iconKey.labelRes()),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun HabitShapePickerRow(
    selectedShape: ProfileAvatarShape,
    onSelectShape: (ProfileAvatarShape) -> Unit,
) {
    val shapes = remember { ProfileAvatarShape.entries }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(StringsR.string.habits_editor_shape_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
        ) {
            items(
                items = shapes,
                key = { it.name },
                contentType = { "habit_shape_option" },
            ) { option ->
                val selected = selectedShape == option
                Surface(
                    shape = ShapeOptionCardShape,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = if (selected) {
                        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                    } else {
                        null
                    },
                    modifier = Modifier
                        .width(74.dp)
                        .clip(ShapeOptionCardShape)
                        .clickable { onSelectShape(option) },
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = option.toExpressiveShapeToken().toMaterialShape(),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                            },
                            modifier = Modifier.size(30.dp),
                        ) {}
                        Text(
                            text = stringResource(option.labelRes()),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun HabitColorPickerRow(
    selectedColorSeed: Long,
    isDark: Boolean,
    onSelectColor: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(StringsR.string.habits_editor_color_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
        ) {
            items(
                items = CuratedHabitColorSeeds,
                key = { it.first },
                contentType = { "habit_color_option" },
            ) { (seedArgb, labelRes) ->
                val selected = selectedColorSeed == seedArgb
                val swatchScheme = remember(seedArgb, isDark) {
                    buildSeededColorScheme(seedColor = Color(seedArgb), darkTheme = isDark)
                }
                Surface(
                    shape = CircleShape,
                    color = if (selected) swatchScheme.primary else Color(seedArgb),
                    border = if (selected) {
                        BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface)
                    } else {
                        null
                    },
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .clickable { onSelectColor(seedArgb) },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = stringResource(labelRes),
                                tint = swatchScheme.onPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun hasHabitNotificationPermission(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
    ) == PackageManager.PERMISSION_GRANTED
}

private fun openHabitNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(fallback) }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
