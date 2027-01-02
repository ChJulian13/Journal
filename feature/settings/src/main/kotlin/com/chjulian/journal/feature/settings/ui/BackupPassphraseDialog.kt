package com.chjulian.journal.feature.settings.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.chjulian.journal.domain.usecase.BackupToDriveUseCase
import com.chjulian.journal.resources.R as StringsR
import kotlinx.coroutines.launch

internal enum class BackupPassphraseMode {
    CREATE,
    RESTORE,
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun BackupPassphraseDialog(
    mode: BackupPassphraseMode,
    description: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isCreate = mode == BackupPassphraseMode.CREATE

    val passphraseState = rememberTextFieldState()
    val confirmState = rememberTextFieldState()
    var passphraseHidden by remember { mutableStateOf(true) }
    var confirmHidden by remember { mutableStateOf(true) }
    var isLoadingSaved by remember { mutableStateOf(false) }
    var credentialHint by remember { mutableStateOf<String?>(null) }

    val passphrase = passphraseState.text.toString()
    val confirmation = confirmState.text.toString()
    val minLength = if (isCreate) {
        BackupToDriveUseCase.MIN_PASSPHRASE_LENGTH
    } else {
        BackupToDriveUseCase.MIN_RESTORE_PASSPHRASE_LENGTH
    }
    val maxLength = BackupToDriveUseCase.MAX_PASSPHRASE_LENGTH
    val isPassphraseValid = passphrase.length in minLength..maxLength
    val isConfirmationMismatch = isCreate && confirmation.isNotEmpty() && confirmation != passphrase
    val canSubmit = if (isCreate) {
        isPassphraseValid && passphrase == confirmation
    } else {
        isPassphraseValid && !isLoadingSaved
    }

    val dismissAndClear: () -> Unit = {
        passphraseState.clearText()
        confirmState.clearText()
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = dismissAndClear,
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = stringResource(
                    if (isCreate) {
                        StringsR.string.backup_passphrase_create_title
                    } else {
                        StringsR.string.backup_passphrase_restore_title
                    },
                ),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedSecureTextField(
                    state = passphraseState,
                    label = { Text(text = stringResource(StringsR.string.backup_passphrase_label)) },
                    textObfuscationMode = if (passphraseHidden) {
                        TextObfuscationMode.RevealLastTyped
                    } else {
                        TextObfuscationMode.Visible
                    },
                    inputTransformation = InputTransformation.maxLength(maxLength),
                    keyboardOptions = KeyboardOptions(
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Password,
                    ),
                    isError = passphrase.isNotEmpty() && passphrase.length < minLength,
                    supportingText = {
                        val helperText = if (isCreate) {
                            when {
                                passphrase.isNotEmpty() && passphrase.length < minLength ->
                                    stringResource(StringsR.string.backup_passphrase_min_length, minLength)
                                passphrase.length >= 12 ->
                                    stringResource(StringsR.string.backup_passphrase_strong, passphrase.length, maxLength)
                                passphrase.length >= minLength ->
                                    stringResource(StringsR.string.backup_passphrase_valid, passphrase.length, maxLength)
                                else ->
                                    stringResource(StringsR.string.backup_passphrase_hint_create, minLength, maxLength)
                            }
                        } else {
                            if (passphrase.isNotEmpty() && passphrase.length < minLength) {
                                stringResource(StringsR.string.backup_passphrase_min_length, minLength)
                            } else {
                                stringResource(StringsR.string.backup_passphrase_hint_restore)
                            }
                        }
                        Text(text = helperText)
                    },
                    trailingIcon = {
                        IconButton(onClick = { passphraseHidden = !passphraseHidden }) {
                            Icon(
                                imageVector = if (passphraseHidden) {
                                    Icons.Rounded.Visibility
                                } else {
                                    Icons.Rounded.VisibilityOff
                                },
                                contentDescription = stringResource(
                                    if (passphraseHidden) {
                                        StringsR.string.backup_passphrase_show
                                    } else {
                                        StringsR.string.backup_passphrase_hide
                                    },
                                ),
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics {
                            contentType = if (isCreate) ContentType.NewPassword else ContentType.Password
                        },
                )

                if (isCreate) {
                    OutlinedSecureTextField(
                        state = confirmState,
                        label = { Text(text = stringResource(StringsR.string.backup_passphrase_confirm_label)) },
                        textObfuscationMode = if (confirmHidden) {
                            TextObfuscationMode.RevealLastTyped
                        } else {
                            TextObfuscationMode.Visible
                        },
                        inputTransformation = InputTransformation.maxLength(maxLength),
                        keyboardOptions = KeyboardOptions(
                            autoCorrectEnabled = false,
                            keyboardType = KeyboardType.Password,
                        ),
                        isError = isConfirmationMismatch,
                        supportingText = if (isConfirmationMismatch) {
                            { Text(text = stringResource(StringsR.string.backup_passphrase_mismatch)) }
                        } else {
                            null
                        },
                        trailingIcon = {
                            IconButton(onClick = { confirmHidden = !confirmHidden }) {
                                Icon(
                                    imageVector = if (confirmHidden) {
                                        Icons.Rounded.Visibility
                                    } else {
                                        Icons.Rounded.VisibilityOff
                                    },
                                    contentDescription = stringResource(
                                        if (confirmHidden) {
                                            StringsR.string.backup_passphrase_show
                                        } else {
                                            StringsR.string.backup_passphrase_hide
                                        },
                                    ),
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentType = ContentType.NewPassword },
                    )

                    Text(
                        text = stringResource(StringsR.string.backup_passphrase_save_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    OutlinedButton(
                        onClick = {
                            val activity = context.findActivity()
                            if (activity == null) {
                                credentialHint = context.getString(StringsR.string.backup_credential_open_failed)
                                return@OutlinedButton
                            }
                            isLoadingSaved = true
                            credentialHint = null
                            scope.launch {
                                when (val result = BackupCredentialManagerHelper.retrieveBackupPassphrase(activity)) {
                                    is RetrieveCredentialResult.Found -> {
                                        passphraseState.edit {
                                            replace(0, length, result.passphrase)
                                        }
                                        credentialHint = null
                                    }
                                    RetrieveCredentialResult.NotFound -> {
                                        credentialHint = context.getString(StringsR.string.backup_passphrase_saved_not_found)
                                    }
                                    RetrieveCredentialResult.Cancelled -> Unit
                                    is RetrieveCredentialResult.Error -> {
                                        credentialHint = result.message
                                    }
                                }
                                isLoadingSaved = false
                            }
                        },
                        enabled = !isLoadingSaved,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(text = stringResource(StringsR.string.backup_passphrase_use_saved))
                    }

                    credentialHint?.let { hint ->
                        Text(
                            text = hint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = canSubmit,
                shapes = ButtonDefaults.shapes(),
                onClick = {
                    val value = passphraseState.text.toString()
                    passphraseState.clearText()
                    confirmState.clearText()
                    onConfirm(value)
                },
            ) {
                Text(text = stringResource(StringsR.string.backup_continue))
            }
        },
        dismissButton = {
            TextButton(onClick = dismissAndClear) {
                Text(text = stringResource(StringsR.string.common_cancel))
            }
        },
    )
}
