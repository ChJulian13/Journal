package com.chjulian.journal.feature.profile

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.domain.model.AvatarMode
import com.chjulian.journal.domain.model.CloudBackupConfig
import com.chjulian.journal.domain.model.LocalAiModelStatus
import com.chjulian.journal.domain.model.ProfileAvatarIconKey
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.domain.model.ProfileOverview
import com.chjulian.journal.domain.model.SecurityConfig
import com.chjulian.journal.domain.model.StorageBreakdown
import com.chjulian.journal.domain.model.UserGoal
import com.chjulian.journal.domain.model.WeeklyGoalRecord
import com.chjulian.journal.domain.usecase.ClearProfileAvatarUseCase
import com.chjulian.journal.domain.usecase.GetStorageBreakdownUseCase
import com.chjulian.journal.domain.usecase.ImportProfileAvatarUseCase
import com.chjulian.journal.domain.usecase.ObserveCloudBackupConfigUseCase
import com.chjulian.journal.domain.usecase.ObserveLocalAiStatusUseCase
import com.chjulian.journal.domain.usecase.ObserveProfileOverviewUseCase
import com.chjulian.journal.domain.usecase.ObserveSecurityConfigUseCase
import com.chjulian.journal.domain.usecase.SyncWeeklyGoalHistoryUseCase
import com.chjulian.journal.domain.usecase.UpdateProfileIdentityUseCase
import com.chjulian.journal.domain.usecase.UpdateSelectedGoalsUseCase
import com.chjulian.journal.domain.usecase.UpdateWeeklyGoalUseCase
import com.chjulian.journal.resources.R as StringsR
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ProfileStatusMessage {
    data class Resource(@StringRes val resId: Int) : ProfileStatusMessage
    data class Text(val value: String) : ProfileStatusMessage
}

