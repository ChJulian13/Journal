package com.chjulian.journal.feature.settings.ui

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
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
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class DriveAction { BACKUP, RESTORE, DELETE }

private val DriveDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm", Locale.forLanguageTag("es"))

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CloudBackupSettingsSection(
    config: CloudBackupConfig,
    state: CloudBackupState,
    securityConfig: SecurityConfig,
    sensitivePinError: String?,
    isVerifyingSensitivePin: Boolean,
    onBackup: (accessToken: String, passphrase: String) -> Unit,
    onRestore: (accessToken: String, passphrase: String) -> Unit,
    onDeleteBackup: (accessToken: String) -> Unit,
    onVerifySensitivePin: (pin: String, onSuccess: () -> Unit) -> Unit,
    onClearSensitivePinError: () -> Unit,
    onFrequencyChange: (CloudBackupFrequency) -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit,
    onDismissState: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var dialogAction by remember { mutableStateOf<DriveAction?>(null) }
    var showFrequencyDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showPinVerifyDialog by remember { mutableStateOf(false) }
    var showTypedConfirmDialog by remember { mutableStateOf(false) }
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
            DriveAction.BACKUP -> if (pass.isNotEmpty()) {
                lastUploadedPassphrase = pass
                onBackup(token, pass)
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
            authError = "Autorización de Google Drive cancelada."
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
            authError = "No se pudo iniciar la autorización de Google Drive."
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

    dialogAction?.let { action ->
        BackupPassphraseDialog(
            mode = if (action == DriveAction.BACKUP) {
                BackupPassphraseMode.CREATE
            } else {
                BackupPassphraseMode.RESTORE
            },
            description = if (action == DriveAction.BACKUP) {
                "Elige una contraseña de seguridad para proteger tu copia privada en Google Drive. La necesitarás para recuperar tu diario."
            } else {
                "Ingresa la contraseña de seguridad que usaste al crear tu copia en Google Drive."
            },
            onConfirm = { passphrase ->
                dialogAction = null
                startDriveFlow(action, passphrase)
            },
            onDismiss = { dialogAction = null },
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
                        dialogAction = DriveAction.BACKUP
                    }
                }
            },
            onDismiss = { showFrequencyDialog = false },
        )
    }

    if (showDeleteConfirmDialog) {
        ExpressiveConfirmDialog(
            title = "Eliminar copia en la nube",
            message = "Se eliminará de forma permanente tu copia guardada en Google Drive. Tus entradas, hábitos y archivos guardados en este teléfono no se verán afectados.",
            confirmLabel = "Continuar",
            isDestructive = true,
            onConfirm = {
                showDeleteConfirmDialog = false
                authError = null
                when (SensitiveActionAuthHelper.resolveAuthMethod(context, securityConfig)) {
                    SensitiveAuthMethod.APP_BIOMETRIC_WITH_PIN_FALLBACK -> {
                        SensitiveActionAuthHelper.authenticateWithAppBiometric(
                            context = context,
                            title = "Confirmar identidad",
                            subtitle = "Verifica tu identidad para eliminar tu copia en la nube",
                            onSuccess = { startDriveFlow(DriveAction.DELETE, "") },
                            onFallbackToPin = {
                                onClearSensitivePinError()
                                showPinVerifyDialog = true
                            },
                            onError = { authError = it },
                        )
                    }

                    SensitiveAuthMethod.APP_PIN_ONLY -> {
                        onClearSensitivePinError()
                        showPinVerifyDialog = true
                    }

                    SensitiveAuthMethod.DEVICE_CREDENTIAL_OR_BIOMETRIC -> {
                        SensitiveActionAuthHelper.authenticateWithDeviceCredential(
                            context = context,
                            title = "Confirmar identidad",
                            subtitle = "Usa el bloqueo de tu teléfono para eliminar tu copia en la nube",
                            onSuccess = { startDriveFlow(DriveAction.DELETE, "") },
                            onFallbackToTyped = { showTypedConfirmDialog = true },
                            onError = { authError = it },
                        )
                    }

                    SensitiveAuthMethod.TYPED_CONFIRMATION -> {
                        showTypedConfirmDialog = true
                    }
                }
            },
            onDismiss = { showDeleteConfirmDialog = false },
        )
    }

    if (showPinVerifyDialog) {
        VerifySensitivePinDialog(
            externalError = sensitivePinError,
            isVerifying = isVerifyingSensitivePin,
            onConfirm = { pin ->
                onVerifySensitivePin(pin) {
                    showPinVerifyDialog = false
                    startDriveFlow(DriveAction.DELETE, "")
                }
            },
            onDismiss = {
                onClearSensitivePinError()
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
    val lastBackupLabel = remember(config.lastBackupEpochMs, config.lastBackupSizeBytes) {
        if (config.lastBackupEpochMs > 0L) {
            val formatted = DriveDateFormatter.format(
                Instant.ofEpochMilli(config.lastBackupEpochMs).atZone(ZoneId.systemDefault()),
            )
            val size = if (config.lastBackupSizeBytes > 0L) " · ${formatBytes(config.lastBackupSizeBytes)}" else ""
            "Última copia: $formatted$size"
        } else {
            "Aún no tienes copias en la nube"
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SettingsSectionDescription(
            text = "Guarda una copia privada y protegida de tu diario en tu cuenta de Google para recuperarla cuando la necesites.",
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
                        onClick = { dialogAction = DriveAction.BACKUP },
                        enabled = !isWorking,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(text = "Crear copia")
                    }
                    OutlinedButton(
                        onClick = { dialogAction = DriveAction.RESTORE },
                        enabled = !isWorking,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(text = "Restaurar")
                    }
                }

                CloudBackupStatusBanner(
                    state = state,
                    authError = authError,
                    onDismiss = {
                        authError = null
                        onDismissState()
                    },
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.ItemSpacing)) {
            SegmentedListRow(
                index = 0,
                count = 2,
                leadingIcon = Icons.Rounded.Schedule,
                title = "Copia de seguridad automática",
                subtitle = config.frequency.label,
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
                count = 2,
                leadingIcon = Icons.Rounded.Wifi,
                title = "Solo con Wi-Fi",
                subtitle = if (config.wifiOnly) {
                    "Usa solo Wi-Fi para las copias automáticas"
                } else {
                    "Permite copias automáticas con Wi-Fi o datos móviles"
                },
                checked = config.wifiOnly,
                onCheckedChange = onWifiOnlyChange,
            )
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
            Text(text = "Eliminar copia en la nube")
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CloudBackupStatusBanner(
    state: CloudBackupState,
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
            Text(text = state.message, style = MaterialTheme.typography.bodySmall)
            LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        state is CloudBackupState.Success -> DriveFeedbackRow(
            message = state.message,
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
            Text(text = "OK", color = content)
        }
    }
}

private const val DELETE_CONFIRM_KEYWORD = "ELIMINAR"
private const val MIN_SENSITIVE_PIN_LENGTH = 4
private const val MAX_SENSITIVE_PIN_LENGTH = 6

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun VerifySensitivePinDialog(
    externalError: String?,
    isVerifying: Boolean,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var pin by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isVerifying) onDismiss() },
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Confirmar con PIN",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Introduce tu PIN de Journal para confirmar que deseas eliminar tu copia en Google Drive.",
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
                    label = { Text(text = "PIN (${pin.length}/$MAX_SENSITIVE_PIN_LENGTH)") },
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
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                onClick = { onConfirm(pin) },
            ) {
                Text(text = "Eliminar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isVerifying) {
                Text(text = "Cancelar")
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
    var confirmationText by remember { mutableStateOf("") }
    val isConfirmed = confirmationText.trim().equals(DELETE_CONFIRM_KEYWORD, ignoreCase = true)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Confirmación de seguridad",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Escribe $DELETE_CONFIRM_KEYWORD para borrar de forma permanente tu copia en Google Drive.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = confirmationText,
                    onValueChange = { confirmationText = it },
                    singleLine = true,
                    label = { Text(text = "Escribe $DELETE_CONFIRM_KEYWORD") },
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
                Text(text = "Eliminar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancelar")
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
                text = "Copia de seguridad automática",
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
                            text = option.optionLabel,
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
                Text(text = "Aceptar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancelar")
            }
        },
    )
}
