package com.chjulian.journal.feature.habits

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.core.time.IdGenerator
import com.chjulian.journal.domain.model.Habit
import com.chjulian.journal.domain.model.HabitDirection
import com.chjulian.journal.domain.model.HabitIconKey
import com.chjulian.journal.domain.model.HabitReminderSchedule
import com.chjulian.journal.domain.model.HabitReminderTime
import com.chjulian.journal.domain.model.HabitType
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.domain.repository.HabitRepository
import com.chjulian.journal.domain.usecase.SaveHabitUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

internal val DEFAULT_HABIT_COLOR_SEED_ARGB: Long = 0xFF82D5C7L

private data class HabitEditorSnapshot(
    val name: String,
    val description: String,
    val direction: HabitDirection,
    val type: HabitType,
    val targetText: String,
    val unit: String,
    val scheduledDays: Set<Int>,
    val reminderSchedule: HabitReminderSchedule,
    val shapeToken: ProfileAvatarShape,
    val colorSeedArgb: Long,
    val iconKey: HabitIconKey,
)

// Not annotated @Immutable / @Stable because scheduledDays is a Set and reminderSchedule holds a Map.
data class HabitEditorUiState(
    val isEditMode: Boolean = false,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val savedSuccessfully: Boolean = false,
    val name: String = "",
    val description: String = "",
    val direction: HabitDirection = HabitDirection.BUILD,
    val type: HabitType = HabitType.BINARY,
    val targetText: String = "10",
    val unit: String = "",
    val scheduledDays: Set<Int> = Habit.ALL_WEEK_DAYS,
    val reminderSchedule: HabitReminderSchedule = HabitReminderSchedule(),
    val shapeToken: ProfileAvatarShape = ProfileAvatarShape.CLOVER_4,
    val colorSeedArgb: Long = DEFAULT_HABIT_COLOR_SEED_ARGB,
    val iconKey: HabitIconKey = HabitIconKey.CHECK_CIRCLE,
    val hasUnsavedChanges: Boolean = false,
    val statusMessage: String? = null,
    @StringRes val statusMessageRes: Int? = null,
) {
    val parsedTargetCount: Int
        get() = targetText.toIntOrNull()?.coerceAtLeast(1) ?: 1

    val canSave: Boolean
        get() = name.trim().isNotEmpty() && scheduledDays.isNotEmpty()
}

