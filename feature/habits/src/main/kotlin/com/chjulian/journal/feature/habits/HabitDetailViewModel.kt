package com.chjulian.journal.feature.habits

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.domain.model.HabitActionPlan
import com.chjulian.journal.domain.model.HabitDetailData
import com.chjulian.journal.domain.model.HabitDirection
import com.chjulian.journal.domain.model.HabitIconKey
import com.chjulian.journal.domain.model.HabitJournalSummary
import com.chjulian.journal.domain.model.HabitType
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.domain.usecase.BuildHabitReflectionForJournalUseCase
import com.chjulian.journal.domain.usecase.ObserveHabitDetailUseCase
import com.chjulian.journal.domain.usecase.SaveHabitActionPlanUseCase
import com.chjulian.journal.domain.usecase.SaveHabitUseCase
import com.chjulian.journal.feature.habits.ui.ActionPlanField
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

// Not annotated @Immutable / @Stable because HabitDetailData contains a List.
data class HabitDetailUiState(
    val detail: HabitDetailData? = null,
    val draftPlan: HabitActionPlan = HabitActionPlan(),
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val showEditHabitSheet: Boolean = false,
    val statusMessage: String? = null,
) {
    val hasUnsavedChanges: Boolean
        get() = detail != null && draftPlan != detail.habit.actionPlan
}

