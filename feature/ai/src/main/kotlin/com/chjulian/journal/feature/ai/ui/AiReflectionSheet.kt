package com.chjulian.journal.feature.ai.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chjulian.journal.domain.model.AiGenerationState
import com.chjulian.journal.domain.model.LocalAiModelStatus
import com.chjulian.journal.feature.ai.AiAction
import com.chjulian.journal.feature.ai.AiAssistantViewModel
import com.chjulian.journal.resources.R as StringsR

private val OutputCardShape = RoundedCornerShape(20.dp)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AiReflectionSheet(
    entryText: String,
    onApplyFormatted: (String) -> Unit,
    onInsertReflection: (String) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSettings: (() -> Unit)? = null,
    viewModel: AiAssistantViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    fun dismissAndCancel() {
        viewModel.cancel()
        onDismissRequest()
    }

    ModalBottomSheet(
        onDismissRequest = ::dismissAndCancel,
        sheetState = sheetState,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AiSheetHeader(modelStatus = state.modelStatus)
            val modelStatus = state.modelStatus
            if (modelStatus !is LocalAiModelStatus.Ready) {
                AiModelUnavailableContent(
                    status = modelStatus,
                    onOpenSettings = onOpenSettings?.let { open ->
                        {
                            dismissAndCancel()
                            open()
                        }
                    },
                )
            } else {
                AiReadyContent(
                    selectedAction = state.selectedAction,
                    generationState = state.generationState,
                    onSelectAction = viewModel::selectAction,
                    onGenerate = { viewModel.generate(entryText) },
                    onCancel = viewModel::cancel,
                    onDiscard = viewModel::reset,
                    onApplyOutput = { finalText ->
                        if (state.selectedAction == AiAction.REFLECT) {
                            onInsertReflection(finalText)
                        } else {
                            onApplyFormatted(finalText)
                        }
                        viewModel.reset()
                        onDismissRequest()
                    },
                )
            }
        }
    }
}

@Composable
private fun AiSheetHeader(modelStatus: LocalAiModelStatus) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            Icon(
                imageVector = Icons.Rounded.Psychology,
                contentDescription = null,
                modifier = Modifier
                    .padding(10.dp)
                    .size(24.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(StringsR.string.ai_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            val subtitle = if (modelStatus is LocalAiModelStatus.Ready) {
                stringResource(StringsR.string.ai_sheet_subtitle_offline, modelStatus.modelLabel)
            } else {
                stringResource(StringsR.string.ai_sheet_subtitle_private)
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AiModelUnavailableContent(
    status: LocalAiModelStatus,
    onOpenSettings: (() -> Unit)?,
) {
    Surface(
        shape = OutputCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(StringsR.string.ai_model_unavailable_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            when (status) {
                is LocalAiModelStatus.Downloading -> {
                    val percent = (status.fraction * 100).toInt()
                    Text(
                        text = stringResource(
                            StringsR.string.ai_downloading_model,
                            status.option.displayName,
                            percent,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    LinearWavyProgressIndicator(
                        progress = { status.fraction },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                is LocalAiModelStatus.Error -> {
                    Text(
                        text = status.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                LocalAiModelStatus.NotInstalled,
                is LocalAiModelStatus.Ready,
                -> Unit
            }
            if (onOpenSettings != null) {
                FilledTonalButton(
                    onClick = onOpenSettings,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(18.dp),
                    )
                    Text(text = stringResource(StringsR.string.ai_open_settings))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AiReadyContent(
    selectedAction: AiAction,
    generationState: AiGenerationState,
    onSelectAction: (AiAction) -> Unit,
    onGenerate: () -> Unit,
    onCancel: () -> Unit,
    onDiscard: () -> Unit,
    onApplyOutput: (String) -> Unit,
) {
    val isBusy = generationState is AiGenerationState.LoadingModel ||
        generationState is AiGenerationState.Streaming

    AiActionToggleGroup(
        selectedAction = selectedAction,
        onSelectAction = onSelectAction,
    )
    Text(
        text = stringResource(selectedAction.descriptionRes),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    when (generationState) {
        AiGenerationState.Idle -> {
            Button(
                onClick = onGenerate,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .size(18.dp),
                )
                Text(text = stringResource(StringsR.string.ai_generate))
            }
        }
        is AiGenerationState.LoadingModel -> {
            AiProgressCard(
                label = generationState.message,
                streamingText = null,
                onCancel = onCancel,
            )
        }
        is AiGenerationState.Streaming -> {
            AiProgressCard(
                label = stringResource(StringsR.string.ai_streaming_label),
                streamingText = generationState.partialText,
                onCancel = onCancel,
            )
        }
        is AiGenerationState.Completed -> {
            AiCompletedOutputCard(
                text = generationState.finalText,
                isReflection = selectedAction == AiAction.REFLECT,
                onApply = { onApplyOutput(generationState.finalText) },
                onDiscard = onDiscard,
            )
        }
        is AiGenerationState.Error -> {
            AiErrorOutputCard(
                message = generationState.message,
                enabled = !isBusy,
                onRetry = onGenerate,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AiActionToggleGroup(
    selectedAction: AiAction,
    onSelectAction: (AiAction) -> Unit,
) {
    val actions = AiAction.entries
    val colors = ToggleButtonDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        actions.forEachIndexed { index, action ->
            val shapes = when {
                actions.size == 1 -> ToggleButtonDefaults.shapesFor(ToggleButtonDefaults.MinHeight)
                index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                index == actions.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }
            ToggleButton(
                checked = selectedAction == action,
                onCheckedChange = { onSelectAction(action) },
                shapes = shapes,
                colors = colors,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = stringResource(action.labelRes),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AiProgressCard(
    label: String,
    streamingText: String?,
    onCancel: () -> Unit,
) {
    Surface(
        shape = OutputCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LoadingIndicator(modifier = Modifier.size(24.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onCancel) {
                    Text(text = stringResource(StringsR.string.common_cancel))
                }
            }
            if (!streamingText.isNullOrBlank()) {
                val scrollState = rememberScrollState()
                Text(
                    text = streamingText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp, max = 240.dp)
                        .verticalScroll(scrollState),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AiCompletedOutputCard(
    text: String,
    isReflection: Boolean,
    onApply: () -> Unit,
    onDiscard: () -> Unit,
) {
    Surface(
        shape = OutputCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(
                    if (isReflection) {
                        StringsR.string.ai_output_reflection_title
                    } else {
                        StringsR.string.ai_output_format_title
                    },
                ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp, max = 260.dp)
                    .verticalScroll(rememberScrollState()),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDiscard) {
                    Text(text = stringResource(StringsR.string.ai_discard))
                }
                Button(
                    onClick = onApply,
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(
                        text = stringResource(
                            if (isReflection) {
                                StringsR.string.ai_insert_reflection
                            } else {
                                StringsR.string.ai_apply_format
                            },
                        ),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AiErrorOutputCard(
    message: String,
    enabled: Boolean,
    onRetry: () -> Unit,
) {
    Surface(
        shape = OutputCardShape,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
            }
            Button(
                onClick = onRetry,
                enabled = enabled,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.align(Alignment.End),
            ) {
                Text(text = stringResource(StringsR.string.ai_generate))
            }
        }
    }
}