// Not annotated @Immutable / @Stable because ProfileOverview holds collection properties.
data class ProfileUiState(
    val overview: ProfileOverview = ProfileOverview(),
    val securityConfig: SecurityConfig = SecurityConfig(),
    val cloudBackupConfig: CloudBackupConfig = CloudBackupConfig(),
    val localAiStatus: LocalAiModelStatus = LocalAiModelStatus.NotInstalled,
    val storageBreakdown: StorageBreakdown = StorageBreakdown(),
    val isLoading: Boolean = true,
    val showEditIdentitySheet: Boolean = false,
    val showStorageSheet: Boolean = false,
    val isImportingAvatar: Boolean = false,
    val statusMessage: ProfileStatusMessage? = null,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val observeProfileOverview: ObserveProfileOverviewUseCase,
    private val syncWeeklyGoalHistory: SyncWeeklyGoalHistoryUseCase,
    private val updateProfileIdentity: UpdateProfileIdentityUseCase,
    private val importProfileAvatar: ImportProfileAvatarUseCase,
    private val clearProfileAvatar: ClearProfileAvatarUseCase,
    private val updateSelectedGoals: UpdateSelectedGoalsUseCase,
    private val updateWeeklyGoal: UpdateWeeklyGoalUseCase,
    private val getStorageBreakdown: GetStorageBreakdownUseCase,
    private val observeSecurityConfig: ObserveSecurityConfigUseCase,
    private val observeCloudBackupConfig: ObserveCloudBackupConfigUseCase,
    private val observeLocalAiStatus: ObserveLocalAiStatusUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private val weeklyHistorySyncTrigger = MutableStateFlow<List<WeeklyGoalRecord>>(emptyList())

    init {
        viewModelScope.launch {
            observeProfileOverview().collect { overview ->
                _uiState.update { state ->
                    state.copy(
                        overview = overview,
                        isLoading = false,
                    )
                }
                weeklyHistorySyncTrigger.value = overview.weeklyHistory
            }
        }
        viewModelScope.launch {
            weeklyHistorySyncTrigger
                .distinctUntilChangedBy { records ->
                    records.map { record ->
                        Triple(record.weekStartEpochDay, record.targetDays, record.completedDays)
                    }
                }
                .collect { records ->
                    if (records.isNotEmpty()) {
                        syncWeeklyGoalHistory(records)
                    }
                }
        }
        viewModelScope.launch {
            observeSecurityConfig().collect { config ->
                _uiState.update { it.copy(securityConfig = config) }
            }
        }
        viewModelScope.launch {
            observeCloudBackupConfig().collect { config ->
                _uiState.update { it.copy(cloudBackupConfig = config) }
            }
        }
        viewModelScope.launch {
            observeLocalAiStatus().collect { status ->
                _uiState.update { it.copy(localAiStatus = status) }
            }
        }
        refreshStorage()
    }

    fun openEditIdentity() {
        _uiState.update { it.copy(showEditIdentitySheet = true) }
    }

    fun dismissEditIdentity() {
        _uiState.update { it.copy(showEditIdentitySheet = false) }
    }

    fun saveIdentity(
        displayName: String,
        motto: String,
        avatarMode: AvatarMode,
        avatarIconKey: ProfileAvatarIconKey,
        avatarShape: ProfileAvatarShape,
    ) {
        viewModelScope.launch {
            when (
                val result = updateProfileIdentity(
                    displayName = displayName,
                    motto = motto,
                    avatarMode = avatarMode,
                    avatarIconKey = avatarIconKey,
                    avatarShape = avatarShape,
                )
            ) {
                is Try.Success -> _uiState.update {
                    it.copy(
                        showEditIdentitySheet = false,
                        statusMessage = ProfileStatusMessage.Resource(StringsR.string.profile_status_updated),
                    )
                }

                is Try.Failure -> _uiState.update {
                    it.copy(statusMessage = ProfileStatusMessage.Text(result.error.message))
                }
            }
        }
    }

    fun importAvatarPhoto(uriString: String) {
        if (uriString.isBlank()) return
        _uiState.update { it.copy(isImportingAvatar = true) }
        viewModelScope.launch {
            when (val result = importProfileAvatar(uriString)) {
                is Try.Success -> {
                    _uiState.update {
                        it.copy(
                            isImportingAvatar = false,
                            statusMessage = ProfileStatusMessage.Resource(StringsR.string.profile_status_photo_updated),
                        )
                    }
                    refreshStorage()
                }

                is Try.Failure -> _uiState.update {
                    it.copy(
                        isImportingAvatar = false,
                        statusMessage = ProfileStatusMessage.Text(result.error.message),
                    )
                }
            }
        }
    }

    fun clearAvatarPhoto() {
        viewModelScope.launch {
            when (val result = clearProfileAvatar()) {
                is Try.Success -> {
                    _uiState.update {
                        it.copy(
                            statusMessage = ProfileStatusMessage.Resource(StringsR.string.profile_status_photo_removed),
                        )
                    }
                    refreshStorage()
                }

                is Try.Failure -> _uiState.update {
                    it.copy(statusMessage = ProfileStatusMessage.Text(result.error.message))
                }
            }
        }
    }

    fun toggleGoal(goal: UserGoal) {
        val previous = _uiState.value.overview.selectedGoals
        val updated = if (goal in previous) previous - goal else previous + goal
        _uiState.update { state ->
            state.copy(overview = state.overview.copy(selectedGoals = updated))
        }
        viewModelScope.launch {
            when (val result = updateSelectedGoals(updated)) {
                is Try.Success -> Unit
                is Try.Failure -> _uiState.update { state ->
                    state.copy(
                        overview = state.overview.copy(selectedGoals = previous),
                        statusMessage = ProfileStatusMessage.Text(result.error.message),
                    )
                }
            }
        }
    }

    fun setWeeklyGoalDays(days: Int) {
        viewModelScope.launch {
            when (val result = updateWeeklyGoal(days)) {
                is Try.Success -> _uiState.update { state ->
                    state.copy(
                        overview = state.overview.copy(
                            profile = state.overview.profile.copy(weeklyGoalDays = days),
                        ),
                    )
                }

                is Try.Failure -> _uiState.update {
                    it.copy(statusMessage = ProfileStatusMessage.Text(result.error.message))
                }
            }
        }
    }

    fun openStorageSheet() {
        _uiState.update { it.copy(showStorageSheet = true) }
        refreshStorage()
    }

    fun dismissStorageSheet() {
        _uiState.update { it.copy(showStorageSheet = false) }
    }

    fun refreshStorage() {
        viewModelScope.launch {
            when (val result = getStorageBreakdown()) {
                is Try.Success -> _uiState.update {
                    it.copy(storageBreakdown = result.value)
                }

                is Try.Failure -> Unit
            }
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
