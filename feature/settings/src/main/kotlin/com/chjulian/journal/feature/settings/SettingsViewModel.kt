package com.chjulian.journal.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chjulian.journal.core.config.JournalFeatureFlags
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.domain.model.AppColorScheme
import com.chjulian.journal.domain.model.AppFontFamily
import com.chjulian.journal.domain.model.AppStartDestination
import com.chjulian.journal.domain.model.AppThemeMode
import com.chjulian.journal.domain.model.AppUpdatePreferences
import com.chjulian.journal.domain.model.AppUpdateStatus
import com.chjulian.journal.domain.model.AutoLockTimeout
import com.chjulian.journal.domain.model.CloudBackupConfig
import com.chjulian.journal.domain.model.CloudBackupFrequency
import com.chjulian.journal.domain.model.CloudBackupState
import com.chjulian.journal.domain.model.EntriesLayoutMode
import com.chjulian.journal.domain.model.ExportOptions
import com.chjulian.journal.domain.model.ExportProgress
import com.chjulian.journal.domain.model.LocalAiModelOption
import com.chjulian.journal.domain.model.LocalAiModelStatus
import com.chjulian.journal.domain.model.MediaLayoutMode
import com.chjulian.journal.domain.model.PinVerificationResult
import com.chjulian.journal.domain.model.ReminderConfig
import com.chjulian.journal.domain.model.SecurityConfig
import com.chjulian.journal.domain.model.UserPreferences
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
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// Not annotated @Immutable because UserPreferences and ReminderConfig contain collections.
data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val securityConfig: SecurityConfig = SecurityConfig(),
    val reminderConfig: ReminderConfig = ReminderConfig(),
    val includeMediaInExport: Boolean = true,
    val includeTrashInExport: Boolean = false,
    val exportProgress: ExportProgress? = null,
    val isImportingZip: Boolean = false,
    val cloudBackupEnabled: Boolean = false,
    val cloudBackupConfig: CloudBackupConfig = CloudBackupConfig(),
    val cloudBackupState: CloudBackupState = CloudBackupState.Idle,
    val localAiStatus: LocalAiModelStatus = LocalAiModelStatus.NotInstalled,
    val appVersionName: String = "1.0.0",
    val appUpdateStatus: AppUpdateStatus = AppUpdateStatus.Idle,
    val appUpdatePreferences: AppUpdatePreferences = AppUpdatePreferences(),
    val showPinSetupDialog: Boolean = false,
    val pinError: String? = null,
    val sensitivePinError: String? = null,
    val isVerifyingSensitivePin: Boolean = false,
    val statusMessage: String? = null,
) {
    val isExporting: Boolean
        get() = exportProgress is ExportProgress.Preparing || exportProgress is ExportProgress.InProgress
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val observeUserPreferences: ObserveUserPreferencesUseCase,
    private val updateMediaLayout: UpdateMediaLayoutUseCase,
    private val updateSaveCapturedPhotosToGallery: UpdateSaveCapturedPhotosToGalleryUseCase,
    private val updateAppearancePreferences: UpdateAppearancePreferencesUseCase,
    private val observeSecurityConfig: ObserveSecurityConfigUseCase,
    private val observeReminderConfig: ObserveReminderConfigUseCase,
    private val saveReminderConfig: SaveReminderConfigUseCase,
    private val setupPin: SetupPinUseCase,
    private val updateSecurityConfig: UpdateSecurityConfigUseCase,
    private val exportJournal: ExportJournalUseCase,
    private val importLocalZip: ImportLocalZipUseCase,
    private val observeCloudBackupConfig: ObserveCloudBackupConfigUseCase,
    private val updateCloudBackupConfig: UpdateCloudBackupConfigUseCase,
    private val backupToDriveUseCase: BackupToDriveUseCase,
    private val backupToDriveWithSavedPassphraseUseCase: BackupToDriveWithSavedPassphraseUseCase,
    private val restoreFromDriveUseCase: RestoreFromDriveUseCase,
    private val deleteCloudBackupUseCase: DeleteCloudBackupUseCase,
    private val verifyPin: VerifyPinUseCase,
    private val observeLocalAiStatus: ObserveLocalAiStatusUseCase,
    private val downloadLocalAiModel: DownloadLocalAiModelUseCase,
    private val importLocalAiModelUseCase: ImportLocalAiModelUseCase,
    private val deleteLocalAiModel: DeleteLocalAiModelUseCase,
    private val observeAppUpdateStatus: ObserveAppUpdateStatusUseCase,
    private val observeAppUpdatePreferences: ObserveAppUpdatePreferencesUseCase,
    private val setAutoCheckUpdatesUseCase: SetAutoCheckUpdatesUseCase,
    private val checkForAppUpdatesUseCase: CheckForAppUpdatesUseCase,
    private val downloadAppUpdateUseCase: DownloadAppUpdateUseCase,
    private val featureFlags: JournalFeatureFlags,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SettingsUiState(
            cloudBackupEnabled = featureFlags.cloudBackupEnabled,
            appVersionName = featureFlags.appVersionName,
        ),
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private var exportJob: Job? = null
    private var aiDownloadJob: Job? = null
    private var updateDownloadJob: Job? = null

    init {
        viewModelScope.launch {
            observeUserPreferences().collect { prefs ->
                _uiState.update { it.copy(preferences = prefs) }
            }
        }
        viewModelScope.launch {
            observeSecurityConfig().collect { config ->
                _uiState.update { it.copy(securityConfig = config) }
            }
        }
        viewModelScope.launch {
            observeReminderConfig().collect { config ->
                _uiState.update { it.copy(reminderConfig = config) }
            }
        }
        if (featureFlags.cloudBackupEnabled) {
            viewModelScope.launch {
                observeCloudBackupConfig().collect { config ->
                    _uiState.update { it.copy(cloudBackupConfig = config) }
                }
            }
        }
        viewModelScope.launch {
            observeLocalAiStatus().collect { status ->
                _uiState.update { it.copy(localAiStatus = status) }
            }
        }
        viewModelScope.launch {
            observeAppUpdateStatus().collect { status ->
                _uiState.update { it.copy(appUpdateStatus = status) }
            }
        }
        viewModelScope.launch {
            observeAppUpdatePreferences().collect { prefs ->
                _uiState.update { it.copy(appUpdatePreferences = prefs) }
            }
        }
        viewModelScope.launch {
            checkForAppUpdatesUseCase(force = false)
        }
    }

    fun toggleReminderSlot(slotId: String, enabled: Boolean) {
        saveReminderUpdate { current ->
            current.copy(
                slots = current.slots.map { slot ->
                    if (slot.id == slotId) slot.copy(enabled = enabled) else slot
                },
            )
        }
    }

    fun updateReminderTime(slotId: String, hour: Int, minute: Int) {
        saveReminderUpdate { current ->
            current.copy(
                slots = current.slots.map { slot ->
                    if (slot.id == slotId) slot.copy(hour = hour, minute = minute) else slot
                },
            )
        }
    }

    fun toggleReminderDay(slotId: String, dayOfWeek: Int) {
        saveReminderUpdate { current ->
            current.copy(
                slots = current.slots.map { slot ->
                    if (slot.id == slotId) {
                        val updatedDays = if (dayOfWeek in slot.daysOfWeek) {
                            if (slot.daysOfWeek.size > 1) slot.daysOfWeek - dayOfWeek else slot.daysOfWeek
                        } else {
                            slot.daysOfWeek + dayOfWeek
                        }
                        slot.copy(daysOfWeek = updatedDays)
                    } else {
                        slot
                    }
                },
            )
        }
    }

    fun setSkipIfWrittenToday(skip: Boolean) {
        saveReminderUpdate { current -> current.copy(skipIfWrittenToday = skip) }
    }

    private fun saveReminderUpdate(transform: (ReminderConfig) -> ReminderConfig) {
        val updated = transform(_uiState.value.reminderConfig)
        viewModelScope.launch {
            when (val result = saveReminderConfig(updated)) {
                is Try.Success -> _uiState.update { it.copy(reminderConfig = updated) }
                is Try.Failure -> postMessage(result.error.message)
            }
        }
    }

    fun setMediaLayoutMode(mode: MediaLayoutMode) {
        viewModelScope.launch {
            when (val result = updateMediaLayout(mode)) {
                is Try.Success -> Unit
                is Try.Failure -> postMessage(result.error.message)
            }
        }
    }

    fun setEntriesLayoutMode(mode: EntriesLayoutMode) {
        viewModelScope.launch {
            when (val result = updateAppearancePreferences.setEntriesLayoutMode(mode)) {
                is Try.Success -> Unit
                is Try.Failure -> postMessage(result.error.message)
            }
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            when (val result = updateAppearancePreferences.setThemeMode(mode)) {
                is Try.Success -> Unit
                is Try.Failure -> postMessage(result.error.message)
            }
        }
    }

    fun setColorScheme(scheme: AppColorScheme) {
        viewModelScope.launch {
            when (val result = updateAppearancePreferences.setColorScheme(scheme)) {
                is Try.Success -> Unit
                is Try.Failure -> postMessage(result.error.message)
            }
        }
    }

    fun setPureBlackDark(enabled: Boolean) {
        viewModelScope.launch {
            when (val result = updateAppearancePreferences.setPureBlackDark(enabled)) {
                is Try.Success -> Unit
                is Try.Failure -> postMessage(result.error.message)
            }
        }
    }

    fun setAppFontFamily(fontFamily: AppFontFamily) {
        viewModelScope.launch {
            when (val result = updateAppearancePreferences.setAppFontFamily(fontFamily)) {
                is Try.Success -> Unit
                is Try.Failure -> postMessage(result.error.message)
            }
        }
    }

    fun setStartDestination(destination: AppStartDestination) {
        viewModelScope.launch {
            when (val result = updateAppearancePreferences.setStartDestination(destination)) {
                is Try.Success -> Unit
                is Try.Failure -> postMessage(result.error.message)
            }
        }
    }

    fun openPinSetupDialog() {
        _uiState.update { it.copy(showPinSetupDialog = true, pinError = null) }
    }

    fun dismissPinSetupDialog() {
        _uiState.update { it.copy(showPinSetupDialog = false, pinError = null) }
    }

    fun onPinConfigured(pin: String, confirmation: String) {
        viewModelScope.launch {
            when (val result = setupPin(pin, confirmation)) {
                is Try.Success -> {
                    _uiState.update {
                        it.copy(
                            showPinSetupDialog = false,
                            pinError = null,
                            statusMessage = "Bloqueo con PIN configurado.",
                        )
                    }
                }

                is Try.Failure -> {
                    _uiState.update { it.copy(pinError = result.error.message) }
                }
            }
        }
    }

    fun disableAppLock() {
        viewModelScope.launch {
            when (val result = updateSecurityConfig.disableAndClearPin()) {
                is Try.Success -> postMessage("Bloqueo de aplicación desactivado.")
                is Try.Failure -> postMessage(result.error.message)
            }
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            when (val result = updateSecurityConfig.setBiometricEnabled(enabled)) {
                is Try.Success -> Unit
                is Try.Failure -> postMessage(result.error.message)
            }
        }
    }

    fun setAutoLockTimeout(timeout: AutoLockTimeout) {
        viewModelScope.launch {
            when (val result = updateSecurityConfig.setAutoLockTimeout(timeout)) {
                is Try.Success -> Unit
                is Try.Failure -> postMessage(result.error.message)
            }
        }
    }

    fun setFlagSecureEnabled(enabled: Boolean) {
        viewModelScope.launch {
            when (val result = updateSecurityConfig.setFlagSecureEnabled(enabled)) {
                is Try.Success -> Unit
                is Try.Failure -> postMessage(result.error.message)
            }
        }
    }

    fun setIncludeMediaInExport(include: Boolean) {
        _uiState.update { it.copy(includeMediaInExport = include) }
    }

    fun setIncludeTrashInExport(include: Boolean) {
        _uiState.update { it.copy(includeTrashInExport = include) }
    }

    fun startExport(destinationUriString: String) {
        if (exportJob?.isActive == true) return
        val current = _uiState.value
        val options = ExportOptions(
            includeMedia = current.includeMediaInExport,
            includeTrash = current.includeTrashInExport,
            destinationUriString = destinationUriString,
        )
        _uiState.update { it.copy(exportProgress = ExportProgress.Preparing) }

        exportJob = viewModelScope.launch {
            exportJournal(options)
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            exportProgress = ExportProgress.Failed(
                                error.message ?: "No se pudo completar la exportación.",
                            ),
                        )
                    }
                }
                .collect { progress ->
                    _uiState.update { it.copy(exportProgress = progress) }
                }
        }
    }

    fun cancelExport() {
        val activeJob = exportJob ?: return
        if (activeJob.isActive) {
            activeJob.cancel()
            exportJob = null
            _uiState.update {
                it.copy(
                    exportProgress = null,
                    statusMessage = "Exportación cancelada.",
                )
            }
        }
    }

    fun clearExportProgress() {
        if (!_uiState.value.isExporting) {
            _uiState.update { it.copy(exportProgress = null) }
        }
    }

    fun importZip(uriString: String) {
        if (_uiState.value.isImportingZip) return
        _uiState.update { it.copy(isImportingZip = true) }
        viewModelScope.launch {
            when (val result = importLocalZip(uriString)) {
                is Try.Success -> {
                    val s = result.value
                    _uiState.update {
                        it.copy(
                            isImportingZip = false,
                            statusMessage = "Importación lista: ${s.importedCount} nuevas, ${s.updatedCount} actualizadas, ${s.mediaCount} archivos.",
                        )
                    }
                }

                is Try.Failure -> {
                    _uiState.update {
                        it.copy(
                            isImportingZip = false,
                            statusMessage = result.error.message,
                        )
                    }
                }
            }
        }
    }

    fun backupToDrive(accessToken: String, passphrase: String) {
        if (!featureFlags.cloudBackupEnabled) return
        if (_uiState.value.cloudBackupState is CloudBackupState.Working) return
        _uiState.update {
            it.copy(cloudBackupState = CloudBackupState.Working("Cifrando y subiendo respaldo a Google Drive..."))
        }
        viewModelScope.launch {
            when (val result = backupToDriveUseCase(accessToken, passphrase)) {
                is Try.Success -> {
                    _uiState.update {
                        it.copy(
                            cloudBackupState = CloudBackupState.Success(
                                message = "Respaldo cifrado guardado en Google Drive.",
                                timestampEpochMs = result.value,
                            ),
                        )
                    }
                }

                is Try.Failure -> {
                    _uiState.update {
                        it.copy(cloudBackupState = CloudBackupState.Error(result.error.message))
                    }
                }
            }
        }
    }

    fun backupToDriveWithSavedPassphrase(accessToken: String) {
        if (!featureFlags.cloudBackupEnabled) return
        if (_uiState.value.cloudBackupState is CloudBackupState.Working) return
        _uiState.update {
            it.copy(cloudBackupState = CloudBackupState.Working("Protegiendo y subiendo copia a Google Drive..."))
        }
        viewModelScope.launch {
            when (val result = backupToDriveWithSavedPassphraseUseCase(accessToken)) {
                is Try.Success -> {
                    _uiState.update {
                        it.copy(
                            cloudBackupState = CloudBackupState.Success(
                                message = "Copia de seguridad actualizada en Google Drive.",
                                timestampEpochMs = result.value,
                            ),
                        )
                    }
                }

                is Try.Failure -> {
                    _uiState.update {
                        it.copy(cloudBackupState = CloudBackupState.Error(result.error.message))
                    }
                }
            }
        }
    }

    fun restoreFromDrive(accessToken: String, passphrase: String) {
        if (!featureFlags.cloudBackupEnabled) return
        if (_uiState.value.cloudBackupState is CloudBackupState.Working) return
        _uiState.update {
            it.copy(cloudBackupState = CloudBackupState.Working("Descargando y descifrando respaldo..."))
        }
        viewModelScope.launch {
            when (val result = restoreFromDriveUseCase(accessToken, passphrase)) {
                is Try.Success -> {
                    val s = result.value
                    _uiState.update {
                        it.copy(
                            cloudBackupState = CloudBackupState.Success(
                                message = "Restauración lista: ${s.importedCount} nuevas, ${s.updatedCount} actualizadas, ${s.mediaCount} archivos.",
                                timestampEpochMs = System.currentTimeMillis(),
                            ),
                        )
                    }
                }

                is Try.Failure -> {
                    _uiState.update {
                        it.copy(cloudBackupState = CloudBackupState.Error(result.error.message))
                    }
                }
            }
        }
    }

    fun deleteCloudBackup(accessToken: String) {
        if (!featureFlags.cloudBackupEnabled) return
        if (_uiState.value.cloudBackupState is CloudBackupState.Working) return
        _uiState.update {
            it.copy(cloudBackupState = CloudBackupState.Working("Eliminando copia en Google Drive..."))
        }
        viewModelScope.launch {
            when (val result = deleteCloudBackupUseCase(accessToken)) {
                is Try.Success -> {
                    val message = if (result.value) {
                        "Copia de seguridad eliminada de Google Drive."
                    } else {
                        "No se encontró ninguna copia en Google Drive. Se reinició el estado en este dispositivo."
                    }
                    _uiState.update {
                        it.copy(
                            cloudBackupState = CloudBackupState.Success(
                                message = message,
                                timestampEpochMs = System.currentTimeMillis(),
                            ),
                        )
                    }
                }

                is Try.Failure -> {
                    _uiState.update {
                        it.copy(cloudBackupState = CloudBackupState.Error(result.error.message))
                    }
                }
            }
        }
    }

    fun clearSensitivePinError() {
        _uiState.update { it.copy(sensitivePinError = null) }
    }

    fun verifySensitivePin(pin: String, onSuccess: () -> Unit) {
        if (_uiState.value.isVerifyingSensitivePin) return
        _uiState.update { it.copy(isVerifyingSensitivePin = true, sensitivePinError = null) }
        viewModelScope.launch {
            when (val result = verifyPin(pin)) {
                is Try.Success -> when (val outcome = result.value) {
                    PinVerificationResult.Success -> {
                        _uiState.update { it.copy(isVerifyingSensitivePin = false, sensitivePinError = null) }
                        onSuccess()
                    }

                    is PinVerificationResult.Invalid -> {
                        _uiState.update {
                            it.copy(
                                isVerifyingSensitivePin = false,
                                sensitivePinError = "PIN incorrecto. Te quedan ${outcome.remainingAttemptsBeforeLockout} intentos.",
                            )
                        }
                    }

                    is PinVerificationResult.LockedOut -> {
                        val seconds = ((outcome.lockoutUntilEpochMs - System.currentTimeMillis()) / 1000L).coerceAtLeast(1L)
                        _uiState.update {
                            it.copy(
                                isVerifyingSensitivePin = false,
                                sensitivePinError = "Demasiados intentos. Espera $seconds s e inténtalo de nuevo.",
                            )
                        }
                    }
                }

                is Try.Failure -> {
                    _uiState.update {
                        it.copy(
                            isVerifyingSensitivePin = false,
                            sensitivePinError = result.error.message,
                        )
                    }
                }
            }
        }
    }

    fun setCloudBackupFrequency(frequency: CloudBackupFrequency) {
        if (!featureFlags.cloudBackupEnabled) return
        val updated = _uiState.value.cloudBackupConfig.copy(frequency = frequency)
        viewModelScope.launch {
            when (val result = updateCloudBackupConfig(updated)) {
                is Try.Success -> _uiState.update { it.copy(cloudBackupConfig = updated) }
                is Try.Failure -> postMessage(result.error.message)
            }
        }
    }

    fun setCloudBackupWifiOnly(wifiOnly: Boolean) {
        if (!featureFlags.cloudBackupEnabled) return
        val updated = _uiState.value.cloudBackupConfig.copy(wifiOnly = wifiOnly)
        viewModelScope.launch {
            when (val result = updateCloudBackupConfig(updated)) {
                is Try.Success -> _uiState.update { it.copy(cloudBackupConfig = updated) }
                is Try.Failure -> postMessage(result.error.message)
            }
        }
    }

    fun setSaveCapturedPhotosToGallery(enabled: Boolean) {
        viewModelScope.launch {
            when (val result = updateSaveCapturedPhotosToGallery(enabled)) {
                is Try.Success -> Unit
                is Try.Failure -> postMessage(result.error.message)
            }
        }
    }

    fun clearCloudBackupState() {
        if (_uiState.value.cloudBackupState !is CloudBackupState.Working) {
            _uiState.update { it.copy(cloudBackupState = CloudBackupState.Idle) }
        }
    }

    fun downloadAiModel(option: LocalAiModelOption) {
        if (aiDownloadJob?.isActive == true) return
        aiDownloadJob = viewModelScope.launch {
            when (val result = downloadLocalAiModel(option)) {
                is Try.Success -> Unit
                is Try.Failure -> postMessage(result.error.message)
            }
        }
    }

    fun cancelAiDownload() {
        downloadLocalAiModel.cancel()
        aiDownloadJob?.cancel()
        aiDownloadJob = null
        postMessage("Descarga cancelada.")
    }

    fun importLocalAiModel(uriString: String) {
        viewModelScope.launch {
            when (val result = importLocalAiModelUseCase(uriString)) {
                is Try.Success -> postMessage("Modelo local cargado correctamente.")
                is Try.Failure -> postMessage(result.error.message)
            }
        }
    }

    fun deleteAiModel() {
        viewModelScope.launch {
            when (val result = deleteLocalAiModel()) {
                is Try.Success -> postMessage("Modelo offline eliminado.")
                is Try.Failure -> postMessage(result.error.message)
            }
        }
    }

    fun checkForUpdates() {
        if (_uiState.value.appUpdateStatus is AppUpdateStatus.Checking ||
            _uiState.value.appUpdateStatus is AppUpdateStatus.Downloading
        ) {
            return
        }
        viewModelScope.launch {
            checkForAppUpdatesUseCase(force = true)
        }
    }

    fun downloadAvailableUpdate() {
        if (updateDownloadJob?.isActive == true) return
        val release = when (val status = _uiState.value.appUpdateStatus) {
            is AppUpdateStatus.UpdateAvailable -> status.release
            is AppUpdateStatus.Error -> status.release
            else -> null
        } ?: return
        updateDownloadJob = viewModelScope.launch {
            downloadAppUpdateUseCase(release)
        }
    }

    fun cancelUpdateDownload() {
        downloadAppUpdateUseCase.cancel()
        updateDownloadJob?.cancel()
        updateDownloadJob = null
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        viewModelScope.launch {
            when (val result = setAutoCheckUpdatesUseCase(enabled)) {
                is Try.Success -> Unit
                is Try.Failure -> postMessage(result.error.message)
            }
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun postMessage(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }
}
