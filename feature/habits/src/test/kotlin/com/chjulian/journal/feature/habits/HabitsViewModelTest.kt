package com.chjulian.journal.feature.habits

import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.core.time.IdGenerator
import com.chjulian.journal.domain.model.Habit
import com.chjulian.journal.domain.model.HabitActionPlan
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
import com.chjulian.journal.resources.R as StringsR
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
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
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class HabitsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val fixedNowEpochMs = 1_760_000_000_000L
    private val initialEpochDay = Instant.ofEpochMilli(fixedNowEpochMs)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .toEpochDay()

    private val initialOverviewFlow = MutableStateFlow(
        HabitsOverview(selectedEpochDay = initialEpochDay),
    )
    private val archivedHabitsFlow = MutableStateFlow<List<Habit>>(emptyList())

    private val observeHabitsOverview: ObserveHabitsOverviewUseCase = mockk()
    private val observeArchivedHabits: ObserveArchivedHabitsUseCase = mockk()
    private val toggleOrIncrementHabit: ToggleOrIncrementHabitUseCase = mockk()
    private val deleteOrArchiveHabit: DeleteOrArchiveHabitUseCase = mockk()
    private val buildHabitSummary: BuildHabitSummaryForJournalUseCase = mockk()
    private val clock: Clock = mockk()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { clock.nowEpochMillis() } returns fixedNowEpochMs
        every { observeHabitsOverview(initialEpochDay) } returns initialOverviewFlow
        every { observeArchivedHabits() } returns archivedHabitsFlow
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): HabitsViewModel = HabitsViewModel(
        observeHabitsOverview = observeHabitsOverview,
        observeArchivedHabits = observeArchivedHabits,
        toggleOrIncrementHabit = toggleOrIncrementHabit,
        deleteOrArchiveHabit = deleteOrArchiveHabit,
        buildHabitSummary = buildHabitSummary,
        clock = clock,
    )

    private fun sampleBinaryHabit(id: String = "h-1"): Habit = Habit(
        id = id,
        name = "Meditar",
        type = HabitType.BINARY,
        targetCount = 1,
        iconKey = HabitIconKey.SELF_IMPROVEMENT,
        shapeToken = ProfileAvatarShape.CLOVER_4,
        colorSeedArgb = 0xFF82D5C7L,
        sortOrder = 0,
        createdAtEpochMs = 1_000L,
        updatedAtEpochMs = 1_000L,
    )

    private fun sampleQuantitativeHabit(id: String = "h-2"): Habit = Habit(
        id = id,
        name = "Leer",
        type = HabitType.QUANTITATIVE,
        targetCount = 20,
        unit = "min",
        iconKey = HabitIconKey.MENU_BOOK,
        shapeToken = ProfileAvatarShape.SUNNY,
        colorSeedArgb = 0xFFA9C7FFL,
        sortOrder = 1,
        createdAtEpochMs = 2_000L,
        updatedAtEpochMs = 2_000L,
    )

    @Test
    fun `observes overview on start and clears loading flag`() = runTest(testDispatcher) {
        val item = HabitDailyItem(
            habit = sampleBinaryHabit(),
            completedValue = 0,
            isCompleted = false,
            isScheduledForDate = true,
            currentStreakDays = 3,
            bestStreakDays = 5,
        )
        initialOverviewFlow.value = HabitsOverview(
            selectedEpochDay = initialEpochDay,
            items = listOf(item),
            completedTodayCount = 0,
            scheduledTodayCount = 1,
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(listOf(item), viewModel.uiState.value.overview.items)
        assertEquals(initialEpochDay, viewModel.uiState.value.overview.selectedEpochDay)
    }

    @Test
    fun `selectDate switches observed day stream`() = runTest(testDispatcher) {
        val previousDay = initialEpochDay - 1L
        val previousDayOverview = HabitsOverview(
            selectedEpochDay = previousDay,
            completedTodayCount = 2,
            scheduledTodayCount = 2,
        )
        every { observeHabitsOverview(previousDay) } returns MutableStateFlow(previousDayOverview)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.selectDate(previousDay)
        advanceUntilIdle()

        verify(exactly = 1) { observeHabitsOverview(previousDay) }
        assertEquals(previousDay, viewModel.uiState.value.overview.selectedEpochDay)
        assertEquals(2, viewModel.uiState.value.overview.completedTodayCount)
    }

    @Test
    fun `toggleBinaryHabit delegates to use case and posts error on failure`() = runTest(testDispatcher) {
        val habit = sampleBinaryHabit()
        val item = HabitDailyItem(
            habit = habit,
            completedValue = 0,
            isCompleted = false,
            isScheduledForDate = true,
            currentStreakDays = 0,
            bestStreakDays = 0,
        )
        coEvery {
            toggleOrIncrementHabit.toggleBinary(habit, initialEpochDay, false)
        } returns Try.Success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.toggleBinaryHabit(item)
        advanceUntilIdle()

        coVerify(exactly = 1) {
            toggleOrIncrementHabit.toggleBinary(habit, initialEpochDay, false)
        }
        assertNull(viewModel.uiState.value.statusMessage)

        coEvery {
            toggleOrIncrementHabit.toggleBinary(habit, initialEpochDay, false)
        } returns Try.Failure(AppError.Storage("No se pudo guardar el registro."))

        viewModel.toggleBinaryHabit(item)
        advanceUntilIdle()

        assertEquals("No se pudo guardar el registro.", viewModel.uiState.value.statusMessage)
    }

    @Test
    fun `increment and decrement quantitative habit adjust value and guard zero`() = runTest(testDispatcher) {
        val habit = sampleQuantitativeHabit()
        val itemAtFive = HabitDailyItem(
            habit = habit,
            completedValue = 5,
            isCompleted = false,
            isScheduledForDate = true,
            currentStreakDays = 1,
            bestStreakDays = 2,
        )
        val itemAtZero = itemAtFive.copy(completedValue = 0)

        coEvery { toggleOrIncrementHabit.setValue(habit, initialEpochDay, any()) } returns Try.Success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.incrementQuantitativeHabit(itemAtFive)
        viewModel.decrementQuantitativeHabit(itemAtFive)
        viewModel.decrementQuantitativeHabit(itemAtZero)
        advanceUntilIdle()

        coVerify(exactly = 1) { toggleOrIncrementHabit.setValue(habit, initialEpochDay, 6) }
        coVerify(exactly = 1) { toggleOrIncrementHabit.setValue(habit, initialEpochDay, 4) }
        coVerify(exactly = 0) { toggleOrIncrementHabit.setValue(habit, initialEpochDay, -1) }
    }

    @Test
    fun `toggleCompleteQuantitativeHabit sets target when incomplete, resets to zero when completed, and posts error on failure`() = runTest(testDispatcher) {
        val habit = sampleQuantitativeHabit()
        val incompleteItem = HabitDailyItem(
            habit = habit,
            completedValue = 6,
            isCompleted = false,
            isScheduledForDate = true,
            currentStreakDays = 1,
            bestStreakDays = 2,
        )
        val completedItem = incompleteItem.copy(
            completedValue = habit.targetCount,
            isCompleted = true,
        )

        coEvery {
            toggleOrIncrementHabit.toggleQuantitativeComplete(habit, initialEpochDay, any(), any())
        } returns Try.Success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.toggleCompleteQuantitativeHabit(incompleteItem)
        viewModel.toggleCompleteQuantitativeHabit(completedItem)
        advanceUntilIdle()

        coVerify(exactly = 1) {
            toggleOrIncrementHabit.toggleQuantitativeComplete(habit, initialEpochDay, false, 6)
        }
        coVerify(exactly = 1) {
            toggleOrIncrementHabit.toggleQuantitativeComplete(habit, initialEpochDay, true, 20)
        }
        assertNull(viewModel.uiState.value.statusMessage)

        coEvery {
            toggleOrIncrementHabit.toggleQuantitativeComplete(habit, initialEpochDay, false, 6)
        } returns Try.Failure(AppError.Storage("No se pudo actualizar el hábito."))

        viewModel.toggleCompleteQuantitativeHabit(incompleteItem)
        advanceUntilIdle()

        assertEquals("No se pudo actualizar el hábito.", viewModel.uiState.value.statusMessage)
    }

    @Test
    fun `archiveHabit and deleteHabit delegate and report status messages`() = runTest(testDispatcher) {
        coEvery { deleteOrArchiveHabit.archive("h-1") } returns Try.Success(Unit)
        coEvery { deleteOrArchiveHabit.delete("h-2") } returns Try.Success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.archiveHabit("h-1")
        advanceUntilIdle()
        assertEquals(StringsR.string.habits_status_archived, viewModel.uiState.value.statusMessageRes)
        coVerify(exactly = 1) { deleteOrArchiveHabit.archive("h-1") }

        viewModel.deleteHabit("h-2")
        advanceUntilIdle()
        assertEquals(StringsR.string.habits_status_deleted, viewModel.uiState.value.statusMessageRes)
        coVerify(exactly = 1) { deleteOrArchiveHabit.delete("h-2") }
    }

    @Test
    fun `buildJournalSummary delegates with current overview`() = runTest(testDispatcher) {
        val overview = HabitsOverview(
            selectedEpochDay = initialEpochDay,
            items = listOf(
                HabitDailyItem(
                    habit = sampleBinaryHabit(),
                    completedValue = 1,
                    isCompleted = true,
                    isScheduledForDate = true,
                    currentStreakDays = 4,
                    bestStreakDays = 4,
                ),
            ),
            completedTodayCount = 1,
            scheduledTodayCount = 1,
        )
        val expected = HabitJournalSummary(
            title = "Hábitos del día",
            bodyMarkdown = "- [x] Meditar",
        )
        initialOverviewFlow.value = overview
        every { buildHabitSummary(overview = overview) } returns expected

        val viewModel = createViewModel()
        advanceUntilIdle()

        val result = viewModel.buildJournalSummary()

        assertEquals(expected, result)
        verify(exactly = 1) { buildHabitSummary(overview = overview) }
    }

    @Test
    fun `observes archived habits and toggles archived sheet`() = runTest(testDispatcher) {
        val archived = sampleBinaryHabit(id = "h-arch").copy(isArchived = true)
        archivedHabitsFlow.value = listOf(archived)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(listOf(archived), viewModel.uiState.value.archivedHabits)
        assertFalse(viewModel.uiState.value.showArchivedSheet)

        viewModel.openArchivedSheet()
        assertTrue(viewModel.uiState.value.showArchivedSheet)

        viewModel.dismissArchivedSheet()
        assertFalse(viewModel.uiState.value.showArchivedSheet)
    }

    @Test
    fun `restoreHabit delegates to unarchive and reports status messages`() = runTest(testDispatcher) {
        coEvery { deleteOrArchiveHabit.unarchive("h-arch") } returns Try.Success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.restoreHabit("h-arch")
        advanceUntilIdle()

        assertEquals(StringsR.string.habits_status_restored, viewModel.uiState.value.statusMessageRes)
        coVerify(exactly = 1) { deleteOrArchiveHabit.unarchive("h-arch") }

        coEvery { deleteOrArchiveHabit.unarchive("h-arch") } returns
            Try.Failure(AppError.Storage("No se pudo restaurar el hábito."))

        viewModel.restoreHabit("h-arch")
        advanceUntilIdle()

        assertEquals("No se pudo restaurar el hábito.", viewModel.uiState.value.statusMessage)
    }
}
