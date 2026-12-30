package com.chjulian.journal.feature.entries

import app.cash.turbine.test
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.domain.model.EntriesLayoutMode
import com.chjulian.journal.domain.model.EntryFilter
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.model.OnThisDayMemory
import com.chjulian.journal.domain.model.Tag
import com.chjulian.journal.domain.model.UserPreferences
import com.chjulian.journal.domain.model.UserProfile
import com.chjulian.journal.domain.usecase.MoveToTrashUseCase
import com.chjulian.journal.domain.usecase.ObserveOnThisDayMemoriesUseCase
import com.chjulian.journal.domain.usecase.ObserveTagsUseCase
import com.chjulian.journal.domain.usecase.ObserveUserPreferencesUseCase
import com.chjulian.journal.domain.usecase.ObserveUserProfileUseCase
import com.chjulian.journal.domain.usecase.RestoreEntryUseCase
import com.chjulian.journal.domain.usecase.SearchEntriesUseCase
import com.chjulian.journal.domain.usecase.ToggleFavoriteUseCase
import com.chjulian.journal.feature.entries.list.EntriesEvent
import com.chjulian.journal.feature.entries.list.EntriesViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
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
class EntriesViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var searchEntriesUseCase: SearchEntriesUseCase
    private lateinit var observeTagsUseCase: ObserveTagsUseCase
    private lateinit var observeUserPreferencesUseCase: ObserveUserPreferencesUseCase
    private lateinit var observeOnThisDayMemoriesUseCase: ObserveOnThisDayMemoriesUseCase
    private lateinit var observeUserProfileUseCase: ObserveUserProfileUseCase
    private lateinit var toggleFavoriteUseCase: ToggleFavoriteUseCase
    private lateinit var moveToTrashUseCase: MoveToTrashUseCase
    private lateinit var restoreEntryUseCase: RestoreEntryUseCase

    private val sampleEntry = JournalEntry(
        id = "entry-1",
        title = "Un gran paseo",
        bodyMarkdown = "Caminé por el parque al atardecer.",
        mood = Mood.GREAT,
        tags = listOf(Tag(id = "t1", name = "Naturaleza")),
        attachments = emptyList(),
        isFavorite = false,
        isDraft = false,
        createdAtEpochMs = 1_700_000_000_000L,
        updatedAtEpochMs = 1_700_000_000_000L,
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        searchEntriesUseCase = mockk()
        observeTagsUseCase = mockk()
        observeUserPreferencesUseCase = mockk()
        observeOnThisDayMemoriesUseCase = mockk()
        observeUserProfileUseCase = mockk()
        toggleFavoriteUseCase = mockk()
        moveToTrashUseCase = mockk()
        restoreEntryUseCase = mockk()

        every { searchEntriesUseCase(any()) } returns flowOf(listOf(sampleEntry))
        every { observeTagsUseCase() } returns flowOf(listOf(Tag(id = "t1", name = "Naturaleza")))
        every { observeUserPreferencesUseCase() } returns flowOf(UserPreferences())
        every { observeOnThisDayMemoriesUseCase() } returns flowOf(emptyList())
        every { observeUserProfileUseCase() } returns MutableStateFlow(UserProfile())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): EntriesViewModel = EntriesViewModel(
        searchEntriesUseCase = searchEntriesUseCase,
        observeTagsUseCase = observeTagsUseCase,
        observeUserPreferencesUseCase = observeUserPreferencesUseCase,
        observeOnThisDayMemoriesUseCase = observeOnThisDayMemoriesUseCase,
        observeUserProfileUseCase = observeUserProfileUseCase,
        toggleFavoriteUseCase = toggleFavoriteUseCase,
        moveToTrashUseCase = moveToTrashUseCase,
        restoreEntryUseCase = restoreEntryUseCase,
    )

    @Test
    fun `updating filters triggers immediate non-query search and debounced query search`() = runTest {
        val viewModel = createViewModel()

        viewModel.uiState.test {
            // Initial loading state
            assertTrue(awaitItem().isLoading)

            advanceUntilIdle()
            val loaded = awaitItem()
            assertFalse(loaded.isLoading)
            assertEquals(1, loaded.entries.size)

            // Non-text filter updates immediately
            viewModel.toggleFavoritesOnly()
            advanceUntilIdle()
            val favState = awaitItem()
            assertTrue(favState.filter.favoritesOnly)
            verify {
                searchEntriesUseCase(match { it.favoritesOnly && it.query.isEmpty() })
            }

            // Text query debounces by 200ms
            viewModel.updateQuery("parque")
            val typedState = awaitItem()
            assertEquals("parque", typedState.filter.query)
            verify(exactly = 0) {
                searchEntriesUseCase(match { it.query == "parque" })
            }

            advanceTimeBy(EntriesViewModel.SEARCH_DEBOUNCE_MS)
            advanceUntilIdle()
            verify(exactly = 1) {
                searchEntriesUseCase(EntryFilter(query = "parque", favoritesOnly = true))
            }

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `moveToTrash emits ShowUndoTrash event and undoTrash calls RestoreEntryUseCase`() = runTest {
        coEvery { moveToTrashUseCase("entry-1") } returns Try.Success(Unit)
        coEvery { restoreEntryUseCase("entry-1") } returns Try.Success(Unit)

        val viewModel = createViewModel()
        viewModel.selectEntry("entry-1")

        viewModel.events.test {
            viewModel.moveToTrash("entry-1")
            advanceUntilIdle()

            val event = awaitItem()
            assertTrue(event is EntriesEvent.ShowUndoTrash)
            assertEquals("entry-1", (event as EntriesEvent.ShowUndoTrash).entryId)
            coVerify(exactly = 1) { moveToTrashUseCase("entry-1") }

            viewModel.undoTrash("entry-1")
            advanceUntilIdle()
            coVerify(exactly = 1) { restoreEntryUseCase("entry-1") }

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `toggleFavorite delegates negated flag to ToggleFavoriteUseCase`() = runTest {
        coEvery { toggleFavoriteUseCase("entry-1", true) } returns Try.Success(Unit)
        coEvery { toggleFavoriteUseCase("entry-1", false) } returns Try.Success(Unit)

        val viewModel = createViewModel()
        viewModel.toggleFavorite(entryId = "entry-1", currentlyFavorite = false)
        viewModel.toggleFavorite(entryId = "entry-1", currentlyFavorite = true)
        advanceUntilIdle()

        coVerify(exactly = 1) { toggleFavoriteUseCase("entry-1", true) }
        coVerify(exactly = 1) { toggleFavoriteUseCase("entry-1", false) }
    }

    @Test
    fun `filterByEpochDay and clearDayFilter update filter state and trigger search`() = runTest {
        val targetEpochDay = 20_100L
        val viewModel = createViewModel()

        viewModel.uiState.test {
            assertTrue(awaitItem().isLoading)
            advanceUntilIdle()
            awaitItem()

            viewModel.filterByEpochDay(targetEpochDay)
            advanceUntilIdle()
            val filtered = awaitItem()
            assertEquals(targetEpochDay, filtered.filter.exactEpochDay)
            assertTrue(filtered.filter.hasActiveFilters)
            verify {
                searchEntriesUseCase(match { it.exactEpochDay == targetEpochDay })
            }

            viewModel.clearDayFilter()
            advanceUntilIdle()
            val cleared = awaitItem()
            assertEquals(null, cleared.filter.exactEpochDay)
            assertFalse(cleared.filter.hasActiveFilters)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `uiState exposes onThisDayMemories from use case`() = runTest {
        val memory = OnThisDayMemory(entry = sampleEntry, label = "Hace 1 año")
        every { observeOnThisDayMemoriesUseCase() } returns flowOf(listOf(memory))

        val viewModel = createViewModel()

        viewModel.uiState.test {
            assertTrue(awaitItem().isLoading)
            advanceUntilIdle()
            val loaded = awaitItem()
            assertEquals(listOf(memory), loaded.onThisDayMemories)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `toggleDraftsOnly updates filter and triggers search with draftsOnly`() = runTest {
        val viewModel = createViewModel()

        viewModel.uiState.test {
            assertTrue(awaitItem().isLoading)
            advanceUntilIdle()
            val initial = awaitItem()
            assertFalse(initial.filter.draftsOnly)

            viewModel.toggleDraftsOnly()
            advanceUntilIdle()
            val draftsState = awaitItem()
            assertTrue(draftsState.filter.draftsOnly)
            assertTrue(draftsState.filter.hasActiveFilters)
            verify {
                searchEntriesUseCase(match { it.draftsOnly })
            }

            viewModel.toggleDraftsOnly()
            advanceUntilIdle()
            val clearedState = awaitItem()
            assertFalse(clearedState.filter.draftsOnly)
            assertFalse(clearedState.filter.hasActiveFilters)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `applyQuickFilter replaces current filter with requested flags`() = runTest {
        val viewModel = createViewModel()

        viewModel.uiState.test {
            assertTrue(awaitItem().isLoading)
            advanceUntilIdle()
            awaitItem()

            viewModel.applyQuickFilter(favoritesOnly = true, draftsOnly = false)
            advanceUntilIdle()
            val favOnly = awaitItem()
            assertTrue(favOnly.filter.favoritesOnly)
            assertFalse(favOnly.filter.draftsOnly)

            viewModel.applyQuickFilter(favoritesOnly = false, draftsOnly = true)
            advanceUntilIdle()
            val draftsOnly = awaitItem()
            assertFalse(draftsOnly.filter.favoritesOnly)
            assertTrue(draftsOnly.filter.draftsOnly)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `entriesLayoutMode reflects updates from user preferences flow`() = runTest {
        val prefsFlow = MutableStateFlow(UserPreferences(entriesLayoutMode = EntriesLayoutMode.CARDS))
        every { observeUserPreferencesUseCase() } returns prefsFlow

        val viewModel = createViewModel()

        viewModel.uiState.test {
            assertTrue(awaitItem().isLoading)
            advanceUntilIdle()
            assertEquals(EntriesLayoutMode.CARDS, awaitItem().entriesLayoutMode)

            prefsFlow.value = UserPreferences(entriesLayoutMode = EntriesLayoutMode.LIST)
            advanceUntilIdle()
            assertEquals(EntriesLayoutMode.LIST, awaitItem().entriesLayoutMode)

            prefsFlow.value = UserPreferences(entriesLayoutMode = EntriesLayoutMode.MASONRY)
            advanceUntilIdle()
            assertEquals(EntriesLayoutMode.MASONRY, awaitItem().entriesLayoutMode)

            cancelAndIgnoreRemainingEvents()
        }
    }
}
