package com.chjulian.journal.feature.settings.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.chjulian.journal.designsystem.component.ExpressiveTopBarBackButton
import com.chjulian.journal.domain.model.AppColorScheme
import com.chjulian.journal.domain.model.AppStartDestination
import com.chjulian.journal.domain.model.AppThemeMode
import com.chjulian.journal.domain.model.EntriesLayoutMode
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.domain.model.UserGoal
import com.chjulian.journal.feature.settings.OnboardingUiState
import com.chjulian.journal.feature.settings.OnboardingViewModel
import com.chjulian.journal.resources.R as StringsR
import java.io.File

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val avatarPhotoPath = remember(context.filesDir, state.avatarPhotoRelativePath) {
        resolveOnboardingAvatarPath(context.filesDir, state.avatarPhotoRelativePath)
    }

    LaunchedEffect(state.completed) {
        if (state.completed) onFinished()
    }

    LaunchedEffect(state.statusMessage) {
        val message = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearStatusMessage()
    }

    val navigationState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
    NavigationBackHandler(
        state = navigationState,
        isBackEnabled = state.step > 0 && !state.isBackingUpToDrive,
        onBackCompleted = viewModel::previousStep,
    )

    if (state.showPinSetupDialog) {
        PinSetupDialog(
            externalError = state.pinError,
            onConfirm = viewModel::onPinConfigured,
            onDismiss = viewModel::dismissPinSetupDialog,
        )
    }

    if (state.showRestoreSheet) {
        OnboardingRestoreBackupSheet(
            cloudBackupEnabled = state.cloudBackupEnabled,
            isRestoring = state.isRestoringBackup,
            progressMessage = state.restoreProgressMessage?.resolve(),
            successSummary = state.restoreSuccessSummary,
            errorMessage = state.restoreErrorMessage,
            onRestoreFromDrive = viewModel::restoreFromDrive,
            onImportLocalBackup = viewModel::importLocalBackup,
            onClearError = viewModel::clearRestoreError,
            onEnterJournal = viewModel::completeAfterRestore,
            onDismiss = viewModel::dismissRestoreSheet,
        )
    }

    OnboardingScreenContent(
        state = state,
        avatarPhotoPath = avatarPhotoPath,
        snackbarHostState = snackbarHostState,
        onNextStep = viewModel::nextStep,
        onPreviousStep = viewModel::previousStep,
        onSkip = viewModel::skipOnboarding,
        onOpenRestoreBackup = viewModel::openRestoreSheet,
        onDisplayNameChange = viewModel::updateDisplayName,
        onSelectAvatarShape = viewModel::selectAvatarShape,
        onImportAvatarPhoto = viewModel::importAvatarPhoto,
        onClearAvatarPhoto = viewModel::clearAvatarPhoto,
        onThemeModeChange = viewModel::setThemeMode,
        onColorSchemeChange = viewModel::setColorScheme,
        onPureBlackDarkChange = viewModel::setPureBlackDark,
        onEntriesLayoutModeChange = viewModel::setEntriesLayoutMode,
        onStartDestinationChange = viewModel::setStartDestination,
        onToggleGoal = viewModel::toggleGoal,
        onWeeklyGoalDaysChange = viewModel::setWeeklyGoalDays,
        onSelectReminderSlot = viewModel::selectReminderSlot,
        onAppLockChange = viewModel::setEnableAppLock,
        onBiometricChange = viewModel::setBiometricEnabled,
        onFlagSecureChange = viewModel::setEnableFlagSecure,
        onAutoBackupWifiChange = viewModel::setEnableAutoBackupWifi,
        onBackupToDrive = viewModel::backupToDrive,
        onClearCloudBackupError = viewModel::clearCloudBackupError,
        onFinish = viewModel::finishOnboarding,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OnboardingScreenContent(
    state: OnboardingUiState,
    avatarPhotoPath: String?,
    snackbarHostState: SnackbarHostState,
    onNextStep: () -> Unit,
    onPreviousStep: () -> Unit,
    onSkip: () -> Unit,
    onOpenRestoreBackup: () -> Unit,
    onDisplayNameChange: (String) -> Unit,
    onSelectAvatarShape: (ProfileAvatarShape) -> Unit,
    onImportAvatarPhoto: (String) -> Unit,
    onClearAvatarPhoto: () -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onColorSchemeChange: (AppColorScheme) -> Unit,
    onPureBlackDarkChange: (Boolean) -> Unit,
    onEntriesLayoutModeChange: (EntriesLayoutMode) -> Unit,
    onStartDestinationChange: (AppStartDestination) -> Unit,
    onToggleGoal: (UserGoal) -> Unit,
    onWeeklyGoalDaysChange: (Int) -> Unit,
    onSelectReminderSlot: (String?) -> Unit,
    onAppLockChange: (Boolean) -> Unit,
    onBiometricChange: (Boolean) -> Unit,
    onFlagSecureChange: (Boolean) -> Unit,
    onAutoBackupWifiChange: (Boolean) -> Unit,
    onBackupToDrive: (accessToken: String, passphrase: String) -> Unit,
    onClearCloudBackupError: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        OnboardingGeometricBackdrop(
            step = state.step,
            modifier = Modifier.fillMaxSize(),
        )

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(innerPadding)
                    .padding(innerPadding)
                    .imePadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (state.step > 0) {
                    OnboardingStepProgressBar(
                        currentStep = state.step,
                        totalSteps = OnboardingViewModel.TOTAL_STEPS,
                        onSkip = { if (!state.isBackingUpToDrive) onSkip() },
                        modifier = Modifier.widthIn(max = 560.dp),
                    )
                }

                AnimatedContent(
                    targetState = state.step,
                    transitionSpec = {
                        val forward = targetState > initialState
                        val slideIn = slideInHorizontally(spatialSpec) { width ->
                            if (forward) width / 3 else -width / 3
                        } + fadeIn(effectsSpec)
                        val slideOut = slideOutHorizontally(spatialSpec) { width ->
                            if (forward) -width / 3 else width / 3
                        } + fadeOut(effectsSpec)
                        slideIn togetherWith slideOut
                    },
                    label = "onboarding_step_content",
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 560.dp)
                        .fillMaxWidth(),
                ) { currentStep ->
                    if (currentStep == 0) {
                        WelcomeIntroStep(
                            cloudBackupEnabled = state.cloudBackupEnabled,
                            onOpenRestoreBackup = onOpenRestoreBackup,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                        ) {
                            when (currentStep) {
                                1 -> IdentityProfileStep(
                                    displayName = state.displayName,
                                    avatarMode = state.avatarMode,
                                    avatarShape = state.avatarShape,
                                    avatarPhotoPath = avatarPhotoPath,
                                    isImportingAvatar = state.isImportingAvatar,
                                    onDisplayNameChange = onDisplayNameChange,
                                    onSelectShape = onSelectAvatarShape,
                                    onImportPhoto = onImportAvatarPhoto,
                                    onClearPhoto = onClearAvatarPhoto,
                                )

                                2 -> AppearanceThemeStep(
                                    displayName = state.displayName,
                                    themeMode = state.themeMode,
                                    colorScheme = state.colorScheme,
                                    pureBlackDark = state.pureBlackDark,
                                    entriesLayoutMode = state.entriesLayoutMode,
                                    onThemeModeChange = onThemeModeChange,
                                    onColorSchemeChange = onColorSchemeChange,
                                    onPureBlackDarkChange = onPureBlackDarkChange,
                                    onEntriesLayoutModeChange = onEntriesLayoutModeChange,
                                )

                                3 -> IntentionsRhythmStep(
                                    selectedGoals = state.selectedGoals,
                                    weeklyGoalDays = state.weeklyGoalDays,
                                    selectedReminderSlotId = state.selectedReminderSlotId,
                                    startDestination = state.startDestination,
                                    onToggleGoal = onToggleGoal,
                                    onWeeklyGoalDaysChange = onWeeklyGoalDaysChange,
                                    onSelectReminderSlot = onSelectReminderSlot,
                                    onStartDestinationChange = onStartDestinationChange,
                                )

                                else -> PrivacyProtectionStep(
                                    cloudBackupEnabled = state.cloudBackupEnabled,
                                    enableAppLock = state.enableAppLock,
                                    biometricEnabled = state.biometricEnabled,
                                    enableFlagSecure = state.enableFlagSecure,
                                    enableAutoBackupWifi = state.enableAutoBackupWifi,
                                    isCloudBackupConnected = state.cloudBackupConfig.connected,
                                    isBackingUpToDrive = state.isBackingUpToDrive,
                                    cloudBackupError = state.cloudBackupError,
                                    onAppLockChange = onAppLockChange,
                                    onBiometricChange = onBiometricChange,
                                    onFlagSecureChange = onFlagSecureChange,
                                    onAutoBackupWifiChange = onAutoBackupWifiChange,
                                    onBackupToDrive = onBackupToDrive,
                                    onClearCloudBackupError = onClearCloudBackupError,
                                )
                            }
                        }
                    }
                }

                OnboardingFooterBar(
                    step = state.step,
                    isCompleting = state.isCompleting,
                    isBackingUpToDrive = state.isBackingUpToDrive,
                    onSkip = onSkip,
                    onPreviousStep = onPreviousStep,
                    onNextStep = onNextStep,
                    onFinish = onFinish,
                    modifier = Modifier.widthIn(max = 560.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OnboardingFooterBar(
    step: Int,
    isCompleting: Boolean,
    isBackingUpToDrive: Boolean,
    onSkip: () -> Unit,
    onPreviousStep: () -> Unit,
    onNextStep: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isFirstStep = step == 0
    val isLastStep = step >= OnboardingViewModel.LAST_STEP
    val isBusy = isCompleting || isBackingUpToDrive

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = if (isFirstStep) 16.dp else 12.dp, end = 24.dp, top = 12.dp, bottom = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isFirstStep) {
            TextButton(
                onClick = onSkip,
                enabled = !isBusy,
            ) {
                Text(text = stringResource(StringsR.string.onboarding_skip))
            }
        } else {
            ExpressiveTopBarBackButton(
                onClick = { if (!isBusy) onPreviousStep() },
                modifier = Modifier.alpha(if (isBusy) 0.38f else 1f),
            )
        }

        Button(
            shapes = ButtonDefaults.shapes(),
            enabled = !isBusy,
            contentPadding = PaddingValues(start = 24.dp, top = 12.dp, end = 24.dp, bottom = 12.dp),
            onClick = { if (isLastStep) onFinish() else onNextStep() },
            modifier = Modifier.animateContentSize(MaterialTheme.motionScheme.fastSpatialSpec()),
        ) {
            if (isCompleting) {
                LoadingIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(modifier = Modifier.size(8.dp))
            }
            Text(
                text = stringResource(
                    when {
                        isFirstStep -> StringsR.string.onboarding_start
                        isLastStep -> StringsR.string.onboarding_finish
                        else -> StringsR.string.onboarding_continue
                    },
                ),
                maxLines = 1,
            )
        }
    }
}

private fun resolveOnboardingAvatarPath(filesDir: File, relativePath: String?): String? {
    if (relativePath.isNullOrBlank()) return null
    val candidate = File(relativePath)
    return if (candidate.isAbsolute) {
        candidate.absolutePath
    } else {
        File(filesDir, "media/$relativePath").absolutePath
    }
}
