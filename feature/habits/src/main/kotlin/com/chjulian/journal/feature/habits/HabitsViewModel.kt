package com.chjulian.journal.feature.habits

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.core.time.IdGenerator
import com.chjulian.journal.domain.model.Habit
import com.chjulian.journal.domain.model.HabitDailyItem
import com.chjulian.journal.domain.model.HabitDirection
import com.chjulian.journal.domain.model.HabitIconKey
import com.chjulian.journal.domain.model.HabitJournalSummary
import com.chjulian.journal.domain.model.HabitType
import com.chjulian.journal.domain.model.HabitsOverview
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.domain.usecase.BuildHabitSummaryForJournalUseCase
import com.chjulian.journal.domain.usecase.DeleteOrArchiveHabitUseCase
import com.chjulian.journal.domain.usecase.ObserveArchivedHabitsUseCase
import com.chjulian.journal.domain.usecase.ObserveHabitsOverviewUseCase
import com.chjulian.journal.domain.usecase.SaveHabitUseCase
import com.chjulian.journal.domain.usecase.ToggleOrIncrementHabitUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

// Not annotated @Immutable / @Stable because HabitsOverview holds List and Map properties.
data class HabitsUiState(
    val overview: HabitsOverview,
    val archivedHabits: List<Habit> = emptyList(),
    val isLoading: Boolean = true,
    val showEditorSheet: Boolean = false,
    val showArchivedSheet: Boolean = false,
    val editingHabit: Habit? = null,
    val statusMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HabitsViewModel @Inject constructor(
    private val observeHabitsOverview: ObserveHabitsOverviewUseCase,
    private val observeArchivedHabits: ObserveArchivedHabitsUseCase,
    private val saveHabitUseCase: SaveHabitUseCase,
    private val toggleOrIncrementHabit: ToggleOrIncrementHabitUseCase,
    private val deleteOrArchiveHabit: DeleteOrArchiveHabitUseCase,
    private val buildHabitSummary: BuildHabitSummaryForJournalUseCase,
    private val clock: Clock,
    private val idGenerator: IdGenerator,
) : ViewModel() {

    private val initialEpochDay: Long = Instant.ofEpochMilli(clock.nowEpochMillis())
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .toEpochDay()

    private val _selectedEpochDay = MutableStateFlow(initialEpochDay)

    private val _uiState = MutableStateFlow(
        HabitsUiState(
            overview = HabitsOverview(selectedEpochDay = initialEpochDay),
            isLoading = true,
        ),
    )
    val uiState: StateFlow<HabitsUiState> = _uiState.asStateFlow()

    val todayEpochDay: Long
        get() = Instant.ofEpochMilli(clock.nowEpochMillis())
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .toEpochDay()

    init {
        viewModelScope.launch {
            _selectedEpochDay
                .flatMapLatest { epochDay -> observeHabitsOverview(epochDay) }
                .collect { overview ->
                    _uiState.update { state ->
                        state.copy(
                            overview = overview,
                            isLoading = false,
                        )
                    }
                }
        }
        viewModelScope.launch {
            observeArchivedHabits().collect { archived ->
                _uiState.update { state ->
                    state.copy(archivedHabits = archived)
                }
            }
        }
    }

    fun selectDate(epochDay: Long) {
        if (_selectedEpochDay.value == epochDay) return
        _uiState.update { state ->
            state.copy(
                overview = state.overview.copy(selectedEpochDay = epochDay),
            )
        }
        _selectedEpochDay.value = epochDay
    }

    fun toggleBinaryHabit(item: HabitDailyItem) {
        val epochDay = _selectedEpochDay.value
        viewModelScope.launch {
            when (
                val result = toggleOrIncrementHabit.toggleBinary(
                    habit = item.habit,
                    epochDay = epochDay,
                    currentlyCompleted = item.isCompleted,
                )
            ) {
                is Try.Success -> Unit
                is Try.Failure -> _uiState.update {
                    it.copy(statusMessage = result.error.message)
                }
            }
        }
    }

    fun incrementQuantitativeHabit(item: HabitDailyItem) {
        val epochDay = _selectedEpochDay.value
        val nextValue = item.completedValue + 1
        viewModelScope.launch {
            when (
                val result = toggleOrIncrementHabit.setValue(
                    habit = item.habit,
                    epochDay = epochDay,
                    newValue = nextValue,
                )
            ) {
                is Try.Success -> Unit
                is Try.Failure -> _uiState.update {
                    it.copy(statusMessage = result.error.message)
                }
            }
        }
    }

    fun decrementQuantitativeHabit(item: HabitDailyItem) {
        if (item.completedValue <= 0) return
        val epochDay = _selectedEpochDay.value
        val nextValue = (item.completedValue - 1).coerceAtLeast(0)
        viewModelScope.launch {
            when (
                val result = toggleOrIncrementHabit.setValue(
                    habit = item.habit,
                    epochDay = epochDay,
                    newValue = nextValue,
                )
            ) {
                is Try.Success -> Unit
                is Try.Failure -> _uiState.update {
                    it.copy(statusMessage = result.error.message)
                }
            }
        }
    }

    fun toggleCompleteQuantitativeHabit(item: HabitDailyItem) {
        val epochDay = _selectedEpochDay.value
        viewModelScope.launch {
            when (
                val result = toggleOrIncrementHabit.toggleQuantitativeComplete(
                    habit = item.habit,
                    epochDay = epochDay,
                    currentlyCompleted = item.isCompleted,
                    currentValue = item.completedValue,
                )
            ) {
                is Try.Success -> Unit
                is Try.Failure -> _uiState.update {
                    it.copy(statusMessage = result.error.message)
                }
            }
        }
    }

    fun openNewHabitEditor() {
        _uiState.update {
            it.copy(
                showEditorSheet = true,
                editingHabit = null,
            )
        }
    }

    fun openEditHabitEditor(habit: Habit) {
        _uiState.update {
            it.copy(
                showEditorSheet = true,
                editingHabit = habit,
            )
        }
    }

    fun dismissEditor() {
        _uiState.update {
            it.copy(
                showEditorSheet = false,
                editingHabit = null,
            )
        }
    }

    fun saveHabit(
        name: String,
        description: String,
        direction: HabitDirection = HabitDirection.BUILD,
        type: HabitType,
        targetCount: Int,
        unit: String,
        scheduledDays: Set<Int>,
        shapeToken: ProfileAvatarShape,
        colorSeedArgb: Long,
        iconKey: HabitIconKey,
    ) {
        val existing = _uiState.value.editingHabit
        val now = clock.nowEpochMillis()
        val habit = if (existing != null) {
            existing.copy(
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
                updatedAtEpochMs = now,
            )
        } else {
            val nextOrder = (_uiState.value.overview.items.maxOfOrNull { it.habit.sortOrder } ?: -1) + 1
            Habit(
                id = idGenerator.newId(),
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
                sortOrder = nextOrder,
                createdAtEpochMs = now,
                updatedAtEpochMs = now,
            )
        }

        viewModelScope.launch {
            when (val result = saveHabitUseCase(habit)) {
                is Try.Success -> _uiState.update {
                    it.copy(
                        showEditorSheet = false,
                        editingHabit = null,
                        statusMessage = if (existing != null) {
                            "Hábito actualizado."
                        } else {
                            "Hábito creado."
                        },
                    )
                }

                is Try.Failure -> _uiState.update {
                    it.copy(statusMessage = result.error.message)
                }
            }
        }
    }

    fun openArchivedSheet() {
        _uiState.update { it.copy(showArchivedSheet = true) }
    }

    fun dismissArchivedSheet() {
        _uiState.update { it.copy(showArchivedSheet = false) }
    }

    fun archiveHabit(habitId: String) {
        viewModelScope.launch {
            when (val result = deleteOrArchiveHabit.archive(habitId)) {
                is Try.Success -> _uiState.update {
                    it.copy(statusMessage = "Hábito archivado.")
                }

                is Try.Failure -> _uiState.update {
                    it.copy(statusMessage = result.error.message)
                }
            }
        }
    }

    fun restoreHabit(habitId: String) {
        viewModelScope.launch {
            when (val result = deleteOrArchiveHabit.unarchive(habitId)) {
                is Try.Success -> _uiState.update {
                    it.copy(statusMessage = "Hábito restaurado.")
                }

                is Try.Failure -> _uiState.update {
                    it.copy(statusMessage = result.error.message)
                }
            }
        }
    }

    fun deleteHabit(habitId: String) {
        viewModelScope.launch {
            when (val result = deleteOrArchiveHabit.delete(habitId)) {
                is Try.Success -> _uiState.update {
                    it.copy(statusMessage = "Hábito eliminado.")
                }

                is Try.Failure -> _uiState.update {
                    it.copy(statusMessage = result.error.message)
                }
            }
        }
    }

    fun buildJournalSummary(): HabitJournalSummary = buildHabitSummary(
        overview = _uiState.value.overview,
    )

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
