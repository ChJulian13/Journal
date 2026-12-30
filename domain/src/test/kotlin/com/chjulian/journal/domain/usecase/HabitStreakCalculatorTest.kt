package com.chjulian.journal.domain.usecase

import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.domain.model.Habit
import com.chjulian.journal.domain.model.HabitActionPlan
import com.chjulian.journal.domain.model.HabitDirection
import com.chjulian.journal.domain.model.HabitLog
import com.chjulian.journal.domain.model.HabitSchedulePeriod
import com.chjulian.journal.domain.model.HabitType
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.repository.HabitRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneOffset

class HabitStreakCalculatorTest {

    private val zone = ZoneOffset.UTC

    @Test
    fun `scheduled rest days do not break streak`() {
        // Mon, Wed, Fri schedule
        val mwf = setOf(
            DayOfWeek.MONDAY.value,
            DayOfWeek.WEDNESDAY.value,
            DayOfWeek.FRIDAY.value,
        )
        val mon = LocalDate.of(2026, 12, 21)
        val wed = mon.plusDays(2)
        val fri = mon.plusDays(4)
        val nextMon = mon.plusDays(7)
        val completed = setOf(mon.toEpochDay(), wed.toEpochDay(), fri.toEpochDay())

        // On Sunday (rest day), streak of 3 is preserved
        val (currentOnSun, bestOnSun) = HabitStreakCalculator.computeHabitStreaks(
            completedEpochDays = completed,
            scheduledDays = mwf,
            anchorEpochDay = fri.plusDays(2).toEpochDay(),
        )
        assertEquals(3, currentOnSun)
        assertEquals(3, bestOnSun)

        // On next Monday (scheduled, not yet done today), previous streak of 3 still holds
        val (currentOnMon, bestOnMon) = HabitStreakCalculator.computeHabitStreaks(
            completedEpochDays = completed,
            scheduledDays = mwf,
            anchorEpochDay = nextMon.toEpochDay(),
        )
        assertEquals(3, currentOnMon)
        assertEquals(3, bestOnMon)

        // On next Tuesday (Monday was missed!), streak resets to 0 while best stays 3
        val (currentOnTue, bestOnTue) = HabitStreakCalculator.computeHabitStreaks(
            completedEpochDays = completed,
            scheduledDays = mwf,
            anchorEpochDay = nextMon.plusDays(1).toEpochDay(),
        )
        assertEquals(0, currentOnTue)
        assertEquals(3, bestOnTue)
    }

    @Test
    fun `buildOverview computes daily counts and mood correlation accurately`() {
        val today = LocalDate.of(2026, 12, 28) // Monday
        val yesterday = today.minusDays(1)
        val binary = Habit(
            id = "h1",
            name = "Meditar",
            type = HabitType.BINARY,
        )
        val quant = Habit(
            id = "h2",
            name = "Leer",
            type = HabitType.QUANTITATIVE,
            targetCount = 20,
            unit = "min",
        )
        val logs = listOf(
            HabitLog("h1", today.toEpochDay(), 1, true, 100L),
            HabitLog("h2", today.toEpochDay(), 10, false, 100L),
        )
        val overview = HabitStreakCalculator.buildOverview(
            habits = listOf(binary, quant),
            logs = logs,
            selectedEpochDay = today.toEpochDay(),
        )

        assertEquals(2, overview.scheduledTodayCount)
        assertEquals(1, overview.completedTodayCount)
        assertTrue(overview.items.first { it.habit.id == "h1" }.isCompleted)
        assertFalse(overview.items.first { it.habit.id == "h2" }.isCompleted)

        val entries = listOf(
            JournalEntry(
                id = "e1",
                title = "Gran día",
                bodyMarkdown = "Meditando",
                mood = Mood.GREAT,
                tags = emptyList(),
                attachments = emptyList(),
                isFavorite = false,
                isDraft = false,
                createdAtEpochMs = today.atStartOfDay(zone).toInstant().toEpochMilli() + 3600_000L,
                updatedAtEpochMs = 1L,
            ),
            JournalEntry(
                id = "e2",
                title = "Normal",
                bodyMarkdown = "Sin hábito",
                mood = Mood.NEUTRAL,
                tags = emptyList(),
                attachments = emptyList(),
                isFavorite = false,
                isDraft = false,
                createdAtEpochMs = yesterday.atStartOfDay(zone).toInstant().toEpochMilli() + 3600_000L,
                updatedAtEpochMs = 1L,
            ),
        )
        val correlations = HabitStreakCalculator.computeMoodCorrelations(
            habits = listOf(binary),
            logs = logs,
            entries = entries,
            zoneId = zone,
        )
        assertEquals(1, correlations.size)
        assertEquals(5f, correlations[0].avgMoodWhenDone, 0.01f)
        assertEquals(3f, correlations[0].avgMoodWhenMissed!!, 0.01f)
    }

