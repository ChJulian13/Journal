package com.chjulian.journal.feature.settings.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.chjulian.journal.domain.model.ReminderSlot
import com.chjulian.journal.resources.R as StringsR
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

private val WeekDayNumbers = listOf(1, 2, 3, 4, 5, 6, 7)

@Composable
internal fun ReminderSlotRow(
    slot: ReminderSlot,
    onToggle: (Boolean) -> Unit,
    onTimeClick: () -> Unit,
    onToggleDay: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val formattedTime = remember(slot.hour, slot.minute) {
        String.format(Locale.US, "%02d:%02d", slot.hour, slot.minute)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = slot.localizedLabel(),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                TimePillButton(
                    label = formattedTime,
                    enabled = slot.enabled,
                    onClick = onTimeClick,
                )
            }
            Switch(
                checked = slot.enabled,
                onCheckedChange = onToggle,
            )
        }

        if (slot.enabled) {
            WeekdayChipsRow(
                selectedDays = slot.daysOfWeek,
                onToggleDay = onToggleDay,
            )
        }
    }
}

@Composable
private fun TimePillButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val containerColor = if (enabled) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = if (enabled) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    AssistChip(
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                modifier = Modifier.size(AssistChipDefaults.IconSize),
            )
        },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = containerColor,
            labelColor = contentColor,
            leadingIconContentColor = contentColor,
        ),
        border = null,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WeekdayChipsRow(
    selectedDays: Set<Int>,
    onToggleDay: (Int) -> Unit,
) {
    val locale = Locale.getDefault()
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        WeekDayNumbers.forEach { dayNumber ->
            val isSelected = dayNumber in selectedDays
            val dayOfWeek = DayOfWeek.of(dayNumber)
            val shortLabel = remember(dayNumber, locale) {
                dayOfWeek.getDisplayName(TextStyle.NARROW, locale)
            }
            val dayName = remember(dayNumber, locale) {
                dayOfWeek.getDisplayName(TextStyle.FULL, locale)
            }
            FilterChip(
                selected = isSelected,
                onClick = { onToggleDay(dayNumber) },
                label = {
                    Text(
                        text = shortLabel,
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
                shapes = FilterChipDefaults.shapes(),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
                border = null,
                modifier = Modifier.semantics {
                    contentDescription = dayName
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReminderTimePickerDialog(
    slot: ReminderSlot,
    onConfirm: (hour: Int, minute: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val pickerState = rememberTimePickerState(
        initialHour = slot.hour,
        initialMinute = slot.minute,
        is24Hour = true,
    )

    val locale = Locale.getDefault()
    val slotLabel = slot.localizedLabel().lowercase(locale)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(StringsR.string.reminder_time_picker_title, slotLabel))
        },
        text = {
            TimePicker(state = pickerState)
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(pickerState.hour, pickerState.minute) }) {
                Text(text = stringResource(StringsR.string.common_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(StringsR.string.common_cancel))
            }
        },
    )
}
