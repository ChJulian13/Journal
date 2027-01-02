package com.chjulian.journal.feature.editor.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import com.chjulian.journal.resources.R as StringsR
import kotlinx.coroutines.delay
import java.util.Locale

private const val MAX_AMPLITUDE_REFERENCE = 32_767f
private const val RECORDER_POLL_INTERVAL_MS = 80L
private const val WAVEFORM_BAR_COUNT = 24

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioRecorderSheet(
    onAudioSaved: (filePath: String, durationMs: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val recorder = remember(context) { AudioRecorderHelper(context.applicationContext) }

    var hasRequestedOnce by remember { mutableStateOf(false) }
    var permissionState by remember {
        mutableStateOf(context.resolvePermissionState(Manifest.permission.RECORD_AUDIO, false))
    }
    var isRecording by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var amplitudeSamples by remember { mutableStateOf(List(WAVEFORM_BAR_COUNT) { 0f }) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasRequestedOnce = true
        permissionState = if (granted) {
            PermissionUiState.GRANTED
        } else {
            context.resolvePermissionState(Manifest.permission.RECORD_AUDIO, hasRequestedOnce = true)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionState = context.resolvePermissionState(
                    Manifest.permission.RECORD_AUDIO,
                    hasRequestedOnce = hasRequestedOnce,
                )
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            recorder.cancel()
        }
    }

    LaunchedEffect(isRecording, isPaused) {
        while (isRecording && !isPaused) {
            durationMs = recorder.elapsedDurationMs()
            val sample = (recorder.maxAmplitude() / MAX_AMPLITUDE_REFERENCE).coerceIn(0f, 1f)
            amplitudeSamples = amplitudeSamples.drop(1) + sample
            delay(RECORDER_POLL_INTERVAL_MS)
        }
        if (!isRecording) {
            amplitudeSamples = List(WAVEFORM_BAR_COUNT) { 0f }
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            recorder.cancel()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        when (permissionState) {
            PermissionUiState.RATIONALE,
            PermissionUiState.PERMANENTLY_DENIED,
            -> {
                PermissionRequestBlock(
                    icon = Icons.Rounded.Mic,
                    title = stringResource(StringsR.string.editor_mic_permission_title),
                    rationaleMessage = stringResource(StringsR.string.editor_mic_permission_rationale),
                    deniedMessage = stringResource(StringsR.string.editor_mic_permission_denied),
                    isPermanentlyDenied = permissionState == PermissionUiState.PERMANENTLY_DENIED,
                    onRequestPermission = {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onOpenSettings = context::openAppSettings,
                    onDismiss = onDismiss,
                    modifier = Modifier.padding(bottom = 24.dp),
                )
            }

            PermissionUiState.GRANTED -> {
                RecorderActiveContent(
                    isRecording = isRecording,
                    isPaused = isPaused,
                    durationMs = durationMs,
                    amplitudeSamplesProvider = { amplitudeSamples },
                    errorMessage = errorMessage,
                    onStart = {
                        errorMessage = null
                        if (recorder.start()) {
                            isRecording = true
                            isPaused = false
                            durationMs = 0L
                            amplitudeSamples = List(WAVEFORM_BAR_COUNT) { 0f }
                        } else {
                            errorMessage = context.getString(StringsR.string.editor_recorder_error_start)
                        }
                    },
                    onTogglePause = {
                        if (isPaused) {
                            if (recorder.resume()) isPaused = false
                        } else {
                            if (recorder.pause()) isPaused = true
                        }
                    },
                    onStopAndAttach = {
                        val result = recorder.stop()
                        isRecording = false
                        isPaused = false
                        if (result != null) {
                            onAudioSaved(result.filePath, result.durationMs)
                        } else {
                            errorMessage = context.getString(StringsR.string.editor_recorder_error_save)
                        }
                    },
                    onCancel = {
                        recorder.cancel()
                        onDismiss()
                    },
                )
            }
        }
    }
}

private enum class RecorderStatus {
    IDLE,
    RECORDING,
    PAUSED,
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RecorderActiveContent(
    isRecording: Boolean,
    isPaused: Boolean,
    durationMs: Long,
    amplitudeSamplesProvider: () -> List<Float>,
    errorMessage: String?,
    onStart: () -> Unit,
    onTogglePause: () -> Unit,
    onStopAndAttach: () -> Unit,
    onCancel: () -> Unit,
) {
    val fonts = LocalJournalFonts.current
    val motionScheme = MaterialTheme.motionScheme
    val status = when {
        !isRecording -> RecorderStatus.IDLE
        isPaused -> RecorderStatus.PAUSED
        else -> RecorderStatus.RECORDING
    }
    val timerColor by animateColorAsState(
        targetValue = if (status == RecorderStatus.RECORDING) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "recorder_timer_color",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedContent(
            targetState = status,
            transitionSpec = {
                fadeIn(motionScheme.defaultEffectsSpec()) togetherWith
                    fadeOut(motionScheme.defaultEffectsSpec())
            },
            label = "recorder_status_header",
        ) { currentStatus ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (currentStatus == RecorderStatus.RECORDING) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
                Text(
                    text = when (currentStatus) {
                        RecorderStatus.IDLE -> stringResource(StringsR.string.editor_recorder_status_idle)
                        RecorderStatus.PAUSED -> stringResource(StringsR.string.editor_recorder_status_paused)
                        RecorderStatus.RECORDING -> stringResource(StringsR.string.editor_recorder_status_recording)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = formatTimer(durationMs),
            style = fonts.heroMetric.copy(fontFeatureSettings = "tnum"),
            color = timerColor,
        )
        Spacer(modifier = Modifier.height(20.dp))
        AmplitudeMeterBar(
            samplesProvider = amplitudeSamplesProvider,
            isActive = status == RecorderStatus.RECORDING,
        )
        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Spacer(modifier = Modifier.height(28.dp))
        RecorderControlsRow(
            isRecording = isRecording,
            isPaused = isPaused,
            onStart = onStart,
            onTogglePause = onTogglePause,
            onStopAndAttach = onStopAndAttach,
            onCancel = onCancel,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AmplitudeMeterBar(
    samplesProvider: () -> List<Float>,
    isActive: Boolean,
) {
    val samples = samplesProvider()
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val activeColor by animateColorAsState(
        targetValue = if (isActive) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "amplitude_bar_color",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(trackColor)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.GraphicEq,
            contentDescription = null,
            tint = activeColor,
            modifier = Modifier.size(20.dp),
        )
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            samples.forEachIndexed { index, rawLevel ->
                val targetFraction = if (isActive) {
                    (rawLevel * 1.15f).coerceIn(0.14f, 1f)
                } else {
                    (rawLevel * 0.65f).coerceIn(0.14f, 0.72f)
                }
                val animatedFraction by animateFloatAsState(
                    targetValue = targetFraction,
                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                    label = "wave_bar_$index",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height((28.dp * animatedFraction).coerceAtLeast(4.dp))
                        .clip(CircleShape)
                        .background(
                            if (rawLevel > 0.02f) {
                                activeColor
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                            },
                        ),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RecorderControlsRow(
    isRecording: Boolean,
    isPaused: Boolean,
    onStart: () -> Unit,
    onTogglePause: () -> Unit,
    onStopAndAttach: () -> Unit,
    onCancel: () -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    val colorScheme = MaterialTheme.colorScheme
    val closeRecorderCd = stringResource(StringsR.string.editor_recorder_close_cd)
    val recordLabel = stringResource(StringsR.string.editor_recorder_record)
    val discardRecordingCd = stringResource(StringsR.string.editor_recorder_discard_cd)
    val attachLabel = stringResource(StringsR.string.editor_recorder_attach)
    val pauseResumeCd = if (isPaused) {
        stringResource(StringsR.string.editor_recorder_resume_cd)
    } else {
        stringResource(StringsR.string.editor_recorder_pause_cd)
    }

    AnimatedContent(
        targetState = isRecording,
        transitionSpec = {
            fadeIn(motionScheme.defaultEffectsSpec()) togetherWith
                fadeOut(motionScheme.defaultEffectsSpec())
        },
        label = "recorder_controls_transition",
        modifier = Modifier.fillMaxWidth(),
    ) { recording ->
        if (!recording) {
            val interactionSources = remember { List(2) { MutableInteractionSource() } }
            ButtonGroup(
                overflowIndicator = { state ->
                    ButtonGroupDefaults.OverflowIndicator(
                        state,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(),
                        modifier = Modifier.size(width = 60.dp, height = 72.dp),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                customItem(
                    buttonGroupContent = {
                        FilledTonalIconButton(
                            onClick = onCancel,
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = colorScheme.secondaryContainer,
                                contentColor = colorScheme.onSecondaryContainer,
                            ),
                            interactionSource = interactionSources[0],
                            modifier = Modifier
                                .size(width = 60.dp, height = 72.dp)
                                .animateWidth(interactionSources[0])
                                .semantics { contentDescription = closeRecorderCd },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    },
                    menuContent = { state ->
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(imageVector = Icons.Rounded.Close, contentDescription = null)
                            },
                            text = { Text(closeRecorderCd) },
                            onClick = {
                                state.dismiss()
                                onCancel()
                            },
                        )
                    },
                )

                customItem(
                    buttonGroupContent = {
                        Button(
                            onClick = onStart,
                            shapes = ButtonDefaults.shapes(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colorScheme.primary,
                                contentColor = colorScheme.onPrimary,
                            ),
                            contentPadding = PaddingValues(start = 24.dp, top = 0.dp, end = 24.dp, bottom = 0.dp),
                            interactionSource = interactionSources[1],
                            modifier = Modifier
                                .weight(1f)
                                .height(72.dp)
                                .animateWidth(interactionSources[1]),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = recordLabel,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                            )
                        }
                    },
                    menuContent = { state ->
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(imageVector = Icons.Rounded.Mic, contentDescription = null)
                            },
                            text = { Text(recordLabel) },
                            onClick = {
                                state.dismiss()
                                onStart()
                            },
                        )
                    },
                )
            }
        } else {
            val interactionSources = remember { List(3) { MutableInteractionSource() } }
            val centerCornerRadius by animateDpAsState(
                targetValue = if (isPaused) 36.dp else 24.dp,
                animationSpec = motionScheme.fastSpatialSpec(),
                label = "recorder_attach_corner",
            )
            ButtonGroup(
                overflowIndicator = { state ->
                    ButtonGroupDefaults.OverflowIndicator(
                        state,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(),
                        modifier = Modifier.size(width = 60.dp, height = 72.dp),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                customItem(
                    buttonGroupContent = {
                        FilledTonalIconButton(
                            onClick = onCancel,
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = colorScheme.tertiaryContainer,
                                contentColor = colorScheme.onTertiaryContainer,
                            ),
                            interactionSource = interactionSources[0],
                            modifier = Modifier
                                .size(width = 60.dp, height = 72.dp)
                                .animateWidth(interactionSources[0])
                                .semantics { contentDescription = discardRecordingCd },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    },
                    menuContent = { state ->
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(imageVector = Icons.Rounded.Close, contentDescription = null)
                            },
                            text = { Text(discardRecordingCd) },
                            onClick = {
                                state.dismiss()
                                onCancel()
                            },
                        )
                    },
                )

                customItem(
                    buttonGroupContent = {
                        Button(
                            onClick = onStopAndAttach,
                            shapes = ButtonDefaults.shapes(
                                shape = RoundedCornerShape(centerCornerRadius),
                            ),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colorScheme.primary,
                                contentColor = colorScheme.onPrimary,
                            ),
                            contentPadding = PaddingValues(start = 20.dp, top = 0.dp, end = 20.dp, bottom = 0.dp),
                            interactionSource = interactionSources[1],
                            modifier = Modifier
                                .weight(1f)
                                .height(72.dp)
                                .animateWidth(interactionSources[1]),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = attachLabel,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                            )
                        }
                    },
                    menuContent = { state ->
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(imageVector = Icons.Rounded.Stop, contentDescription = null)
                            },
                            text = { Text(attachLabel) },
                            onClick = {
                                state.dismiss()
                                onStopAndAttach()
                            },
                        )
                    },
                )

                customItem(
                    buttonGroupContent = {
                        FilledTonalIconToggleButton(
                            checked = isPaused,
                            onCheckedChange = { onTogglePause() },
                            shapes = IconButtonDefaults.toggleableShapes(
                                checkedShape = RoundedCornerShape(22.dp),
                            ),
                            colors = IconButtonDefaults.filledTonalIconToggleButtonColors(
                                containerColor = colorScheme.secondaryContainer,
                                contentColor = colorScheme.onSecondaryContainer,
                                checkedContainerColor = colorScheme.primaryContainer,
                                checkedContentColor = colorScheme.onPrimaryContainer,
                            ),
                            interactionSource = interactionSources[2],
                            modifier = Modifier
                                .size(width = 60.dp, height = 72.dp)
                                .animateWidth(interactionSources[2])
                                .semantics {
                                    contentDescription = pauseResumeCd
                                },
                        ) {
                            AnimatedContent(
                                targetState = isPaused,
                                transitionSpec = {
                                    fadeIn(motionScheme.fastEffectsSpec()) togetherWith
                                        fadeOut(motionScheme.fastEffectsSpec())
                                },
                                label = "pause_resume_icon",
                            ) { paused ->
                                Icon(
                                    imageVector = if (paused) {
                                        Icons.Rounded.PlayArrow
                                    } else {
                                        Icons.Rounded.Pause
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                    },
                    menuContent = { state ->
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isPaused) {
                                        Icons.Rounded.PlayArrow
                                    } else {
                                        Icons.Rounded.Pause
                                    },
                                    contentDescription = null,
                                )
                            },
                            text = {
                                Text(pauseResumeCd)
                            },
                            onClick = {
                                state.dismiss()
                                onTogglePause()
                            },
                        )
                    },
                )
            }
        }
    }
}

private fun formatTimer(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}
