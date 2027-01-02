package com.chjulian.journal.feature.settings.ui

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chjulian.journal.designsystem.component.ExpressiveEmptyState
import com.chjulian.journal.designsystem.component.ExpressiveTopBarBackButton
import com.chjulian.journal.designsystem.component.ProgressiveTopBarScrim
import com.chjulian.journal.designsystem.component.progressiveTopBlur
import com.chjulian.journal.designsystem.component.topScrollProgress
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import com.chjulian.journal.domain.model.AppLanguage
import com.chjulian.journal.feature.settings.SettingsUiState
import com.chjulian.journal.feature.settings.SettingsViewModel
import com.chjulian.journal.feature.settings.navigation.SettingsCategory
import com.chjulian.journal.resources.R as StringsR

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsDetailScreen(
    category: SettingsCategory,
    onBack: () -> Unit,
    onOpenTrash: () -> Unit,
    modifier: Modifier = Modifier,
    showBackButton: Boolean = true,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val statusText = state.statusMessage?.resolve()
    LaunchedEffect(statusText) {
        val message = statusText ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearStatusMessage()
    }

    if (category == SettingsCategory.PRIVACY_SECURITY && state.showPinSetupDialog) {
        PinSetupDialog(
            externalError = state.pinError,
            onConfirm = viewModel::onPinConfigured,
            onDismiss = viewModel::dismissPinSetupDialog,
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = category.localizedTitle(),
                        style = LocalJournalFonts.current.topBarBrand,
                    )
                },
                navigationIcon = {
                    if (showBackButton) {
                        ExpressiveTopBarBackButton(onClick = onBack)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                ),
            )
        },
    ) { innerPadding ->
        val scrollState = rememberScrollState()
        val topBlurZone = innerPadding.calculateTopPadding()

        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(innerPadding)
                    .progressiveTopBlur(
                        blurZoneHeight = topBlurZone,
                        scrollProgress = { scrollState.topScrollProgress() },
                    )
                    .verticalScroll(scrollState)
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                SettingsCategoryContent(
                    category = category,
                    state = state,
                    viewModel = viewModel,
                    onOpenTrash = onOpenTrash,
                )
            }

            ProgressiveTopBarScrim(
                scrimHeight = topBlurZone,
                scrollProgress = { scrollState.topScrollProgress() },
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}

