package com.chjulian.journal.feature.habits

import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.domain.model.Habit
import com.chjulian.journal.domain.model.HabitActionPlan
import com.chjulian.journal.domain.model.HabitDetailData
import com.chjulian.journal.domain.model.HabitDirection
import com.chjulian.journal.domain.model.HabitJournalSummary
import com.chjulian.journal.domain.usecase.BuildHabitReflectionForJournalUseCase
import com.chjulian.journal.domain.usecase.ObserveHabitDetailUseCase
import com.chjulian.journal.domain.usecase.SaveHabitActionPlanUseCase
import com.chjulian.journal.domain.usecase.SaveHabitUseCase
import com.chjulian.journal.feature.habits.ui.ActionPlanField
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class HabitDetailViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val fixedNowEpochMs = 1_760_000_000_000L
    private val todayEpochDay = Instant.ofEpochMilli(fixedNowEpochMs)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .toEpochDay()

    private val detailFlow = MutableStateFlow<HabitDetailData?>(null)
    private val observeHabitDetail: ObserveHabitDetailUseCase = mockk()
    private val saveHabitActionPlan: SaveHabitActionPlanUseCase = mockk()
    private val saveHabitUseCase: SaveHabitUseCase = mockk()
    private val buildHabitReflection: BuildHabitReflectionForJournalUseCase = mockk()
    private val clock: Clock = mockk()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { clock.nowEpochMillis() } returns fixedNowEpochMs
        every { observeHabitDetail("h-1", todayEpochDay) } returns detailFlow
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = HabitDetailViewModel(
        observeHabitDetail = observeHabitDetail,
        saveHabitActionPlan = saveHabitActionPlan,
        saveHabitUseCase = saveHabitUseCase,
        buildHabitReflection = buildHabitReflection,
        clock = clock,
    )

    private fun sampleDetail(plan: HabitActionPlan = HabitActionPlan()) = HabitDetailData(
        habit = Habit(
            id = "h-1",
            name = "Leer",
            direction = HabitDirection.BUILD,
            actionPlan = plan,
        ),
        currentStreakDays = 4,
        bestStreakDays = 7,
        totalCompletedDays = 10,
        completionRateLast28Days = 0.5f,
        recentDays = emptyList(),
    )

    @Test
    fun `bindHabit loads detail and tracks unsaved draft edits and suggestion chips`() = runTest(testDispatcher) {
        val initialPlan = HabitActionPlan(cuePlan = "Después de cenar")
        detailFlow.value = sampleDetail(initialPlan)

        val viewModel = createViewModel()
        viewModel.bindHabit("h-1")
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(initialPlan, viewModel.uiState.value.draftPlan)
        assertFalse(viewModel.uiState.value.hasUnsavedChanges)

        viewModel.applySuggestionChip(ActionPlanField.CUE, "En el sofá")
        viewModel.applySuggestionChip(ActionPlanField.CUE, "En el sofá")
        assertEquals("Después de cenar · En el sofá", viewModel.uiState.value.draftPlan.cuePlan)
        assertTrue(viewModel.uiState.value.hasUnsavedChanges)
    }

    @Test
    fun `saveActionPlan persists normalized plan and clears unsaved flag`() = runTest(testDispatcher) {
        detailFlow.value = sampleDetail()
        coEvery { saveHabitActionPlan(any(), any()) } returns Try.Success(Unit)

        val viewModel = createViewModel()
        viewModel.bindHabit("h-1")
        advanceUntilIdle()

        viewModel.updateCuePlan("  Al despertar  ")
        viewModel.updateFrictionPlan("  2 minutos  ")
        viewModel.saveActionPlan()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.hasUnsavedChanges)
        assertEquals("Plan de acción guardado.", viewModel.uiState.value.statusMessage)
        coVerify(exactly = 1) {
            saveHabitActionPlan(
                "h-1",
                match { it.cuePlan == "  Al despertar  " && it.frictionPlan == "  2 minutos  " },
            )
        }
    }

    @Test
    fun `saveActionPlan surfaces error and keeps draft editable`() = runTest(testDispatcher) {
        detailFlow.value = sampleDetail()
        coEvery { saveHabitActionPlan(any(), any()) } returns
            Try.Failure(AppError.Storage("Error de guardado."))

        val viewModel = createViewModel()
        viewModel.bindHabit("h-1")
        advanceUntilIdle()

        viewModel.updateMotivationPlan("Paz mental")
        viewModel.saveActionPlan()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.hasUnsavedChanges)
        assertEquals("Error de guardado.", viewModel.uiState.value.statusMessage)
    }

    @Test
    fun `buildReflectionForJournal merges current draft plan`() = runTest(testDispatcher) {
        detailFlow.value = sampleDetail()
        val expected = HabitJournalSummary(title = "Reflexión: Leer", bodyMarkdown = "contenido")
        every {
            buildHabitReflection(match { it.habit.actionPlan.identityStatement == "Soy constante" })
        } returns expected

        val viewModel = createViewModel()
        viewModel.bindHabit("h-1")
        advanceUntilIdle()

        viewModel.updateIdentity("Soy constante")
        assertEquals(expected, viewModel.buildReflectionForJournal())
    }
}
