package com.chjulian.journal.data.reminder

import android.content.Context
import com.chjulian.journal.domain.model.Habit
import com.chjulian.journal.domain.model.HabitReminderSchedule
import com.chjulian.journal.domain.model.HabitReminderTime
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDateTime

class HabitReminderSchedulerTest {

    private val context: Context = mockk(relaxed = true)
    private val scheduler = HabitReminderScheduler(context)

    @Test
    fun `returns null when reminder disabled or habit archived`() {
        val now = LocalDateTime.of(2027, 1, 4, 8, 0) // Monday
        val disabled = Habit(
            id = "h1",
            name = "Leer",
            reminderSchedule = HabitReminderSchedule(enabled = false),
        )
        val archived = Habit(
            id = "h2",
            name = "Meditar",
            isArchived = true,
            reminderSchedule = HabitReminderSchedule(enabled = true),
        )

        assertNull(scheduler.computeNextTriggerDateTime(disabled, now))
        assertNull(scheduler.computeNextTriggerDateTime(archived, now))
    }

    @Test
    fun `schedules same day when default time is still in the future`() {
        val now = LocalDateTime.of(2027, 1, 4, 8, 30) // Monday 08:30
        val habit = Habit(
            id = "h1",
            name = "Leer",
            scheduledDays = setOf(1, 3, 5),
            reminderSchedule = HabitReminderSchedule(
                enabled = true,
                defaultTime = HabitReminderTime(9, 0),
            ),
        )

        assertEquals(
            LocalDateTime.of(2027, 1, 4, 9, 0),
            scheduler.computeNextTriggerDateTime(habit, now),
        )
    }

    @Test
    fun `skips muted days and picks next day custom time`() {
        val now = LocalDateTime.of(2027, 1, 4, 10, 0) // Monday 10:00 (past 09:00)
        val habit = Habit(
            id = "h1",
            name = "Correr",
            scheduledDays = setOf(1, 2, 3),
            reminderSchedule = HabitReminderSchedule(
                enabled = true,
                defaultTime = HabitReminderTime(9, 0),
                perDayCustomized = true,
                customTimesByDay = mapOf(
                    DayOfWeek.MONDAY.value to HabitReminderTime(9, 0),
                    DayOfWeek.TUESDAY.value to null, // muted
                    DayOfWeek.WEDNESDAY.value to HabitReminderTime(18, 45),
                ),
            ),
        )

        assertEquals(
            LocalDateTime.of(2027, 1, 6, 18, 45), // Wednesday 18:45
            scheduler.computeNextTriggerDateTime(habit, now),
        )
    }

    @Test
    fun `returns null when all scheduled days are muted`() {
        val now = LocalDateTime.of(2027, 1, 4, 8, 0)
        val habit = Habit(
            id = "h1",
            name = "Agua",
            scheduledDays = setOf(1, 2),
            reminderSchedule = HabitReminderSchedule(
                enabled = true,
                perDayCustomized = true,
                customTimesByDay = mapOf(1 to null, 2 to null),
            ),
        )

        assertNull(scheduler.computeNextTriggerDateTime(habit, now))
    }

    @Test
    fun `rolls over to next week when all remaining days are past`() {
        val now = LocalDateTime.of(2027, 1, 10, 21, 0) // Sunday 21:00
        val habit = Habit(
            id = "h1",
            name = "Escribir",
            scheduledDays = setOf(DayOfWeek.MONDAY.value),
            reminderSchedule = HabitReminderSchedule(
                enabled = true,
                defaultTime = HabitReminderTime(7, 15),
            ),
        )

        assertEquals(
            LocalDateTime.of(2027, 1, 11, 7, 15), // Next Monday 07:15
            scheduler.computeNextTriggerDateTime(habit, now),
        )
    }
}
