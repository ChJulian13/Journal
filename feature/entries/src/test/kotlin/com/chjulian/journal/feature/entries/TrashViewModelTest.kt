package com.chjulian.journal.feature.entries

import app.cash.turbine.test
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.usecase.DeleteEntryPermanentlyUseCase
import com.chjulian.journal.domain.usecase.ObserveTrashEntriesUseCase
import com.chjulian.journal.domain.usecase.PurgeExpiredTrashUseCase
import com.chjulian.journal.domain.usecase.RestoreEntryUseCase
import com.chjulian.journal.feature.entries.trash.TrashEvent
import com.chjulian.journal.feature.entries.trash.TrashViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TrashViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val nowEpochMs = 1_700_000_000_000L
    private val fixedClock = object : Clock {
        override fun nowEpochMillis(): Long = nowEpochMs
    }

    private lateinit var observeTrashEntriesUseCase: ObserveTrashEntriesUseCase
    private lateinit var restoreEntryUseCase: RestoreEntryUseCase
    private lateinit var deleteEntryPermanentlyUseCase: DeleteEntryPermanentlyUseCase

    private val trashedEntry = JournalEntry(
        id = "trash-1",
        title = "Nota antigua",
        bodyMarkdown = "Recuerdo guardado hace días.",
        mood = Mood.NEUTRAL,
        tags = emptyList(),
        attachments = emptyList(),
        isFavorite = false,
        isDraft = false,
        createdAtEpochMs = nowEpochMs - 10 * PurgeExpiredTrashUseCase.MILLIS_PER_DAY,
        updatedAtEpochMs = nowEpochMs - 5 * PurgeExpiredTrashUseCase.MILLIS_PER_DAY,
        deletedAtEpochMs = nowEpochMs - 5 * PurgeExpiredTrashUseCase.MILLIS_PER_DAY,
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        observeTrashEntriesUseCase = mockk()
        restoreEntryUseCase = mockk()
        deleteEntryPermanentlyUseCase = mockk()
        every { observeTrashEntriesUseCase() } returns flowOf(listOf(trashedEntry))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): TrashViewModel = TrashViewModel(
        observeTrashEntriesUseCase = observeTrashEntriesUseCase,
        restoreEntryUseCase = restoreEntryUseCase,
        deleteEntryPermanentlyUseCase = deleteEntryPermanentlyUseCase,
        clock = fixedClock,
    )

    @Test
    fun `uiState maps trashed entries with remaining retention days`() = runTest {
        val viewModel = createViewModel()

        viewModel.uiState.test {
            assertTrue(awaitItem().isLoading)

            advanceUntilIdle()
            val state = awaitItem()
            assertFalse(state.isLoading)
            assertEquals(1, state.items.size)
            assertEquals("trash-1", state.items.first().entry.id)
            assertEquals(25, state.items.first().remainingDays)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `restore delegates to RestoreEntryUseCase and emits confirmation message`() = runTest {
        coEvery { restoreEntryUseCase("trash-1") } returns Try.Success(Unit)

        val viewModel = createViewModel()
        viewModel.events.test {
            viewModel.restore("trash-1")
            advanceUntilIdle()

            coVerify(exactly = 1) { restoreEntryUseCase("trash-1") }
            val event = awaitItem()
            assertTrue(event is TrashEvent.ShowMessage)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `deletePermanently delegates to DeleteEntryPermanentlyUseCase and emits confirmation message`() =
        runTest {
            coEvery { deleteEntryPermanentlyUseCase("trash-1") } returns Try.Success(Unit)

            val viewModel = createViewModel()
            viewModel.events.test {
                viewModel.deletePermanently("trash-1")
                advanceUntilIdle()

                coVerify(exactly = 1) { deleteEntryPermanentlyUseCase("trash-1") }
                val event = awaitItem()
                assertTrue(event is TrashEvent.ShowMessage)

                cancelAndIgnoreRemainingEvents()
            }
        }
}
