package com.chjulian.journal.feature.memories

import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.core.time.IdGenerator
import com.chjulian.journal.domain.model.CollectionIconKey
import com.chjulian.journal.domain.model.JournalCollection
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.MapMemoryPin
import com.chjulian.journal.domain.model.MemoriesOverview
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.domain.model.TimeCapsule
import com.chjulian.journal.domain.usecase.ConvertCapsuleToEntryUseCase
import com.chjulian.journal.domain.usecase.DeleteCollectionUseCase
import com.chjulian.journal.domain.usecase.DeleteTimeCapsuleUseCase
import com.chjulian.journal.domain.usecase.ObserveEntriesInCollectionUseCase
import com.chjulian.journal.domain.usecase.ObserveEntriesUseCase
import com.chjulian.journal.domain.usecase.ObserveMemoriesOverviewUseCase
import com.chjulian.journal.domain.usecase.OpenTimeCapsuleUseCase
import com.chjulian.journal.domain.usecase.SaveCollectionUseCase
import com.chjulian.journal.domain.usecase.SealTimeCapsuleUseCase
import com.chjulian.journal.domain.usecase.ToggleEntryCollectionUseCase
import com.chjulian.journal.resources.R as StringsR
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MemoriesViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val overviewFlow = MutableStateFlow(MemoriesOverview())
    private val entriesFlow = MutableStateFlow<List<JournalEntry>>(emptyList())
    private val collectionEntriesFlow = MutableStateFlow<List<JournalEntry>>(emptyList())

    private val observeMemoriesOverview: ObserveMemoriesOverviewUseCase = mockk()
    private val observeEntriesInCollection: ObserveEntriesInCollectionUseCase = mockk()
    private val observeEntries: ObserveEntriesUseCase = mockk()
    private val saveCollectionUseCase: SaveCollectionUseCase = mockk()
    private val deleteCollectionUseCase: DeleteCollectionUseCase = mockk()
    private val toggleEntryCollectionUseCase: ToggleEntryCollectionUseCase = mockk()
    private val sealTimeCapsuleUseCase: SealTimeCapsuleUseCase = mockk()
    private val openTimeCapsuleUseCase: OpenTimeCapsuleUseCase = mockk()
    private val convertCapsuleToEntryUseCase: ConvertCapsuleToEntryUseCase = mockk()
    private val deleteTimeCapsuleUseCase: DeleteTimeCapsuleUseCase = mockk()

    private var nowMs = 1_700_000_000_000L
    private var nextIdIndex = 1

    private val fakeClock = object : Clock {
        override fun nowEpochMillis(): Long = nowMs
    }

    private val fakeIdGenerator = object : IdGenerator {
        override fun newId(): String = "id-${nextIdIndex++}"
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        nowMs = 1_700_000_000_000L
        nextIdIndex = 1
        every { observeMemoriesOverview() } returns overviewFlow
        every { observeEntries() } returns entriesFlow
        every { observeEntriesInCollection(any()) } returns collectionEntriesFlow
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): MemoriesViewModel = MemoriesViewModel(
        observeMemoriesOverview = observeMemoriesOverview,
        observeEntriesInCollection = observeEntriesInCollection,
        observeEntries = observeEntries,
        saveCollectionUseCase = saveCollectionUseCase,
        deleteCollectionUseCase = deleteCollectionUseCase,
        toggleEntryCollectionUseCase = toggleEntryCollectionUseCase,
        sealTimeCapsuleUseCase = sealTimeCapsuleUseCase,
        openTimeCapsuleUseCase = openTimeCapsuleUseCase,
        convertCapsuleToEntryUseCase = convertCapsuleToEntryUseCase,
        deleteTimeCapsuleUseCase = deleteTimeCapsuleUseCase,
        clock = fakeClock,
        idGenerator = fakeIdGenerator,
    )

    @Test
    fun `switches tabs filters and selects first map pin automatically`() = runTest(testDispatcher) {
        val pin = MapMemoryPin(
            entryId = "e1",
            entryTitle = "Café",
            placeName = "Madrid",
            latitude = 40.4168,
            longitude = -3.7038,
            createdAtEpochMs = nowMs,
            mood = Mood.GOOD,
            thumbnailPath = null,
        )
        overviewFlow.value = MemoriesOverview(mapPins = listOf(pin))

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals("e1", viewModel.uiState.value.selectedMapPinId)

        viewModel.selectTab(MemoriesTab.CAPSULES)
        assertEquals(MemoriesTab.CAPSULES, viewModel.uiState.value.activeTab)

        viewModel.selectGalleryFilter(GalleryMediaFilter.DRAWINGS)
        assertEquals(GalleryMediaFilter.DRAWINGS, viewModel.uiState.value.galleryFilter)

        viewModel.selectMapPin(null)
        assertNull(viewModel.uiState.value.selectedMapPinId)
    }

    @Test
    fun `saveCollection creates new collection and closes editor sheet`() = runTest(testDispatcher) {
        coEvery { saveCollectionUseCase(any()) } returns Try.Success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.openNewCollectionEditor()
        assertTrue(viewModel.uiState.value.showCollectionEditorSheet)

        viewModel.saveCollection(
            name = "Viajes",
            description = "Recuerdos fuera de casa",
            shapeToken = ProfileAvatarShape.SUNNY,
            colorSeedArgb = 0xFF86D1EAL,
            iconKey = CollectionIconKey.FLIGHT,
        )
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showCollectionEditorSheet)
        assertEquals(
            MemoriesStatusMessage.Resource(StringsR.string.memories_status_collection_created),
            viewModel.uiState.value.statusMessage,
        )
        coVerify(exactly = 1) {
            saveCollectionUseCase(
                match {
                    it.id == "id-1" &&
                        it.name == "Viajes" &&
                        it.description == "Recuerdos fuera de casa" &&
                        it.shapeToken == ProfileAvatarShape.SUNNY &&
                        it.iconKey == CollectionIconKey.FLIGHT &&
                        it.colorSeedArgb == 0xFF86D1EAL
                },
            )
        }
    }

    @Test
    fun `saveCollection surfaces validation error without closing editor`() = runTest(testDispatcher) {
        coEvery { saveCollectionUseCase(any()) } returns
            Try.Failure(AppError.Validation("El nombre de la colección es obligatorio."))

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.openNewCollectionEditor()
        viewModel.saveCollection(
            name = "",
            description = "",
            shapeToken = ProfileAvatarShape.COOKIE_9,
            colorSeedArgb = 0xFFB0C6FFL,
            iconKey = CollectionIconKey.BOOK,
        )
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.showCollectionEditorSheet)
        assertEquals(
            MemoriesStatusMessage.Text("El nombre de la colección es obligatorio."),
            viewModel.uiState.value.statusMessage,
        )
    }

    @Test
    fun `deleteCollection clears selected collection and editor state`() = runTest(testDispatcher) {
        val collection = JournalCollection(id = "col-1", name = "Ideas", iconKey = CollectionIconKey.LIGHTBULB)
        coEvery { deleteCollectionUseCase("col-1") } returns Try.Success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.openCollectionDetail(collection)
        viewModel.openEditCollectionEditor(collection)
        advanceUntilIdle()

        viewModel.deleteCollection("col-1")
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.selectedCollection)
        assertFalse(viewModel.uiState.value.showCollectionEditorSheet)
        assertEquals(
            MemoriesStatusMessage.Resource(StringsR.string.memories_status_collection_deleted),
            viewModel.uiState.value.statusMessage,
        )
        coVerify(exactly = 1) { deleteCollectionUseCase("col-1") }
    }

    @Test
    fun `toggleEntryInSelectedCollection delegates to use case`() = runTest(testDispatcher) {
        val collection = JournalCollection(id = "col-1", name = "Favoritos")
        coEvery { toggleEntryCollectionUseCase("entry-9", "col-1") } returns Try.Success(true)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.openCollectionDetail(collection)
        viewModel.toggleEntryInSelectedCollection("entry-9")
        advanceUntilIdle()

        coVerify(exactly = 1) { toggleEntryCollectionUseCase("entry-9", "col-1") }
    }

    @Test
    fun `sealCapsule closes sheet on success`() = runTest(testDispatcher) {
        val unlockAt = nowMs + 86_400_000L * 7
        coEvery { sealTimeCapsuleUseCase(any()) } returns Try.Success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.openSealCapsuleSheet()
        assertTrue(viewModel.uiState.value.showSealCapsuleSheet)

        viewModel.sealCapsule(
            title = "Para mí",
            body = "Espero que estés bien.",
            mood = Mood.GREAT,
            unlockAtEpochMs = unlockAt,
        )
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showSealCapsuleSheet)
        assertEquals(
            MemoriesStatusMessage.Resource(StringsR.string.memories_status_capsule_sealed),
            viewModel.uiState.value.statusMessage,
        )
        coVerify(exactly = 1) {
            sealTimeCapsuleUseCase(
                match {
                    it.id == "id-1" &&
                        it.title == "Para mí" &&
                        it.bodyMarkdown == "Espero que estés bien." &&
                        it.mood == Mood.GREAT &&
                        it.unlockAtEpochMs == unlockAt
                },
            )
        }
    }

    @Test
    fun `openCapsule populates dialog when unlocked and reports error when sealed`() = runTest(testDispatcher) {
        val unlockedCapsule = TimeCapsule(
            id = "cap-open",
            title = "Carta pasada",
            bodyMarkdown = "Recuerda respirar.",
            createdAtEpochMs = nowMs - 10_000L,
            unlockAtEpochMs = nowMs - 1_000L,
            openedAtEpochMs = nowMs,
        )
        coEvery { openTimeCapsuleUseCase("cap-sealed") } returns
            Try.Failure(AppError.Validation("Esta cápsula sigue sellada hasta su fecha de apertura."))
        coEvery { openTimeCapsuleUseCase("cap-open") } returns Try.Success(unlockedCapsule)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.openCapsule("cap-sealed")
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.openedCapsule)
        assertEquals(
            MemoriesStatusMessage.Text("Esta cápsula sigue sellada hasta su fecha de apertura."),
            viewModel.uiState.value.statusMessage,
        )

        viewModel.clearStatusMessage()
        assertNull(viewModel.uiState.value.statusMessage)

        viewModel.openCapsule("cap-open")
        advanceUntilIdle()

        assertEquals(unlockedCapsule, viewModel.uiState.value.openedCapsule)
        viewModel.dismissOpenedCapsule()
        assertNull(viewModel.uiState.value.openedCapsule)
    }

    @Test
    fun `convertCapsuleToEntry invokes callback and closes dialog on success`() = runTest(testDispatcher) {
        val openedCapsule = TimeCapsule(
            id = "cap-1",
            title = "Mi carta",
            bodyMarkdown = "Texto de prueba",
            createdAtEpochMs = nowMs - 10_000L,
            unlockAtEpochMs = nowMs - 1_000L,
            openedAtEpochMs = nowMs,
        )
        coEvery { openTimeCapsuleUseCase("cap-1") } returns Try.Success(openedCapsule)
        coEvery { convertCapsuleToEntryUseCase("cap-1") } returns Try.Success("entry-new-1")

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.openCapsule("cap-1")
        advanceUntilIdle()

        var createdEntryId: String? = null
        viewModel.convertCapsuleToEntry("cap-1") { createdEntryId = it }
        advanceUntilIdle()

        assertEquals("entry-new-1", createdEntryId)
        assertNull(viewModel.uiState.value.openedCapsule)
        assertEquals(
            MemoriesStatusMessage.Resource(StringsR.string.memories_status_capsule_converted),
            viewModel.uiState.value.statusMessage,
        )
        coVerify(exactly = 1) { convertCapsuleToEntryUseCase("cap-1") }
    }

    @Test
    fun `deleteCapsule clears opened capsule if matching`() = runTest(testDispatcher) {
        val openedCapsule = TimeCapsule(
            id = "cap-del",
            title = "Borrar",
            bodyMarkdown = "Contenido",
            createdAtEpochMs = nowMs - 10_000L,
            unlockAtEpochMs = nowMs - 1_000L,
            openedAtEpochMs = nowMs,
        )
        coEvery { openTimeCapsuleUseCase("cap-del") } returns Try.Success(openedCapsule)
        coEvery { deleteTimeCapsuleUseCase("cap-del") } returns Try.Success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.openCapsule("cap-del")
        advanceUntilIdle()
        assertEquals(openedCapsule, viewModel.uiState.value.openedCapsule)

        viewModel.deleteCapsule("cap-del")
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.openedCapsule)
        assertEquals(
            MemoriesStatusMessage.Resource(StringsR.string.memories_status_capsule_deleted),
            viewModel.uiState.value.statusMessage,
        )
        coVerify(exactly = 1) { deleteTimeCapsuleUseCase("cap-del") }
    }
}
