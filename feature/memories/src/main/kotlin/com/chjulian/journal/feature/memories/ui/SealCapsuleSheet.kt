package com.chjulian.journal.feature.memories.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.usecase.SealTimeCapsuleUseCase
import com.chjulian.journal.resources.R as StringsR
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

private data class UnlockPreset(
    val id: String,
    @StringRes val labelRes: Int,
    val resolveEpochMs: (LocalDate) -> Long,
)

private val UnlockPresets: List<UnlockPreset> = listOf(
    UnlockPreset("1d", StringsR.string.memories_capsule_preset_1d) { today -> localDateToUnlockEpochMs(today.plusDays(1)) },
    UnlockPreset("1w", StringsR.string.memories_capsule_preset_1w) { today -> localDateToUnlockEpochMs(today.plusWeeks(1)) },
    UnlockPreset("1m", StringsR.string.memories_capsule_preset_1m) { today -> localDateToUnlockEpochMs(today.plusMonths(1)) },
    UnlockPreset("3m", StringsR.string.memories_capsule_preset_3m) { today -> localDateToUnlockEpochMs(today.plusMonths(3)) },
    UnlockPreset("1y", StringsR.string.memories_capsule_preset_1y) { today -> localDateToUnlockEpochMs(today.plusYears(1)) },
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SealCapsuleSheet(
    nowEpochMs: Long,
    onSeal: (title: String, body: String, mood: Mood?, unlockAtEpochMs: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val today = remember(nowEpochMs) {
        Instant.ofEpochMilli(nowEpochMs).atZone(ZoneId.systemDefault()).toLocalDate()
    }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var selectedMood by remember { mutableStateOf<Mood?>(null) }
    var selectedPresetId by remember { mutableStateOf("1m") }
    var unlockAtEpochMs by remember(today) {
        mutableLongStateOf(localDateToUnlockEpochMs(today.plusMonths(1)))
    }
    var showDatePicker by remember { mutableStateOf(false) }

    val canSeal = title.trim().isNotEmpty() &&
        body.trim().isNotEmpty() &&
        unlockAtEpochMs > nowEpochMs

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, top = 4.dp, end = 24.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(StringsR.string.memories_capsule_sheet_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(StringsR.string.memories_capsule_sheet_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(SealTimeCapsuleUseCase.MAX_TITLE_LENGTH) },
                label = { Text(stringResource(StringsR.string.memories_capsule_title_label)) },
                placeholder = { Text(stringResource(StringsR.string.memories_capsule_title_placeholder)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { Text(stringResource(StringsR.string.memories_capsule_body_label)) },
                placeholder = { Text(stringResource(StringsR.string.memories_capsule_body_placeholder)) },
                minLines = 4,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth(),
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(StringsR.string.memories_capsule_mood_prompt),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Mood.entries.forEach { mood ->
                        val isSelected = selectedMood == mood
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedMood = if (isSelected) null else mood },
                            leadingIcon = {
                                Icon(
                                    imageVector = mood.toIcon(),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            label = { Text(stringResource(mood.labelRes())) },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(StringsR.string.memories_capsule_when_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    UnlockPresets.forEach { preset ->
                        FilterChip(
                            selected = selectedPresetId == preset.id,
                            onClick = {
                                selectedPresetId = preset.id
                                unlockAtEpochMs = preset.resolveEpochMs(today)
                            },
                            label = { Text(stringResource(preset.labelRes)) },
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(18.dp),
                    )
                    Text(
                        text = stringResource(
                            StringsR.string.memories_capsule_unlock_date,
                            formatShortDate(unlockAtEpochMs),
                        ),
                    )
                }
            }

            Button(
                onClick = {
                    onSeal(
                        title,
                        body,
                        selectedMood,
                        unlockAtEpochMs,
                    )
                },
                enabled = canSeal,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .size(18.dp),
                )
                Text(stringResource(StringsR.string.memories_capsule_seal_button))
            }
        }
    }

    if (showDatePicker) {
        val tomorrowUtcMillis = remember(today) {
            today.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val initialUtcMillis = remember(unlockAtEpochMs, tomorrowUtcMillis) {
            val selectedDate = Instant.ofEpochMilli(unlockAtEpochMs)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
            selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
                .coerceAtLeast(tomorrowUtcMillis)
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialUtcMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    utcTimeMillis >= tomorrowUtcMillis
            },
        )

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val pickedUtc = datePickerState.selectedDateMillis
                        if (pickedUtc != null) {
                            val pickedDate = Instant.ofEpochMilli(pickedUtc)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            unlockAtEpochMs = localDateToUnlockEpochMs(pickedDate)
                            selectedPresetId = "custom"
                        }
                        showDatePicker = false
                    },
                ) {
                    Text(stringResource(StringsR.string.memories_capsule_pick_date))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(StringsR.string.common_cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
