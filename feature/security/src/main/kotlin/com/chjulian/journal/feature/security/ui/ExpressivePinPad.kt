package com.chjulian.journal.feature.security.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.chjulian.journal.resources.R as StringsR

private val PinKeySize = 72.dp
private val PinPadSpacing = 14.dp

@Composable
fun ExpressivePinPad(
    enabled: Boolean,
    canBackspace: Boolean,
    canConfirm: Boolean,
    onDigitClick: (Char) -> Unit,
    onBackspaceClick: () -> Unit,
    onConfirmClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .widthIn(max = 280.dp)
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(PinPadSpacing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PinDigitRow(digits = "123", enabled = enabled, onDigitClick = onDigitClick)
        PinDigitRow(digits = "456", enabled = enabled, onDigitClick = onDigitClick)
        PinDigitRow(digits = "789", enabled = enabled, onDigitClick = onDigitClick)
        PinBottomRow(
            enabled = enabled,
            canBackspace = canBackspace,
            canConfirm = canConfirm,
            onDigitZero = { onDigitClick('0') },
            onBackspaceClick = onBackspaceClick,
            onConfirmClick = onConfirmClick,
        )
    }
}

@Composable
private fun PinDigitRow(
    digits: String,
    enabled: Boolean,
    onDigitClick: (Char) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        digits.forEach { digit ->
            PinDigitKey(
                digit = digit,
                enabled = enabled,
                onClick = { onDigitClick(digit) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PinBottomRow(
    enabled: Boolean,
    canBackspace: Boolean,
    canConfirm: Boolean,
    onDigitZero: () -> Unit,
    onBackspaceClick: () -> Unit,
    onConfirmClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (canBackspace) {
            FilledTonalIconButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onBackspaceClick()
                },
                enabled = enabled,
                shapes = IconButtonDefaults.shapes(),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier.size(PinKeySize),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                    contentDescription = stringResource(StringsR.string.security_pin_delete_digit),
                )
            }
        } else {
            Spacer(modifier = Modifier.size(PinKeySize))
        }

        PinDigitKey(
            digit = '0',
            enabled = enabled,
            onClick = onDigitZero,
        )

        FilledIconButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onConfirmClick()
            },
            enabled = enabled && canConfirm,
            shapes = IconButtonDefaults.shapes(),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            ),
            modifier = Modifier.size(PinKeySize),
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = stringResource(StringsR.string.security_pin_confirm),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PinDigitKey(
    digit: Char,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cornerRadius: Dp by animateDpAsState(
        targetValue = if (isPressed) 18.dp else PinKeySize / 2,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "pinKeyCorner",
    )

    val digitLabel = stringResource(StringsR.string.security_pin_digit_cd, digit.toString())

    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(cornerRadius),
        color = if (enabled) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        contentColor = if (enabled) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        },
        modifier = Modifier
            .size(PinKeySize)
            .semantics {
                role = Role.Button
                contentDescription = digitLabel
            },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize(),
        ) {
            Text(
                text = digit.toString(),
                style = MaterialTheme.typography.headlineSmall,
            )
        }
    }
}
