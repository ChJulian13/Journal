package com.chjulian.journal.feature.settings.ui

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.SegmentedListDefaults
import com.chjulian.journal.designsystem.component.SegmentedListRow
import com.chjulian.journal.domain.model.BackupImportSummary

private val IMPORT_BACKUP_MIME_TYPES = arrayOf("application/zip", "application/octet-stream")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun OnboardingRestoreBackupSheet(
    cloudBackupEnabled: Boolean,
    isRestoring: Boolean,
    progressMessage: String?,
    successSummary: BackupImportSummary?,
    errorMessage: String?,
    onRestoreFromDrive: (accessToken: String, passphrase: String) -> Unit,
    onImportLocalBackup: (String) -> Unit,
    onClearError: () -> Unit,
    onEnterJournal: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { !isRestoring },
    )
    var showPassphraseDialog by remember { mutableStateOf(false) }
    var pendingPassphrase by remember { mutableStateOf("") }
    var authError by remember { mutableStateOf<String?>(null) }

    val driveAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        val activity = context.findActivity()
        if (result.resultCode != Activity.RESULT_OK || activity == null) {
            pendingPassphrase = ""
            authError = "Autorización de Google Drive cancelada."
            return@rememberLauncherForActivityResult
        }
        when (val outcome = DriveAuthorizationHelper.handleAuthorizationResult(activity, result.data)) {
            is DriveAuthOutcome.Authorized -> {
                val pass = pendingPassphrase
                pendingPassphrase = ""
                authError = null
                if (pass.isNotEmpty()) onRestoreFromDrive(outcome.accessToken, pass)
            }

            is DriveAuthOutcome.Failed -> {
                pendingPassphrase = ""
                authError = outcome.message
            }

            is DriveAuthOutcome.ResolutionRequired -> Unit
        }
    }

    val localImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            authError = null
            onClearError()
            onImportLocalBackup(uri.toString())
        }
    }

    fun startDriveRestore(passphrase: String) {
        val activity = context.findActivity()
        if (activity == null) {
            authError = "No se pudo iniciar la autorización de Google Drive."
            return
        }
        authError = null
        onClearError()
        pendingPassphrase = passphrase
        DriveAuthorizationHelper.authorize(activity) { outcome ->
            when (outcome) {
                is DriveAuthOutcome.Authorized -> {
                    val pass = pendingPassphrase
                    pendingPassphrase = ""
                    if (pass.isNotEmpty()) onRestoreFromDrive(outcome.accessToken, pass)
                }

                is DriveAuthOutcome.ResolutionRequired -> {
                    driveAuthLauncher.launch(IntentSenderRequest.Builder(outcome.pendingIntent).build())
                }

                is DriveAuthOutcome.Failed -> {
                    pendingPassphrase = ""
                    authError = outcome.message
                }
            }
        }
    }

    if (cloudBackupEnabled && showPassphraseDialog) {
        BackupPassphraseDialog(
            mode = BackupPassphraseMode.RESTORE,
            description = "Ingresa la contraseña de seguridad que usaste al crear tu copia en Google Drive.",
            onConfirm = { passphrase ->
                showPassphraseDialog = false
                startDriveRestore(passphrase)
            },
            onDismiss = { showPassphraseDialog = false },
        )
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isRestoring) onDismiss() },
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Restaurar copia",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Recupera tus entradas, hábitos, recuerdos y archivos de una copia anterior.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            when {
                isRestoring -> {
                    Surface(
                        shape = SegmentedListDefaults.CardShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = progressMessage ?: "Restaurando tu diario…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }

                successSummary != null -> {
                    val restoredEntries = successSummary.importedCount + successSummary.updatedCount
                    Surface(
                        shape = SegmentedListDefaults.CardShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                )
                                Text(
                                    text = "Copia restaurada",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                            Text(
                                text = "$restoredEntries entradas y ${successSummary.mediaCount} archivos recuperados.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text(text = "Seguir configurando")
                        }
                        Button(
                            shapes = ButtonDefaults.shapes(),
                            onClick = onEnterJournal,
                        ) {
                            Text(text = "Entrar a mi diario")
                        }
                    }
                }

                else -> {
                    val activeError = authError ?: errorMessage
                    if (activeError != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.errorContainer)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Text(
                                text = activeError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = {
                                    authError = null
                                    onClearError()
                                },
                            ) {
                                Text(
                                    text = "OK",
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }
                    }

                    val rowCount = if (cloudBackupEnabled) 2 else 1
                    Column(verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.ItemSpacing)) {
                        if (cloudBackupEnabled) {
                            SegmentedListRow(
                                index = 0,
                                count = rowCount,
                                title = "Desde Google Drive",
                                subtitle = "Conecta tu cuenta de Google e ingresa tu contraseña de seguridad",
                                leadingIcon = Icons.Rounded.CloudDownload,
                                trailingContent = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                    )
                                },
                                onClick = { showPassphraseDialog = true },
                            )
                        }
                        SegmentedListRow(
                            index = if (cloudBackupEnabled) 1 else 0,
                            count = rowCount,
                            title = "Desde este teléfono",
                            subtitle = "Elige un archivo de copia guardado en tu dispositivo",
                            leadingIcon = Icons.Rounded.FileOpen,
                            trailingContent = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                )
                            },
                            onClick = { localImportLauncher.launch(IMPORT_BACKUP_MIME_TYPES) },
                        )
                    }
                }
            }
        }
    }
}
