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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.SegmentedListDefaults
import com.chjulian.journal.designsystem.component.SegmentedListRow
import com.chjulian.journal.domain.model.BackupImportSummary
import com.chjulian.journal.resources.R as StringsR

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
            authError = context.getString(StringsR.string.backup_drive_auth_cancelled)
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
            authError = context.getString(StringsR.string.backup_drive_auth_start_failed)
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
            description = stringResource(StringsR.string.backup_passphrase_desc_restore),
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
                    text = stringResource(StringsR.string.onboarding_restore_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(StringsR.string.onboarding_restore_subtitle),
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
                                text = progressMessage ?: stringResource(StringsR.string.onboarding_restore_progress_default),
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
                                    text = stringResource(StringsR.string.onboarding_restore_success_title),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                            Text(
                                text = stringResource(
                                    StringsR.string.onboarding_restore_success_summary,
                                    pluralStringResource(StringsR.plurals.settings_count_entries, restoredEntries, restoredEntries),
                                    pluralStringResource(StringsR.plurals.settings_count_media, successSummary.mediaCount, successSummary.mediaCount),
                                ),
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
                            Text(text = stringResource(StringsR.string.onboarding_restore_keep_setup))
                        }
                        Button(
                            shapes = ButtonDefaults.shapes(),
                            onClick = onEnterJournal,
                        ) {
                            Text(text = stringResource(StringsR.string.onboarding_restore_enter_journal))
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
                                    text = stringResource(StringsR.string.common_ok),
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
                                title = stringResource(StringsR.string.onboarding_restore_drive_title),
                                subtitle = stringResource(StringsR.string.onboarding_restore_drive_subtitle),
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
                            title = stringResource(StringsR.string.onboarding_restore_local_title),
                            subtitle = stringResource(StringsR.string.onboarding_restore_local_subtitle),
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
