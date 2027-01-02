package com.chjulian.journal.feature.editor

import app.cash.turbine.test
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.richtext.InlineSpan
import com.chjulian.journal.core.richtext.InlineStyle
import com.chjulian.journal.core.richtext.RichBlockType
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.core.time.IdGenerator
import com.chjulian.journal.domain.model.EntryColorTheme
import com.chjulian.journal.domain.model.EntryFontStyle
import com.chjulian.journal.domain.model.EntryLayoutStyle
import com.chjulian.journal.domain.model.EntryStyle
import com.chjulian.journal.domain.model.HealthConnectAvailability
import com.chjulian.journal.domain.model.HealthSnapshot
import com.chjulian.journal.domain.model.HealthSource
import com.chjulian.journal.domain.model.InkDrawing
import com.chjulian.journal.domain.model.JournalCollection
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.LocationSnapshot
import com.chjulian.journal.domain.model.MediaAttachment
import com.chjulian.journal.domain.model.MediaType
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.model.MusicProvider
import com.chjulian.journal.domain.model.PromptCategory
import com.chjulian.journal.domain.model.ResolvedSongDraft
import com.chjulian.journal.domain.model.SongReference
import com.chjulian.journal.domain.model.SongSearchCandidate
import com.chjulian.journal.domain.model.Tag
import com.chjulian.journal.domain.model.UserPreferences
import com.chjulian.journal.domain.model.WritingPrompt
import com.chjulian.journal.domain.usecase.AttachSongToEntryUseCase
import com.chjulian.journal.domain.usecase.CheckHealthAvailabilityUseCase
import com.chjulian.journal.domain.usecase.DiscardDraftUseCase
import com.chjulian.journal.domain.usecase.FetchDailyHealthSnapshotUseCase
import com.chjulian.journal.domain.usecase.FetchSongPreviewThumbnailUseCase
import com.chjulian.journal.domain.usecase.GetCurrentLocationUseCase
import com.chjulian.journal.domain.usecase.GetEntryByIdUseCase
import com.chjulian.journal.domain.usecase.GetReflectionPromptsUseCase
import com.chjulian.journal.domain.usecase.ImportCapturedPhotoUseCase
import com.chjulian.journal.domain.usecase.ImportMediaUseCase
import com.chjulian.journal.domain.usecase.ObserveCollectionsUseCase
import com.chjulian.journal.domain.usecase.ObserveEntryCollectionIdsUseCase
import com.chjulian.journal.domain.usecase.ObserveTagsUseCase
import com.chjulian.journal.domain.usecase.ObserveUserPreferencesUseCase
import com.chjulian.journal.domain.usecase.RegisterRecordedAudioUseCase
import com.chjulian.journal.domain.usecase.ResolveSongLinkUseCase
import com.chjulian.journal.domain.usecase.SaveDraftUseCase
import com.chjulian.journal.domain.usecase.SaveEntryUseCase
import com.chjulian.journal.domain.usecase.SearchSongsUseCase
import com.chjulian.journal.domain.usecase.SetPreferredMusicProviderUseCase
import com.chjulian.journal.domain.usecase.ToggleEntryCollectionUseCase
import com.chjulian.journal.feature.editor.navigation.EditorQuickStartAction
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EditorViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val getEntryByIdUseCase: GetEntryByIdUseCase = mockk()
    private val observeTagsUseCase: ObserveTagsUseCase = mockk()
    private val observeCollectionsUseCase: ObserveCollectionsUseCase = mockk()
    private val observeEntryCollectionIdsUseCase: ObserveEntryCollectionIdsUseCase = mockk()
    private val toggleEntryCollectionUseCase: ToggleEntryCollectionUseCase = mockk()
    private val saveEntryUseCase: SaveEntryUseCase = mockk()
    private val saveDraftUseCase: SaveDraftUseCase = mockk()
    private val discardDraftUseCase: DiscardDraftUseCase = mockk()
    private val importMediaUseCase: ImportMediaUseCase = mockk()
    private val getCurrentLocationUseCase: GetCurrentLocationUseCase = mockk(relaxed = true)
    private val checkHealthAvailabilityUseCase: CheckHealthAvailabilityUseCase = mockk(relaxed = true)
    private val fetchDailyHealthSnapshotUseCase: FetchDailyHealthSnapshotUseCase = mockk(relaxed = true)
    private val registerRecordedAudioUseCase: RegisterRecordedAudioUseCase = mockk(relaxed = true)
    private val importCapturedPhotoUseCase: ImportCapturedPhotoUseCase = mockk(relaxed = true)
    private val getReflectionPromptsUseCase: GetReflectionPromptsUseCase = mockk(relaxed = true)
    private val observeUserPreferencesUseCase: ObserveUserPreferencesUseCase = mockk()
    private val searchSongsUseCase: SearchSongsUseCase = mockk(relaxed = true)
    private val resolveSongLinkUseCase: ResolveSongLinkUseCase = mockk(relaxed = true)
    private val attachSongToEntryUseCase: AttachSongToEntryUseCase = mockk(relaxed = true)
    private val fetchSongPreviewThumbnailUseCase: FetchSongPreviewThumbnailUseCase = mockk(relaxed = true)
    private val setPreferredMusicProviderUseCase: SetPreferredMusicProviderUseCase = mockk(relaxed = true)
    private val clock: Clock = mockk()
    private val idGenerator: IdGenerator = mockk()

    private val availableTagsFlow = MutableStateFlow<List<Tag>>(emptyList())
    private val availableCollectionsFlow = MutableStateFlow<List<JournalCollection>>(emptyList())
    private val entryCollectionIdsFlow = MutableStateFlow<Set<String>>(emptySet())
    private val preferencesFlow = MutableStateFlow(UserPreferences())
    private var idCounter = 0

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        idCounter = 0
        every { clock.nowEpochMillis() } returns 1_700_000_000_000L
        every { idGenerator.newId() } answers { "id-${++idCounter}" }
        every { observeTagsUseCase() } returns availableTagsFlow
        every { observeCollectionsUseCase() } returns availableCollectionsFlow
        every { observeEntryCollectionIdsUseCase(any()) } returns entryCollectionIdsFlow
        coEvery { toggleEntryCollectionUseCase(any(), any()) } returns Try.Success(true)
        every { observeUserPreferencesUseCase() } returns preferencesFlow
        coEvery { saveDraftUseCase(any()) } returns Try.Success(Unit)
        coEvery { discardDraftUseCase(any()) } returns Try.Success(Unit)
        coEvery { checkHealthAvailabilityUseCase() } returns HealthConnectAvailability.AVAILABLE
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): EditorViewModel = EditorViewModel(
        getEntryByIdUseCase = getEntryByIdUseCase,
        observeTagsUseCase = observeTagsUseCase,
        observeCollectionsUseCase = observeCollectionsUseCase,
        observeEntryCollectionIdsUseCase = observeEntryCollectionIdsUseCase,
        toggleEntryCollectionUseCase = toggleEntryCollectionUseCase,
        saveEntryUseCase = saveEntryUseCase,
        saveDraftUseCase = saveDraftUseCase,
        discardDraftUseCase = discardDraftUseCase,
        importMediaUseCase = importMediaUseCase,
        getCurrentLocationUseCase = getCurrentLocationUseCase,
        checkHealthAvailabilityUseCase = checkHealthAvailabilityUseCase,
        fetchDailyHealthSnapshotUseCase = fetchDailyHealthSnapshotUseCase,
        registerRecordedAudioUseCase = registerRecordedAudioUseCase,
        importCapturedPhotoUseCase = importCapturedPhotoUseCase,
        getReflectionPromptsUseCase = getReflectionPromptsUseCase,
        observeUserPreferencesUseCase = observeUserPreferencesUseCase,
        searchSongsUseCase = searchSongsUseCase,
        resolveSongLinkUseCase = resolveSongLinkUseCase,
        attachSongToEntryUseCase = attachSongToEntryUseCase,
        fetchSongPreviewThumbnailUseCase = fetchSongPreviewThumbnailUseCase,
        setPreferredMusicProviderUseCase = setPreferredMusicProviderUseCase,
        clock = clock,
        idGenerator = idGenerator,
    )

    @Test
    fun `save emits validation error when entry is empty`() = runTest(testDispatcher) {
        val errorMessage = "Agrega texto, un estado de ánimo o un archivo antes de guardar."
        coEvery { saveEntryUseCase(any()) } returns Try.Failure(AppError.Validation(errorMessage))

        val viewModel = createViewModel()
        viewModel.save()
        runCurrent()

        assertEquals(errorMessage, viewModel.uiState.value.errorMessage)
        assertFalse(viewModel.uiState.value.savedSuccessfully)
        assertFalse(viewModel.uiState.value.isSaving)
    }

    @Test
    fun `save persists valid entry and marks savedSuccessfully`() = runTest(testDispatcher) {
        coEvery { saveEntryUseCase(any()) } returns Try.Success(Unit)

        val viewModel = createViewModel()
        viewModel.updateTitle("Un gran día")
        viewModel.updateBody("Hoy salí a caminar y respiré aire fresco.")
        viewModel.toggleMood(Mood.GREAT.level)
        viewModel.save()
        runCurrent()

        val state = viewModel.uiState.value
        assertTrue(state.savedSuccessfully)
        assertFalse(state.hasUnsavedChanges)
        assertFalse(state.isDraftSavedIndicator)
        coVerify(exactly = 1) {
            saveEntryUseCase(
                match {
                    it.title == "Un gran día" &&
                        it.bodyMarkdown == "Hoy salí a caminar y respiré aire fresco." &&
                        it.mood == Mood.GREAT &&
                        !it.isDraft
                },
            )
        }
    }

    @Test
    fun `addTag normalizes deduplicates and removeTag removes case insensitively`() = runTest(testDispatcher) {
        val existing = Tag(id = "tag-existing", name = "Gratitud")
        availableTagsFlow.value = listOf(existing)

        val viewModel = createViewModel()
        runCurrent()

        viewModel.addTag("  #gratitud  ")
        viewModel.addTag("GRATITUD")
        viewModel.addTag("#viajes")
        viewModel.addTag("   ")

        val afterAdd = viewModel.uiState.value.tags
        assertEquals(2, afterAdd.size)
        assertEquals("tag-existing", afterAdd[0].id)
        assertEquals("Gratitud", afterAdd[0].name)
        assertEquals("viajes", afterAdd[1].name)

        viewModel.removeTag("VIAJES")
        val afterRemove = viewModel.uiState.value.tags
        assertEquals(1, afterRemove.size)
        assertEquals("Gratitud", afterRemove[0].name)
    }

    @Test
    fun `autoSave debounces draft persistence for 3 seconds`() = runTest(testDispatcher) {
        val viewModel = createViewModel()

        viewModel.updateBody("Hola")
        advanceTimeBy(1_500L)
        runCurrent()
        coVerify(exactly = 0) { saveDraftUseCase(any()) }

        viewModel.updateBody("Hola diario")
        advanceTimeBy(2_999L)
        runCurrent()
        coVerify(exactly = 0) { saveDraftUseCase(any()) }

        advanceTimeBy(1L)
        runCurrent()
        coVerify(exactly = 1) {
            saveDraftUseCase(
                match { it.bodyMarkdown == "Hola diario" && it.isDraft },
            )
        }
        assertTrue(viewModel.uiState.value.isDraftSavedIndicator)
    }

    @Test
    fun `saveDraftImmediately persists pending draft without waiting for debounce`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        viewModel.updateBody("Nota rápida antes de pausar")
        viewModel.saveDraftImmediately()
        runCurrent()

        coVerify(exactly = 1) {
            saveDraftUseCase(
                match { it.bodyMarkdown == "Nota rápida antes de pausar" && it.isDraft },
            )
        }
        assertTrue(viewModel.uiState.value.isDraftSavedIndicator)
    }

    @Test
    fun `discardAndExit deletes new draft and emits Exit event`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        viewModel.updateTitle("Borrador temporal")

        viewModel.events.test {
            viewModel.discardAndExit()
            runCurrent()

            assertEquals(EditorEvent.Exit, awaitItem())
        }
        coVerify(exactly = 1) { discardDraftUseCase(viewModel.uiState.value.entryId) }
    }

    @Test
    fun `initialize with entryId loads existing entry and disables draft auto save`() = runTest(testDispatcher) {
        val existing = JournalEntry(
            id = "entry-42",
            title = "Recuerdo",
            bodyMarkdown = "Texto guardado",
            mood = Mood.GOOD,
            tags = listOf(Tag(id = "t1", name = "familia")),
            attachments = emptyList(),
            isFavorite = true,
            isDraft = false,
            createdAtEpochMs = 1_699_000_000_000L,
            updatedAtEpochMs = 1_699_000_000_000L,
        )
        coEvery { getEntryByIdUseCase("entry-42") } returns Try.Success(existing)

        val viewModel = createViewModel()
        viewModel.initialize("entry-42")
        runCurrent()

        assertEquals("entry-42", viewModel.uiState.value.entryId)
        assertTrue(viewModel.uiState.value.isEditingExisting)
        assertNotNull(viewModel.uiState.value.selectedMood)

        viewModel.updateBody("Texto editado")
        advanceTimeBy(EditorViewModel.DRAFT_AUTO_SAVE_DELAY_MS + 100L)
        runCurrent()

        coVerify(exactly = 0) { saveDraftUseCase(any()) }
    }

    @Test
    fun `setLocation saves snapshot and persists it when saving entry`() = runTest(testDispatcher) {
        coEvery { saveEntryUseCase(any()) } returns Try.Success(Unit)
        val location = LocationSnapshot(
            latitude = 40.4168,
            longitude = -3.7038,
            placeName = "Parque del Retiro",
        )

        val viewModel = createViewModel()
        viewModel.openLocationSheet()
        viewModel.setLocation(location)

        assertFalse(viewModel.uiState.value.showLocationSheet)
        assertEquals(location, viewModel.uiState.value.location)
        assertTrue(viewModel.uiState.value.hasUnsavedChanges)

        viewModel.save()
        runCurrent()

        coVerify(exactly = 1) {
            saveEntryUseCase(match { it.location == location })
        }
    }

    @Test
    fun `saveManualHealth stores manual snapshot and clears when all values are zero`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        viewModel.openHealthSheet()
        runCurrent()

        viewModel.saveManualHealth(steps = 8_200, sleepMinutes = 450, activeMinutes = 35)
        assertEquals(
            HealthSnapshot(
                stepsCount = 8_200,
                sleepMinutes = 450,
                activeMinutes = 35,
                source = HealthSource.MANUAL,
            ),
            viewModel.uiState.value.health,
        )
        assertFalse(viewModel.uiState.value.showHealthSheet)
        assertTrue(viewModel.uiState.value.hasUnsavedChanges)

        viewModel.saveManualHealth(steps = 0, sleepMinutes = 0, activeMinutes = 0)
        assertNull(viewModel.uiState.value.health)
    }

    @Test
    fun `onAudioRecorded registers attachment and closes sheet`() = runTest(testDispatcher) {
        val attachment = MediaAttachment(
            id = "audio-1",
            entryId = "id-1",
            type = MediaType.AUDIO,
            relativePath = "audio/audio-1.m4a",
            thumbnailPath = null,
            mimeType = "audio/mp4",
            sizeBytes = 12_345L,
            durationMs = 15_000L,
            displayOrder = 0,
        )
        coEvery {
            registerRecordedAudioUseCase("id-1", "/tmp/rec.m4a", 15_000L, 0)
        } returns Try.Success(attachment)

        val viewModel = createViewModel()
        viewModel.openAudioRecorder()
        viewModel.onAudioRecorded("/tmp/rec.m4a", 15_000L)
        runCurrent()

        assertFalse(viewModel.uiState.value.showAudioRecorderSheet)
        assertEquals(listOf(attachment), viewModel.uiState.value.attachments)
        assertTrue(viewModel.uiState.value.hasUnsavedChanges)
    }

    @Test
    fun `onPhotoCaptured forwards saveToDeviceGallery preference and supports override`() = runTest(testDispatcher) {
        val attachment = MediaAttachment(
            id = "photo-1",
            entryId = "id-1",
            type = MediaType.IMAGE,
            relativePath = "images/photo-1.jpg",
            thumbnailPath = "thumbnails/photo-1.jpg",
            mimeType = "image/jpeg",
            sizeBytes = 5_000L,
            durationMs = 0L,
            displayOrder = 0,
        )
        coEvery {
            importCapturedPhotoUseCase("id-1", "/tmp/cap1.jpg", 0, true)
        } returns Try.Success(attachment)
        coEvery {
            importCapturedPhotoUseCase("id-1", "/tmp/cap2.jpg", 1, false)
        } returns Try.Success(attachment.copy(id = "photo-2", displayOrder = 1))

        val viewModel = createViewModel()
        runCurrent()

        assertTrue(viewModel.uiState.value.saveCapturedPhotosToGallery)
        viewModel.onPhotoCaptured("/tmp/cap1.jpg")
        runCurrent()
        viewModel.onPhotoCaptured("/tmp/cap2.jpg", saveToDeviceGallery = false)
        runCurrent()

        io.mockk.coVerify(exactly = 1) {
            importCapturedPhotoUseCase("id-1", "/tmp/cap1.jpg", 0, true)
        }
        io.mockk.coVerify(exactly = 1) {
            importCapturedPhotoUseCase("id-1", "/tmp/cap2.jpg", 1, false)
        }
        assertEquals(2, viewModel.uiState.value.attachments.size)
    }

    @Test
    fun `updateBackgroundStyle sets background and resetEntryStyle restores NONE`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        runCurrent()

        viewModel.updateBackgroundStyle(com.chjulian.journal.domain.model.EntryBackgroundStyle.BOTANICAL)
        assertEquals(
            com.chjulian.journal.domain.model.EntryBackgroundStyle.BOTANICAL,
            viewModel.uiState.value.entryStyle.backgroundStyle,
        )
        assertTrue(viewModel.uiState.value.hasUnsavedChanges)

        viewModel.resetEntryStyle()
        assertEquals(
            com.chjulian.journal.domain.model.EntryBackgroundStyle.NONE,
            viewModel.uiState.value.entryStyle.backgroundStyle,
        )
    }

    @Test
    fun `insertPromptText and refreshPrompts update editor state correctly`() = runTest(testDispatcher) {
        val prompt = WritingPrompt(
            id = "p1",
            category = PromptCategory.GRATITUDE,
            title = "Agradecimiento",
            text = "¿Qué agradeces hoy?",
            isTemplate = false,
        )
        val template = WritingPrompt(
            id = "t1",
            category = PromptCategory.TEMPLATE,
            title = "Cierre nocturno",
            text = "## Lo mejor de hoy\n- ",
            isTemplate = true,
        )
        every { getReflectionPromptsUseCase.suggestPrompts(any()) } returns listOf(prompt)
        every { getReflectionPromptsUseCase.getTemplates() } returns listOf(template)

        val viewModel = createViewModel()
        viewModel.initialize(entryId = null, openPrompts = true)
        runCurrent()

        assertTrue(viewModel.uiState.value.showPromptSheet)
        assertEquals(listOf(prompt), viewModel.uiState.value.suggestedPrompts)
        assertEquals(listOf(template), viewModel.uiState.value.templates)

        viewModel.refreshPrompts()
        assertEquals(1, viewModel.uiState.value.promptRefreshSeed)
        verify(atLeast = 2) { getReflectionPromptsUseCase.suggestPrompts(any()) }

        viewModel.insertPromptText(prompt)
        assertFalse(viewModel.uiState.value.showPromptSheet)
        assertEquals("> ¿Qué agradeces hoy?\n\n", viewModel.uiState.value.bodyMarkdown)
        assertTrue(viewModel.uiState.value.hasUnsavedChanges)

        viewModel.insertPromptText(template)
        assertEquals(
            "> ¿Qué agradeces hoy?\n\n## Lo mejor de hoy\n- ",
            viewModel.uiState.value.bodyMarkdown,
        )
    }

    @Test
    fun `initialize with null entryId starts a fresh blank entry`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        viewModel.initialize(entryId = null)
        runCurrent()

        val state = viewModel.uiState.value
        assertEquals("", state.title)
        assertEquals("", state.bodyMarkdown)
        assertFalse(state.isEditingExisting)
        assertFalse(state.isDraftSavedIndicator)
        assertFalse(state.hasUnsavedChanges)
    }

    @Test
    fun `initialize with draft entryId loads draft and save publishes it`() = runTest(testDispatcher) {
        val draft = JournalEntry(
            id = "draft-7",
            title = "Borrador pendiente",
            bodyMarkdown = "Avance guardado",
            mood = Mood.NEUTRAL,
            tags = emptyList(),
            attachments = emptyList(),
            isFavorite = false,
            isDraft = true,
            createdAtEpochMs = 1_699_500_000_000L,
            updatedAtEpochMs = 1_699_500_000_000L,
        )
        coEvery { getEntryByIdUseCase("draft-7") } returns Try.Success(draft)
        coEvery { saveEntryUseCase(any()) } returns Try.Success(Unit)

        val viewModel = createViewModel()
        viewModel.initialize(entryId = "draft-7")
        runCurrent()

        val loaded = viewModel.uiState.value
        assertEquals("draft-7", loaded.entryId)
        assertEquals("Borrador pendiente", loaded.title)
        assertEquals("Avance guardado", loaded.bodyMarkdown)
        assertFalse(loaded.isEditingExisting)
        assertTrue(loaded.isDraftSavedIndicator)
        assertFalse(loaded.hasUnsavedChanges)

        viewModel.save()
        runCurrent()

        assertTrue(viewModel.uiState.value.savedSuccessfully)
        assertFalse(viewModel.uiState.value.isDraftSavedIndicator)
        coVerify(exactly = 1) {
            saveEntryUseCase(
                match {
                    it.id == "draft-7" &&
                        it.title == "Borrador pendiente" &&
                        it.bodyMarkdown == "Avance guardado" &&
                        !it.isDraft
                },
            )
        }
    }

    @Test
    fun `initialize applies initialMoodLevel when creating a new entry`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        viewModel.initialize(entryId = null, openPrompts = false, initialMoodLevel = Mood.GREAT.level)
        runCurrent()

        assertEquals(Mood.GREAT, viewModel.uiState.value.selectedMood)
        assertTrue(viewModel.uiState.value.hasUnsavedChanges)
    }

    @Test
    fun `onDrawingSaved adds replaces and removeDrawing deletes drawings and persists on save`() = runTest(testDispatcher) {
        coEvery { saveEntryUseCase(any()) } returns Try.Success(Unit)
        val drawing = InkDrawing(
            id = "draw-1",
            entryId = "id-1",
            strokesJsonPath = "ink/draw-1.json",
            previewPath = "ink/draw-1.png",
            strokeCount = 4,
            createdAtEpochMs = 1_700_000_000_000L,
        )
        val updatedDrawing = drawing.copy(strokeCount = 9)

        val viewModel = createViewModel()
        viewModel.openInkDialog()
        assertTrue(viewModel.uiState.value.showInkDialog)

        viewModel.onDrawingSaved(drawing)
        assertFalse(viewModel.uiState.value.showInkDialog)
        assertNull(viewModel.uiState.value.editingDrawing)
        assertEquals(listOf(drawing), viewModel.uiState.value.drawings)
        assertTrue(viewModel.uiState.value.hasUnsavedChanges)

        viewModel.openInkDialog(drawing)
        assertEquals(drawing, viewModel.uiState.value.editingDrawing)
        viewModel.onDrawingSaved(updatedDrawing)
        assertEquals(listOf(updatedDrawing), viewModel.uiState.value.drawings)

        viewModel.save()
        runCurrent()
        coVerify(exactly = 1) {
            saveEntryUseCase(match { it.drawings == listOf(updatedDrawing) })
        }

        viewModel.removeDrawing("draw-1")
        assertTrue(viewModel.uiState.value.drawings.isEmpty())
    }

    @Test
    fun `applyAutoFormattedBody replaces body closes ai sheet and marks unsaved`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        viewModel.updateBody("texto sin formato")
        viewModel.openAiSheet()
        assertTrue(viewModel.uiState.value.showAiSheet)

        viewModel.applyAutoFormattedBody("  Texto pulido y claro.  ")
        assertFalse(viewModel.uiState.value.showAiSheet)
        assertEquals("Texto pulido y claro.", viewModel.uiState.value.bodyMarkdown)
        assertTrue(viewModel.uiState.value.hasUnsavedChanges)
    }

    @Test
    fun `insertReflectionBlock appends formatted reflection blockquote without overwriting body`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        viewModel.openAiSheet()
        viewModel.insertReflectionBlock("¿Qué aprendiste hoy?")

        assertFalse(viewModel.uiState.value.showAiSheet)
        assertEquals(
            "> **AI reflection**\n> ¿Qué aprendiste hoy?",
            viewModel.uiState.value.bodyMarkdown,
        )

        viewModel.updateBody("Nota original")
        viewModel.openAiSheet()
        viewModel.insertReflectionBlock("Primera línea\nSegunda línea")

        assertFalse(viewModel.uiState.value.showAiSheet)
        assertEquals(
            "Nota original\n\n> **AI reflection**\n> Primera línea\n> Segunda línea",
            viewModel.uiState.value.bodyMarkdown,
        )
        assertTrue(viewModel.uiState.value.hasUnsavedChanges)
    }

    @Test
    fun `block editing toggles styles types splits merges and checks items syncing bodyMarkdown`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        val firstBlockId = viewModel.uiState.value.blocks.first().id

        viewModel.onBlockTextChanged(firstBlockId, "Hola mundo", 10, 10)
        assertEquals("Hola mundo", viewModel.uiState.value.bodyMarkdown)
        assertEquals(2, viewModel.uiState.value.wordCount)

        viewModel.onBlockSelectionChanged(firstBlockId, 5, 10)
        viewModel.toggleInlineStyle(InlineStyle.BOLD)
        assertEquals("Hola **mundo**", viewModel.uiState.value.bodyMarkdown)
        assertEquals(
            listOf(InlineSpan(5, 10, InlineStyle.BOLD)),
            viewModel.uiState.value.blocks.first().spans,
        )

        viewModel.toggleBlockType(RichBlockType.CHECKLIST)
        assertEquals("- [ ] Hola **mundo**", viewModel.uiState.value.bodyMarkdown)
        assertEquals(RichBlockType.CHECKLIST, viewModel.uiState.value.focusedBlockType)

        viewModel.toggleChecklistItem(firstBlockId, true)
        assertEquals("- [x] Hola **mundo**", viewModel.uiState.value.bodyMarkdown)
        assertEquals(2, viewModel.uiState.value.wordCount)

        viewModel.onSplitBlock(firstBlockId, "Hola mundo", 5)
        assertEquals(2, viewModel.uiState.value.blocks.size)
        val secondBlockId = viewModel.uiState.value.blocks[1].id
        assertEquals("- [x] Hola \n- [ ] **mundo**", viewModel.uiState.value.bodyMarkdown)

        viewModel.onBackspaceAtStart(secondBlockId)
        assertEquals(RichBlockType.PARAGRAPH, viewModel.uiState.value.blocks[1].type)
        assertEquals("- [x] Hola \n**mundo**", viewModel.uiState.value.bodyMarkdown)

        viewModel.onBackspaceAtStart(secondBlockId)
        assertEquals(1, viewModel.uiState.value.blocks.size)
        assertEquals("- [x] Hola **mundo**", viewModel.uiState.value.bodyMarkdown)

        val request = viewModel.uiState.value.pendingFocusRequest
        assertNotNull(request)
        viewModel.consumeFocusRequest(request!!.token)
        assertNull(viewModel.uiState.value.pendingFocusRequest)
    }

    @Test
    fun `toggleInlineStyle with collapsed cursor toggles pending style without marking unsaved`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        assertFalse(viewModel.uiState.value.hasUnsavedChanges)

        viewModel.toggleInlineStyle(InlineStyle.ITALIC)
        assertEquals(setOf(InlineStyle.ITALIC), viewModel.uiState.value.activeInlineStyles)
        assertFalse(viewModel.uiState.value.hasUnsavedChanges)
        assertEquals("", viewModel.uiState.value.bodyMarkdown)
    }

    @Test
    fun `open and dismiss add element and personalization sheets update visibility flags`() = runTest(testDispatcher) {
        val viewModel = createViewModel()

        assertFalse(viewModel.uiState.value.showAddElementSheet)
        viewModel.openAddElementSheet()
        assertTrue(viewModel.uiState.value.showAddElementSheet)
        viewModel.dismissAddElementSheet()
        assertFalse(viewModel.uiState.value.showAddElementSheet)

        assertFalse(viewModel.uiState.value.showPersonalizationSheet)
        viewModel.openPersonalizationSheet()
        assertTrue(viewModel.uiState.value.showPersonalizationSheet)
        viewModel.dismissPersonalizationSheet()
        assertFalse(viewModel.uiState.value.showPersonalizationSheet)
    }

    @Test
    fun `updating font color layout styles and resetting tracks unsaved changes`() = runTest(testDispatcher) {
        val viewModel = createViewModel()

        viewModel.updateFontStyle(EntryFontStyle.SERIF)
        assertEquals(EntryFontStyle.SERIF, viewModel.uiState.value.entryStyle.fontStyle)
        assertTrue(viewModel.uiState.value.hasUnsavedChanges)

        viewModel.updateColorTheme(EntryColorTheme.LAVENDER)
        assertEquals(EntryColorTheme.LAVENDER, viewModel.uiState.value.entryStyle.colorTheme)

        viewModel.updateLayoutStyle(EntryLayoutStyle.MEDIA_FIRST)
        assertEquals(
            EntryStyle(
                fontStyle = EntryFontStyle.SERIF,
                colorTheme = EntryColorTheme.LAVENDER,
                layoutStyle = EntryLayoutStyle.MEDIA_FIRST,
            ),
            viewModel.uiState.value.entryStyle,
        )

        viewModel.resetEntryStyle()
        assertEquals(EntryStyle(), viewModel.uiState.value.entryStyle)
        assertFalse(viewModel.uiState.value.hasUnsavedChanges)
    }

    @Test
    fun `initialize loads entry style from existing entry and save persists updated style`() = runTest(testDispatcher) {
        val initialStyle = EntryStyle(
            fontStyle = EntryFontStyle.SERIF,
            colorTheme = EntryColorTheme.SAGE,
            layoutStyle = EntryLayoutStyle.CENTERED,
        )
        val existing = JournalEntry(
            id = "entry-styled",
            title = "Entrada con estilo",
            bodyMarkdown = "Contenido",
            mood = Mood.GOOD,
            tags = emptyList(),
            attachments = emptyList(),
            isFavorite = false,
            isDraft = false,
            createdAtEpochMs = 1_699_000_000_000L,
            updatedAtEpochMs = 1_699_000_000_000L,
            style = initialStyle,
        )
        coEvery { getEntryByIdUseCase("entry-styled") } returns Try.Success(existing)
        coEvery { saveEntryUseCase(any()) } returns Try.Success(Unit)

        val viewModel = createViewModel()
        viewModel.initialize("entry-styled")
        runCurrent()

        assertEquals(initialStyle, viewModel.uiState.value.entryStyle)
        assertFalse(viewModel.uiState.value.hasUnsavedChanges)

        viewModel.updateColorTheme(EntryColorTheme.AMBER)
        viewModel.save()
        runCurrent()

        val expectedStyle = initialStyle.copy(colorTheme = EntryColorTheme.AMBER)
        coVerify(exactly = 1) {
            saveEntryUseCase(match { it.id == "entry-styled" && it.style == expectedStyle })
        }
    }

    @Test
    fun `requestExit auto saves new entry with changes as draft and exits without dialog`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        viewModel.updateTitle("Pensamiento")
        viewModel.updateBody("Sin pulsar guardar")

        viewModel.events.test {
            viewModel.requestExit()
            runCurrent()
            assertEquals(EditorEvent.Exit, awaitItem())
        }

        assertFalse(viewModel.uiState.value.showUnsavedDialog)
        coVerify(exactly = 1) {
            saveDraftUseCase(
                match {
                    it.title == "Pensamiento" &&
                        it.bodyMarkdown == "Sin pulsar guardar" &&
                        it.isDraft
                },
            )
        }
    }

    @Test
    fun `requestExit without unsaved changes exits immediately without saving draft`() = runTest(testDispatcher) {
        val viewModel = createViewModel()

        viewModel.events.test {
            viewModel.requestExit()
            runCurrent()
            assertEquals(EditorEvent.Exit, awaitItem())
        }

        assertFalse(viewModel.uiState.value.showUnsavedDialog)
        coVerify(exactly = 0) { saveDraftUseCase(any()) }
    }

    @Test
    fun `requestExit on modified existing entry saves draft and exits without dialog`() = runTest(testDispatcher) {
        val existing = JournalEntry(
            id = "entry-99",
            title = "Original",
            bodyMarkdown = "Texto inicial",
            mood = Mood.GOOD,
            tags = emptyList(),
            attachments = emptyList(),
            isFavorite = false,
            isDraft = false,
            createdAtEpochMs = 1_699_000_000_000L,
            updatedAtEpochMs = 1_699_000_000_000L,
        )
        coEvery { getEntryByIdUseCase("entry-99") } returns Try.Success(existing)

        val viewModel = createViewModel()
        viewModel.initialize("entry-99")
        runCurrent()

        viewModel.updateBody("Texto modificado")
        viewModel.events.test {
            viewModel.requestExit()
            runCurrent()
            assertEquals(EditorEvent.Exit, awaitItem())
        }

        assertFalse(viewModel.uiState.value.showUnsavedDialog)
        coVerify(exactly = 1) {
            saveDraftUseCase(
                match {
                    it.id == "entry-99" &&
                        it.bodyMarkdown == "Texto modificado" &&
                        it.isDraft
                },
            )
        }
    }

    @Test
    fun `initialize prefills title and body blocks when creating a new entry`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        viewModel.initialize(
            entryId = null,
            initialTitle = "Resumen de hábitos",
            initialBodyMarkdown = "- [x] Meditar\n- [ ] Leer",
        )
        runCurrent()

        val state = viewModel.uiState.value
        assertEquals("Resumen de hábitos", state.title)
        assertEquals("- [x] Meditar\n- [ ] Leer", state.bodyMarkdown)
        assertEquals(2, state.blocks.size)
        assertEquals(RichBlockType.CHECKLIST, state.blocks[0].type)
        assertTrue(state.blocks[0].checked)
        assertFalse(state.blocks[1].checked)
        assertTrue(state.hasUnsavedChanges)
    }

    @Test
    fun `toggleCollection updates selection and syncs after saveEntry succeeds`() = runTest(testDispatcher) {
        val colA = JournalCollection(id = "col-a", name = "Viajes")
        val colB = JournalCollection(id = "col-b", name = "Personal")
        availableCollectionsFlow.value = listOf(colA, colB)
        entryCollectionIdsFlow.value = emptySet()
        coEvery { saveEntryUseCase(any()) } returns Try.Success(Unit)

        val viewModel = createViewModel()
        runCurrent()

        assertEquals(listOf(colA, colB), viewModel.uiState.value.availableCollections)
        viewModel.openCollectionSheet()
        assertTrue(viewModel.uiState.value.showCollectionSheet)

        viewModel.toggleCollection("col-a")
        viewModel.toggleCollection("col-b")
        viewModel.toggleCollection("col-a")
        viewModel.dismissCollectionSheet()

        assertFalse(viewModel.uiState.value.showCollectionSheet)
        assertEquals(setOf("col-b"), viewModel.uiState.value.selectedCollectionIds)
        assertTrue(viewModel.uiState.value.hasUnsavedChanges)
        coVerify(exactly = 0) { toggleEntryCollectionUseCase(any(), any()) }

        viewModel.updateBody("Un día genial")
        viewModel.save()
        runCurrent()

        coVerify(exactly = 1) { saveEntryUseCase(any()) }
        coVerify(exactly = 1) { toggleEntryCollectionUseCase(viewModel.uiState.value.entryId, "col-b") }
        assertTrue(viewModel.uiState.value.savedSuccessfully)
    }

    @Test
    fun `existing entry loads collection ids and syncs removed and added collections on save`() = runTest(testDispatcher) {
        val existing = JournalEntry(
            id = "entry-col",
            title = "Entrada",
            bodyMarkdown = "Cuerpo",
            mood = Mood.GOOD,
            tags = emptyList(),
            attachments = emptyList(),
            isFavorite = false,
            isDraft = false,
            createdAtEpochMs = 1_699_000_000_000L,
            updatedAtEpochMs = 1_699_000_000_000L,
        )
        entryCollectionIdsFlow.value = setOf("col-keep", "col-remove")
        coEvery { getEntryByIdUseCase("entry-col") } returns Try.Success(existing)
        coEvery { saveEntryUseCase(any()) } returns Try.Success(Unit)

        val viewModel = createViewModel()
        viewModel.initialize("entry-col")
        runCurrent()

        assertEquals(setOf("col-keep", "col-remove"), viewModel.uiState.value.selectedCollectionIds)
        assertFalse(viewModel.uiState.value.hasUnsavedChanges)

        viewModel.toggleCollection("col-remove")
        viewModel.toggleCollection("col-add")
        assertEquals(setOf("col-keep", "col-add"), viewModel.uiState.value.selectedCollectionIds)
        assertTrue(viewModel.uiState.value.hasUnsavedChanges)

        viewModel.save()
        runCurrent()

        coVerify(exactly = 1) { toggleEntryCollectionUseCase("entry-col", "col-remove") }
        coVerify(exactly = 1) { toggleEntryCollectionUseCase("entry-col", "col-add") }
        coVerify(exactly = 0) { toggleEntryCollectionUseCase("entry-col", "col-keep") }
    }

    @Test
    fun `song search debounces query and attaches song into entry snapshot`() = runTest(testDispatcher) {
        val candidate = SongSearchCandidate(
            deezerId = 1L,
            title = "Instant Crush",
            artist = "Daft Punk",
            album = "RAM",
            durationSeconds = 337,
            deezerLink = "https://www.deezer.com/track/1",
            thumbnailUrl = "https://e-cdns-images.dzcdn.net/images/cover/med.jpg",
            coverBigUrl = "https://e-cdns-images.dzcdn.net/images/cover/big.jpg",
        )
        val attachedSong = SongReference(
            id = "song-1",
            entryId = "id-1",
            title = "Instant Crush",
            artist = "Daft Punk",
            album = "RAM",
            provider = MusicProvider.YOUTUBE_MUSIC,
            externalUrl = "https://music.youtube.com/watch?v=a5uQMwRMHcs",
        )
        coEvery { searchSongsUseCase("daft") } returns Try.Success(listOf(candidate))
        coEvery {
            attachSongToEntryUseCase.fromSearchCandidate(
                entryId = "id-1",
                candidate = candidate,
                provider = MusicProvider.YOUTUBE_MUSIC,
                currentCount = 0,
            )
        } returns Try.Success(attachedSong)
        coEvery { setPreferredMusicProviderUseCase(MusicProvider.YOUTUBE_MUSIC) } returns Try.Success(Unit)

        val viewModel = createViewModel()
        runCurrent()
        viewModel.openSongPickerSheet()
        viewModel.selectPreferredMusicProvider(MusicProvider.YOUTUBE_MUSIC)
        viewModel.onSongSearchQueryChanged("da")
        viewModel.onSongSearchQueryChanged("daft")
        advanceTimeBy(EditorViewModel.SONG_SEARCH_DEBOUNCE_MS)
        runCurrent()

        coVerify(exactly = 0) { searchSongsUseCase("da") }
        coVerify(exactly = 1) { searchSongsUseCase("daft") }
        assertEquals(listOf(candidate), viewModel.uiState.value.songSearchResults)

        viewModel.attachSongFromSearch(candidate)
        runCurrent()

        assertEquals(listOf(attachedSong), viewModel.uiState.value.songs)
        assertFalse(viewModel.uiState.value.showSongPickerSheet)
        assertTrue(viewModel.uiState.value.hasUnsavedChanges)

        viewModel.removeSong("song-1")
        assertTrue(viewModel.uiState.value.songs.isEmpty())
    }

    @Test
    fun `initialize with quickStartAction opens matching block or capture flow`() = runTest(testDispatcher) {
        val checklistVm = createViewModel()
        checklistVm.initialize(entryId = null, quickStartAction = EditorQuickStartAction.CHECKLIST)
        runCurrent()
        assertEquals(RichBlockType.CHECKLIST, checklistVm.uiState.value.focusedBlockType)

        val audioVm = createViewModel()
        audioVm.initialize(entryId = null, quickStartAction = EditorQuickStartAction.AUDIO)
        runCurrent()
        assertTrue(audioVm.uiState.value.showAudioRecorderSheet)

        val drawingVm = createViewModel()
        drawingVm.initialize(entryId = null, quickStartAction = EditorQuickStartAction.DRAWING)
        runCurrent()
        assertTrue(drawingVm.uiState.value.showInkDialog)

        val cameraVm = createViewModel()
        cameraVm.initialize(entryId = null, quickStartAction = EditorQuickStartAction.CAMERA)
        runCurrent()
        assertTrue(cameraVm.uiState.value.showCameraDialog)
    }
}
