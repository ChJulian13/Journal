package com.chjulian.journal.feature.settings.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.chjulian.journal.resources.R as StringsR

private const val MIN_PIN_LENGTH = 4
private const val MAX_PIN_LENGTH = 6

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PinSetupDialog(
    externalError: String?,
    onConfirm: (pin: String, confirmation: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var step by remember { mutableStateOf(0) }
    var firstPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val displayedError = localError ?: externalError
    val activeValue = if (step == 0) firstPin else confirmPin
    val mismatchMessage = stringResource(StringsR.string.error_pin_mismatch)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = stringResource(
                    if (step == 0) {
                        StringsR.string.settings_pin_setup_create_title
                    } else {
                        StringsR.string.settings_pin_setup_confirm_title
                    },
                ),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(
                        if (step == 0) {
                            StringsR.string.settings_pin_setup_create_desc
                        } else {
                            StringsR.string.settings_pin_setup_confirm_desc
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = activeValue,
                    onValueChange = { raw ->
                        val sanitized = raw.filter(Char::isDigit).take(MAX_PIN_LENGTH)
                        localError = null
                        if (step == 0) firstPin = sanitized else confirmPin = sanitized
                    },
                    singleLine = true,
                    label = {
                        Text(
                            text = stringResource(
                                StringsR.string.settings_pin_field_label,
                                activeValue.length,
                                MAX_PIN_LENGTH,
                            ),
                        )
                    },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    isError = displayedError != null,
                    supportingText = displayedError?.let { msg -> { Text(text = msg) } },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                shapes = ButtonDefaults.shapes(),
                enabled = activeValue.length >= MIN_PIN_LENGTH,
                onClick = {
                    if (step == 0) {
                        step = 1
                        localError = null
                    } else if (firstPin != confirmPin) {
                        localError = mismatchMessage
                    } else {
                        onConfirm(firstPin, confirmPin)
                    }
                },
            ) {
                Text(
                    text = stringResource(
                        if (step == 0) StringsR.string.settings_pin_next else StringsR.string.common_save,
                    ),
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    if (step == 1) {
                        step = 0
                        confirmPin = ""
                        localError = null
                    } else {
                        onDismiss()
                    }
                },
            ) {
                Text(
                    text = stringResource(
                        if (step == 1) StringsR.string.common_back else StringsR.string.common_cancel,
                    ),
                )
            }
        },
    )
}