    @Test
    fun `summary builder creates checklist markdown for scheduled habits`() {
        val today = LocalDate.of(2026, 12, 28)
        val overview = HabitStreakCalculator.buildOverview(
            habits = listOf(
                Habit(id = "h1", name = "Meditar", type = HabitType.BINARY),
                Habit(id = "h2", name = "Agua", type = HabitType.QUANTITATIVE, targetCount = 8, unit = "vasos"),
            ),
            logs = listOf(
                HabitLog("h1", today.toEpochDay(), 1, true, 1L),
                HabitLog("h2", today.toEpochDay(), 5, false, 1L),
            ),
            selectedEpochDay = today.toEpochDay(),
        )
        val summary = BuildHabitSummaryForJournalUseCase()(overview)
        assertTrue(summary.bodyMarkdown.contains("- [x] Meditar"))
        assertTrue(summary.bodyMarkdown.contains("- [ ] Agua (5/8 vasos)"))
    }

    @Test
    fun `quit quantitative habit evaluates max limit and exceeded flag`() {
        val today = LocalDate.of(2026, 12, 28)
        val habit = Habit(
            id = "h-coffee",
            name = "Café",
            direction = HabitDirection.QUIT,
            type = HabitType.QUANTITATIVE,
            targetCount = 2,
            unit = "tazas",
        )

        val pending = HabitStreakCalculator.buildOverview(listOf(habit), emptyList(), today.toEpochDay()).items.single()
        assertFalse(pending.hasLoggedForDate)
        assertFalse(pending.isCompleted)
        assertFalse(pending.isLimitExceeded)

        val withinLimit = HabitStreakCalculator.buildOverview(
            listOf(habit),
            listOf(HabitLog("h-coffee", today.toEpochDay(), 2, true, 1L)),
            today.toEpochDay(),
        ).items.single()
        assertTrue(withinLimit.hasLoggedForDate)
        assertTrue(withinLimit.isCompleted)
        assertFalse(withinLimit.isLimitExceeded)

        val exceeded = HabitStreakCalculator.buildOverview(
            listOf(habit),
            listOf(HabitLog("h-coffee", today.toEpochDay(), 3, false, 1L)),
            today.toEpochDay(),
        ).items.single()
        assertTrue(exceeded.hasLoggedForDate)
        assertFalse(exceeded.isCompleted)
        assertTrue(exceeded.isLimitExceeded)
        val summary = BuildHabitSummaryForJournalUseCase()(
            HabitStreakCalculator.buildOverview(
                listOf(habit),
                listOf(HabitLog("h-coffee", today.toEpochDay(), 3, false, 1L)),
                today.toEpochDay(),
            ),
        )
        assertTrue(summary.bodyMarkdown.contains("3/máx. 2 tazas · límite superado"))
    }

    @Test
    fun `toggleQuantitativeComplete handles build and quit habits correctly`() = runTest {
        val repo = mockk<HabitRepository>()
        val clock = mockk<Clock>()
        every { clock.nowEpochMillis() } returns 1_000L
        coEvery { repo.upsertHabitLog(any()) } returns Try.Success(Unit)
        coEvery { repo.deleteHabitLog(any(), any()) } returns Try.Success(Unit)
        val useCase = ToggleOrIncrementHabitUseCase(repo, clock)

        val quitHabit = Habit(
            id = "h-q",
            name = "Azúcar",
            direction = HabitDirection.QUIT,
            type = HabitType.QUANTITATIVE,
            targetCount = 2,
        )

        useCase.setValue(quitHabit, 100L, 1)
        coVerify { repo.upsertHabitLog(match { it.completedValue == 1 && it.isCompleted }) }

        useCase.setValue(quitHabit, 100L, 3)
        coVerify { repo.upsertHabitLog(match { it.completedValue == 3 && !it.isCompleted }) }

        useCase.toggleQuantitativeComplete(quitHabit, 100L, currentlyCompleted = true, currentValue = 1)
        coVerify(exactly = 1) { repo.deleteHabitLog("h-q", 100L) }

        useCase.toggleQuantitativeComplete(quitHabit, 100L, currentlyCompleted = false, currentValue = 3)
        coVerify { repo.upsertHabitLog(match { it.completedValue == 0 && it.isCompleted }) }
    }

