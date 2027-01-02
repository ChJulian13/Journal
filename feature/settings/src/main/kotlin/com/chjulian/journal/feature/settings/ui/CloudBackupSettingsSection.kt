package com.chjulian.journal.feature.settings.ui

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.chjulian.journal.designsystem.component.ExpressiveConfirmDialog
import com.chjulian.journal.designsystem.component.SegmentedListDefaults
import com.chjulian.journal.designsystem.component.SegmentedListRow
import com.chjulian.journal.domain.model.CloudBackupConfig
import com.chjulian.journal.domain.model.CloudBackupFrequency
import com.chjulian.journal.domain.model.CloudBackupState
import com.chjulian.journal.domain.model.SecurityConfig
import com.chjulian.journal.resources.R as StringsR
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class DriveAction {
    BACKUP_NEW_PASSPHRASE,
    BACKUP_SAVED_PASSPHRASE,
    RESTORE,
    DELETE,
}

private enum class SensitiveCloudAction {
    DELETE_BACKUP,
    CHANGE_PASSPHRASE,
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CloudBackupSettingsSection(
    config: CloudBackupConfig,
    state: CloudBackupState,
    securityConfig: SecurityConfig,
    sensitivePinError: String?,
    isVerifyingSensitivePin: Boolean,
    onBackup: (accessToken: String, passphrase: String) -> Unit,
    onBackupWithSavedPassphrase: (accessToken: String) -> Unit,
    onRestore: (accessToken: String, passphrase: String) -> Unit,
    onDeleteBackup: (accessToken: String) -> Unit,
    onVerifySensitivePin: (pin: String, onSuccess: () -> Unit) -> Unit,
    onClearSensitivePinError: () -> Unit,
    onFrequencyChange: (CloudBackupFrequency) -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit,
    onDismissState: () -> Unit,
    modifier: Modifier = Modifier,
    stateMessage: String? = null,
) {
    val context = LocalContext.current
    var dialogAction by remember { mutableStateOf<DriveAction?>(null) }
    var showFrequencyDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showPinVerifyDialog by remember { mutableStateOf(false) }
    var showTypedConfirmDialog by remember { mutableStateOf(false) }
    var pendingSensitiveAction by remember { mutableStateOf<SensitiveCloudAction?>(null) }
    var isChangingBackupPassphrase by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<DriveAction?>(null) }
    var pendingPassphrase by remember { mutableStateOf("") }
    var lastUploadedPassphrase by remember { mutableStateOf<String?>(null) }
    var authError by remember { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    LaunchedEffect(state) {
        when (state) {
            is CloudBackupState.Success -> {
                val pass = lastUploadedPassphrase
                lastUploadedPassphrase = null
                val activity = context.findActivity()
                if (pass != null && activity != null) {
                    BackupCredentialManagerHelper.saveBackupPassphrase(activity, pass)
                }
            }

            is CloudBackupState.Error -> {
                lastUploadedPassphrase = null
            }

            else -> Unit
        }
    }

    DisposableEffect(Unit) {
        onDispose { lastUploadedPassphrase = null }
    }

    fun dispatchAuthorized(token: String) {
        val action = pendingAction
        val pass = pendingPassphrase
        pendingAction = null
        pendingPassphrase = ""
        if (action == null) return
        when (action) {
            DriveAction.BACKUP_NEW_PASSPHRASE -> if (pass.isNotEmpty()) {
                lastUploadedPassphrase = pass
                onBackup(token, pass)
            }
            DriveAction.BACKUP_SAVED_PASSPHRASE -> {
                lastUploadedPassphrase = null
                onBackupWithSavedPassphrase(token)
            }
            DriveAction.RESTORE -> if (pass.isNotEmpty()) {
                lastUploadedPassphrase = null
                onRestore(token, pass)
            }
            DriveAction.DELETE -> {
                lastUploadedPassphrase = null
                onDeleteBackup(token)
            }
        }
    }

    val authLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        val activity = context.findActivity()
        if (result.resultCode != Activity.RESULT_OK || activity == null) {
            pendingAction = null
            pendingPassphrase = ""
            authError = context.getString(StringsR.string.backup_drive_auth_cancelled)
            return@rememberLauncherForActivityResult
        }
        when (val outcome = DriveAuthorizationHelper.handleAuthorizationResult(activity, result.data)) {
            is DriveAuthOutcome.Authorized -> {
                authError = null
                dispatchAuthorized(outcome.accessToken)
            }
            is DriveAuthOutcome.Failed -> {
                pendingAction = null
                pendingPassphrase = ""
                authError = outcome.message
            }
            is DriveAuthOutcome.ResolutionRequired -> Unit
        }
    }