@Composable
private fun SettingsCategoryContent(
    category: SettingsCategory,
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    onOpenTrash: () -> Unit,
) {
    when (category) {
        SettingsCategory.APPEARANCE -> AppearanceSettingsSection(
            themeMode = state.preferences.themeMode,
            colorScheme = state.preferences.colorScheme,
            pureBlackDark = state.preferences.pureBlackDark,
            appFontFamily = state.preferences.appFontFamily,
            appLanguage = AppLanguage.fromTag(state.preferences.appLanguageTag),
            entriesLayoutMode = state.preferences.entriesLayoutMode,
            mediaLayoutMode = state.preferences.mediaLayoutMode,
            startDestination = state.preferences.startDestination,
            onThemeModeChange = viewModel::setThemeMode,
            onColorSchemeChange = viewModel::setColorScheme,
            onPureBlackDarkChange = viewModel::setPureBlackDark,
            onAppFontFamilyChange = viewModel::setAppFontFamily,
            onAppLanguageChange = { language ->
                viewModel.setAppLanguage(language)
                val locales = language.languageTag?.let { LocaleListCompat.forLanguageTags(it) }
                    ?: LocaleListCompat.getEmptyLocaleList()
                AppCompatDelegate.setApplicationLocales(locales)
            },
            onEntriesLayoutModeChange = viewModel::setEntriesLayoutMode,
            onMediaLayoutModeChange = viewModel::setMediaLayoutMode,
            onStartDestinationChange = viewModel::setStartDestination,
        )

        SettingsCategory.REMINDERS -> ReminderSettingsSection(
            config = state.reminderConfig,
            onToggleSlot = viewModel::toggleReminderSlot,
            onUpdateTime = viewModel::updateReminderTime,
            onToggleDay = viewModel::toggleReminderDay,
            onSkipIfWrittenChange = viewModel::setSkipIfWrittenToday,
        )

        SettingsCategory.PRIVACY_SECURITY -> PrivacySecuritySettingsSection(
            config = state.securityConfig,
            onRequestSetupPin = viewModel::openPinSetupDialog,
            onDisableAppLock = viewModel::disableAppLock,
            onBiometricToggle = viewModel::setBiometricEnabled,
            onAutoLockTimeoutChange = viewModel::setAutoLockTimeout,
            onFlagSecureToggle = viewModel::setFlagSecureEnabled,
        )

        SettingsCategory.DATA_EXPORT -> DataExportSettingsSection(
            saveCapturedPhotosToGallery = state.preferences.saveCapturedPhotosToGallery,
            onSaveCapturedPhotosToGalleryChange = viewModel::setSaveCapturedPhotosToGallery,
            includeMedia = state.includeMediaInExport,
            includeTrash = state.includeTrashInExport,
            exportProgress = state.exportProgress,
            isImportingZip = state.isImportingZip,
            onIncludeMediaChange = viewModel::setIncludeMediaInExport,
            onIncludeTrashChange = viewModel::setIncludeTrashInExport,
            onStartExport = viewModel::startExport,
            onCancelExport = viewModel::cancelExport,
            onImportZip = viewModel::importZip,
            onOpenTrash = onOpenTrash,
        )

        SettingsCategory.CLOUD_BACKUP -> if (state.cloudBackupEnabled) {
            CloudBackupSettingsSection(
                config = state.cloudBackupConfig,
                state = state.cloudBackupState,
                stateMessage = state.cloudBackupMessage?.resolve(),
                securityConfig = state.securityConfig,
                sensitivePinError = state.sensitivePinError?.resolve(),
                isVerifyingSensitivePin = state.isVerifyingSensitivePin,
                onBackup = viewModel::backupToDrive,
                onBackupWithSavedPassphrase = viewModel::backupToDriveWithSavedPassphrase,
                onRestore = viewModel::restoreFromDrive,
                onDeleteBackup = viewModel::deleteCloudBackup,
                onVerifySensitivePin = viewModel::verifySensitivePin,
                onClearSensitivePinError = viewModel::clearSensitivePinError,
                onFrequencyChange = viewModel::setCloudBackupFrequency,
                onWifiOnlyChange = viewModel::setCloudBackupWifiOnly,
                onDismissState = viewModel::clearCloudBackupState,
            )
        } else {
            ExpressiveEmptyState(
                icon = Icons.Rounded.Archive,
                title = stringResource(StringsR.string.backup_unavailable_title),
                body = stringResource(StringsR.string.backup_unavailable_body),
            )
        }

        SettingsCategory.LOCAL_AI -> LocalAiSettingsSection(
            status = state.localAiStatus,
            onDownloadModel = viewModel::downloadAiModel,
            onCancelDownload = viewModel::cancelAiDownload,
            onImportLocalModel = viewModel::importLocalAiModel,
            onDeleteModel = viewModel::deleteAiModel,
        )

        SettingsCategory.APP_UPDATES -> AppUpdatesSettingsSection(
            currentVersionName = state.appVersionName,
            status = state.appUpdateStatus,
            preferences = state.appUpdatePreferences,
            onCheckForUpdates = viewModel::checkForUpdates,
            onDownloadUpdate = viewModel::downloadAvailableUpdate,
            onCancelDownload = viewModel::cancelUpdateDownload,
            onAutoCheckChange = viewModel::setAutoCheckUpdates,
        )
    }
}

@Composable
fun SettingsDetailPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center,
    ) {
        ExpressiveEmptyState(
            icon = Icons.Rounded.Settings,
            title = stringResource(StringsR.string.settings_title),
            body = stringResource(StringsR.string.settings_placeholder_body),
        )
    }
}

@Composable
internal fun SettingsCategory.displayTitle(): String = localizedTitle()