@HiltViewModel
class HabitDetailViewModel @Inject constructor(
    private val observeHabitDetail: ObserveHabitDetailUseCase,
    private val saveHabitActionPlan: SaveHabitActionPlanUseCase,
    private val saveHabitUseCase: SaveHabitUseCase,
    private val buildHabitReflection: BuildHabitReflectionForJournalUseCase,
    private val clock: Clock,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HabitDetailUiState())
    val uiState: StateFlow<HabitDetailUiState> = _uiState.asStateFlow()

    private var boundHabitId: String? = null
    private var observeJob: Job? = null
    private var planInitialized = false

    val todayEpochDay: Long
        get() = Instant.ofEpochMilli(clock.nowEpochMillis())
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .toEpochDay()

    fun bindHabit(habitId: String) {
        if (habitId.isBlank() || boundHabitId == habitId) return
        boundHabitId = habitId
        planInitialized = false
        observeJob?.cancel()
        _uiState.update { it.copy(isLoading = true) }

        observeJob = viewModelScope.launch {
            observeHabitDetail(habitId = habitId, todayEpochDay = todayEpochDay).collect { detail ->
                _uiState.update { state ->
                    val shouldSyncPlan = !planInitialized || !state.hasUnsavedChanges
                    val nextPlan = if (detail != null && shouldSyncPlan) {
                        planInitialized = true
                        detail.habit.actionPlan
                    } else {
                        state.draftPlan
                    }
                    state.copy(
                        detail = detail,
                        draftPlan = nextPlan,
                        isLoading = false,
                    )
                }
            }
        }
    }

    fun updateIdentity(value: String) {
        _uiState.update { state ->
            state.copy(
                draftPlan = state.draftPlan.copy(
                    identityStatement = value.take(SaveHabitActionPlanUseCase.MAX_IDENTITY_LENGTH),
                ),
            )
        }
    }

    fun updateCuePlan(value: String) {
        _uiState.update { state ->
            state.copy(
                draftPlan = state.draftPlan.copy(
                    cuePlan = value.take(SaveHabitActionPlanUseCase.MAX_FIELD_LENGTH),
                ),
            )
        }
    }

    fun updateMotivationPlan(value: String) {
        _uiState.update { state ->
            state.copy(
                draftPlan = state.draftPlan.copy(
                    motivationPlan = value.take(SaveHabitActionPlanUseCase.MAX_FIELD_LENGTH),
                ),
            )
        }
    }

    fun updateFrictionPlan(value: String) {
        _uiState.update { state ->
            state.copy(
                draftPlan = state.draftPlan.copy(
                    frictionPlan = value.take(SaveHabitActionPlanUseCase.MAX_FIELD_LENGTH),
                ),
            )
        }
    }

    fun updateRewardPlan(value: String) {
        _uiState.update { state ->
            state.copy(
                draftPlan = state.draftPlan.copy(
                    rewardPlan = value.take(SaveHabitActionPlanUseCase.MAX_FIELD_LENGTH),
                ),
            )
        }
    }

    internal fun applySuggestionChip(field: ActionPlanField, suggestion: String) {
        val current = _uiState.value.draftPlan
        val maxLen = if (field == ActionPlanField.IDENTITY) {
            SaveHabitActionPlanUseCase.MAX_IDENTITY_LENGTH
        } else {
            SaveHabitActionPlanUseCase.MAX_FIELD_LENGTH
        }
        val currentValue = when (field) {
            ActionPlanField.IDENTITY -> current.identityStatement
            ActionPlanField.CUE -> current.cuePlan
            ActionPlanField.MOTIVATION -> current.motivationPlan
            ActionPlanField.FRICTION -> current.frictionPlan
            ActionPlanField.REWARD -> current.rewardPlan
        }.trim()

        val updated = when {
            currentValue.isEmpty() -> suggestion
            currentValue.contains(suggestion, ignoreCase = true) -> currentValue
            else -> "$currentValue · $suggestion"
        }.take(maxLen)

        when (field) {
            ActionPlanField.IDENTITY -> updateIdentity(updated)
            ActionPlanField.CUE -> updateCuePlan(updated)
            ActionPlanField.MOTIVATION -> updateMotivationPlan(updated)
            ActionPlanField.FRICTION -> updateFrictionPlan(updated)
            ActionPlanField.REWARD -> updateRewardPlan(updated)
        }
    }

    fun saveActionPlan() {
        val habitId = _uiState.value.detail?.habit?.id ?: return
        if (_uiState.value.isSaving) return
        val draft = _uiState.value.draftPlan
        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            when (val result = saveHabitActionPlan(habitId = habitId, actionPlan = draft)) {
                is Try.Success -> _uiState.update { state ->
                    val normalized = HabitActionPlan(
                        identityStatement = draft.identityStatement.trim()
                            .take(SaveHabitActionPlanUseCase.MAX_IDENTITY_LENGTH),
                        cuePlan = draft.cuePlan.trim().take(SaveHabitActionPlanUseCase.MAX_FIELD_LENGTH),
                        motivationPlan = draft.motivationPlan.trim()
                            .take(SaveHabitActionPlanUseCase.MAX_FIELD_LENGTH),
                        frictionPlan = draft.frictionPlan.trim()
                            .take(SaveHabitActionPlanUseCase.MAX_FIELD_LENGTH),
                        rewardPlan = draft.rewardPlan.trim()
                            .take(SaveHabitActionPlanUseCase.MAX_FIELD_LENGTH),
                    )
                    state.copy(
                        isSaving = false,
                        draftPlan = normalized,
                        detail = state.detail?.copy(
                            habit = state.detail.habit.copy(actionPlan = normalized),
                        ),
                        statusMessage = "Plan de acción guardado.",
                    )
                }

                is Try.Failure -> _uiState.update {
                    it.copy(
                        isSaving = false,
                        statusMessage = result.error.message,
                    )
                }
            }
        }
    }

    fun openEditHabitSheet() {
        _uiState.update { it.copy(showEditHabitSheet = true) }
    }

    fun dismissEditHabitSheet() {
        _uiState.update { it.copy(showEditHabitSheet = false) }
    }

    fun saveHabitMetadata(
        name: String,
        description: String,
        direction: HabitDirection,
        type: HabitType,
        targetCount: Int,
        unit: String,
        scheduledDays: Set<Int>,
        shapeToken: ProfileAvatarShape,
        colorSeedArgb: Long,
        iconKey: HabitIconKey,
    ) {
        val existing = _uiState.value.detail?.habit ?: return
        val updated = existing.copy(
            name = name,
            description = description,
            direction = direction,
            type = type,
            targetCount = targetCount,
            unit = unit,
            scheduledDays = scheduledDays,
            shapeToken = shapeToken,
            colorSeedArgb = colorSeedArgb,
            iconKey = iconKey,
            updatedAtEpochMs = clock.nowEpochMillis(),
        )
        viewModelScope.launch {
            when (val result = saveHabitUseCase(updated)) {
                is Try.Success -> _uiState.update {
                    it.copy(
                        showEditHabitSheet = false,
                        statusMessage = "Hábito actualizado.",
                    )
                }

                is Try.Failure -> _uiState.update {
                    it.copy(statusMessage = result.error.message)
                }
            }
        }
    }

    fun buildReflectionForJournal(): HabitJournalSummary? {
        val detail = _uiState.value.detail ?: return null
        val mergedDetail = detail.copy(
            habit = detail.habit.copy(actionPlan = _uiState.value.draftPlan),
        )
        return buildHabitReflection(mergedDetail)
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
