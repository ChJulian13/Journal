package com.chjulian.journal.feature.habits

import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.core.time.IdGenerator
import com.chjulian.journal.domain.model.Habit
import com.chjulian.journal.domain.model.HabitActionPlan
import com.chjulian.journal.domain.model.HabitDirection
import com.chjulian.journal.domain.model.HabitIconKey
import com.chjulian.journal.domain.model.HabitReminderSchedule
import com.chjulian.journal.domain.model.HabitReminderTime
import com.chjulian.journal.domain.model.HabitType
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.domain.repository.HabitRepository
import com.chjulian.journal.domain.usecase.SaveHabitUseCase
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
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
class HabitEditorViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val habitRepository: HabitRepository = mockk()
    private val saveHabitUseCase: SaveHabitUseCase = mockk()
    private val clock: Clock = mockk()
    private val idGenerator: IdGenerator = mockk()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { clock.nowEpochMillis() } returns 1_760_000_000_000L
        every { idGenerator.newId() } returns "habit-new-1"
        every { habitRepository.observeActiveHabits() } returns flowOf(emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = HabitEditorViewModel(
        habitRepository = habitRepository,
        saveHabitUseCase = saveHabitUseCase,
        clock = clock,
        idGenerator = idGenerator,
    )

    @Test
    fun `create mode saves habit with custom per-day reminder and muted day`() = runTest(testDispatcher) {
        val savedSlot = slot<Habit>()
        coEvery { saveHabitUseCase(capture(savedSlot)) } returns Try.Success(Unit)

        val viewModel = createViewModel()
        viewModel.bindHabit(null)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isEditMode)
        assertFalse(viewModel.uiState.value.hasUnsavedChanges)

        viewModel.updateName("Agua")
        viewModel.updateType(HabitType.QUANTITATIVE)
        viewModel.updateTargetText("8")
        viewModel.updateUnit("vasos")
        viewModel.setReminderEnabled(true)
        viewModel.setDefaultReminderTime(9, 0)
        viewModel.setPerDayCustomized(true)
        viewModel.setDayReminderTime(1, 7, 30)
        viewModel.toggleDayReminderMuted(7)
        // Unschedule day 3 -> its custom override should be cleaned up
        viewModel.toggleScheduledDay(3)

        assertTrue(viewModel.uiState.value.hasUnsavedChanges)
        assertEquals(HabitReminderTime(7, 30), viewModel.uiState.value.reminderSchedule.customTimesByDay[1])
        assertNull(viewModel.uiState.value.reminderSchedule.customTimesByDay[7])
        assertFalse(3 in viewModel.uiState.value.reminderSchedule.customTimesByDay)

        viewModel.save()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.savedSuccessfully)
        assertFalse(viewModel.uiState.value.hasUnsavedChanges)
        assertEquals("habit-new-1", savedSlot.captured.id)
        assertEquals(8, savedSlot.captured.targetCount)
        assertEquals("vasos", savedSlot.captured.unit)
        assertTrue(savedSlot.captured.reminderSchedule.enabled)
        assertTrue(savedSlot.captured.reminderSchedule.perDayCustomized)
        assertEquals(HabitReminderTime(7, 30), savedSlot.captured.reminderSchedule.customTimesByDay[1])
        assertNull(savedSlot.captured.reminderSchedule.customTimesByDay[7])
    }

    @Test
    fun `edit mode preserves action plan and createdAt while updating schedule`() = runTest(testDispatcher) {
        val existingPlan = HabitActionPlan(cuePlan = "Después de cenar")
        val existing = Habit(
            id = "h-existing",
            name = "Leer",
            direction = HabitDirection.BUILD,
            type = HabitType.BINARY,
            scheduledDays = setOf(1, 3, 5),
            reminderSchedule = HabitReminderSchedule(
                enabled = true,
                defaultTime = HabitReminderTime(21, 0),
            ),
            shapeToken = ProfileAvatarShape.FLOWER,
            iconKey = HabitIconKey.MENU_BOOK,
            actionPlan = existingPlan,
            createdAtEpochMs = 1_000L,
        )
        every { habitRepository.observeHabitById("h-existing") } returns flowOf(existing)
        val savedSlot = slot<Habit>()
        coEvery { saveHabitUseCase(capture(savedSlot)) } returns Try.Success(Unit)

        val viewModel = createViewModel()
        viewModel.bindHabit("h-existing")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isEditMode)
        assertEquals("Leer", viewModel.uiState.value.name)
        assertFalse(viewModel.uiState.value.hasUnsavedChanges)

        viewModel.setDefaultReminderTime(20, 15)
        assertTrue(viewModel.uiState.value.hasUnsavedChanges)

        viewModel.save()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.savedSuccessfully)
        assertEquals("h-existing", savedSlot.captured.id)
        assertEquals(1_000L, savedSlot.captured.createdAtEpochMs)
        assertEquals(existingPlan, savedSlot.captured.actionPlan)
        assertEquals(HabitReminderTime(20, 15), savedSlot.captured.reminderSchedule.defaultTime)
    }
}