    fun startDriveFlow(action: DriveAction, passphrase: String) {
        val activity = context.findActivity()
        if (activity == null) {
            authError = context.getString(StringsR.string.backup_drive_auth_start_failed)
            return
        }
        authError = null
        pendingAction = action
        pendingPassphrase = passphrase
        DriveAuthorizationHelper.authorize(activity) { outcome ->
            when (outcome) {
                is DriveAuthOutcome.Authorized -> dispatchAuthorized(outcome.accessToken)
                is DriveAuthOutcome.ResolutionRequired -> {
                    authLauncher.launch(IntentSenderRequest.Builder(outcome.pendingIntent).build())
                }
                is DriveAuthOutcome.Failed -> {
                    pendingAction = null
                    pendingPassphrase = ""
                    authError = outcome.message
                }
            }
        }
    }

    fun runSecurityVerification(action: SensitiveCloudAction) {
        authError = null
        val onVerified: () -> Unit = {
            when (action) {
                SensitiveCloudAction.DELETE_BACKUP -> startDriveFlow(DriveAction.DELETE, "")
                SensitiveCloudAction.CHANGE_PASSPHRASE -> {
                    isChangingBackupPassphrase = true
                    dialogAction = DriveAction.BACKUP_NEW_PASSPHRASE
                }
            }
        }
        val authTitle = context.getString(StringsR.string.backup_auth_title)
        val subtitle = when (action) {
            SensitiveCloudAction.DELETE_BACKUP -> context.getString(StringsR.string.backup_auth_subtitle_delete)
            SensitiveCloudAction.CHANGE_PASSPHRASE -> context.getString(StringsR.string.backup_auth_subtitle_change)
        }
        val deviceSubtitle = when (action) {
            SensitiveCloudAction.DELETE_BACKUP -> context.getString(StringsR.string.backup_auth_device_subtitle_delete)
            SensitiveCloudAction.CHANGE_PASSPHRASE -> context.getString(StringsR.string.backup_auth_device_subtitle_change)
        }
        when (SensitiveActionAuthHelper.resolveAuthMethod(context, securityConfig)) {
            SensitiveAuthMethod.APP_BIOMETRIC_WITH_PIN_FALLBACK -> {
                SensitiveActionAuthHelper.authenticateWithAppBiometric(
                    context = context,
                    title = authTitle,
                    subtitle = subtitle,
                    onSuccess = onVerified,
                    onFallbackToPin = {
                        onClearSensitivePinError()
                        pendingSensitiveAction = action
                        showPinVerifyDialog = true
                    },
                    onError = { authError = it },
                )
            }

            SensitiveAuthMethod.APP_PIN_ONLY -> {
                onClearSensitivePinError()
                pendingSensitiveAction = action
                showPinVerifyDialog = true
            }

            SensitiveAuthMethod.DEVICE_CREDENTIAL_OR_BIOMETRIC -> {
                SensitiveActionAuthHelper.authenticateWithDeviceCredential(
                    context = context,
                    title = authTitle,
                    subtitle = deviceSubtitle,
                    onSuccess = onVerified,
                    onFallbackToTyped = {
                        if (action == SensitiveCloudAction.DELETE_BACKUP) {
                            showTypedConfirmDialog = true
                        } else {
                            onVerified()
                        }
                    },
                    onError = { authError = it },
                )
            }

            SensitiveAuthMethod.TYPED_CONFIRMATION -> {
                if (action == SensitiveCloudAction.DELETE_BACKUP) {
                    showTypedConfirmDialog = true
                } else {
                    onVerified()
                }
            }
        }
    }

