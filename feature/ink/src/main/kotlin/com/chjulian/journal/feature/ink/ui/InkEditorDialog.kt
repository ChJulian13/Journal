package com.chjulian.journal.feature.ink.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chjulian.journal.designsystem.component.ExpressiveConfirmDialog
import com.chjulian.journal.domain.model.InkDrawing
import com.chjulian.journal.feature.ink.InkCanvasViewModel
import com.chjulian.journal.feature.ink.InkPalette
import com.chjulian.journal.feature.ink.InkTool
import com.chjulian.journal.resources.R as StringsR

@Composable
fun InkEditorDialog(
    entryId: String,
    existingDrawing: InkDrawing? = null,
    onSaved: (InkDrawing) -> Unit,
    onDismiss: () -> Unit,
    viewModel: InkCanvasViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val filesDirPath = remember(context) { context.filesDir.absolutePath }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showClearConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(existingDrawing?.id, filesDirPath) {
        viewModel.loadExisting(existingDrawing, filesDirPath)
    }

    val currentBrush = remember(
        uiState.activeTool,
        uiState.selectedColorLong,
        uiState.brushSize,
    ) {
        viewModel.getCurrentBrush()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val view = LocalView.current
        val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
        SideEffect {
            val dialogWindow = (view.parent as? DialogWindowProvider)?.window
            if (dialogWindow != null) {
                WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)
                val controller = WindowCompat.getInsetsController(dialogWindow, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
        }
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                InkEditorTopBar(
                    activeToolLabel = stringResource(uiState.activeTool.labelRes),
                    isSaving = uiState.isSaving,
                    canSave = uiState.strokes.isNotEmpty() && !uiState.isSaving,
                    onClose = onDismiss,
                    onSave = {
                        viewModel.saveDrawing(
                            entryId = entryId,
                            filesDirPath = filesDirPath,
                            onSaved = onSaved,
                        )
                    },
                )

                AnimatedVisibility(visible = uiState.errorMessageRes != null) {
                    InkErrorBanner(
                        message = uiState.errorMessageRes?.let { stringResource(it) }.orEmpty(),
                        onDismiss = viewModel::dismissError,
                    )
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = Color(InkPalette.PAPER_BACKGROUND_ARGB),
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    ),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        InkDrawingSurface(
                            strokes = uiState.strokes,
                            currentBrush = currentBrush,
                            onGetNextBrush = viewModel::getCurrentBrush,
                            onStrokesFinished = viewModel::onStrokesFinished,
                            isEraserMode = uiState.activeTool == InkTool.ERASER,
                            modifier = Modifier.fillMaxSize(),
                            onEraseStart = viewModel::startErase,
                            onErase = viewModel::erase,
                            onEraseEnd = viewModel::endErase,
                            onSizeChanged = viewModel::updateCanvasSize,
                        )
                        androidx.compose.animation.AnimatedVisibility(
                            visible = uiState.strokes.isEmpty(),
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier.align(Alignment.Center),
                        ) {
                            Text(
                                text = stringResource(StringsR.string.ink_canvas_placeholder),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(InkPalette.defaultColorArgb).copy(alpha = 0.35f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp),
                            )
                        }
                    }
                }

                InkToolbarDock(
                    activeTool = uiState.activeTool,
                    selectedColorLong = uiState.selectedColorLong,
                    brushSize = uiState.brushSize,
                    canUndo = uiState.canUndo,
                    canRedo = uiState.canRedo,
                    hasStrokes = uiState.strokes.isNotEmpty(),
                    onSelectTool = viewModel::selectTool,
                    onSelectColor = viewModel::selectColor,
                    onSelectBrushSize = viewModel::selectBrushSize,
                    onUndo = viewModel::undo,
                    onRedo = viewModel::redo,
                    onClearClick = { showClearConfirm = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                )
            }
        }
    }

    if (showClearConfirm) {
        ExpressiveConfirmDialog(
            title = stringResource(StringsR.string.ink_clear_dialog_title),
            message = stringResource(StringsR.string.ink_clear_dialog_message),
            confirmLabel = stringResource(StringsR.string.ink_action_clear),
            isDestructive = true,
            onConfirm = {
                showClearConfirm = false
                viewModel.clearAll()
            },
            onDismiss = { showClearConfirm = false },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun InkEditorTopBar(
    activeToolLabel: String,
    isSaving: Boolean,
    canSave: Boolean,
    onClose: () -> Unit,
    onSave: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(onClick = onClose, enabled = !isSaving) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(StringsR.string.ink_close_cd),
                )
            }
            Text(
                text = stringResource(StringsR.string.ink_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
                Text(
                    text = activeToolLabel,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        Button(
            onClick = onSave,
            enabled = canSave,
            shapes = ButtonDefaults.shapes(),
        ) {
            if (isSaving) {
                LoadingIndicator(
                    modifier = Modifier.size(18.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Text(text = stringResource(StringsR.string.common_save))
            }
        }
    }
}

@Composable
private fun InkErrorBanner(
    message: String,
    onDismiss: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(StringsR.string.common_ok),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
    }
}
