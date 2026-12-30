package com.chjulian.journal.domain.usecase

import com.chjulian.journal.domain.model.InkDrawing
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.MediaAttachment
import com.chjulian.journal.domain.model.MediaType
import com.chjulian.journal.domain.model.MilestoneType
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.model.UserGoal
import com.chjulian.journal.domain.model.UserProfile
import com.chjulian.journal.domain.model.WeeklyGoalRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class ProfileStatsCalculatorTest {

    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 12, 30) // Wednesday

    private fun entryOn(
        id: String,
        date: LocalDate,
        body: String = "hola mundo",
        isFavorite: Boolean = false,
        isDraft: Boolean = false,
        deletedAt: Long? = null,
        attachments: List<MediaAttachment> = emptyList(),
        drawings: List<InkDrawing> = emptyList(),
    ): JournalEntry {
        val ms = date.atStartOfDay(zone).toInstant().toEpochMilli() + 12 * 3600_000L
        return JournalEntry(
            id = id,
            title = "Título $id",
            bodyMarkdown = body,
            mood = Mood.GOOD,
            tags = emptyList(),
            attachments = attachments,
            isFavorite = isFavorite,
            isDraft = isDraft,
            createdAtEpochMs = ms,
            updatedAtEpochMs = ms,
            deletedAtEpochMs = deletedAt,
            drawings = drawings,
        )
    }

    @Test
    fun `empty entries returns zero counts and locked milestones`() {
        val overview = ProfileStatsCalculator.compute(
            profile = UserProfile(weeklyGoalDays = 3),
            selectedGoals = setOf(UserGoal.GRATITUDE),
            activeEntries = emptyList(),
            trashCount = 2,
            persistedHistory = emptyList(),
            today = today,
            zoneId = zone,
            historyWeeks = 4,
        )

        assertEquals(0, overview.totalEntries)
        assertEquals(0, overview.favoritesCount)
        assertEquals(0, overview.draftsCount)
        assertEquals(2, overview.trashCount)
        assertEquals(0, overview.daysWrittenThisWeek)
        assertTrue(overview.writtenWeekdays.isEmpty())
        assertNull(overview.memberSinceEpochMs)
        assertEquals(4, overview.weeklyHistory.size)
        assertTrue(overview.milestones.none { it.unlocked })
        assertEquals(setOf(UserGoal.GRATITUDE), overview.selectedGoals)
    }

    @Test
    fun `calculates current week Mon-Sun, preserves past persisted target, and unlocks milestones`() {
        val entries = listOf(
            entryOn("e1", today, isFavorite = true), // Wed
            entryOn("e2", today.minusDays(1)), // Tue
            entryOn("e3", today.minusDays(2)), // Mon
            entryOn("e4", today.minusDays(3)), // Sun (previous week)
            entryOn("e5", today.minusDays(4)), // Sat (previous week)
            entryOn("e6", today.minusDays(5)), // Fri (previous week)
            entryOn("e7", today.minusDays(6)), // Thu (previous week)
            entryOn("d1", today, isDraft = true),
            entryOn(
                "e8",
                today.minusDays(10),
                drawings = listOf(
                    InkDrawing("ink1", "e8", "drawings/1.json", "drawings/1.png", 5, 100L),
                ),
                attachments = listOf(
                    MediaAttachment("m1", "e8", MediaType.IMAGE, "images/1.jpg", null, "image/jpeg", 500L),
                ),
            ),
        )
        val prevWeekStart = ProfileStatsCalculator.weekStartFor(today).minusWeeks(1).toEpochDay()
        val persisted = listOf(
            WeeklyGoalRecord(
                weekStartEpochDay = prevWeekStart,
                targetDays = 2,
                completedDays = 4,
                metGoal = true,
            ),
        )

        val overview = ProfileStatsCalculator.compute(
            profile = UserProfile(weeklyGoalDays = 5),
            selectedGoals = emptySet(),
            activeEntries = entries,
            trashCount = 1,
            persistedHistory = persisted,
            today = today,
            zoneId = zone,
            historyWeeks = 4,
        )

        assertEquals(8, overview.totalEntries)
        assertEquals(1, overview.favoritesCount)
        assertEquals(1, overview.draftsCount)
        assertEquals(1, overview.trashCount)
        assertEquals(7, overview.currentStreakDays)
        assertEquals(7, overview.longestStreakDays)
        assertEquals(3, overview.daysWrittenThisWeek)
        assertEquals(setOf(1, 2, 3), overview.writtenWeekdays)
        assertEquals(2, overview.mediaMemoriesCount)

        val currentWeekRecord = overview.weeklyHistory.last()
        assertEquals(5, currentWeekRecord.targetDays)
        assertEquals(3, currentWeekRecord.completedDays)
        assertFalse(currentWeekRecord.metGoal)

        val previousWeekRecord = overview.weeklyHistory[overview.weeklyHistory.lastIndex - 1]
        assertEquals(prevWeekStart, previousWeekRecord.weekStartEpochDay)
        assertEquals(2, previousWeekRecord.targetDays) // historical target preserved!
        assertEquals(4, previousWeekRecord.completedDays)
        assertTrue(previousWeekRecord.metGoal)

        val byType = overview.milestones.associateBy { it.type }
        assertTrue(byType.getValue(MilestoneType.FIRST_ENTRY).unlocked)
        assertTrue(byType.getValue(MilestoneType.STREAK_7).unlocked)
        assertTrue(byType.getValue(MilestoneType.FIRST_DRAWING).unlocked)
        assertTrue(byType.getValue(MilestoneType.WEEKLY_GOAL_MET).unlocked)
        assertFalse(byType.getValue(MilestoneType.ENTRIES_10).unlocked)
    }
}
