package com.chjulian.journal.domain.usecase

import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.core.time.IdGenerator
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.model.TimeCapsule
import com.chjulian.journal.domain.repository.JournalRepository
import com.chjulian.journal.domain.repository.TimeCapsuleRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TimeCapsuleUseCasesTest {

    private val timeCapsuleRepository: TimeCapsuleRepository = mockk()
    private val journalRepository: JournalRepository = mockk()
    private val clock: Clock = mockk()
    private val idGenerator: IdGenerator = mockk()

    private val nowMs = 1_750_000_000_000L

    @Before
    fun setUp() {
        every { clock.nowEpochMillis() } returns nowMs
        every { idGenerator.newId() } returns "entry-from-capsule"
    }

    @Test
    fun `seal rejects past unlock date and blank body`() = runTest {
        val useCase = SealTimeCapsuleUseCase(timeCapsuleRepository, clock)

        val pastResult = useCase(
            TimeCapsule(
                id = "c1",
                title = "Hola yo",
                bodyMarkdown = "Mensaje",
                createdAtEpochMs = nowMs,
                unlockAtEpochMs = nowMs - 1_000L,
            ),
        )
        assertTrue(pastResult is Try.Failure)

        val blankBodyResult = useCase(
            TimeCapsule(
                id = "c2",
                title = "Hola yo",
                bodyMarkdown = "   ",
                createdAtEpochMs = nowMs,
                unlockAtEpochMs = nowMs + 60_000L,
            ),
        )
        assertTrue(blankBodyResult is Try.Failure)
    }

    @Test
    fun `open blocks sealed capsule and marks unlocked capsule as opened`() = runTest {
        val sealedCapsule = TimeCapsule(
            id = "c1",
            title = "Sellada",
            bodyMarkdown = "Secreto",
            createdAtEpochMs = nowMs - 10_000L,
            unlockAtEpochMs = nowMs + 60_000L,
        )
        coEvery { timeCapsuleRepository.getCapsuleById("c1") } returns Try.Success(sealedCapsule)

        val openUseCase = OpenTimeCapsuleUseCase(timeCapsuleRepository, clock)
        assertTrue(openUseCase("c1") is Try.Failure)

        val readyCapsule = sealedCapsule.copy(id = "c2", unlockAtEpochMs = nowMs - 1_000L)
        coEvery { timeCapsuleRepository.getCapsuleById("c2") } returns Try.Success(readyCapsule)
        coEvery { timeCapsuleRepository.markCapsuleOpened("c2", nowMs) } returns Try.Success(Unit)

        val opened = openUseCase("c2")
        assertTrue(opened is Try.Success)
        assertEquals(nowMs, (opened as Try.Success).value.openedAtEpochMs)
        coVerify(exactly = 1) { timeCapsuleRepository.markCapsuleOpened("c2", nowMs) }
    }

    @Test
    fun `convert creates published journal entry and links convertedEntryId`() = runTest {
        val capsule = TimeCapsule(
            id = "c3",
            title = "Carta del pasado",
            bodyMarkdown = "Espero que sigas bien",
            mood = Mood.GREAT,
            createdAtEpochMs = nowMs - 100_000L,
            unlockAtEpochMs = nowMs - 1_000L,
        )
        coEvery { timeCapsuleRepository.getCapsuleById("c3") } returns Try.Success(capsule)
        coEvery { journalRepository.saveEntry(any()) } returns Try.Success(Unit)
        coEvery { timeCapsuleRepository.markCapsuleOpened("c3", nowMs) } returns Try.Success(Unit)
        coEvery { timeCapsuleRepository.markCapsuleConverted("c3", "entry-from-capsule") } returns Try.Success(Unit)

        val useCase = ConvertCapsuleToEntryUseCase(
            timeCapsuleRepository = timeCapsuleRepository,
            journalRepository = journalRepository,
            clock = clock,
            idGenerator = idGenerator,
        )
        val result = useCase("c3")

        assertEquals(Try.Success("entry-from-capsule"), result)
        coVerify(exactly = 1) {
            journalRepository.saveEntry(
                match {
                    it.id == "entry-from-capsule" &&
                        it.title == "Carta del pasado" &&
                        it.mood == Mood.GREAT &&
                        !it.isDraft
                },
            )
        }
        coVerify(exactly = 1) { timeCapsuleRepository.markCapsuleConverted("c3", "entry-from-capsule") }
    }
}