    dialogAction?.let { action ->
        BackupPassphraseDialog(
            mode = if (action == DriveAction.BACKUP_NEW_PASSPHRASE) {
                BackupPassphraseMode.CREATE
            } else {
                BackupPassphraseMode.RESTORE
            },
            description = stringResource(
                when {
                    action == DriveAction.BACKUP_NEW_PASSPHRASE && isChangingBackupPassphrase ->
                        StringsR.string.backup_passphrase_desc_change
                    action == DriveAction.BACKUP_NEW_PASSPHRASE ->
                        StringsR.string.backup_passphrase_desc_create
                    else ->
                        StringsR.string.backup_passphrase_desc_restore
                },
            ),
            onConfirm = { passphrase ->
                dialogAction = null
                isChangingBackupPassphrase = false
                startDriveFlow(action, passphrase)
            },
            onDismiss = {
                dialogAction = null
                isChangingBackupPassphrase = false
            },
        )
    }

    if (showFrequencyDialog) {
        AutoBackupFrequencyDialog(
            currentFrequency = config.frequency,
            onConfirm = { selected ->
                showFrequencyDialog = false
                onFrequencyChange(selected)
                if (selected.isAutomatic) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    if (!config.hasSavedAutoPassphrase || !config.connected) {
                        isChangingBackupPassphrase = false
                        dialogAction = DriveAction.BACKUP_NEW_PASSPHRASE
                    }
                }
            },
            onDismiss = { showFrequencyDialog = false },
        )
    }

    if (showDeleteConfirmDialog) {
        ExpressiveConfirmDialog(
            title = stringResource(StringsR.string.backup_delete_dialog_title),
            message = stringResource(StringsR.string.backup_delete_dialog_message),
            confirmLabel = stringResource(StringsR.string.backup_continue),
            isDestructive = true,
            onConfirm = {
                showDeleteConfirmDialog = false
                runSecurityVerification(SensitiveCloudAction.DELETE_BACKUP)
            },
            onDismiss = { showDeleteConfirmDialog = false },
        )
    }

    if (showPinVerifyDialog) {
        val action = pendingSensitiveAction ?: SensitiveCloudAction.DELETE_BACKUP
        VerifySensitivePinDialog(
            action = action,
            externalError = sensitivePinError,
            isVerifying = isVerifyingSensitivePin,
            onConfirm = { pin ->
                onVerifySensitivePin(pin) {
                    showPinVerifyDialog = false
                    pendingSensitiveAction = null
                    when (action) {
                        SensitiveCloudAction.DELETE_BACKUP -> startDriveFlow(DriveAction.DELETE, "")
                        SensitiveCloudAction.CHANGE_PASSPHRASE -> {
                            isChangingBackupPassphrase = true
                            dialogAction = DriveAction.BACKUP_NEW_PASSPHRASE
                        }
                    }
                }
            },
            onDismiss = {
                onClearSensitivePinError()
                pendingSensitiveAction = null
                showPinVerifyDialog = false
            },
        )
    }

    if (showTypedConfirmDialog) {
        TypeConfirmDeleteBackupDialog(
            onConfirm = {
                showTypedConfirmDialog = false
                startDriveFlow(DriveAction.DELETE, "")
            },
            onDismiss = { showTypedConfirmDialog = false },
        )
    }

    val isWorking = state is CloudBackupState.Working
    val locale = Locale.getDefault()
    val use24Hour = DateFormat.is24HourFormat(context)
    val lastBackupLabel = if (config.lastBackupEpochMs > 0L) {
        val formatted = remember(config.lastBackupEpochMs, locale, use24Hour) {
            val datePattern = DateFormat.getBestDateTimePattern(locale, "dMMMyyyy")
            val timePattern = DateFormat.getBestDateTimePattern(locale, if (use24Hour) "HHmm" else "hmma")
            val formatter = DateTimeFormatter.ofPattern("$datePattern · $timePattern", locale)
            formatter.format(
                Instant.ofEpochMilli(config.lastBackupEpochMs).atZone(ZoneId.systemDefault()),
            )
        }
        if (config.lastBackupSizeBytes > 0L) {
            stringResource(
                StringsR.string.backup_last_backup_with_size,
                formatted,
                formatBytes(config.lastBackupSizeBytes),
            )
        } else {
            stringResource(StringsR.string.backup_last_backup, formatted)
        }
    } else {
        stringResource(StringsR.string.backup_never)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SettingsSectionDescription(
            text = stringResource(StringsR.string.backup_description),
        )

        Surface(
            shape = SegmentedListDefaults.CardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = lastBackupLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            if (config.hasSavedAutoPassphrase) {
                                startDriveFlow(DriveAction.BACKUP_SAVED_PASSPHRASE, "")
                            } else {
                                isChangingBackupPassphrase = false
                                dialogAction = DriveAction.BACKUP_NEW_PASSPHRASE
                            }
                        },
                        enabled = !isWorking,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(text = stringResource(StringsR.string.backup_create_button))
                    }
                    OutlinedButton(
                        onClick = { dialogAction = DriveAction.RESTORE },
                        enabled = !isWorking,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(text = stringResource(StringsR.string.backup_restore_button))
                    }
                }

                CloudBackupStatusBanner(
                    state = state,
                    stateMessage = stateMessage,
                    authError = authError,
                    onDismiss = {
                        authError = null
                        onDismissState()
                    },
                )
            }
        }

        val settingsCount = if (config.hasSavedAutoPassphrase) 3 else 2
        Column(verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.ItemSpacing)) {
            SegmentedListRow(
                index = 0,
                count = settingsCount,
                leadingIcon = Icons.Rounded.Schedule,
                title = stringResource(StringsR.string.backup_auto_title),
                subtitle = config.frequency.localizedLabel(),
                trailingContent = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                    )
                },
                onClick = { showFrequencyDialog = true },
            )
            SettingsSegmentedSwitchRow(
                index = 1,
                count = settingsCount,
                leadingIcon = Icons.Rounded.Wifi,
                title = stringResource(StringsR.string.backup_wifi_only_title),
                subtitle = stringResource(
                    if (config.wifiOnly) {
                        StringsR.string.backup_wifi_only_subtitle_on
                    } else {
                        StringsR.string.backup_wifi_only_subtitle_off
                    },
                ),
                checked = config.wifiOnly,
                onCheckedChange = onWifiOnlyChange,
            )
            if (config.hasSavedAutoPassphrase) {
                SegmentedListRow(
                    index = 2,
                    count = settingsCount,
                    leadingIcon = Icons.Rounded.Key,
                    title = stringResource(StringsR.string.backup_change_passphrase_title),
                    subtitle = stringResource(StringsR.string.backup_change_passphrase_subtitle),
                    trailingContent = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        if (!isWorking) {
                            runSecurityVerification(SensitiveCloudAction.CHANGE_PASSPHRASE)
                        }
                    },
                )
            }
        }

        OutlinedButton(
            onClick = { showDeleteConfirmDialog = true },
            enabled = !isWorking,
            shapes = ButtonDefaults.shapes(),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.error,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(text = stringResource(StringsR.string.backup_delete_button))
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CloudBackupStatusBanner(
    state: CloudBackupState,
    stateMessage: String?,
    authError: String?,
    onDismiss: () -> Unit,
) {
    when {
        authError != null -> DriveFeedbackRow(
            message = authError,
            isError = true,
            onDismiss = onDismiss,
        )
        state is CloudBackupState.Working -> Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(text = stateMessage ?: state.message, style = MaterialTheme.typography.bodySmall)
            LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        state is CloudBackupState.Success -> DriveFeedbackRow(
            message = stateMessage ?: state.message,
            isError = false,
            onDismiss = onDismiss,
        )
        state is CloudBackupState.Error -> DriveFeedbackRow(
            message = state.message,
            isError = true,
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun DriveFeedbackRow(
    message: String,
    isError: Boolean,
    onDismiss: () -> Unit,
) {
    val container = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
    val content = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(container)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = content,
        )
        Text(text = message, style = MaterialTheme.typography.bodySmall, color = content, modifier = Modifier.weight(1f))
        TextButton(onClick = onDismiss) {
            Text(text = stringResource(StringsR.string.common_ok), color = content)
        }
    }
}

private const val MIN_SENSITIVE_PIN_LENGTH = 4
private const val MAX_SENSITIVE_PIN_LENGTH = 6

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun VerifySensitivePinDialog(
    action: SensitiveCloudAction,
    externalError: String?,
    isVerifying: Boolean,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    val isDelete = action == SensitiveCloudAction.DELETE_BACKUP

    AlertDialog(
        onDismissRequest = { if (!isVerifying) onDismiss() },
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = stringResource(StringsR.string.backup_pin_verify_title),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(
                        if (isDelete) {
                            StringsR.string.backup_pin_verify_desc_delete
                        } else {
                            StringsR.string.backup_pin_verify_desc_change
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { raw ->
                        pin = raw.filter(Char::isDigit).take(MAX_SENSITIVE_PIN_LENGTH)
                    },
                    enabled = !isVerifying,
                    singleLine = true,
                    label = {
                        Text(
                            text = stringResource(
                                StringsR.string.settings_pin_field_label,
                                pin.length,
                                MAX_SENSITIVE_PIN_LENGTH,
                            ),
                        )
                    },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    isError = externalError != null,
                    supportingText = externalError?.let { message -> { Text(text = message) } },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = pin.length >= MIN_SENSITIVE_PIN_LENGTH && !isVerifying,
                shapes = ButtonDefaults.shapes(),
                colors = if (isDelete) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
                onClick = { onConfirm(pin) },
            ) {
                Text(
                    text = stringResource(
                        if (isDelete) StringsR.string.common_delete else StringsR.string.backup_continue,
                    ),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isVerifying) {
                Text(text = stringResource(StringsR.string.common_cancel))
            }
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TypeConfirmDeleteBackupDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val deleteKeyword = stringResource(StringsR.string.backup_delete_confirm_keyword)
    var confirmationText by remember { mutableStateOf("") }
    val isConfirmed = confirmationText.trim().equals(deleteKeyword, ignoreCase = true)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = stringResource(StringsR.string.backup_type_confirm_title),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(StringsR.string.backup_type_confirm_desc, deleteKeyword),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = confirmationText,
                    onValueChange = { confirmationText = it },
                    singleLine = true,
                    label = { Text(text = stringResource(StringsR.string.backup_type_confirm_label, deleteKeyword)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = isConfirmed,
                shapes = ButtonDefaults.shapes(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                onClick = onConfirm,
            ) {
                Text(text = stringResource(StringsR.string.common_delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(StringsR.string.common_cancel))
            }
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AutoBackupFrequencyDialog(
    currentFrequency: CloudBackupFrequency,
    onConfirm: (CloudBackupFrequency) -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by remember(currentFrequency) { mutableStateOf(currentFrequency) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = stringResource(StringsR.string.backup_auto_title),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                CloudBackupFrequency.entries.forEach { option ->
                    val isSelected = selected == option
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = { selected = option },
                            )
                            .padding(horizontal = 4.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = null,
                        )
                        Text(
                            text = option.localizedOptionLabel(),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                shapes = ButtonDefaults.shapes(),
                onClick = { onConfirm(selected) },
            ) {
                Text(text = stringResource(StringsR.string.backup_accept))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(StringsR.string.common_cancel))
            }
        },
    )
}
