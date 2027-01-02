package com.chjulian.journal.feature.progress

import app.cash.turbine.test
import com.chjulian.journal.domain.model.ActivityHourBucket
import com.chjulian.journal.domain.model.DayMoodSummary
import com.chjulian.journal.domain.model.FrequentTopic
import com.chjulian.journal.domain.model.HabitIconKey
import com.chjulian.journal.domain.model.HabitMoodCorrelation
import com.chjulian.journal.domain.model.ProgressPeriod
import com.chjulian.journal.domain.model.ProgressSnapshot
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.model.MoodTrendPoint
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.domain.model.TagMoodCorrelation
import com.chjulian.journal.domain.usecase.ObserveHabitMoodCorrelationsUseCase
import com.chjulian.journal.domain.usecase.ObserveProgressUseCase
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var observeProgressUseCase: ObserveProgressUseCase
    private lateinit var observeHabitMoodCorrelationsUseCase: ObserveHabitMoodCorrelationsUseCase

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        observeProgressUseCase = mockk()
        observeHabitMoodCorrelationsUseCase = mockk()
        every { observeHabitMoodCorrelationsUseCase(any()) } returns flowOf(emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun populatedSnapshot(period: ProgressPeriod) = ProgressSnapshot(
        period = period,
        totalEntries = 12,
        periodEntries = 8,
        totalWords = 1540,
        averageWordsPerEntry = 128,
        currentStreakDays = 4,
        longestStreakDays = 7,
        mostActiveBucket = ActivityHourBucket.EVENING,
        averageMoodLevel = 4.2f,
        calendarDays = listOf(
            DayMoodSummary(
                epochDay = LocalDate.now().toEpochDay(),
                entryCount = 2,
                dominantMood = Mood.GOOD,
                averageMoodLevel = 4.0f,
            ),
        ),
        moodTrend = listOf(
            MoodTrendPoint(
                label = "lun",
                epochDay = LocalDate.now().minusDays(2).toEpochDay(),
                averageMood = 4.0f,
                entryCount = 1,
            ),
        ),
        moodDistribution = mapOf(Mood.GOOD to 5, Mood.GREAT to 3),
        frequentTopics = listOf(FrequentTopic(word = "paseo", count = 4)),
        tagMoodCorrelations = listOf(
            TagMoodCorrelation(tagName = "salud", averageMood = 4.5f, entryCount = 4),
        ),
        averageSteps = 8420,
        averageSleepMinutes = 455,
        averageActiveMinutes = 48,
    )

    @Test
    fun `emits empty snapshot when no entries exist`() = runTest {
        val emptySnapshot = ProgressSnapshot(period = ProgressPeriod.MONTH)
        every {
            observeProgressUseCase(
                period = ProgressPeriod.MONTH,
                displayedMonth = any(),
                today = any(),
                zoneId = any(),
                locale = any(),
            )
        } returns flowOf(emptySnapshot)

        val viewModel = ProgressViewModel(
            observeProgressUseCase = observeProgressUseCase,
            observeHabitMoodCorrelationsUseCase = observeHabitMoodCorrelationsUseCase,
        )

        viewModel.uiState.test {
            assertTrue(awaitItem().isLoading)

            advanceUntilIdle()
            val state = awaitItem()
            assertFalse(state.isLoading)
            assertEquals(ProgressPeriod.MONTH, state.period)
            assertEquals(0, state.snapshot.totalEntries)
            assertTrue(state.habitMoodCorrelations.isEmpty())

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `selectPeriod updates period and reloads populated snapshot`() = runTest {
        every {
            observeProgressUseCase(
                period = ProgressPeriod.MONTH,
                displayedMonth = any(),
                today = any(),
                zoneId = any(),
                locale = any(),
            )
        } returns flowOf(populatedSnapshot(ProgressPeriod.MONTH))
        every {
            observeProgressUseCase(
                period = ProgressPeriod.WEEK,
                displayedMonth = any(),
                today = any(),
                zoneId = any(),
                locale = any(),
            )
        } returns flowOf(populatedSnapshot(ProgressPeriod.WEEK))

        val viewModel = ProgressViewModel(
            observeProgressUseCase = observeProgressUseCase,
            observeHabitMoodCorrelationsUseCase = observeHabitMoodCorrelationsUseCase,
        )

        viewModel.uiState.test {
            assertTrue(awaitItem().isLoading)

            advanceUntilIdle()
            val initial = awaitItem()
            assertFalse(initial.isLoading)
            assertEquals(ProgressPeriod.MONTH, initial.period)
            assertEquals(12, initial.snapshot.totalEntries)
            assertEquals(4, initial.snapshot.currentStreakDays)

            viewModel.selectPeriod(ProgressPeriod.WEEK)
            advanceUntilIdle()
            val updated = awaitItem()
            assertEquals(ProgressPeriod.WEEK, updated.period)
            assertEquals(ProgressPeriod.WEEK, updated.snapshot.period)

            verify(exactly = 1) {
                observeProgressUseCase(
                    period = ProgressPeriod.WEEK,
                    displayedMonth = any(),
                    today = any(),
                    zoneId = any(),
                    locale = any(),
                )
            }

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `previousMonth and nextMonth navigate displayedMonth and reload progress`() = runTest {
        val currentMonth = YearMonth.now()
        every {
            observeProgressUseCase(
                period = any(),
                displayedMonth = any(),
                today = any(),
                zoneId = any(),
                locale = any(),
            )
        } returns flowOf(populatedSnapshot(ProgressPeriod.MONTH))

        val viewModel = ProgressViewModel(
            observeProgressUseCase = observeProgressUseCase,
            observeHabitMoodCorrelationsUseCase = observeHabitMoodCorrelationsUseCase,
        )

        viewModel.uiState.test {
            assertTrue(awaitItem().isLoading)

            advanceUntilIdle()
            assertEquals(currentMonth, awaitItem().displayedMonth)

            viewModel.previousMonth()
            advanceUntilIdle()
            assertEquals(currentMonth.minusMonths(1), awaitItem().displayedMonth)

            viewModel.nextMonth()
            advanceUntilIdle()
            assertEquals(currentMonth, awaitItem().displayedMonth)

            viewModel.nextMonth()
            advanceUntilIdle()
            assertEquals(currentMonth.plusMonths(1), awaitItem().displayedMonth)

            verify(exactly = 1) {
                observeProgressUseCase(
                    period = ProgressPeriod.MONTH,
                    displayedMonth = currentMonth.minusMonths(1),
                    today = any(),
                    zoneId = any(),
                    locale = any(),
                )
            }
            verify(exactly = 1) {
                observeProgressUseCase(
                    period = ProgressPeriod.MONTH,
                    displayedMonth = currentMonth.plusMonths(1),
                    today = any(),
                    zoneId = any(),
                    locale = any(),
                )
            }

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `exposes habitMoodCorrelations in uiState`() = runTest {
        val sampleCorrelations = listOf(
            HabitMoodCorrelation(
                habitId = "habit-1",
                habitName = "Meditar",
                iconKey = HabitIconKey.SELF_IMPROVEMENT,
                shapeToken = ProfileAvatarShape.CLOVER_4,
                colorSeedArgb = 0xFF82D5C7L,
                avgMoodWhenDone = 4.5f,
                avgMoodWhenMissed = 3.2f,
                completedDaysCount = 6,
            ),
        )
        every {
            observeProgressUseCase(
                period = any(),
                displayedMonth = any(),
                today = any(),
                zoneId = any(),
                locale = any(),
            )
        } returns flowOf(populatedSnapshot(ProgressPeriod.MONTH))
        every { observeHabitMoodCorrelationsUseCase(any()) } returns flowOf(sampleCorrelations)

        val viewModel = ProgressViewModel(
            observeProgressUseCase = observeProgressUseCase,
            observeHabitMoodCorrelationsUseCase = observeHabitMoodCorrelationsUseCase,
        )

        viewModel.uiState.test {
            assertTrue(awaitItem().isLoading)
            advanceUntilIdle()
            val state = awaitItem()
            assertEquals(sampleCorrelations, state.habitMoodCorrelations)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
