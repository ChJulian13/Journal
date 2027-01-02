package com.chjulian.journal.data.repository

import android.content.Context
import com.chjulian.journal.core.coroutines.DispatcherProvider
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.data.local.HabitDao
import com.chjulian.journal.data.local.HabitEntity
import com.chjulian.journal.data.local.HabitWithActionPlan
import com.chjulian.journal.data.mapper.encodeScheduleHistory
import com.chjulian.journal.data.mapper.encodeScheduledDaysCsv
import com.chjulian.journal.data.mapper.parseScheduleHistory
import com.chjulian.journal.data.reminder.HabitReminderScheduler
import com.chjulian.journal.domain.model.Habit
import com.chjulian.journal.domain.repository.WidgetSyncNotifier
import com.chjulian.journal.domain.model.HabitSchedulePeriod
import com.chjulian.journal.domain.model.HabitType
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class HabitRepositoryScheduleHistoryTest {

    private val testDispatcher = StandardTestDispatcher()
    private val context: Context = mockk(relaxed = true)
    private val habitDao: HabitDao = mockk(relaxed = true)
    private val habitReminderScheduler: HabitReminderScheduler = mockk(relaxed = true)
    private val widgetSyncNotifier: WidgetSyncNotifier = mockk(relaxed = true)
    private val clock: Clock = mockk()
    private val dispatchers = object : DispatcherProvider {
        override val main: CoroutineDispatcher = testDispatcher
        override val io: CoroutineDispatcher = testDispatcher
        override val default: CoroutineDispatcher = testDispatcher
    }

    private fun epochMsFor(date: LocalDate): Long =
        date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() + 3_600_000L

    @Test
    fun `creating new habit seeds scheduleHistory with today`() = runTest(testDispatcher) {
        val today = LocalDate.of(2026, 12, 30)
        every { clock.nowEpochMillis() } returns epochMsFor(today)
        coEvery { habitDao.getHabitById("h1") } returns null
        val captured = slot<HabitEntity>()
        coEvery { habitDao.upsertHabit(capture(captured)) } returns Unit

        val repo = HabitRepositoryImpl(context, habitDao, habitReminderScheduler, widgetSyncNotifier, clock, dispatchers)
        val result = repo.saveHabit(
            Habit(
                id = "h1",
                name = "Lectura",
                type = HabitType.QUANTITATIVE,
                targetCount = 5,
                unit = "Hojas",
                scheduledDays = setOf(1, 3, 5),
            ),
        )

        assertTrue(result is Try.Success)
        assertEquals(
            listOf(HabitSchedulePeriod(today.toEpochDay(), setOf(1, 3, 5))),
            parseScheduleHistory(captured.captured.scheduleHistory),
        )
    }

    @Test
    fun `editing targetCount without changing scheduledDays preserves existing history`() = runTest(testDispatcher) {
        val createdDay = LocalDate.of(2026, 12, 10)
        val today = LocalDate.of(2026, 12, 30)
        val existingHistory = listOf(HabitSchedulePeriod(createdDay.toEpochDay(), setOf(1, 3, 5)))
        val existingEntity = HabitEntity(
            id = "h1",
            name = "Lectura",
            description = "",
            direction = "BUILD",
            type = "QUANTITATIVE",
            targetCount = 5,
            unit = "Hojas",
            scheduledDaysCsv = encodeScheduledDaysCsv(setOf(1, 3, 5)),
            scheduleHistory = encodeScheduleHistory(existingHistory),
            shapeToken = "CLOVER_4",
            colorSeedArgb = 0xFF82D5C7L,
            iconKey = "MENU_BOOK",
            isArchived = false,
            sortOrder = 0,
            createdAtEpochMs = epochMsFor(createdDay),
            updatedAtEpochMs = epochMsFor(createdDay),
        )
        every { clock.nowEpochMillis() } returns epochMsFor(today)
        coEvery { habitDao.getHabitById("h1") } returns HabitWithActionPlan(habit = existingEntity)
        val captured = slot<HabitEntity>()
        coEvery { habitDao.upsertHabit(capture(captured)) } returns Unit

        val repo = HabitRepositoryImpl(context, habitDao, habitReminderScheduler, widgetSyncNotifier, clock, dispatchers)
        val result = repo.saveHabit(
            Habit(
                id = "h1",
                name = "Lectura",
                type = HabitType.QUANTITATIVE,
                targetCount = 10,
                unit = "Hojas",
                scheduledDays = setOf(1, 3, 5),
            ),
        )

        assertTrue(result is Try.Success)
        assertEquals(existingHistory, parseScheduleHistory(captured.captured.scheduleHistory))
        assertEquals(10, captured.captured.targetCount)
    }

    @Test
    fun `editing scheduledDays appends new period and replaces same day edit cleanly`() = runTest(testDispatcher) {
        val createdDay = LocalDate.of(2026, 12, 10)
        val today = LocalDate.of(2026, 12, 30)
        val existingEntity = HabitEntity(
            id = "h1",
            name = "Lectura",
            description = "",
            direction = "BUILD",
            type = "QUANTITATIVE",
            targetCount = 5,
            unit = "Hojas",
            scheduledDaysCsv = encodeScheduledDaysCsv(setOf(1, 3, 5)),
            scheduleHistory = "",
            shapeToken = "CLOVER_4",
            colorSeedArgb = 0xFF82D5C7L,
            iconKey = "MENU_BOOK",
            isArchived = false,
            sortOrder = 0,
            createdAtEpochMs = epochMsFor(createdDay),
            updatedAtEpochMs = epochMsFor(createdDay),
        )
        every { clock.nowEpochMillis() } returns epochMsFor(today)
        coEvery { habitDao.getHabitById("h1") } returns HabitWithActionPlan(habit = existingEntity)
        val firstCapture = slot<HabitEntity>()
        coEvery { habitDao.upsertHabit(capture(firstCapture)) } returns Unit

        val repo = HabitRepositoryImpl(context, habitDao, habitReminderScheduler, widgetSyncNotifier, clock, dispatchers)
        repo.saveHabit(
            Habit(
                id = "h1",
                name = "Lectura",
                type = HabitType.QUANTITATIVE,
                targetCount = 5,
                unit = "Hojas",
                scheduledDays = Habit.ALL_WEEK_DAYS,
            ),
        )

        assertEquals(
            listOf(
                HabitSchedulePeriod(createdDay.toEpochDay(), setOf(1, 3, 5)),
                HabitSchedulePeriod(today.toEpochDay(), Habit.ALL_WEEK_DAYS),
            ),
            parseScheduleHistory(firstCapture.captured.scheduleHistory),
        )

        // Second change on the same day replaces today's entry instead of duplicating it
        coEvery { habitDao.getHabitById("h1") } returns HabitWithActionPlan(habit = firstCapture.captured)
        val secondCapture = slot<HabitEntity>()
        coEvery { habitDao.upsertHabit(capture(secondCapture)) } returns Unit

        repo.saveHabit(
            Habit(
                id = "h1",
                name = "Lectura",
                type = HabitType.QUANTITATIVE,
                targetCount = 5,
                unit = "Hojas",
                scheduledDays = setOf(1, 2, 3, 4, 5),
            ),
        )

        assertEquals(
            listOf(
                HabitSchedulePeriod(createdDay.toEpochDay(), setOf(1, 3, 5)),
                HabitSchedulePeriod(today.toEpochDay(), setOf(1, 2, 3, 4, 5)),
            ),
            parseScheduleHistory(secondCapture.captured.scheduleHistory),
        )
        coVerify(exactly = 2) { habitDao.upsertHabit(any()) }
    }
}