@HiltViewModel
class HabitEditorViewModel @Inject constructor(
    private val habitRepository: HabitRepository,
    private val saveHabitUseCase: SaveHabitUseCase,
    private val clock: Clock,
    private val idGenerator: IdGenerator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HabitEditorUiState())
    val uiState: StateFlow<HabitEditorUiState> = _uiState.asStateFlow()

    private var boundKey: String? = null
    private var isBound = false
    private var existingHabit: Habit? = null
    private var initialSnapshot: HabitEditorSnapshot? = null

    fun bindHabit(habitId: String?) {
        val normalizedKey = habitId?.takeIf { it.isNotBlank() }
        if (isBound && boundKey == normalizedKey) return
        isBound = true
        boundKey = normalizedKey

        if (normalizedKey == null) {
            existingHabit = null
            val defaults = HabitEditorUiState(
                isEditMode = false,
                isLoading = false,
            )
            initialSnapshot = defaults.toSnapshot()
            _uiState.value = defaults
            return
        }

        _uiState.value = HabitEditorUiState(isEditMode = true, isLoading = true)
        viewModelScope.launch {
            val loaded = habitRepository.observeHabitById(normalizedKey).firstOrNull()
            existingHabit = loaded
            val hydrated = if (loaded != null) {
                HabitEditorUiState(
                    isEditMode = true,
                    isLoading = false,
                    name = loaded.name,
                    description = loaded.description,
                    direction = loaded.direction,
                    type = loaded.type,
                    targetText = loaded.targetCount.coerceAtLeast(1).toString(),
                    unit = loaded.unit,
                    scheduledDays = loaded.scheduledDays,
                    reminderSchedule = loaded.reminderSchedule,
                    shapeToken = loaded.shapeToken,
                    colorSeedArgb = loaded.colorSeedArgb,
                    iconKey = loaded.iconKey,
                )
            } else {
                HabitEditorUiState(
                    isEditMode = false,
                    isLoading = false,
                )
            }
            initialSnapshot = hydrated.toSnapshot()
            _uiState.value = hydrated
        }
    }

    fun updateName(value: String) {
        updateDraft { it.copy(name = value.take(SaveHabitUseCase.MAX_NAME_LENGTH)) }
    }

    fun updateDescription(value: String) {
        updateDraft { it.copy(description = value.take(SaveHabitUseCase.MAX_DESCRIPTION_LENGTH)) }
    }

    fun updateDirection(direction: HabitDirection) {
        updateDraft { it.copy(direction = direction) }
    }

    fun updateType(type: HabitType) {
        updateDraft { it.copy(type = type) }
    }

    fun updateTargetText(raw: String) {
        val digits = raw.filter { it.isDigit() }.take(4)
        updateDraft { it.copy(targetText = digits) }
    }

    fun stepTarget(delta: Int) {
        updateDraft { state ->
            val next = (state.parsedTargetCount + delta).coerceIn(1, 9999)
            state.copy(targetText = next.toString())
        }
    }

    fun updateUnit(value: String) {
        updateDraft { it.copy(unit = value.take(SaveHabitUseCase.MAX_UNIT_LENGTH)) }
    }

    fun toggleScheduledDay(isoDay: Int) {
        if (isoDay !in 1..7) return
        updateDraft { state ->
            val isRemoving = isoDay in state.scheduledDays
            val nextDays = if (isRemoving) state.scheduledDays - isoDay else state.scheduledDays + isoDay
            val schedule = state.reminderSchedule
            val nextCustomTimes = if (schedule.perDayCustomized) {
                val mutable = schedule.customTimesByDay.toMutableMap()
                if (isRemoving) {
                    mutable.remove(isoDay)
                } else if (isoDay !in mutable) {
                    mutable[isoDay] = schedule.defaultTime
                }
                mutable.toMap()
            } else {
                schedule.customTimesByDay
            }
            state.copy(
                scheduledDays = nextDays,
                reminderSchedule = schedule.copy(customTimesByDay = nextCustomTimes),
            )
        }
    }

    fun setReminderEnabled(enabled: Boolean) {
        updateDraft { state ->
            state.copy(reminderSchedule = state.reminderSchedule.copy(enabled = enabled))
        }
    }

    fun setDefaultReminderTime(hour: Int, minute: Int) {
        val nextTime = HabitReminderTime(hour = hour.coerceIn(0, 23), minute = minute.coerceIn(0, 59))
        updateDraft { state ->
            state.copy(reminderSchedule = state.reminderSchedule.copy(defaultTime = nextTime))
        }
    }

    fun setPerDayCustomized(customized: Boolean) {
        updateDraft { state ->
            val schedule = state.reminderSchedule
            val nextCustomTimes = if (customized) {
                state.scheduledDays.sorted().associateWith { day ->
                    if (day in schedule.customTimesByDay) {
                        schedule.customTimesByDay[day]
                    } else {
                        schedule.defaultTime
                    }
                }
            } else {
                emptyMap()
            }
            state.copy(
                reminderSchedule = schedule.copy(
                    perDayCustomized = customized,
                    customTimesByDay = nextCustomTimes,
                ),
            )
        }
    }

    fun setDayReminderTime(isoDay: Int, hour: Int, minute: Int) {
        if (isoDay !in 1..7) return
        val nextTime = HabitReminderTime(hour = hour.coerceIn(0, 23), minute = minute.coerceIn(0, 59))
        updateDraft { state ->
            val schedule = state.reminderSchedule
            val nextMap = schedule.customTimesByDay.toMutableMap().apply {
                put(isoDay, nextTime)
            }
            state.copy(
                reminderSchedule = schedule.copy(
                    perDayCustomized = true,
                    customTimesByDay = nextMap,
                ),
            )
        }
    }

    fun toggleDayReminderMuted(isoDay: Int) {
        if (isoDay !in 1..7) return
        updateDraft { state ->
            val schedule = state.reminderSchedule
            val currentForDay = if (isoDay in schedule.customTimesByDay) {
                schedule.customTimesByDay[isoDay]
            } else {
                schedule.defaultTime
            }
            val nextMap = schedule.customTimesByDay.toMutableMap().apply {
                put(isoDay, if (currentForDay == null) schedule.defaultTime else null)
            }
            state.copy(
                reminderSchedule = schedule.copy(
                    perDayCustomized = true,
                    customTimesByDay = nextMap,
                ),
            )
        }
    }

    fun updateShape(shape: ProfileAvatarShape) {
        updateDraft { it.copy(shapeToken = shape) }
    }

    fun updateColorSeed(colorSeedArgb: Long) {
        updateDraft { it.copy(colorSeedArgb = colorSeedArgb) }
    }

    fun updateIconKey(iconKey: HabitIconKey) {
        updateDraft { it.copy(iconKey = iconKey) }
    }

    fun save() {
        val state = _uiState.value
        if (!state.canSave || state.isSaving) return

        val now = clock.nowEpochMillis()
        val existing = existingHabit
        val habit = if (existing != null) {
            existing.copy(
                name = state.name,
                description = state.description,
                direction = state.direction,
                type = state.type,
                targetCount = if (state.type == HabitType.BINARY) 1 else state.parsedTargetCount,
                unit = if (state.type == HabitType.BINARY) "" else state.unit,
                scheduledDays = state.scheduledDays,
                reminderSchedule = state.reminderSchedule,
                shapeToken = state.shapeToken,
                colorSeedArgb = state.colorSeedArgb,
                iconKey = state.iconKey,
                updatedAtEpochMs = now,
            )
        } else {
            Habit(
                id = idGenerator.newId(),
                name = state.name,
                description = state.description,
                direction = state.direction,
                type = state.type,
                targetCount = if (state.type == HabitType.BINARY) 1 else state.parsedTargetCount,
                unit = if (state.type == HabitType.BINARY) "" else state.unit,
                scheduledDays = state.scheduledDays,
                reminderSchedule = state.reminderSchedule,
                shapeToken = state.shapeToken,
                colorSeedArgb = state.colorSeedArgb,
                iconKey = state.iconKey,
                sortOrder = 0,
                createdAtEpochMs = now,
                updatedAtEpochMs = now,
            )
        }

        _uiState.update { it.copy(isSaving = true, statusMessage = null, statusMessageRes = null) }
        viewModelScope.launch {
            if (existing == null) {
                val active = habitRepository.observeActiveHabits().firstOrNull().orEmpty()
                val nextOrder = (active.maxOfOrNull { it.sortOrder } ?: -1) + 1
                saveAndHandle(habit.copy(sortOrder = nextOrder))
            } else {
                saveAndHandle(habit)
            }
        }
    }

    private suspend fun saveAndHandle(habit: Habit) {
        when (val result = saveHabitUseCase(habit)) {
            is Try.Success -> _uiState.update {
                it.copy(
                    isSaving = false,
                    hasUnsavedChanges = false,
                    savedSuccessfully = true,
                )
            }

            is Try.Failure -> _uiState.update {
                it.copy(
                    isSaving = false,
                    statusMessage = result.error.message,
                    statusMessageRes = null,
                )
            }
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null, statusMessageRes = null) }
    }

    private fun updateDraft(transform: (HabitEditorUiState) -> HabitEditorUiState) {
        _uiState.update { current ->
            val updated = transform(current)
            val dirty = initialSnapshot != null && updated.toSnapshot() != initialSnapshot
            updated.copy(hasUnsavedChanges = dirty)
        }
    }

    private fun HabitEditorUiState.toSnapshot(): HabitEditorSnapshot = HabitEditorSnapshot(
        name = name,
        description = description,
        direction = direction,
        type = type,
        targetText = targetText,
        unit = unit,
        scheduledDays = scheduledDays,
        reminderSchedule = reminderSchedule,
        shapeToken = shapeToken,
        colorSeedArgb = colorSeedArgb,
        iconKey = iconKey,
    )
}
