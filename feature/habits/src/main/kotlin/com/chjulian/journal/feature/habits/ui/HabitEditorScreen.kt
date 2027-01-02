package com.chjulian.journal.feature.habits.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chjulian.journal.designsystem.component.ExpressiveConfirmDialog
import com.chjulian.journal.designsystem.component.ExpressiveLoadingState
import com.chjulian.journal.designsystem.component.ExpressiveTopBarBackButton
import com.chjulian.journal.designsystem.component.ProgressiveTopBarScrim
import com.chjulian.journal.designsystem.component.progressiveTopBlur
import com.chjulian.journal.designsystem.component.topScrollProgress
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import com.chjulian.journal.domain.model.HabitDirection
import com.chjulian.journal.domain.model.HabitType
import com.chjulian.journal.feature.habits.HabitEditorViewModel
import com.chjulian.journal.resources.R as StringsR

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HabitEditorScreen(
    habitId: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HabitEditorViewModel = hiltViewModel(),
) {
    LaunchedEffect(habitId) {
        viewModel.bindHabit(habitId)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState = rememberScrollState()
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    var showDiscardDialog by remember { mutableStateOf(false) }

    val resolvedStatusMessage = state.statusMessageRes?.let { stringResource(it) } ?: state.statusMessage
    LaunchedEffect(resolvedStatusMessage) {
        val message = resolvedStatusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearStatusMessage()
    }

    LaunchedEffect(state.savedSuccessfully) {
        if (state.savedSuccessfully) {
            onBack()
        }
    }

    val handleBack = {
        if (state.hasUnsavedChanges && !state.isSaving) {
            showDiscardDialog = true
        } else {
            onBack()
        }
    }

    BackHandler(enabled = state.hasUnsavedChanges && !state.isSaving) {
        showDiscardDialog = true
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            if (state.isEditMode) {
                                StringsR.string.habits_editor_title_edit
                            } else {
                                StringsR.string.habits_editor_title_new
                            },
                        ),
                        style = LocalJournalFonts.current.topBarBrand,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                },
                navigationIcon = {
                    ExpressiveTopBarBackButton(onClick = handleBack)
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                ),
            )
        },
        bottomBar = {
            if (!state.isLoading) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Button(
                                onClick = viewModel::save,
                                enabled = state.canSave && !state.isSaving,
                                shapes = ButtonDefaults.shapes(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                            ) {
                                if (state.isSaving) {
                                    LoadingIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(StringsR.string.common_save),
                                    style = MaterialTheme.typography.titleSmall,
                                )
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        val topBlurZone = innerPadding.calculateTopPadding()

        Box(modifier = Modifier.fillMaxSize()) {
            if (state.isLoading) {
                ExpressiveLoadingState(
                    message = stringResource(StringsR.string.habits_loading),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .consumeWindowInsets(innerPadding)
                        .progressiveTopBlur(
                            blurZoneHeight = topBlurZone,
                            scrollProgress = { scrollState.topScrollProgress() },
                        )
                        .verticalScroll(scrollState)
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = innerPadding.calculateTopPadding() + 8.dp,
                            bottom = innerPadding.calculateBottomPadding() + 24.dp,
                        ),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    HabitLivePreview(
                        name = state.name,
                        direction = state.direction,
                        type = state.type,
                        targetCount = state.parsedTargetCount,
                        unit = state.unit,
                        scheduledDays = state.scheduledDays,
                        reminderSchedule = state.reminderSchedule,
                        shapeToken = state.shapeToken,
                        colorSeedArgb = state.colorSeedArgb,
                        iconKey = state.iconKey,
                        isDark = isDark,
                    )

                    HabitEditorSectionCard(
                        title = stringResource(StringsR.string.habits_editor_section_basics),
                    ) {
                        HabitTextFields(
                            name = state.name,
                            description = state.description,
                            onNameChange = viewModel::updateName,
                            onDescriptionChange = viewModel::updateDescription,
                        )
                        HabitDirectionSelector(
                            selectedDirection = state.direction,
                            onSelectDirection = viewModel::updateDirection,
                        )
                        HabitTypeSelector(
                            selectedType = state.type,
                            onSelectType = viewModel::updateType,
                        )
                        AnimatedVisibility(visible = state.type == HabitType.QUANTITATIVE) {
                            QuantitativeGoalFields(
                                isQuit = state.direction == HabitDirection.QUIT,
                                targetText = state.targetText,
                                unit = state.unit,
                                onTargetTextChange = viewModel::updateTargetText,
                                onStepDown = { viewModel.stepTarget(-1) },
                                onStepUp = { viewModel.stepTarget(1) },
                                onUnitChange = viewModel::updateUnit,
                            )
                        }
                    }

                    HabitEditorSectionCard(
                        title = stringResource(StringsR.string.habits_editor_section_schedule),
                    ) {
                        ScheduledDaysPicker(
                            selectedDays = state.scheduledDays,
                            onToggleDay = viewModel::toggleScheduledDay,
                        )
                        HabitReminderSection(
                            scheduledDays = state.scheduledDays,
                            reminderSchedule = state.reminderSchedule,
                            onSetEnabled = viewModel::setReminderEnabled,
                            onSetDefaultTime = viewModel::setDefaultReminderTime,
                            onSetPerDayCustomized = viewModel::setPerDayCustomized,
                            onSetDayTime = viewModel::setDayReminderTime,
                            onToggleDayMuted = viewModel::toggleDayReminderMuted,
                        )
                    }

                    HabitEditorSectionCard(
                        title = stringResource(StringsR.string.habits_editor_section_appearance),
                    ) {
                        HabitIconPickerRow(
                            selectedIcon = state.iconKey,
                            onSelectIcon = viewModel::updateIconKey,
                        )
                        HabitShapePickerRow(
                            selectedShape = state.shapeToken,
                            onSelectShape = viewModel::updateShape,
                        )
                        HabitColorPickerRow(
                            selectedColorSeed = state.colorSeedArgb,
                            isDark = isDark,
                            onSelectColor = viewModel::updateColorSeed,
                        )
                    }
                }
            }

            ProgressiveTopBarScrim(
                scrimHeight = topBlurZone,
                scrollProgress = { scrollState.topScrollProgress() },
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }

    if (showDiscardDialog) {
        ExpressiveConfirmDialog(
            title = stringResource(StringsR.string.habits_editor_discard_title),
            message = stringResource(StringsR.string.habits_editor_discard_message),
            confirmLabel = stringResource(StringsR.string.habits_editor_discard_confirm),
            isDestructive = true,
            onConfirm = {
                showDiscardDialog = false
                onBack()
            },
            onDismiss = { showDiscardDialog = false },
        )
    }
}
