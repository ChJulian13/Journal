package com.chjulian.journal.feature.settings

import com.chjulian.journal.core.config.JournalFeatureFlags
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.domain.model.AppColorScheme
import com.chjulian.journal.domain.model.AppFontFamily
import com.chjulian.journal.domain.model.AppLanguage
import com.chjulian.journal.domain.model.AppReleaseInfo
import com.chjulian.journal.domain.model.AppStartDestination
import com.chjulian.journal.domain.model.AppThemeMode
import com.chjulian.journal.domain.model.AppUpdatePreferences
import com.chjulian.journal.domain.model.AppUpdateStatus
import com.chjulian.journal.domain.model.BackupImportSummary
import com.chjulian.journal.domain.model.CloudBackupConfig
import com.chjulian.journal.domain.model.CloudBackupFrequency
import com.chjulian.journal.domain.model.CloudBackupState
import com.chjulian.journal.domain.model.EntriesLayoutMode
import com.chjulian.journal.domain.model.ExportOptions
import com.chjulian.journal.domain.model.ExportProgress
import com.chjulian.journal.domain.model.ExportSummary
import com.chjulian.journal.domain.model.LocalAiModelStatus
import com.chjulian.journal.domain.model.MediaLayoutMode
import com.chjulian.journal.domain.model.PinVerificationResult
import com.chjulian.journal.domain.model.ReminderConfig
import com.chjulian.journal.domain.model.SecurityConfig
import com.chjulian.journal.domain.model.UserPreferences
import com.chjulian.journal.domain.repository.WidgetSyncNotifier
import com.chjulian.journal.domain.usecase.BackupToDriveUseCase
import com.chjulian.journal.domain.usecase.BackupToDriveWithSavedPassphraseUseCase
import com.chjulian.journal.domain.usecase.CheckForAppUpdatesUseCase
import com.chjulian.journal.domain.usecase.DeleteCloudBackupUseCase
import com.chjulian.journal.domain.usecase.DeleteLocalAiModelUseCase
import com.chjulian.journal.domain.usecase.DownloadAppUpdateUseCase
import com.chjulian.journal.domain.usecase.DownloadLocalAiModelUseCase
import com.chjulian.journal.domain.usecase.ExportJournalUseCase
import com.chjulian.journal.domain.usecase.ImportLocalAiModelUseCase
import com.chjulian.journal.domain.usecase.ImportLocalZipUseCase
import com.chjulian.journal.domain.usecase.ObserveAppUpdatePreferencesUseCase
import com.chjulian.journal.domain.usecase.ObserveAppUpdateStatusUseCase
import com.chjulian.journal.domain.usecase.ObserveCloudBackupConfigUseCase
import com.chjulian.journal.domain.usecase.ObserveLocalAiStatusUseCase
import com.chjulian.journal.domain.usecase.ObserveReminderConfigUseCase
import com.chjulian.journal.domain.usecase.ObserveSecurityConfigUseCase
import com.chjulian.journal.domain.usecase.ObserveUserPreferencesUseCase
import com.chjulian.journal.domain.usecase.RestoreFromDriveUseCase
import com.chjulian.journal.domain.usecase.SaveReminderConfigUseCase
import com.chjulian.journal.domain.usecase.SetAutoCheckUpdatesUseCase
import com.chjulian.journal.domain.usecase.SetupPinUseCase
import com.chjulian.journal.domain.usecase.UpdateAppearancePreferencesUseCase
import com.chjulian.journal.domain.usecase.UpdateCloudBackupConfigUseCase
import com.chjulian.journal.domain.usecase.UpdateMediaLayoutUseCase
import com.chjulian.journal.domain.usecase.UpdateSaveCapturedPhotosToGalleryUseCase
import com.chjulian.journal.domain.usecase.UpdateSecurityConfigUseCase
import com.chjulian.journal.domain.usecase.VerifyPinUseCase
import com.chjulian.journal.feature.settings.ui.SettingsText
import com.chjulian.journal.resources.R as StringsR
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val preferencesFlow = MutableStateFlow(UserPreferences())
    private val securityConfigFlow = MutableStateFlow(SecurityConfig())
    private val reminderConfigFlow = MutableStateFlow(ReminderConfig())
    private val cloudBackupConfigFlow = MutableStateFlow(CloudBackupConfig())
    private val localAiStatusFlow = MutableStateFlow<LocalAiModelStatus>(LocalAiModelStatus.NotInstalled)
    private val appUpdateStatusFlow = MutableStateFlow<AppUpdateStatus>(AppUpdateStatus.Idle)
    private val appUpdatePreferencesFlow = MutableStateFlow(AppUpdatePreferences())

    private val observeUserPreferences: ObserveUserPreferencesUseCase = mockk()
    private val updateMediaLayout: UpdateMediaLayoutUseCase = mockk()
    private val updateSaveCapturedPhotosToGallery: UpdateSaveCapturedPhotosToGalleryUseCase = mockk()
    private val updateAppearancePreferences: UpdateAppearancePreferencesUseCase = mockk()
    private val observeSecurityConfig: ObserveSecurityConfigUseCase = mockk()
    private val observeReminderConfig: ObserveReminderConfigUseCase = mockk()
    private val saveReminderConfig: SaveReminderConfigUseCase = mockk()
    private val setupPin: SetupPinUseCase = mockk()
    private val updateSecurityConfig: UpdateSecurityConfigUseCase = mockk()
    private val exportJournal: ExportJournalUseCase = mockk()
    private val importLocalZip: ImportLocalZipUseCase = mockk()
    private val observeCloudBackupConfig: ObserveCloudBackupConfigUseCase = mockk()
    private val updateCloudBackupConfig: UpdateCloudBackupConfigUseCase = mockk()
    private val backupToDriveUseCase: BackupToDriveUseCase = mockk()
    private val backupToDriveWithSavedPassphraseUseCase: BackupToDriveWithSavedPassphraseUseCase = mockk()
    private val restoreFromDriveUseCase: RestoreFromDriveUseCase = mockk()
    private val deleteCloudBackupUseCase: DeleteCloudBackupUseCase = mockk()
    private val verifyPin: VerifyPinUseCase = mockk()
    private val observeLocalAiStatus: ObserveLocalAiStatusUseCase = mockk()
    private val downloadLocalAiModel: DownloadLocalAiModelUseCase = mockk()
    private val importLocalAiModelUseCase: ImportLocalAiModelUseCase = mockk()
    private val deleteLocalAiModel: DeleteLocalAiModelUseCase = mockk()
    private val observeAppUpdateStatus: ObserveAppUpdateStatusUseCase = mockk()
    private val observeAppUpdatePreferences: ObserveAppUpdatePreferencesUseCase = mockk()
    private val setAutoCheckUpdatesUseCase: SetAutoCheckUpdatesUseCase = mockk()
    private val checkForAppUpdatesUseCase: CheckForAppUpdatesUseCase = mockk()
    private val downloadAppUpdateUseCase: DownloadAppUpdateUseCase = mockk()
    private val widgetSyncNotifier: WidgetSyncNotifier = mockk(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { observeUserPreferences() } returns preferencesFlow
        every { observeSecurityConfig() } returns securityConfigFlow
        every { observeReminderConfig() } returns reminderConfigFlow
        every { observeCloudBackupConfig() } returns cloudBackupConfigFlow
        every { observeLocalAiStatus() } returns localAiStatusFlow
        every { observeAppUpdateStatus() } returns appUpdateStatusFlow
        every { observeAppUpdatePreferences() } returns appUpdatePreferencesFlow
        coEvery { checkForAppUpdatesUseCase(any()) } returns Try.Success(AppUpdateStatus.Idle)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(cloudBackupEnabled: Boolean = true): SettingsViewModel = SettingsViewModel(
        observeUserPreferences = observeUserPreferences,
        updateMediaLayout = updateMediaLayout,
        updateSaveCapturedPhotosToGallery = updateSaveCapturedPhotosToGallery,
        updateAppearancePreferences = updateAppearancePreferences,
        observeSecurityConfig = observeSecurityConfig,
        observeReminderConfig = observeReminderConfig,
        saveReminderConfig = saveReminderConfig,
        setupPin = setupPin,
        updateSecurityConfig = updateSecurityConfig,
        exportJournal = exportJournal,
        importLocalZip = importLocalZip,
        observeCloudBackupConfig = observeCloudBackupConfig,
        updateCloudBackupConfig = updateCloudBackupConfig,
        backupToDriveUseCase = backupToDriveUseCase,
        backupToDriveWithSavedPassphraseUseCase = backupToDriveWithSavedPassphraseUseCase,
        restoreFromDriveUseCase = restoreFromDriveUseCase,
        deleteCloudBackupUseCase = deleteCloudBackupUseCase,
        verifyPin = verifyPin,
        observeLocalAiStatus = observeLocalAiStatus,
        downloadLocalAiModel = downloadLocalAiModel,
        importLocalAiModelUseCase = importLocalAiModelUseCase,
        deleteLocalAiModel = deleteLocalAiModel,
        observeAppUpdateStatus = observeAppUpdateStatus,
        observeAppUpdatePreferences = observeAppUpdatePreferences,
        setAutoCheckUpdatesUseCase = setAutoCheckUpdatesUseCase,
        checkForAppUpdatesUseCase = checkForAppUpdatesUseCase,
        downloadAppUpdateUseCase = downloadAppUpdateUseCase,
        widgetSyncNotifier = widgetSyncNotifier,
        featureFlags = JournalFeatureFlags(cloudBackupEnabled = cloudBackupEnabled),
    )

    @Test
    fun `updates media layout mode via use case`() = runTest(testDispatcher) {
        coEvery { updateMediaLayout(MediaLayoutMode.FULL) } returns Try.Success(Unit)
        val viewModel = createViewModel()
        runCurrent()

        viewModel.setMediaLayoutMode(MediaLayoutMode.FULL)
        advanceUntilIdle()

        coVerify(exactly = 1) { updateMediaLayout(MediaLayoutMode.FULL) }
    }

    @Test
    fun `updates appearance theme mode color scheme and pure black via use case`() = runTest(testDispatcher) {
        coEvery { updateAppearancePreferences.setThemeMode(AppThemeMode.DARK) } returns Try.Success(Unit)
        coEvery { updateAppearancePreferences.setColorScheme(AppColorScheme.ROSE) } returns Try.Success(Unit)
        coEvery { updateAppearancePreferences.setPureBlackDark(true) } returns Try.Success(Unit)
        val viewModel = createViewModel()
        runCurrent()

        viewModel.setThemeMode(AppThemeMode.DARK)
        viewModel.setColorScheme(AppColorScheme.ROSE)
        viewModel.setPureBlackDark(true)
        advanceUntilIdle()

        coVerify(exactly = 1) { updateAppearancePreferences.setThemeMode(AppThemeMode.DARK) }
        coVerify(exactly = 1) { updateAppearancePreferences.setColorScheme(AppColorScheme.ROSE) }
        coVerify(exactly = 1) { updateAppearancePreferences.setPureBlackDark(true) }
    }

    @Test
    fun `updates app language and notifies widget sync`() = runTest(testDispatcher) {
        coEvery { updateAppearancePreferences.setAppLanguage(AppLanguage.JAPANESE) } returns Try.Success(Unit)
        val viewModel = createViewModel()
        runCurrent()

        viewModel.setAppLanguage(AppLanguage.JAPANESE)
        advanceUntilIdle()

        coVerify(exactly = 1) { updateAppearancePreferences.setAppLanguage(AppLanguage.JAPANESE) }
        coVerify(exactly = 1) { widgetSyncNotifier.notifyEntriesChanged() }
    }

    @Test
    fun `updates app font family via use case`() = runTest(testDispatcher) {
        coEvery { updateAppearancePreferences.setAppFontFamily(AppFontFamily.LORA) } returns Try.Success(Unit)
        val viewModel = createViewModel()
        runCurrent()

        viewModel.setAppFontFamily(AppFontFamily.LORA)
        advanceUntilIdle()

        coVerify(exactly = 1) { updateAppearancePreferences.setAppFontFamily(AppFontFamily.LORA) }
    }

    @Test
    fun `updates start destination via use case`() = runTest(testDispatcher) {
        coEvery { updateAppearancePreferences.setStartDestination(AppStartDestination.NEW_ENTRY) } returns Try.Success(Unit)
        val viewModel = createViewModel()
        runCurrent()

        viewModel.setStartDestination(AppStartDestination.NEW_ENTRY)
        advanceUntilIdle()

        coVerify(exactly = 1) { updateAppearancePreferences.setStartDestination(AppStartDestination.NEW_ENTRY) }
    }

    @Test
    fun `export emits progress and completes with summary`() = runTest(testDispatcher) {
        val summary = ExportSummary(entryCount = 12, mediaCount = 4, totalBytes = 2048L)
        val expectedOptions = ExportOptions(
            includeMedia = true,
            includeTrash = true,
            destinationUriString = "content://export/journal.zip",
        )
        every { exportJournal(expectedOptions) } returns flow {
            emit(ExportProgress.Preparing)
            emit(ExportProgress.InProgress(processed = 6, total = 12, message = "Exportando..."))
            emit(ExportProgress.Completed(summary))
        }

        val viewModel = createViewModel()
        runCurrent()
        viewModel.setIncludeTrashInExport(true)
        viewModel.startExport("content://export/journal.zip")
        advanceUntilIdle()

        assertEquals(ExportProgress.Completed(summary), viewModel.uiState.value.exportProgress)
        assertFalse(viewModel.uiState.value.isExporting)
    }

    @Test
    fun `cancelling export stops active job and clears progress`() = runTest(testDispatcher) {
        every { exportJournal(any()) } returns flow {
            emit(ExportProgress.Preparing)
            emit(ExportProgress.InProgress(processed = 1, total = 10, message = "Comprimiendo..."))
            awaitCancellation()
        }

        val viewModel = createViewModel()
        runCurrent()
        viewModel.startExport("content://export/journal.zip")
        runCurrent()

        assertTrue(viewModel.uiState.value.isExporting)

        viewModel.cancelExport()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.exportProgress)
        assertFalse(viewModel.uiState.value.isExporting)
        assertEquals(
            SettingsText.Resource(StringsR.string.settings_export_cancelled),
            viewModel.uiState.value.statusMessage,
        )
    }

    @Test
    fun `toggleReminderSlot and setSkipIfWrittenToday persist updated reminder config`() = runTest(testDispatcher) {
        coEvery { saveReminderConfig(any()) } returns Try.Success(Unit)

        val viewModel = createViewModel()
        runCurrent()

        viewModel.toggleReminderSlot(ReminderConfig.SLOT_MORNING, true)
        advanceUntilIdle()

        val morningSlot = viewModel.uiState.value.reminderConfig.slots
            .first { it.id == ReminderConfig.SLOT_MORNING }
        assertTrue(morningSlot.enabled)

        viewModel.setSkipIfWrittenToday(false)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.reminderConfig.skipIfWrittenToday)
        coVerify(exactly = 1) {
            saveReminderConfig(
                match { config ->
                    config.slots.first { it.id == ReminderConfig.SLOT_MORNING }.enabled &&
                        config.skipIfWrittenToday
                },
            )
        }
        coVerify(exactly = 1) {
            saveReminderConfig(
                match { config ->
                    config.slots.first { it.id == ReminderConfig.SLOT_MORNING }.enabled &&
                        !config.skipIfWrittenToday
                },
            )
        }
    }

    @Test
    fun `importZip updates importing flag and posts summary message`() = runTest(testDispatcher) {
        val summary = BackupImportSummary(
            importedCount = 5,
            updatedCount = 2,
            skippedCount = 1,
            mediaCount = 3,
        )
        coEvery { importLocalZip("content://backup/journal.zip") } returns Try.Success(summary)

        val viewModel = createViewModel()
        runCurrent()

        viewModel.importZip("content://backup/journal.zip")
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isImportingZip)
        assertEquals(
            SettingsText.ImportSummary(importedCount = 5, updatedCount = 2, mediaCount = 3),
            viewModel.uiState.value.statusMessage,
        )
        coVerify(exactly = 1) { importLocalZip("content://backup/journal.zip") }
    }

    @Test
    fun `backupToDrive updates cloud backup state to success`() = runTest(testDispatcher) {
        val timestamp = 1_750_000_000_000L
        coEvery { backupToDriveUseCase("token-123", "secret-pass") } returns Try.Success(timestamp)

        val viewModel = createViewModel()
        runCurrent()

        viewModel.backupToDrive("token-123", "secret-pass")
        advanceUntilIdle()

        assertEquals(
            CloudBackupState.Success(
                message = "",
                timestampEpochMs = timestamp,
            ),
            viewModel.uiState.value.cloudBackupState,
        )
        assertEquals(
            SettingsText.Resource(StringsR.string.backup_success_saved),
            viewModel.uiState.value.cloudBackupMessage,
        )
        coVerify(exactly = 1) { backupToDriveUseCase("token-123", "secret-pass") }
    }

    @Test
    fun `deleteAiModel invokes use case and posts confirmation message`() = runTest(testDispatcher) {
        coEvery { deleteLocalAiModel() } returns Try.Success(Unit)

        val viewModel = createViewModel()
        runCurrent()

        viewModel.deleteAiModel()
        advanceUntilIdle()

        assertEquals(
            SettingsText.Resource(StringsR.string.settings_ai_deleted),
            viewModel.uiState.value.statusMessage,
        )
        coVerify(exactly = 1) { deleteLocalAiModel() }
    }

    @Test
    fun `when cloudBackupEnabled is false Drive actions and observer are disabled`() = runTest(testDispatcher) {
        val viewModel = createViewModel(cloudBackupEnabled = false)
        runCurrent()

        assertFalse(viewModel.uiState.value.cloudBackupEnabled)

        viewModel.backupToDrive("token-123", "secret-pass")
        viewModel.backupToDriveWithSavedPassphrase("token-123")
        viewModel.restoreFromDrive("token-123", "secret-pass")
        viewModel.deleteCloudBackup("token-123")
        viewModel.setCloudBackupFrequency(CloudBackupFrequency.DAILY)
        viewModel.setCloudBackupWifiOnly(false)
        advanceUntilIdle()

        coVerify(exactly = 0) { observeCloudBackupConfig() }
        coVerify(exactly = 0) { backupToDriveUseCase(any(), any()) }
        coVerify(exactly = 0) { backupToDriveWithSavedPassphraseUseCase(any()) }
        coVerify(exactly = 0) { restoreFromDriveUseCase(any(), any()) }
        coVerify(exactly = 0) { deleteCloudBackupUseCase(any()) }
        coVerify(exactly = 0) { updateCloudBackupConfig(any()) }
        assertEquals(CloudBackupState.Idle, viewModel.uiState.value.cloudBackupState)
    }

    @Test
    fun `deleteCloudBackup sets success message when remote backup was deleted`() = runTest(testDispatcher) {
        coEvery { deleteCloudBackupUseCase("token-123") } returns Try.Success(true)
        val viewModel = createViewModel()
        runCurrent()

        viewModel.deleteCloudBackup("token-123")
        advanceUntilIdle()

        val state = viewModel.uiState.value.cloudBackupState
        assertTrue(state is CloudBackupState.Success)
        assertEquals(
            SettingsText.Resource(StringsR.string.backup_success_deleted),
            viewModel.uiState.value.cloudBackupMessage,
        )
        coVerify(exactly = 1) { deleteCloudBackupUseCase("token-123") }
    }

    @Test
    fun `deleteCloudBackup sets reset message when no remote backup existed`() = runTest(testDispatcher) {
        coEvery { deleteCloudBackupUseCase("token-123") } returns Try.Success(false)
        val viewModel = createViewModel()
        runCurrent()

        viewModel.deleteCloudBackup("token-123")
        advanceUntilIdle()

        val state = viewModel.uiState.value.cloudBackupState
        assertTrue(state is CloudBackupState.Success)
        assertEquals(
            SettingsText.Resource(StringsR.string.backup_success_deleted_not_found),
            viewModel.uiState.value.cloudBackupMessage,
        )
    }

    @Test
    fun `deleteCloudBackup sets error state on failure`() = runTest(testDispatcher) {
        coEvery { deleteCloudBackupUseCase("token-123") } returns Try.Failure(
            AppError.Security("La sesión de Google Drive expiró."),
        )
        val viewModel = createViewModel()
        runCurrent()

        viewModel.deleteCloudBackup("token-123")
        advanceUntilIdle()

        assertEquals(
            CloudBackupState.Error("La sesión de Google Drive expiró."),
            viewModel.uiState.value.cloudBackupState,
        )
    }

    @Test
    fun `verifySensitivePin invokes onSuccess on valid pin and sets error on invalid pin`() = runTest(testDispatcher) {
        coEvery { verifyPin("1234") } returns Try.Success(PinVerificationResult.Success)
        coEvery { verifyPin("0000") } returns Try.Success(PinVerificationResult.Invalid(remainingAttemptsBeforeLockout = 4))
        val viewModel = createViewModel()
        runCurrent()

        var succeeded = false
        viewModel.verifySensitivePin("0000") { succeeded = true }
        advanceUntilIdle()

        assertFalse(succeeded)
        assertFalse(viewModel.uiState.value.isVerifyingSensitivePin)
        assertEquals(
            SettingsText.PinInvalidAttempts(4),
            viewModel.uiState.value.sensitivePinError,
        )

        viewModel.verifySensitivePin("1234") { succeeded = true }
        advanceUntilIdle()

        assertTrue(succeeded)
        assertFalse(viewModel.uiState.value.isVerifyingSensitivePin)
        assertNull(viewModel.uiState.value.sensitivePinError)
    }

    @Test
    fun `setCloudBackupFrequency and setCloudBackupWifiOnly persist updated config`() = runTest(testDispatcher) {
        coEvery { updateCloudBackupConfig(any()) } returns Try.Success(Unit)
        val viewModel = createViewModel()
        runCurrent()

        viewModel.setCloudBackupFrequency(CloudBackupFrequency.WEEKLY)
        advanceUntilIdle()
        assertEquals(CloudBackupFrequency.WEEKLY, viewModel.uiState.value.cloudBackupConfig.frequency)

        viewModel.setCloudBackupWifiOnly(false)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.cloudBackupConfig.wifiOnly)

        coVerify(exactly = 1) {
            updateCloudBackupConfig(match { it.frequency == CloudBackupFrequency.WEEKLY && it.wifiOnly })
        }
        coVerify(exactly = 1) {
            updateCloudBackupConfig(match { it.frequency == CloudBackupFrequency.WEEKLY && !it.wifiOnly })
        }
    }

    @Test
    fun `backupToDriveWithSavedPassphrase updates state on success and failure`() = runTest(testDispatcher) {
        val timestamp = 1_760_000_000_000L
        coEvery { backupToDriveWithSavedPassphraseUseCase("tok-ok") } returns Try.Success(timestamp)
        coEvery { backupToDriveWithSavedPassphraseUseCase("tok-fail") } returns Try.Failure(
            AppError.Security("No se encontró tu contraseña guardada."),
        )

        val viewModel = createViewModel()
        runCurrent()

        viewModel.backupToDriveWithSavedPassphrase("tok-ok")
        advanceUntilIdle()

        assertEquals(
            CloudBackupState.Success(
                message = "",
                timestampEpochMs = timestamp,
            ),
            viewModel.uiState.value.cloudBackupState,
        )
        assertEquals(
            SettingsText.Resource(StringsR.string.backup_success_updated),
            viewModel.uiState.value.cloudBackupMessage,
        )

        viewModel.clearCloudBackupState()
        viewModel.backupToDriveWithSavedPassphrase("tok-fail")
        advanceUntilIdle()

        assertEquals(
            CloudBackupState.Error("No se encontró tu contraseña guardada."),
            viewModel.uiState.value.cloudBackupState,
        )
    }

    @Test
    fun `setSaveCapturedPhotosToGallery delegates to use case`() = runTest(testDispatcher) {
        coEvery { updateSaveCapturedPhotosToGallery(false) } returns Try.Success(Unit)

        val viewModel = createViewModel()
        runCurrent()

        viewModel.setSaveCapturedPhotosToGallery(false)
        advanceUntilIdle()

        coVerify(exactly = 1) { updateSaveCapturedPhotosToGallery(false) }
    }

    @Test
    fun `setEntriesLayoutMode delegates to appearance preferences use case`() = runTest(testDispatcher) {
        coEvery { updateAppearancePreferences.setEntriesLayoutMode(EntriesLayoutMode.MASONRY) } returns Try.Success(Unit)
        coEvery { updateAppearancePreferences.setEntriesLayoutMode(EntriesLayoutMode.LIST) } returns Try.Success(Unit)

        val viewModel = createViewModel()
        runCurrent()

        viewModel.setEntriesLayoutMode(EntriesLayoutMode.MASONRY)
        viewModel.setEntriesLayoutMode(EntriesLayoutMode.LIST)
        advanceUntilIdle()

        coVerify(exactly = 1) { updateAppearancePreferences.setEntriesLayoutMode(EntriesLayoutMode.MASONRY) }
        coVerify(exactly = 1) { updateAppearancePreferences.setEntriesLayoutMode(EntriesLayoutMode.LIST) }
    }

    @Test
    fun `checkForUpdates downloadAvailableUpdate and setAutoCheckUpdates delegate to use cases`() =
        runTest(testDispatcher) {
            val release = AppReleaseInfo(
                versionName = "1.1.0",
                tagName = "v1.1.0",
                releaseName = "Journal 1.1.0",
                releaseNotes = "Mejoras",
                publishedAtIso = "2026-12-30T00:00:00Z",
                releasePageUrl = "https://github.com/ChJulian13/Journal/releases/tag/v1.1.0",
                apkDownloadUrl = "https://github.com/ChJulian13/Journal/releases/download/v1.1.0/Journal-public-release.apk",
                apkFileName = "Journal-public-release.apk",
                apkSizeBytes = 10_000L,
            )
            coEvery { setAutoCheckUpdatesUseCase(false) } returns Try.Success(Unit)
            coEvery { downloadAppUpdateUseCase(release) } returns Try.Success("/cache/updates/app.apk")

            val viewModel = createViewModel()
            runCurrent()

            viewModel.checkForUpdates()
            advanceUntilIdle()
            coVerify(exactly = 1) { checkForAppUpdatesUseCase(force = true) }

            appUpdateStatusFlow.value = AppUpdateStatus.UpdateAvailable(release)
            runCurrent()
            viewModel.downloadAvailableUpdate()
            advanceUntilIdle()
            coVerify(exactly = 1) { downloadAppUpdateUseCase(release) }

            viewModel.setAutoCheckUpdates(false)
            advanceUntilIdle()
            coVerify(exactly = 1) { setAutoCheckUpdatesUseCase(false) }
        }
}
