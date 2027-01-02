package com.chjulian.journal.feature.security.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chjulian.journal.designsystem.i18n.localizedMessage
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import com.chjulian.journal.feature.security.BiometricAuthHelper
import com.chjulian.journal.feature.security.LockError
import com.chjulian.journal.feature.security.LockUiState
import com.chjulian.journal.feature.security.SecurityViewModel
import com.chjulian.journal.resources.R as StringsR
import kotlin.math.roundToInt

@Composable
fun LockScreen(
    onUnlocked: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SecurityViewModel = hiltViewModel(),
    biometricAuthHelper: BiometricAuthHelper = remember { BiometricAuthHelper() },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val biometricAvailable = remember(context, state.biometricEnabled) {
        state.biometricEnabled && biometricAuthHelper.isBiometricAvailable(context)
    }

    LaunchedEffect(viewModel) {
        viewModel.unlockEvents.collect {
            onUnlocked()
        }
    }

    LaunchedEffect(biometricAvailable) {
        if (biometricAvailable && !state.isLockedOut && !state.unlocked) {
            biometricAuthHelper.authenticate(
                context = context,
                onSuccess = viewModel::onBiometricSuccess,
                onError = viewModel::onBiometricError,
            )
        }
    }

    LockScreenContent(
        state = state,
        biometricAvailable = biometricAvailable,
        onDigitPressed = viewModel::onDigitPressed,
        onBackspacePressed = viewModel::onBackspacePressed,
        onSubmitPin = viewModel::submitPin,
        onBiometricClick = {
            biometricAuthHelper.authenticate(
                context = context,
                onSuccess = viewModel::onBiometricSuccess,
                onError = viewModel::onBiometricError,
            )
        },
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LockScreenContent(
    state: LockUiState,
    biometricAvailable: Boolean,
    onDigitPressed: (Char) -> Unit,
    onBackspacePressed: () -> Unit,
    onSubmitPin: () -> Unit,
    onBiometricClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val errorText = when (val error = state.error) {
        is LockError.InvalidPin -> pluralStringResource(
            StringsR.plurals.security_pin_invalid_attempts,
            error.remainingAttempts,
            error.remainingAttempts,
        )
        is LockError.LockedOut -> stringResource(
            StringsR.string.security_lockout_wait,
            error.remainingSeconds,
        )
        is LockError.VerificationFailed -> error.appError.localizedMessage()
        is LockError.BiometricError -> error.message
        null -> null
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(innerPadding)
                .padding(innerPadding)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            LockHeader()

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                PinDotsIndicator(
                    filledCount = state.enteredPin.length,
                    slotCount = state.maxPinLength,
                    isError = errorText != null,
                    shakeTrigger = state.pinShakeTrigger,
                )

                Box(
                    modifier = Modifier.height(36.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (state.isVerifying) {
                        LoadingIndicator(modifier = Modifier.size(32.dp))
                    } else {
                        androidx.compose.animation.AnimatedVisibility(visible = errorText != null) {
                            Text(
                                text = errorText.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ExpressivePinPad(
                    enabled = !state.isVerifying && !state.isLockedOut,
                    canBackspace = state.enteredPin.isNotEmpty(),
                    canConfirm = state.canSubmit,
                    onDigitClick = onDigitPressed,
                    onBackspaceClick = onBackspacePressed,
                    onConfirmClick = onSubmitPin,
                )

                if (biometricAvailable) {
                    TextButton(
                        onClick = onBiometricClick,
                        enabled = !state.isVerifying && !state.isLockedOut,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(text = stringResource(StringsR.string.security_unlock_with_biometrics))
                    }
                } else {
                    Spacer(modifier = Modifier.height(40.dp))
                }
            }
        }
    }
}

@Composable
private fun LockHeader() {
    val brandStyle = LocalJournalFonts.current.topBarBrand
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(28.dp),
            )
        }
        Text(
            text = "Journal",
            style = brandStyle.copy(fontSize = MaterialTheme.typography.displaySmall.fontSize),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(StringsR.string.security_lock_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PinDotsIndicator(
    filledCount: Int,
    slotCount: Int,
    isError: Boolean,
    shakeTrigger: Int,
) {
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            shakeOffset.snapTo(0f)
            shakeOffset.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 360
                    (-18f) at 60
                    18f at 120
                    (-12f) at 180
                    12f at 240
                    (-6f) at 300
                    0f at 360
                },
            )
        }
    }

    val progressDescription = stringResource(
        StringsR.string.security_pin_progress_cd,
        filledCount,
        slotCount,
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
            .semantics {
                contentDescription = progressDescription
            },
    ) {
        repeat(slotCount) { index ->
            val filled = index < filledCount
            val dotSize by animateDpAsState(
                targetValue = if (filled) 16.dp else 12.dp,
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                label = "pinDotSize",
            )
            val dotColor by animateColorAsState(
                targetValue = when {
                    isError && filled -> MaterialTheme.colorScheme.error
                    isError -> MaterialTheme.colorScheme.errorContainer
                    filled -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.surfaceContainerHighest
                },
                label = "pinDotColor",
            )
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(dotColor),
            )
        }
    }
}