    @Test
    fun `buildHabitDetail returns 28 day grid and reflection includes action plan`() {
        val today = LocalDate.of(2026, 12, 28)
        val habit = Habit(
            id = "h-read",
            name = "Leer",
            direction = HabitDirection.BUILD,
            type = HabitType.BINARY,
            actionPlan = HabitActionPlan(
                identityStatement = "Soy constante",
                cuePlan = "Después de cenar",
                frictionPlan = "Una página",
                motivationPlan = "Me da calma",
                rewardPlan = "Té caliente",
            ),
        )
        val logs = (0..6L).map { offset ->
            HabitLog("h-read", today.toEpochDay() - offset, 1, true, 1L)
        }
        val detail = HabitStreakCalculator.buildHabitDetail(habit, logs, today.toEpochDay())
        assertEquals(28, detail.recentDays.size)
        assertEquals(7, detail.totalCompletedDays)
        assertEquals(7, detail.currentStreakDays)
        assertEquals(7f / 28f, detail.completionRateLast28Days, 0.001f)

        val reflection = BuildHabitReflectionForJournalUseCase()(detail)
        assertEquals("Reflexión: Leer", reflection.title)
        assertTrue(reflection.bodyMarkdown.contains("Después de cenar"))
        assertTrue(reflection.bodyMarkdown.contains("Una página"))
        assertTrue(reflection.bodyMarkdown.contains("Soy constante"))
    }

    @Test
    fun `saveHabitActionPlan trims and caps lengths`() = runTest {
        val repo = mockk<HabitRepository>()
        coEvery { repo.saveHabitActionPlan(any(), any()) } returns Try.Success(Unit)
        val useCase = SaveHabitActionPlanUseCase(repo)

        val result = useCase(
            habitId = "h-1",
            actionPlan = HabitActionPlan(
                identityStatement = "  " + "a".repeat(150) + "  ",
                cuePlan = "  Después del café  ",
            ),
        )
        assertTrue(result is Try.Success)
        coVerify(exactly = 1) {
            repo.saveHabitActionPlan(
                "h-1",
                match {
                    it.identityStatement.length == SaveHabitActionPlanUseCase.MAX_IDENTITY_LENGTH &&
                        it.cuePlan == "Después del café"
                },
            )
        }
    }

    @Test
    fun `changing scheduledDays later preserves past rest days and streak`() {
        val mwf = setOf(
            DayOfWeek.MONDAY.value,
            DayOfWeek.WEDNESDAY.value,
            DayOfWeek.FRIDAY.value,
        )
        val day1 = LocalDate.of(2026, 12, 7) // Monday
        val changeDay = day1.plusDays(14) // Monday 2 weeks later
        val habit = Habit(
            id = "h-schedule",
            name = "Lectura",
            type = HabitType.QUANTITATIVE,
            targetCount = 10,
            unit = "hojas",
            scheduledDays = Habit.ALL_WEEK_DAYS,
            scheduleHistory = listOf(
                HabitSchedulePeriod(day1.toEpochDay(), mwf),
                HabitSchedulePeriod(changeDay.toEpochDay(), Habit.ALL_WEEK_DAYS),
            ),
        )
        val completedDays = listOf(0L, 2L, 4L, 7L, 9L, 11L).map { offset ->
            HabitLog("h-schedule", day1.plusDays(offset).toEpochDay(), 5, true, 1L)
        }

        val detail = HabitStreakCalculator.buildHabitDetail(
            habit = habit,
            logs = completedDays,
            todayEpochDay = changeDay.toEpochDay(),
        )

        assertEquals(6, detail.currentStreakDays)
        assertEquals(6, detail.bestStreakDays)
        val pastTuesday = detail.recentDays.first { it.epochDay == day1.plusDays(1).toEpochDay() }
        val pastSaturday = detail.recentDays.first { it.epochDay == day1.plusDays(5).toEpochDay() }
        val todayStatus = detail.recentDays.first { it.epochDay == changeDay.toEpochDay() }
        assertFalse(pastTuesday.isScheduled)
        assertFalse(pastSaturday.isScheduled)
        assertTrue(todayStatus.isScheduled)
    }
}
