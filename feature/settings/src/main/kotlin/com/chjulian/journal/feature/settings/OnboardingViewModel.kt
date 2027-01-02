package com.chjulian.journal.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chjulian.journal.core.config.JournalFeatureFlags
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.domain.model.AppColorScheme
import com.chjulian.journal.domain.model.AppStartDestination
import com.chjulian.journal.domain.model.AppThemeMode
import com.chjulian.journal.domain.model.AvatarMode
import com.chjulian.journal.domain.model.BackupImportSummary
import com.chjulian.journal.domain.model.CloudBackupConfig
import com.chjulian.journal.domain.model.CloudBackupFrequency
import com.chjulian.journal.domain.model.EntriesLayoutMode
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.domain.model.ReminderConfig
import com.chjulian.journal.domain.model.UserGoal
import com.chjulian.journal.domain.usecase.BackupToDriveUseCase
import com.chjulian.journal.domain.usecase.ClearProfileAvatarUseCase
import com.chjulian.journal.domain.usecase.CompleteOnboardingUseCase
import com.chjulian.journal.domain.usecase.ImportLocalZipUseCase
import com.chjulian.journal.domain.usecase.ImportProfileAvatarUseCase
import com.chjulian.journal.domain.usecase.ObserveCloudBackupConfigUseCase
import com.chjulian.journal.domain.usecase.ObserveUserPreferencesUseCase
import com.chjulian.journal.domain.usecase.RestoreFromDriveUseCase
import com.chjulian.journal.domain.usecase.SaveReminderConfigUseCase
import com.chjulian.journal.domain.usecase.SetupPinUseCase
import com.chjulian.journal.domain.usecase.UpdateAppearancePreferencesUseCase
import com.chjulian.journal.domain.usecase.UpdateCloudBackupConfigUseCase
import com.chjulian.journal.domain.usecase.UpdateProfileIdentityUseCase
import com.chjulian.journal.domain.usecase.UpdateSecurityConfigUseCase
import com.chjulian.journal.domain.usecase.UpdateWeeklyGoalUseCase
import com.chjulian.journal.feature.settings.ui.SettingsText
import com.chjulian.journal.resources.R as StringsR
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// Not annotated @Immutable / @Stable because selectedGoals is a Set.
data class OnboardingUiState(
    val step: Int = 0,
    val displayName: String = "",
    val avatarMode: AvatarMode = AvatarMode.INITIALS,
    val avatarShape: ProfileAvatarShape = ProfileAvatarShape.COOKIE_9,
    val avatarPhotoRelativePath: String? = null,
    val isImportingAvatar: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val colorScheme: AppColorScheme = AppColorScheme.DYNAMIC,
    val pureBlackDark: Boolean = false,
    val entriesLayoutMode: EntriesLayoutMode = EntriesLayoutMode.CARDS,
    val startDestination: AppStartDestination = AppStartDestination.HOME,
    val selectedGoals: Set<UserGoal> = emptySet(),
    val weeklyGoalDays: Int = 4,
    val selectedReminderSlotId: String? = null,
    val enableAppLock: Boolean = false,
    val hasPinConfigured: Boolean = false,
    val biometricEnabled: Boolean = false,
    val enableFlagSecure: Boolean = false,
    val cloudBackupEnabled: Boolean = false,
    val cloudBackupConfig: CloudBackupConfig = CloudBackupConfig(),
    val enableAutoBackupWifi: Boolean = false,
    val isBackingUpToDrive: Boolean = false,
    val cloudBackupError: String? = null,
    val showRestoreSheet: Boolean = false,
    val isRestoringBackup: Boolean = false,
    val restoreProgressMessage: SettingsText? = null,
    val restoreSuccessSummary: BackupImportSummary? = null,
    val restoreErrorMessage: String? = null,
    val showPinSetupDialog: Boolean = false,
    val pinError: String? = null,
    val isCompleting: Boolean = false,
    val completed: Boolean = false,
    val statusMessage: String? = null,
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val observeUserPreferences: ObserveUserPreferencesUseCase,
    private val updateAppearancePreferences: UpdateAppearancePreferencesUseCase,
    private val updateProfileIdentity: UpdateProfileIdentityUseCase,
    private val importProfileAvatar: ImportProfileAvatarUseCase,
    private val clearProfileAvatar: ClearProfileAvatarUseCase,
    private val updateWeeklyGoal: UpdateWeeklyGoalUseCase,
    private val saveReminderConfig: SaveReminderConfigUseCase,
    private val setupPin: SetupPinUseCase,
    private val updateSecurityConfig: UpdateSecurityConfigUseCase,
    private val backupToDriveUseCase: BackupToDriveUseCase,
    private val restoreFromDriveUseCase: RestoreFromDriveUseCase,
    private val importLocalZip: ImportLocalZipUseCase,
    private val observeCloudBackupConfig: ObserveCloudBackupConfigUseCase,
    private val updateCloudBackupConfig: UpdateCloudBackupConfigUseCase,
    private val completeOnboarding: CompleteOnboardingUseCase,
    private val featureFlags: JournalFeatureFlags,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        OnboardingUiState(cloudBackupEnabled = featureFlags.cloudBackupEnabled),
    )
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            observeUserPreferences().collect { prefs ->
                _uiState.update { state ->
                    state.copy(
                        themeMode = prefs.themeMode,
                        colorScheme = prefs.colorScheme,
                        pureBlackDark = prefs.pureBlackDark,
                        entriesLayoutMode = prefs.entriesLayoutMode,
                        startDestination = prefs.startDestination,
                    )
                }
            }
        }
        if (featureFlags.cloudBackupEnabled) {
            viewModelScope.launch {
                observeCloudBackupConfig().collect { config ->
                    _uiState.update { state ->
                        state.copy(
                            cloudBackupConfig = config,
                            enableAutoBackupWifi = if (config.connected) {
                                config.frequency.isAutomatic
                            } else {
                                state.enableAutoBackupWifi
                            },
                        )
                    }
                }
            }
        }
    }

    fun nextStep() {
        _uiState.update { state ->
            state.copy(step = (state.step + 1).coerceAtMost(LAST_STEP))
        }
    }

    fun previousStep() {
        _uiState.update { state ->
            state.copy(step = (state.step - 1).coerceAtLeast(0))
        }
    }

    fun updateDisplayName(name: String) {
        _uiState.update { state ->
            state.copy(displayName = name.take(UpdateProfileIdentityUseCase.MAX_DISPLAY_NAME_LENGTH))
        }
    }

    fun selectAvatarShape(shape: ProfileAvatarShape) {
        _uiState.update { it.copy(avatarShape = shape) }
    }

    fun importAvatarPhoto(uriString: String) {
        if (uriString.isBlank()) return
        _uiState.update { it.copy(isImportingAvatar = true) }
        viewModelScope.launch {
            when (val result = importProfileAvatar(uriString)) {
                is Try.Success -> _uiState.update {
                    it.copy(
                        avatarPhotoRelativePath = result.value,
                        avatarMode = AvatarMode.PHOTO,
                        isImportingAvatar = false,
                    )
                }

                is Try.Failure -> _uiState.update {
                    it.copy(
                        isImportingAvatar = false,
                        statusMessage = result.error.message,
                    )
                }
            }
        }
    }

    fun clearAvatarPhoto() {
        viewModelScope.launch {
            when (val result = clearProfileAvatar()) {
                is Try.Success -> _uiState.update {
                    it.copy(
                        avatarPhotoRelativePath = null,
                        avatarMode = AvatarMode.INITIALS,
                    )
                }

                is Try.Failure -> _uiState.update {
                    it.copy(statusMessage = result.error.message)
                }
            }
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
        viewModelScope.launch {
            updateAppearancePreferences.setThemeMode(mode)
        }
    }

    fun setColorScheme(scheme: AppColorScheme) {
        _uiState.update { it.copy(colorScheme = scheme) }
        viewModelScope.launch {
            updateAppearancePreferences.setColorScheme(scheme)
        }
    }

    fun setPureBlackDark(enabled: Boolean) {
        _uiState.update { it.copy(pureBlackDark = enabled) }
        viewModelScope.launch {
            updateAppearancePreferences.setPureBlackDark(enabled)
        }
    }

    fun setEntriesLayoutMode(mode: EntriesLayoutMode) {
        _uiState.update { it.copy(entriesLayoutMode = mode) }
        viewModelScope.launch {
            updateAppearancePreferences.setEntriesLayoutMode(mode)
        }
    }

    fun setStartDestination(destination: AppStartDestination) {
        _uiState.update { it.copy(startDestination = destination) }
        viewModelScope.launch {
            updateAppearancePreferences.setStartDestination(destination)
        }
    }

    fun toggleGoal(goal: UserGoal) {
        _uiState.update { state ->
            val updated = if (goal in state.selectedGoals) {
                state.selectedGoals - goal
            } else {
                state.selectedGoals + goal
            }
            state.copy(selectedGoals = updated)
        }
    }

    fun setWeeklyGoalDays(days: Int) {
        _uiState.update { it.copy(weeklyGoalDays = days.coerceIn(1, 7)) }
    }

    fun selectReminderSlot(slotId: String?) {
        _uiState.update { state ->
            val next = if (slotId != null && state.selectedReminderSlotId == slotId) {
                null
            } else {
                slotId
            }
            state.copy(selectedReminderSlotId = next)
        }
    }

    fun setEnableAutoBackupWifi(enabled: Boolean) {
        _uiState.update { it.copy(enableAutoBackupWifi = enabled) }
    }

    fun clearCloudBackupError() {
        _uiState.update { it.copy(cloudBackupError = null) }
    }

    fun backupToDrive(accessToken: String, passphrase: String) {
        if (!featureFlags.cloudBackupEnabled) return
        val current = _uiState.value
        if (current.isBackingUpToDrive) return
        _uiState.update {
            it.copy(
                isBackingUpToDrive = true,
                cloudBackupError = null,
            )
        }
        viewModelScope.launch {
            updateProfileIdentity(
                displayName = current.displayName,
                motto = "",
                avatarMode = current.avatarMode,
                avatarIconKey = UpdateProfileIdentityUseCase.DEFAULT_ICON_KEY,
                avatarShape = current.avatarShape,
            )
            updateWeeklyGoal(current.weeklyGoalDays)
            when (val result = backupToDriveUseCase(accessToken, passphrase)) {
                is Try.Success -> {
                    val updatedConfig = _uiState.value.cloudBackupConfig.copy(
                        connected = true,
                        lastBackupEpochMs = result.value,
                        frequency = CloudBackupFrequency.DAILY,
                        wifiOnly = true,
                    )
                    updateCloudBackupConfig(updatedConfig)
                    _uiState.update {
                        it.copy(
                            isBackingUpToDrive = false,
                            cloudBackupError = null,
                            cloudBackupConfig = updatedConfig,
                            enableAutoBackupWifi = true,
                        )
                    }
                }

                is Try.Failure -> _uiState.update {
                    it.copy(
                        isBackingUpToDrive = false,
                        cloudBackupError = result.error.message,
                    )
                }
            }
        }
    }

    fun openRestoreSheet() {
        _uiState.update { it.copy(showRestoreSheet = true, restoreErrorMessage = null) }
    }

    fun dismissRestoreSheet() {
        if (_uiState.value.isRestoringBackup) return
        _uiState.update { it.copy(showRestoreSheet = false, restoreErrorMessage = null) }
    }

    fun clearRestoreError() {
        _uiState.update { it.copy(restoreErrorMessage = null) }
    }

    fun restoreFromDrive(accessToken: String, passphrase: String) {
        if (!featureFlags.cloudBackupEnabled) return
        if (_uiState.value.isRestoringBackup) return
        _uiState.update {
            it.copy(
                isRestoringBackup = true,
                restoreProgressMessage = SettingsText.Resource(StringsR.string.onboarding_restore_progress_drive),
                restoreErrorMessage = null,
            )
        }
        viewModelScope.launch {
            when (val result = restoreFromDriveUseCase(accessToken, passphrase)) {
                is Try.Success -> _uiState.update {
                    it.copy(
                        isRestoringBackup = false,
                        restoreProgressMessage = null,
                        restoreSuccessSummary = result.value,
                        restoreErrorMessage = null,
                    )
                }

                is Try.Failure -> _uiState.update {
                    it.copy(
                        isRestoringBackup = false,
                        restoreProgressMessage = null,
                        restoreErrorMessage = result.error.message,
                    )
                }
            }
        }
    }

    fun importLocalBackup(uriString: String) {
        if (uriString.isBlank() || _uiState.value.isRestoringBackup) return
        _uiState.update {
            it.copy(
                isRestoringBackup = true,
                restoreProgressMessage = SettingsText.Resource(StringsR.string.onboarding_restore_progress_local),
                restoreErrorMessage = null,
            )
        }
        viewModelScope.launch {
            when (val result = importLocalZip(uriString)) {
                is Try.Success -> _uiState.update {
                    it.copy(
                        isRestoringBackup = false,
                        restoreProgressMessage = null,
                        restoreSuccessSummary = result.value,
                        restoreErrorMessage = null,
                    )
                }

                is Try.Failure -> _uiState.update {
                    it.copy(
                        isRestoringBackup = false,
                        restoreProgressMessage = null,
                        restoreErrorMessage = result.error.message,
                    )
                }
            }
        }
    }

    fun completeAfterRestore() {
        val current = _uiState.value
        if (current.isCompleting || current.isRestoringBackup) return
        _uiState.update { it.copy(showRestoreSheet = false, isCompleting = true) }
        viewModelScope.launch {
            when (val result = completeOnboarding(current.selectedGoals)) {
                is Try.Success -> _uiState.update { it.copy(isCompleting = false, completed = true) }
                is Try.Failure -> _uiState.update {
                    it.copy(isCompleting = false, statusMessage = result.error.message)
                }
            }
        }
    }

    fun setEnableFlagSecure(enabled: Boolean) {
        _uiState.update { it.copy(enableFlagSecure = enabled) }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        _uiState.update { it.copy(biometricEnabled = enabled) }
    }

    fun setEnableAppLock(enabled: Boolean) {
        if (enabled && !_uiState.value.hasPinConfigured) {
            _uiState.update { it.copy(showPinSetupDialog = true, pinError = null) }
        } else {
            _uiState.update { state ->
                state.copy(
                    enableAppLock = enabled,
                    biometricEnabled = if (enabled) state.biometricEnabled else false,
                )
            }
        }
    }

    fun openPinSetupDialog() {
        _uiState.update { it.copy(showPinSetupDialog = true, pinError = null) }
    }

    fun dismissPinSetupDialog() {
        _uiState.update {
            it.copy(
                showPinSetupDialog = false,
                pinError = null,
                enableAppLock = it.hasPinConfigured && it.enableAppLock,
            )
        }
    }

    fun onPinConfigured(pin: String, confirmation: String) {
        viewModelScope.launch {
            when (val result = setupPin(pin, confirmation)) {
                is Try.Success -> {
                    _uiState.update {
                        it.copy(
                            hasPinConfigured = true,
                            enableAppLock = true,
                            showPinSetupDialog = false,
                            pinError = null,
                        )
                    }
                }

                is Try.Failure -> {
                    _uiState.update { it.copy(pinError = result.error.message) }
                }
            }
        }
    }

    fun skipOnboarding() {
        val current = _uiState.value
        if (current.isCompleting) return
        _uiState.update { it.copy(isCompleting = true) }
        viewModelScope.launch {
            when (val result = completeOnboarding(current.selectedGoals)) {
                is Try.Success -> _uiState.update { it.copy(isCompleting = false, completed = true) }
                is Try.Failure -> _uiState.update {
                    it.copy(isCompleting = false, statusMessage = result.error.message)
                }
            }
        }
    }

    fun finishOnboarding() {
        val current = _uiState.value
        if (current.isCompleting) return
        if (current.enableAppLock && !current.hasPinConfigured) {
            _uiState.update { it.copy(showPinSetupDialog = true, pinError = null) }
            return
        }

        _uiState.update { it.copy(isCompleting = true) }
        viewModelScope.launch {
            updateProfileIdentity(
                displayName = current.displayName,
                motto = "",
                avatarMode = current.avatarMode,
                avatarIconKey = UpdateProfileIdentityUseCase.DEFAULT_ICON_KEY,
                avatarShape = current.avatarShape,
            )
            updateWeeklyGoal(current.weeklyGoalDays)
            if (current.selectedReminderSlotId != null) {
                val reminderConfig = ReminderConfig(
                    slots = ReminderConfig.defaultSlots().map { slot ->
                        slot.copy(enabled = slot.id == current.selectedReminderSlotId)
                    },
                    skipIfWrittenToday = true,
                )
                saveReminderConfig(reminderConfig)
            }
            updateSecurityConfig.setFlagSecureEnabled(current.enableFlagSecure)
            if (current.hasPinConfigured) {
                updateSecurityConfig.setAppLockEnabled(current.enableAppLock)
                updateSecurityConfig.setBiometricEnabled(current.enableAppLock && current.biometricEnabled)
            }
            if (featureFlags.cloudBackupEnabled &&
                (current.cloudBackupConfig.connected || current.enableAutoBackupWifi)
            ) {
                updateCloudBackupConfig(
                    current.cloudBackupConfig.copy(
                        frequency = if (current.enableAutoBackupWifi) {
                            CloudBackupFrequency.DAILY
                        } else {
                            CloudBackupFrequency.MANUAL_ONLY
                        },
                        wifiOnly = true,
                    ),
                )
            }
            when (val result = completeOnboarding(current.selectedGoals)) {
                is Try.Success -> {
                    _uiState.update { it.copy(isCompleting = false, completed = true) }
                }

                is Try.Failure -> {
                    _uiState.update {
                        it.copy(isCompleting = false, statusMessage = result.error.message)
                    }
                }
            }
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    companion object {
        const val TOTAL_STEPS = 5
        const val LAST_STEP = TOTAL_STEPS - 1
    }
}
