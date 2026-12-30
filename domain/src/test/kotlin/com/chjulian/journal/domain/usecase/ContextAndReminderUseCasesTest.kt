package com.chjulian.journal.domain.usecase

import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.model.ReminderConfig
import com.chjulian.journal.domain.repository.JournalRepository
import com.chjulian.journal.domain.repository.ReminderRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ContextAndReminderUseCasesTest {

    private val zone = ZoneId.of("UTC")
    private val today = LocalDate.of(2026, 12, 28)

    private fun entryOn(id: String, date: LocalDate): JournalEntry {
        val ms = date.atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        return JournalEntry(
            id = id,
            title = "Título $id",
            bodyMarkdown = "Texto",
            mood = Mood.GOOD,
            tags = emptyList(),
            attachments = emptyList(),
            isFavorite = false,
            isDraft = false,
            createdAtEpochMs = ms,
            updatedAtEpochMs = ms,
        )
    }

    @Test
    fun `ObserveOnThisDayMemoriesUseCase matches 1m, 6m and 1y entries`() = runTest {
        val journalRepo = mockk<JournalRepository>()
        every { journalRepo.observeActiveEntries() } returns flowOf(
            listOf(
                entryOn("today", today),
                entryOn("m1", today.minusMonths(1)),
                entryOn("y1", today.minusYears(1)),
                entryOn("other", today.minusDays(10)),
            ),
        )

        val memories = ObserveOnThisDayMemoriesUseCase(journalRepo)(today = today, zoneId = zone).first()

        assertEquals(2, memories.size)
        assertEquals("Hace 1 mes", memories[0].label)
        assertEquals("Hace 1 año", memories[1].label)
    }

    @Test
    fun `ShouldSendReminderTodayUseCase skips when entry written today and rule enabled`() = runTest {
        val journalRepo = mockk<JournalRepository>()
        val reminderRepo = mockk<ReminderRepository>()
        val clock = object : Clock {
            override fun nowEpochMillis(): Long = today.atTime(21, 0).atZone(zone).toInstant().toEpochMilli()
        }
        every { journalRepo.observeActiveEntries() } returns flowOf(listOf(entryOn("1", today)))
        every { reminderRepo.observeReminderConfig() } returns flowOf(ReminderConfig(skipIfWrittenToday = true))

        assertFalse(ShouldSendReminderTodayUseCase(journalRepo, reminderRepo, clock)(zone))

        every { reminderRepo.observeReminderConfig() } returns flowOf(ReminderConfig(skipIfWrittenToday = false))
        assertTrue(ShouldSendReminderTodayUseCase(journalRepo, reminderRepo, clock)(zone))
    }
}
