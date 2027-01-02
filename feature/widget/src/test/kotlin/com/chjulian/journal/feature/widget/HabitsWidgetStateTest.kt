package com.chjulian.journal.feature.widget

import androidx.compose.ui.unit.dp
import com.chjulian.journal.domain.model.Habit
import com.chjulian.journal.domain.model.HabitDailyItem
import com.chjulian.journal.domain.model.HabitReminderSchedule
import com.chjulian.journal.domain.model.HabitReminderTime
import com.chjulian.journal.domain.model.HabitType
import com.chjulian.journal.domain.model.HabitsOverview
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class HabitsWidgetStateTest {

    @Test
    fun `layout mode resolves compact, wide split, and expanded checklist`() {
        assertEquals(
            HabitsWidgetLayoutMode.COMPACT_COOKIE,
            HabitsWidgetLayoutMode.resolve(width = 140.dp, height = 120.dp),
        )
        assertEquals(
            HabitsWidgetLayoutMode.WIDE_SPLIT,
            HabitsWidgetLayoutMode.resolve(width = 280.dp, height = 120.dp),
        )
        assertEquals(
            HabitsWidgetLayoutMode.EXPANDED_CHECKLIST,
            HabitsWidgetLayoutMode.resolve(width = 280.dp, height = 220.dp),
        )
        assertEquals(
            HabitsWidgetLayoutMode.EXPANDED_CHECKLIST,
            HabitsWidgetLayoutMode.resolve(width = 180.dp, height = 220.dp),
        )
    }

    @Test
    fun `toWidgetSnapshot orders pending before completed, resolves reminder time, and round-trips json`() {
        val monday = LocalDate.of(2027, 1, 4) // ISO day 1
        val completedHabit = Habit(
            id = "h-done",
            name = "Meditar",
            type = HabitType.BINARY,
            sortOrder = 0,
            reminderSchedule = HabitReminderSchedule(
                enabled = true,
                defaultTime = HabitReminderTime(7, 30),
            ),
        )
        val pendingHabit = Habit(
            id = "h-pending",
            name = "Agua",
            type = HabitType.QUANTITATIVE,
            targetCount = 8,
            unit = "vasos",
            sortOrder = 1,
            reminderSchedule = HabitReminderSchedule(
                enabled = true,
                defaultTime = HabitReminderTime(9, 0),
                perDayCustomized = true,
                customTimesByDay = mapOf(1 to HabitReminderTime(10, 15)),
            ),
        )
        val unscheduledHabit = Habit(
            id = "h-other",
            name = "Correr",
            scheduledDays = setOf(3),
        )

        val overview = HabitsOverview(
            selectedEpochDay = monday.toEpochDay(),
            items = listOf(
                HabitDailyItem(
                    habit = completedHabit,
                    completedValue = 1,
                    isCompleted = true,
                    isScheduledForDate = true,
                    currentStreakDays = 6,
                    bestStreakDays = 10,
                ),
                HabitDailyItem(
                    habit = pendingHabit,
                    completedValue = 3,
                    isCompleted = false,
                    isScheduledForDate = true,
                    currentStreakDays = 2,
                    bestStreakDays = 4,
                ),
                HabitDailyItem(
                    habit = unscheduledHabit,
                    completedValue = 0,
                    isCompleted = false,
                    isScheduledForDate = false,
                    currentStreakDays = 1,
                    bestStreakDays = 1,
                ),
            ),
            completedTodayCount = 1,
            scheduledTodayCount = 2,
        )

        val snapshot = overview.toWidgetSnapshot()
        assertEquals(monday.toEpochDay(), snapshot.epochDay)
        assertEquals(1, snapshot.completedCount)
        assertEquals(2, snapshot.scheduledCount)
        assertEquals(6, snapshot.topStreakDays)
        assertEquals(listOf("h-pending", "h-done"), snapshot.items.map { it.id })
        assertEquals(10 * 60 + 15, snapshot.items[0].reminderMinutesOfDay)
        assertEquals(7 * 60 + 30, snapshot.items[1].reminderMinutesOfDay)

        val encoded = HabitsWidgetJson.encode(snapshot)
        assertEquals(snapshot, HabitsWidgetJson.decodeOrNull(encoded))
        assertNull(HabitsWidgetJson.decodeOrNull("{bad json"))
    }
}
