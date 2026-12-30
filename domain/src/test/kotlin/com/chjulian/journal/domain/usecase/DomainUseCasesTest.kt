package com.chjulian.journal.domain.usecase

import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.model.PinVerificationResult
import com.chjulian.journal.domain.model.SecurityConfig
import com.chjulian.journal.domain.model.Tag
import com.chjulian.journal.domain.repository.JournalRepository
import com.chjulian.journal.domain.repository.MediaRepository
import com.chjulian.journal.domain.repository.SecurityRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainUseCasesTest {

    private val fixedClock = object : Clock {
        override fun nowEpochMillis(): Long = 1_700_000_000_000L
    }

    @Test
    fun `SaveEntryUseCase rejects empty entry`() = runTest {
        val repo = mockk<JournalRepository>(relaxed = true)
        val useCase = SaveEntryUseCase(repo, fixedClock)
        val empty = JournalEntry(
            id = "e1",
            title = "  ",
            bodyMarkdown = "",
            mood = null,
            tags = emptyList(),
            attachments = emptyList(),
            isFavorite = false,
            isDraft = true,
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 1L,
        )

        val result = useCase(empty)

        assertTrue(result is Try.Failure)
        assertTrue((result as Try.Failure).error is AppError.Validation)
        coVerify(exactly = 0) { repo.saveEntry(any()) }
    }

    @Test
    fun `SaveEntryUseCase normalizes draft flag, trims title, deduplicates tags`() = runTest {
        val repo = mockk<JournalRepository>()
        val captured = slot<JournalEntry>()
        coEvery { repo.saveEntry(capture(captured)) } returns Try.Success(Unit)

        val useCase = SaveEntryUseCase(repo, fixedClock)
        val entry = JournalEntry(
            id = "e2",
            title = "  Mi día  ",
            bodyMarkdown = "Hoy fue genial   ",
            mood = Mood.GREAT,
            tags = listOf(Tag("1", "Gratitud"), Tag("2", "gratitud")),
            attachments = emptyList(),
            isFavorite = false,
            isDraft = true,
            createdAtEpochMs = 100L,
            updatedAtEpochMs = 100L,
        )

        val result = useCase(entry)

        assertTrue(result.isSuccess)
        assertFalse(captured.captured.isDraft)
        assertEquals("Mi día", captured.captured.title)
        assertEquals("Hoy fue genial", captured.captured.bodyMarkdown)
        assertEquals(1, captured.captured.tags.size)
        assertEquals(1_700_000_000_000L, captured.captured.updatedAtEpochMs)
    }

    @Test
    fun `FtsQuerySanitizer escapes operators and creates prefix tokens`() {
        assertEquals("hola* mundo*", FtsQuerySanitizer.sanitize("\"hola\" * mundo!"))
        assertEquals("", FtsQuerySanitizer.sanitize("*** \"\""))
    }

    @Test
    fun `DeleteEntryPermanentlyUseCase cleans up associated media files`() = runTest {
        val journalRepo = mockk<JournalRepository>()
        val mediaRepo = mockk<MediaRepository>()
        coEvery { journalRepo.deletePermanently("e1") } returns Try.Success(listOf("media/a.jpg"))
        coEvery { mediaRepo.deleteMediaFiles(listOf("media/a.jpg")) } returns Try.Success(Unit)

        val useCase = DeleteEntryPermanentlyUseCase(journalRepo, mediaRepo)
        val result = useCase("e1")

        assertTrue(result.isSuccess)
        coVerify { mediaRepo.deleteMediaFiles(listOf("media/a.jpg")) }
    }

    @Test
    fun `VerifyPinUseCase locks out after 5 consecutive failures`() = runTest {
        val securityRepo = mockk<SecurityRepository>()
        coEvery { securityRepo.getSecurityConfig() } returns SecurityConfig(
            appLockEnabled = true,
            hasPinConfigured = true,
            failedAttempts = 4,
            lockoutUntilEpochMs = 0L,
        )
        coEvery { securityRepo.verifyPin("0000") } returns Try.Success(false)
        coEvery { securityRepo.updateFailedAttempts(any(), any()) } returns Try.Success(Unit)

        val useCase = VerifyPinUseCase(securityRepo, fixedClock)
        val result = useCase("0000")

        assertTrue(result is Try.Success)
        val verification = (result as Try.Success).value
        assertTrue(verification is PinVerificationResult.LockedOut)
        assertEquals(
            1_700_000_030_000L,
            (verification as PinVerificationResult.LockedOut).lockoutUntilEpochMs,
        )
    }

    @Test
    fun `SetupPinUseCase validates length and match`() = runTest {
        val securityRepo = mockk<SecurityRepository>(relaxed = true)
        val useCase = SetupPinUseCase(securityRepo)

        assertTrue(useCase("12", "12") is Try.Failure)
        assertTrue(useCase("1234", "5678") is Try.Failure)
        assertTrue(useCase("12a4", "12a4") is Try.Failure)
    }
}
