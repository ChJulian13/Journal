package com.chjulian.journal.data.mapper

import com.chjulian.journal.domain.model.HabitReminderSchedule
import com.chjulian.journal.domain.model.HabitReminderTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitReminderMapperTest {

    @Test
    fun `default non-customized reminder encodes to empty string and parses back`() {
        val schedule = HabitReminderSchedule(
            enabled = true,
            defaultTime = HabitReminderTime(hour = 8, minute = 30),
            perDayCustomized = false,
            customTimesByDay = mapOf(1 to HabitReminderTime(7, 0)),
        )

        val encoded = encodeHabitReminderPerDayConfig(schedule)
        assertEquals("", encoded)

        val decoded = parseHabitReminderSchedule(
            enabled = true,
            defaultMinutes = schedule.defaultTime.toMinutesOfDay(),
            perDayConfig = encoded,
        )
        assertTrue(decoded.enabled)
        assertFalse(decoded.perDayCustomized)
        assertEquals(HabitReminderTime(8, 30), decoded.defaultTime)
        assertTrue(decoded.customTimesByDay.isEmpty())
    }

    @Test
    fun `custom per-day schedule with muted day round-trips accurately`() {
        val schedule = HabitReminderSchedule(
            enabled = true,
            defaultTime = HabitReminderTime(9, 0),
            perDayCustomized = true,
            customTimesByDay = mapOf(
                1 to HabitReminderTime(7, 30),
                3 to null,
                6 to HabitReminderTime(10, 15),
            ),
        )

        val encoded = encodeHabitReminderPerDayConfig(schedule)
        assertEquals("custom|1=450;3=off;6=615", encoded)

        val decoded = parseHabitReminderSchedule(
            enabled = true,
            defaultMinutes = 540,
            perDayConfig = encoded,
        )
        assertTrue(decoded.perDayCustomized)
        assertEquals(HabitReminderTime(7, 30), decoded.customTimesByDay[1])
        assertTrue(3 in decoded.customTimesByDay)
        assertNull(decoded.customTimesByDay[3])
        assertEquals(HabitReminderTime(10, 15), decoded.customTimesByDay[6])
    }

    @Test
    fun `malformed config falls back safely without throwing`() {
        val decoded = parseHabitReminderSchedule(
            enabled = true,
            defaultMinutes = 9999,
            perDayConfig = "custom|abc=100;9=200;2=invalid;4=600;5=9999",
        )
        assertEquals(HabitReminderTime(23, 59), decoded.defaultTime)
        assertTrue(decoded.perDayCustomized)
        assertEquals(mapOf(4 to HabitReminderTime(10, 0)), decoded.customTimesByDay)
    }
}
