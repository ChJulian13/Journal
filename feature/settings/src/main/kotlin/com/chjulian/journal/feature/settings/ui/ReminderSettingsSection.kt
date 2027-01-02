package com.chjulian.journal.feature.settings.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EditOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.SegmentedListDefaults
import com.chjulian.journal.domain.model.ReminderConfig
import com.chjulian.journal.domain.model.ReminderSlot
import com.chjulian.journal.resources.R as StringsR

@Composable
fun ReminderSettingsSection(
    config: ReminderConfig,
    onToggleSlot: (slotId: String, enabled: Boolean) -> Unit,
    onUpdateTime: (slotId: String, hour: Int, minute: Int) -> Unit,
    onToggleDay: (slotId: String, dayOfWeek: Int) -> Unit,
    onSkipIfWrittenChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingSlot by remember { mutableStateOf<ReminderSlot?>(null) }
    val permissionState = rememberNotificationPermissionState(
        onPermissionGrantedForSlot = { slotId -> onToggleSlot(slotId, true) },
    )

    editingSlot?.let { slot ->
        ReminderTimePickerDialog(
            slot = slot,
            onConfirm = { hour, minute ->
                editingSlot = null
                onUpdateTime(slot.id, hour, minute)
            },
            onDismiss = { editingSlot = null },
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SettingsSectionDescription(
            text = stringResource(StringsR.string.reminder_settings_description),
        )

        if (permissionState.isPermanentlyDenied) {
            NotificationPermissionDeniedBanner(onOpenSettings = permissionState.openSettings)
        }

        Column(verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.ItemSpacing)) {
            config.slots.forEachIndexed { index, slot ->
                val shape = SegmentedListDefaults.itemShapes(
                    index = index,
                    count = config.slots.size,
                ).shape
                Surface(
                    shape = shape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ReminderSlotRow(
                        slot = slot,
                        onToggle = { enabled ->
                            if (!enabled) {
                                onToggleSlot(slot.id, false)
                            } else {
                                permissionState.requestOrEnable(slot.id) { id -> onToggleSlot(id, true) }
                            }
                        },
                        onTimeClick = { editingSlot = slot },
                        onToggleDay = { day -> onToggleDay(slot.id, day) },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    )
                }
            }
        }

        SettingsSegmentedSwitchRow(
            index = 0,
            count = 1,
            leadingIcon = Icons.Rounded.EditOff,
            title = stringResource(StringsR.string.reminder_skip_if_written_title),
            subtitle = stringResource(StringsR.string.reminder_skip_if_written_subtitle),
            checked = config.skipIfWrittenToday,
            onCheckedChange = onSkipIfWrittenChange,
        )
    }
}
