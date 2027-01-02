package com.chjulian.journal.feature.editor.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import com.chjulian.journal.domain.model.HealthConnectAvailability
import com.chjulian.journal.domain.model.HealthSnapshot
import com.chjulian.journal.resources.R as StringsR

private val REQUIRED_HEALTH_PERMISSIONS: Set<String> = setOf(
    HealthPermission.getReadPermission(StepsRecord::class),
    HealthPermission.getReadPermission(SleepSessionRecord::class),
    HealthPermission.getReadPermission(ExerciseSessionRecord::class),
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HealthContextSheet(
    initialHealth: HealthSnapshot?,
    availability: HealthConnectAvailability,
    isLoadingHealth: Boolean,
    onImportFromConnect: () -> Unit,
    onSaveManualHealth: (steps: Int, sleepMinutes: Int, activeMinutes: Int) -> Unit,
    onClearHealth: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var stepsText by remember(initialHealth) {
        mutableStateOf(initialHealth?.stepsCount?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var sleepHoursText by remember(initialHealth) {
        val hours = (initialHealth?.sleepMinutes ?: 0) / 60
        mutableStateOf(hours.takeIf { it > 0 }?.toString().orEmpty())
    }
    var sleepMinutesText by remember(initialHealth) {
        val mins = (initialHealth?.sleepMinutes ?: 0) % 60
        mutableStateOf(mins.takeIf { it > 0 }?.toString().orEmpty())
    }
    var activeMinutesText by remember(initialHealth) {
        mutableStateOf(initialHealth?.activeMinutes?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var permissionDeniedHint by remember { mutableStateOf(false) }

    val healthPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract(),
    ) { granted ->
        if (granted.isNotEmpty()) {
            permissionDeniedHint = false
            onImportFromConnect()
        } else {
            permissionDeniedHint = true
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(StringsR.string.editor_health_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            HealthConnectImportSection(
                availability = availability,
                isLoading = isLoadingHealth,
                permissionDeniedHint = permissionDeniedHint,
                onRequestImport = {
                    healthPermissionLauncher.launch(REQUIRED_HEALTH_PERMISSIONS)
                },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = stringResource(StringsR.string.editor_health_manual_section),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            NumericHealthField(
                value = stepsText,
                onValueChange = { stepsText = it.filter(Char::isDigit).take(6) },
                label = stringResource(StringsR.string.editor_health_steps_label),
                placeholder = stringResource(StringsR.string.editor_health_steps_placeholder),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                NumericHealthField(
                    value = sleepHoursText,
                    onValueChange = { sleepHoursText = it.filter(Char::isDigit).take(2) },
                    label = stringResource(StringsR.string.editor_health_sleep_hours_label),
                    placeholder = stringResource(StringsR.string.editor_health_sleep_hours_placeholder),
                    modifier = Modifier.weight(1f),
                )
                NumericHealthField(
                    value = sleepMinutesText,
                    onValueChange = { sleepMinutesText = it.filter(Char::isDigit).take(2) },
                    label = stringResource(StringsR.string.editor_health_sleep_minutes_label),
                    placeholder = stringResource(StringsR.string.editor_health_sleep_minutes_placeholder),
                    modifier = Modifier.weight(1f),
                )
            }
            NumericHealthField(
                value = activeMinutesText,
                onValueChange = { activeMinutesText = it.filter(Char::isDigit).take(4) },
                label = stringResource(StringsR.string.editor_health_active_minutes_label),
                placeholder = stringResource(StringsR.string.editor_health_active_minutes_placeholder),
            )
            HealthActionsRow(
                hasExistingHealth = initialHealth != null,
                onClear = onClearHealth,
                onSave = {
                    val steps = stepsText.toIntOrNull() ?: 0
                    val sleepHours = sleepHoursText.toIntOrNull() ?: 0
                    val sleepMins = sleepMinutesText.toIntOrNull() ?: 0
                    val active = activeMinutesText.toIntOrNull() ?: 0
                    onSaveManualHealth(
                        steps,
                        (sleepHours * 60) + sleepMins,
                        active,
                    )
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HealthConnectImportSection(
    availability: HealthConnectAvailability,
    isLoading: Boolean,
    permissionDeniedHint: Boolean,
    onRequestImport: () -> Unit,
) {
    when (availability) {
        HealthConnectAvailability.AVAILABLE -> {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalButton(
                    onClick = onRequestImport,
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (isLoading) {
                        LoadingIndicator(modifier = Modifier.size(18.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(StringsR.string.editor_health_import_connect))
                }
                if (permissionDeniedHint) {
                    Text(
                        text = stringResource(StringsR.string.editor_health_permission_denied),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        HealthConnectAvailability.UPDATE_REQUIRED -> {
            Text(
                text = stringResource(StringsR.string.editor_health_update_required),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        HealthConnectAvailability.NOT_SUPPORTED -> {
            Text(
                text = stringResource(StringsR.string.editor_health_not_supported),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun NumericHealthField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun HealthActionsRow(
    hasExistingHealth: Boolean,
    onClear: () -> Unit,
    onSave: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (hasExistingHealth) {
            TextButton(onClick = onClear) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(StringsR.string.editor_action_remove))
            }
        } else {
            Spacer(modifier = Modifier.width(1.dp))
        }
        Button(onClick = onSave) {
            Text(stringResource(StringsR.string.common_save))
        }
    }
}
