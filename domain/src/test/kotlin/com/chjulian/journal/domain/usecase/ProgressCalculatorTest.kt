package com.chjulian.journal.domain.usecase

import com.chjulian.journal.domain.model.HealthSnapshot
import com.chjulian.journal.domain.model.HealthSource
import com.chjulian.journal.domain.model.ProgressPeriod
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.model.Tag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class ProgressCalculatorTest {

    private val zone = ZoneId.of("UTC")
    private val today = LocalDate.of(2026, 12, 28)

    private fun entryAt(
        id: String,
        date: LocalDate,
        hour: Int = 9,
        mood: Mood? = Mood.GOOD,
        body: String = "Hoy caminé tranquilo por el parque verde",
        tags: List<Tag> = emptyList(),
        health: HealthSnapshot? = null,
    ): JournalEntry {
        val epochMs = date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
        return JournalEntry(
            id = id,
            title = "Día $id",
            bodyMarkdown = body,
            mood = mood,
            tags = tags,
            attachments = emptyList(),
            isFavorite = false,
            isDraft = false,
            createdAtEpochMs = epochMs,
            updatedAtEpochMs = epochMs,
            health = health,
        )
    }

    @Test
    fun `compute handles empty list safely without division by zero`() {
        val snapshot = ProgressCalculator.compute(
            entries = emptyList(),
            period = ProgressPeriod.MONTH,
            displayedMonth = YearMonth.from(today),
            today = today,
            zoneId = zone,
        )
        assertEquals(0, snapshot.totalEntries)
        assertEquals(0, snapshot.currentStreakDays)
        assertNull(snapshot.averageMoodLevel)
        assertTrue(snapshot.frequentTopics.isEmpty())
    }

    @Test
    fun `compute calculates streaks, topics, tag correlations, and health averages`() {
        val entries = listOf(
            entryAt(
                id = "1",
                date = today,
                hour = 21,
                mood = Mood.GREAT,
                body = "Música tranquila y caminata larga en el parque",
                tags = listOf(Tag("t1", "ejercicio")),
                health = HealthSnapshot(stepsCount = 8000, sleepMinutes = 450, activeMinutes = 45, source = HealthSource.MANUAL),
            ),
            entryAt(
                id = "2",
                date = today.minusDays(1),
                hour = 21,
                mood = Mood.GOOD,
                body = "Caminata suave y lectura tranquila en casa",
                tags = listOf(Tag("t1", "ejercicio")),
                health = HealthSnapshot(stepsCount = 6000, sleepMinutes = 420, activeMinutes = 30, source = HealthSource.MANUAL),
            ),
            entryAt(
                id = "3",
                date = today.minusDays(2),
                hour = 8,
                mood = Mood.BAD,
                body = "Trabajo intenso sin descanso",
                tags = listOf(Tag("t2", "trabajo")),
            ),
        )

        val snapshot = ProgressCalculator.compute(
            entries = entries,
            period = ProgressPeriod.WEEK,
            displayedMonth = YearMonth.from(today),
            today = today,
            zoneId = zone,
        )

        assertEquals(3, snapshot.totalEntries)
        assertEquals(3, snapshot.currentStreakDays)
        assertEquals(3, snapshot.longestStreakDays)
        assertEquals(3, snapshot.calendarDays.size)
        assertEquals(7000, snapshot.averageSteps)
        assertEquals(435, snapshot.averageSleepMinutes)
        assertEquals(37, snapshot.averageActiveMinutes)
        assertEquals("ejercicio", snapshot.tagMoodCorrelations.first().tagName)
        assertTrue(snapshot.frequentTopics.any { it.word == "caminata" })
    }

    @Test
    fun `computeStreaks breaks current streak if neither today nor yesterday has entry`() {
        val days = setOf(
            today.minusDays(5),
            today.minusDays(4),
            today.minusDays(3),
        )
        val (current, longest) = ProgressCalculator.computeStreaks(days, today)
        assertEquals(0, current)
        assertEquals(3, longest)
    }
}
