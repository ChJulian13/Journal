package com.chjulian.journal.feature.entries

import app.cash.turbine.test
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.domain.model.CollectionIconKey
import com.chjulian.journal.domain.model.JournalCollection
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.UserPreferences
import com.chjulian.journal.domain.usecase.MoveToTrashUseCase
import com.chjulian.journal.domain.usecase.ObserveCollectionsUseCase
import com.chjulian.journal.domain.usecase.ObserveEntryByIdUseCase
import com.chjulian.journal.domain.usecase.ObserveEntryCollectionIdsUseCase
import com.chjulian.journal.domain.usecase.ObserveUserPreferencesUseCase
import com.chjulian.journal.domain.usecase.SaveEntryUseCase
import com.chjulian.journal.domain.usecase.ToggleEntryCollectionUseCase
import com.chjulian.journal.domain.usecase.ToggleFavoriteUseCase
import com.chjulian.journal.feature.entries.detail.EntryDetailEvent
import com.chjulian.journal.feature.entries.detail.EntryDetailViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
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
class EntryDetailViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var observeEntryByIdUseCase: ObserveEntryByIdUseCase
    private lateinit var observeUserPreferencesUseCase: ObserveUserPreferencesUseCase
    private lateinit var observeCollectionsUseCase: ObserveCollectionsUseCase
    private lateinit var observeEntryCollectionIdsUseCase: ObserveEntryCollectionIdsUseCase
    private lateinit var toggleEntryCollectionUseCase: ToggleEntryCollectionUseCase
    private lateinit var toggleFavoriteUseCase: ToggleFavoriteUseCase
    private lateinit var moveToTrashUseCase: MoveToTrashUseCase
    private lateinit var saveEntryUseCase: SaveEntryUseCase
    private lateinit var entryFlow: MutableStateFlow<JournalEntry?>
    private lateinit var collectionsFlow: MutableStateFlow<List<JournalCollection>>
    private lateinit var entryCollectionIdsFlow: MutableStateFlow<Set<String>>

    private val sampleEntry = JournalEntry(
        id = "entry-1",
        title = "Lista del día",
        bodyMarkdown = "Notas\n- [ ] Tarea",
        mood = null,
        tags = emptyList(),
        attachments = emptyList(),
        isFavorite = false,
        isDraft = false,
        createdAtEpochMs = 1_700_000_000_000L,
        updatedAtEpochMs = 1_700_000_000_000L,
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        entryFlow = MutableStateFlow(sampleEntry)
        collectionsFlow = MutableStateFlow(emptyList())
        entryCollectionIdsFlow = MutableStateFlow(emptySet())
        observeEntryByIdUseCase = mockk()
        observeUserPreferencesUseCase = mockk()
        observeCollectionsUseCase = mockk()
        observeEntryCollectionIdsUseCase = mockk()
        toggleEntryCollectionUseCase = mockk()
        toggleFavoriteUseCase = mockk()
        moveToTrashUseCase = mockk()
        saveEntryUseCase = mockk()

        every { observeEntryByIdUseCase("entry-1") } returns entryFlow
        every { observeUserPreferencesUseCase() } returns flowOf(UserPreferences())
        every { observeCollectionsUseCase() } returns collectionsFlow
        every { observeEntryCollectionIdsUseCase("entry-1") } returns entryCollectionIdsFlow
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): EntryDetailViewModel = EntryDetailViewModel(
        observeEntryByIdUseCase = observeEntryByIdUseCase,
        observeUserPreferencesUseCase = observeUserPreferencesUseCase,
        observeCollectionsUseCase = observeCollectionsUseCase,
        observeEntryCollectionIdsUseCase = observeEntryCollectionIdsUseCase,
        toggleEntryCollectionUseCase = toggleEntryCollectionUseCase,
        toggleFavoriteUseCase = toggleFavoriteUseCase,
        moveToTrashUseCase = moveToTrashUseCase,
        saveEntryUseCase = saveEntryUseCase,
    )

    @Test
    fun `toggleChecklistItem checks and unchecks checklist block via SaveEntryUseCase`() = runTest {
        coEvery { saveEntryUseCase(any()) } returns Try.Success(Unit)

        val viewModel = createViewModel()
        viewModel.loadEntry("entry-1")

        viewModel.uiState.test {
            assertTrue(awaitItem().isLoading)
            advanceUntilIdle()
            assertEquals("Notas\n- [ ] Tarea", awaitItem().entry?.bodyMarkdown)

            viewModel.toggleChecklistItem(blockIndex = 1, checked = true)
            advanceUntilIdle()
            coVerify(exactly = 1) {
                saveEntryUseCase(sampleEntry.copy(bodyMarkdown = "Notas\n- [x] Tarea"))
            }

            val checkedEntry = sampleEntry.copy(bodyMarkdown = "Notas\n- [x] Tarea")
            entryFlow.value = checkedEntry
            advanceUntilIdle()
            assertEquals("Notas\n- [x] Tarea", awaitItem().entry?.bodyMarkdown)

            viewModel.toggleChecklistItem(blockIndex = 1, checked = false)
            advanceUntilIdle()
            coVerify(exactly = 1) {
                saveEntryUseCase(checkedEntry.copy(bodyMarkdown = "Notas\n- [ ] Tarea"))
            }

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `toggleChecklistItem is a no-op when index is out of range or block is not a checklist`() = runTest {
        val viewModel = createViewModel()
        viewModel.loadEntry("entry-1")

        viewModel.uiState.test {
            assertTrue(awaitItem().isLoading)
            advanceUntilIdle()
            awaitItem()

            viewModel.toggleChecklistItem(blockIndex = -1, checked = true)
            viewModel.toggleChecklistItem(blockIndex = 99, checked = true)
            viewModel.toggleChecklistItem(blockIndex = 0, checked = true)
            advanceUntilIdle()

            coVerify(exactly = 0) { saveEntryUseCase(any()) }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `toggleChecklistItem emits ShowError when SaveEntryUseCase fails`() = runTest {
        coEvery { saveEntryUseCase(any()) } returns Try.Failure(
            AppError.Database("Error al guardar los cambios")
        )

        val viewModel = createViewModel()
        viewModel.loadEntry("entry-1")

        viewModel.uiState.test {
            assertTrue(awaitItem().isLoading)
            advanceUntilIdle()
            awaitItem()

            viewModel.events.test {
                viewModel.toggleChecklistItem(blockIndex = 1, checked = true)
                advanceUntilIdle()

                val event = awaitItem()
                assertTrue(event is EntryDetailEvent.ShowError)
                assertEquals(
                    "Error al guardar los cambios",
                    (event as EntryDetailEvent.ShowError).message,
                )
                cancelAndIgnoreRemainingEvents()
            }

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `collections sheet state and toggleCollection delegate to use case`() = runTest {
        val sampleCollection = JournalCollection(
            id = "col-1",
            name = "Viajes",
            iconKey = CollectionIconKey.FLIGHT,
        )
        collectionsFlow.value = listOf(sampleCollection)
        entryCollectionIdsFlow.value = setOf("col-1")
        coEvery { toggleEntryCollectionUseCase("entry-1", "col-1") } returns Try.Success(false)

        val viewModel = createViewModel()
        viewModel.loadEntry("entry-1")

        viewModel.uiState.test {
            assertTrue(awaitItem().isLoading)
            advanceUntilIdle()

            val loaded = awaitItem()
            assertEquals(listOf(sampleCollection), loaded.allCollections)
            assertEquals(setOf("col-1"), loaded.entryCollectionIds)
            assertFalse(loaded.showCollectionsSheet)

            viewModel.openCollectionsSheet()
            advanceUntilIdle()
            assertTrue(awaitItem().showCollectionsSheet)

            viewModel.toggleCollection("col-1")
            advanceUntilIdle()
            coVerify(exactly = 1) { toggleEntryCollectionUseCase("entry-1", "col-1") }

            viewModel.dismissCollectionsSheet()
            advanceUntilIdle()
            assertFalse(awaitItem().showCollectionsSheet)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `toggleCollection emits ShowError when ToggleEntryCollectionUseCase fails`() = runTest {
        coEvery {
            toggleEntryCollectionUseCase("entry-1", "col-1")
        } returns Try.Failure(AppError.Database("No se pudo actualizar la colección"))

        val viewModel = createViewModel()
        viewModel.loadEntry("entry-1")

        viewModel.uiState.test {
            assertTrue(awaitItem().isLoading)
            advanceUntilIdle()
            awaitItem()

            viewModel.events.test {
                viewModel.toggleCollection("col-1")
                advanceUntilIdle()

                val event = awaitItem()
                assertTrue(event is EntryDetailEvent.ShowError)
                assertEquals(
                    "No se pudo actualizar la colección",
                    (event as EntryDetailEvent.ShowError).message,
                )
                cancelAndIgnoreRemainingEvents()
            }

            cancelAndIgnoreRemainingEvents()
        }
    }
}
