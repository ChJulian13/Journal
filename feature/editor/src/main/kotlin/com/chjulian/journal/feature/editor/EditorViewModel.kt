package com.chjulian.journal.feature.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.richtext.InlineStyle
import com.chjulian.journal.core.richtext.RichBlock
import com.chjulian.journal.core.richtext.RichBlockType
import com.chjulian.journal.core.richtext.RichMarkdownCodec
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.core.time.IdGenerator
import com.chjulian.journal.domain.model.EntryBackgroundStyle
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
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.model.MusicProvider
import com.chjulian.journal.domain.model.PromptCategory
import com.chjulian.journal.domain.model.ReflectionContext
import com.chjulian.journal.domain.model.ResolvedSongDraft
import com.chjulian.journal.domain.model.SongReference
import com.chjulian.journal.domain.model.SongSearchCandidate
import com.chjulian.journal.domain.model.Tag
import com.chjulian.journal.domain.model.UserGoal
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
import com.chjulian.journal.resources.R as StringsR
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

// No @Immutable / @Stable annotation because this state holds List collections.
data class EditorUiState(
    val entryId: String = "",
    val title: String = "",
    val bodyMarkdown: String = "",
    val blocks: List<RichBlock> = listOf(RichBlock(id = "initial")),
    val focusedBlockId: String = "initial",
    val focusedSelectionStart: Int = 0,
    val focusedSelectionEnd: Int = 0,
    val activeInlineStyles: Set<InlineStyle> = emptySet(),
    val pendingFocusRequest: BlockFocusRequest? = null,
    val selectedMood: Mood? = null,
    val tags: List<Tag> = emptyList(),
    val availableTags: List<Tag> = emptyList(),
    val availableCollections: List<JournalCollection> = emptyList(),
    val selectedCollectionIds: Set<String> = emptySet(),
    val attachments: List<MediaAttachment> = emptyList(),
    val drawings: List<InkDrawing> = emptyList(),
    val songs: List<SongReference> = emptyList(),
    val editingDrawing: InkDrawing? = null,
    val location: LocationSnapshot? = null,
    val health: HealthSnapshot? = null,
    val healthAvailability: HealthConnectAvailability = HealthConnectAvailability.NOT_SUPPORTED,
    val isFavorite: Boolean = false,
    val entryStyle: EntryStyle = EntryStyle(),
    val createdAtEpochMs: Long = 0L,
    val isLoading: Boolean = false,
    val isLoadingLocation: Boolean = false,
    val isLoadingHealth: Boolean = false,
    val isSaving: Boolean = false,
    val isDraftSavedIndicator: Boolean = false,
    val hasUnsavedChanges: Boolean = false,
    val isEditingExisting: Boolean = false,
    val showTagSheet: Boolean = false,
    val showCollectionSheet: Boolean = false,
    val showMoodSheet: Boolean = false,
    val showAddElementSheet: Boolean = false,
    val showPersonalizationSheet: Boolean = false,
    val showAudioRecorderSheet: Boolean = false,
    val showCameraDialog: Boolean = false,
    val showInkDialog: Boolean = false,
    val showAiSheet: Boolean = false,
    val showLocationSheet: Boolean = false,
    val showHealthSheet: Boolean = false,
    val showPromptSheet: Boolean = false,
    val showSongPickerSheet: Boolean = false,
    val preferredMusicProvider: MusicProvider = MusicProvider.SPOTIFY,
    val saveCapturedPhotosToGallery: Boolean = true,
    val songSearchQuery: String = "",
    val songSearchResults: List<SongSearchCandidate> = emptyList(),
    val songPreviewThumbnails: Map<String, String> = emptyMap(),
    val isSearchingSongs: Boolean = false,
    val isResolvingSongLink: Boolean = false,
    val isAttachingSong: Boolean = false,
    val resolvedSongDraft: ResolvedSongDraft? = null,
    val songPickerError: String? = null,
    val promptCategoryFilter: PromptCategory? = null,
    val suggestedPrompts: List<WritingPrompt> = emptyList(),
    val templates: List<WritingPrompt> = emptyList(),
    val promptRefreshSeed: Int = 0,
    val showUnsavedDialog: Boolean = false,
    val errorMessage: String? = null,
    val errorMessageRes: Int? = null,
    val savedSuccessfully: Boolean = false,
) {
    val focusedBlockType: RichBlockType
        get() = blocks.firstOrNull { it.id == focusedBlockId }?.type ?: RichBlockType.PARAGRAPH

    val wordCount: Int
        get() = RichMarkdownCodec.countWords(blocks)
}

sealed interface EditorEvent {
    data object Exit : EditorEvent
}

private data class EntrySnapshot(
    val title: String,
    val bodyMarkdown: String,
    val mood: Mood?,
    val tagNames: Set<String>,
    val collectionIds: Set<String>,
    val attachmentIds: Set<String>,
    val drawingSignatures: Set<String>,
    val songSignatures: Set<String>,
    val location: LocationSnapshot?,
    val health: HealthSnapshot?,
    val isFavorite: Boolean,
    val entryStyle: EntryStyle,
)

@HiltViewModel
class EditorViewModel @Inject constructor(
    private val getEntryByIdUseCase: GetEntryByIdUseCase,
    private val observeTagsUseCase: ObserveTagsUseCase,
    private val observeCollectionsUseCase: ObserveCollectionsUseCase,
    private val observeEntryCollectionIdsUseCase: ObserveEntryCollectionIdsUseCase,
    private val toggleEntryCollectionUseCase: ToggleEntryCollectionUseCase,
    private val saveEntryUseCase: SaveEntryUseCase,
    private val saveDraftUseCase: SaveDraftUseCase,
    private val discardDraftUseCase: DiscardDraftUseCase,
    private val importMediaUseCase: ImportMediaUseCase,
    private val getCurrentLocationUseCase: GetCurrentLocationUseCase,
    private val checkHealthAvailabilityUseCase: CheckHealthAvailabilityUseCase,
    private val fetchDailyHealthSnapshotUseCase: FetchDailyHealthSnapshotUseCase,
    private val registerRecordedAudioUseCase: RegisterRecordedAudioUseCase,
    private val importCapturedPhotoUseCase: ImportCapturedPhotoUseCase,
    private val getReflectionPromptsUseCase: GetReflectionPromptsUseCase,
    private val observeUserPreferencesUseCase: ObserveUserPreferencesUseCase,
    private val searchSongsUseCase: SearchSongsUseCase,
    private val resolveSongLinkUseCase: ResolveSongLinkUseCase,
    private val attachSongToEntryUseCase: AttachSongToEntryUseCase,
    private val fetchSongPreviewThumbnailUseCase: FetchSongPreviewThumbnailUseCase,
    private val setPreferredMusicProviderUseCase: SetPreferredMusicProviderUseCase,
    private val clock: Clock,
    private val idGenerator: IdGenerator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        run {
            val initialEntryId = idGenerator.newId()
            val initialBlockId = idGenerator.newId()
            EditorUiState(
                entryId = initialEntryId,
                blocks = listOf(RichBlock(id = initialBlockId)),
                focusedBlockId = initialBlockId,
                createdAtEpochMs = clock.nowEpochMillis(),
            )
        },
    )
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private val _events = Channel<EditorEvent>(Channel.BUFFERED)
    val events: Flow<EditorEvent> = _events.receiveAsFlow()

    private var initialized = false
    private var initialSnapshot: EntrySnapshot = _uiState.value.toSnapshot()
    private var autoSaveJob: Job? = null
    private var songSearchJob: Job? = null
    private var selectedGoals: Set<UserGoal> = emptySet()
    private var focusTokenCounter = 0L
    private var persistedCollectionIds: Set<String> = emptySet()

    init {
        viewModelScope.launch {
            observeTagsUseCase().collect { tags ->
                _uiState.update { it.copy(availableTags = tags) }
            }
        }
        viewModelScope.launch {
            observeCollectionsUseCase().collect { collections ->
                _uiState.update { it.copy(availableCollections = collections) }
            }
        }
        viewModelScope.launch {
            observeUserPreferencesUseCase().collect { prefs ->
                selectedGoals = prefs.selectedGoals
                _uiState.update {
                    it.copy(
                        preferredMusicProvider = prefs.preferredMusicProvider,
                        saveCapturedPhotosToGallery = prefs.saveCapturedPhotosToGallery,
                    )
                }
            }
        }
    }

    fun initialize(
        entryId: String?,
        openPrompts: Boolean = false,
        initialMoodLevel: Int? = null,
        initialTitle: String? = null,
        initialBodyMarkdown: String? = null,
        quickStartAction: EditorQuickStartAction? = null,
    ) {
        if (initialized) return
        initialized = true
        if (entryId != null) {
            loadExistingEntry(entryId)
        } else {
            initialSnapshot = _uiState.value.toSnapshot()
            val initialMood = Mood.fromLevel(initialMoodLevel)
            val prefillTitle = initialTitle?.takeIf { it.isNotBlank() }
            val prefillBody = initialBodyMarkdown?.takeIf { it.isNotBlank() }
            if (initialMood != null || prefillTitle != null || prefillBody != null) {
                updateDraftableState {
                    val base = copy(
                        selectedMood = initialMood ?: selectedMood,
                        title = prefillTitle ?: title,
                    )
                    if (prefillBody != null) {
                        val editorState = BlockEditorReducer.fromMarkdown(
                            markdown = prefillBody,
                            idProvider = idGenerator::newId,
                            focusEnd = true,
                            token = nextFocusToken(),
                        )
                        base.copy(bodyMarkdown = prefillBody)
                            .withBlockEditorState(editorState, syncBodyMarkdown = false)
                    } else {
                        base
                    }
                }
            }
            when (quickStartAction) {
                EditorQuickStartAction.CHECKLIST -> toggleBlockType(RichBlockType.CHECKLIST)
                EditorQuickStartAction.AUDIO -> openAudioRecorder()
                EditorQuickStartAction.DRAWING -> openInkDialog()
                EditorQuickStartAction.CAMERA -> openCamera()
                null -> Unit
            }
        }
        if (openPrompts) {
            openPromptSheet()
        }
    }

    private fun loadExistingEntry(entryId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = getEntryByIdUseCase(entryId)) {
                is Try.Success -> {
                    val entry = result.value
                    val loadedCollectionIds = runCatching {
                        observeEntryCollectionIdsUseCase(entry.id).first()
                    }.getOrDefault(emptySet())
                    persistedCollectionIds = loadedCollectionIds
                    val editorState = BlockEditorReducer.fromMarkdown(
                        markdown = entry.bodyMarkdown,
                        idProvider = idGenerator::newId,
                        focusEnd = false,
                    )
                    _uiState.update { current ->
                        current.copy(
                            entryId = entry.id,
                            title = entry.title,
                            bodyMarkdown = entry.bodyMarkdown,
                            selectedMood = entry.mood,
                            tags = entry.tags,
                            selectedCollectionIds = loadedCollectionIds,
                            attachments = entry.attachments,
                            drawings = entry.drawings,
                            songs = entry.songs,
                            location = entry.location,
                            health = entry.health,
                            isFavorite = entry.isFavorite,
                            entryStyle = entry.style,
                            createdAtEpochMs = entry.createdAtEpochMs,
                            isLoading = false,
                            isEditingExisting = !entry.isDraft,
                            hasUnsavedChanges = false,
                            isDraftSavedIndicator = entry.isDraft,
                        ).withBlockEditorState(editorState, syncBodyMarkdown = false)
                    }
                    initialSnapshot = _uiState.value.toSnapshot()
                }
                is Try.Failure -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = result.error.message,
                        )
                    }
                }
            }
        }
    }

    fun updateTitle(title: String) {
        updateDraftableState { copy(title = title, errorMessage = null) }
    }

    fun updateBody(body: String) {
        updateDraftableState {
            val editorState = BlockEditorReducer.fromMarkdown(
                markdown = body,
                idProvider = idGenerator::newId,
                focusEnd = false,
            )
            copy(
                bodyMarkdown = body,
                errorMessage = null,
            ).withBlockEditorState(editorState, syncBodyMarkdown = false)
        }
    }

    fun onBlockFocused(blockId: String, selectionStart: Int, selectionEnd: Int) {
        _uiState.update { current ->
            val next = BlockEditorReducer.onBlockFocused(
                state = current.toBlockEditorState(),
                blockId = blockId,
                selectionStart = selectionStart,
                selectionEnd = selectionEnd,
            )
            current.withBlockEditorState(next, syncBodyMarkdown = false)
        }
    }

    fun onBlockTextChanged(
        blockId: String,
        newText: String,
        selectionStart: Int,
        selectionEnd: Int,
    ) {
        updateDraftableState {
            val next = BlockEditorReducer.onBlockTextChanged(
                state = toBlockEditorState(),
                blockId = blockId,
                newText = newText,
                selectionStart = selectionStart,
                selectionEnd = selectionEnd,
                nextToken = nextFocusToken(),
            )
            copy(errorMessage = null).withBlockEditorState(next, syncBodyMarkdown = true)
        }
    }

    fun onBlockSelectionChanged(blockId: String, selectionStart: Int, selectionEnd: Int) {
        _uiState.update { current ->
            val next = BlockEditorReducer.onBlockSelectionChanged(
                state = current.toBlockEditorState(),
                blockId = blockId,
                selectionStart = selectionStart,
                selectionEnd = selectionEnd,
            )
            current.withBlockEditorState(next, syncBodyMarkdown = false)
        }
    }

    fun onSplitBlock(blockId: String, textWithoutNewline: String, splitPosition: Int) {
        updateDraftableState {
            val next = BlockEditorReducer.onSplitBlock(
                state = toBlockEditorState(),
                blockId = blockId,
                textWithoutNewline = textWithoutNewline,
                splitPos = splitPosition,
                newBlockId = idGenerator.newId(),
                nextToken = nextFocusToken(),
            )
            copy(errorMessage = null).withBlockEditorState(next, syncBodyMarkdown = true)
        }
    }

    fun onPasteMultiline(blockId: String, pastedText: String) {
        updateDraftableState {
            val next = BlockEditorReducer.onPasteMultiline(
                state = toBlockEditorState(),
                blockId = blockId,
                pastedFullText = pastedText,
                idProvider = idGenerator::newId,
                nextToken = nextFocusToken(),
            )
            copy(errorMessage = null).withBlockEditorState(next, syncBodyMarkdown = true)
        }
    }

    fun onBackspaceAtStart(blockId: String) {
        updateDraftableState {
            val currentBlockState = toBlockEditorState()
            val next = BlockEditorReducer.onBackspaceAtStart(
                state = currentBlockState,
                blockId = blockId,
                nextToken = nextFocusToken(),
            )
            if (next == currentBlockState) {
                this
            } else {
                copy(errorMessage = null).withBlockEditorState(next, syncBodyMarkdown = true)
            }
        }
    }

    fun toggleInlineStyle(style: InlineStyle) {
        val current = _uiState.value
        val hasSelection = current.focusedSelectionStart != current.focusedSelectionEnd
        if (hasSelection) {
            updateDraftableState {
                val next = BlockEditorReducer.onToggleInlineStyle(
                    state = toBlockEditorState(),
                    style = style,
                    nextToken = nextFocusToken(),
                )
                copy(errorMessage = null).withBlockEditorState(next, syncBodyMarkdown = true)
            }
        } else {
            _uiState.update { state ->
                val next = BlockEditorReducer.onToggleInlineStyle(
                    state = state.toBlockEditorState(),
                    style = style,
                    nextToken = nextFocusToken(),
                )
                state.withBlockEditorState(next, syncBodyMarkdown = false)
            }
        }
    }

    fun toggleBlockType(type: RichBlockType) {
        updateDraftableState {
            val next = BlockEditorReducer.onToggleBlockType(
                state = toBlockEditorState(),
                targetType = type,
                nextToken = nextFocusToken(),
            )
            copy(errorMessage = null).withBlockEditorState(next, syncBodyMarkdown = true)
        }
    }

    fun toggleChecklistItem(blockId: String, checked: Boolean) {
        updateDraftableState {
            val currentBlockState = toBlockEditorState()
            val next = BlockEditorReducer.onToggleChecklistChecked(
                state = currentBlockState,
                blockId = blockId,
                checked = checked,
            )
            if (next == currentBlockState) {
                this
            } else {
                copy(errorMessage = null).withBlockEditorState(next, syncBodyMarkdown = true)
            }
        }
    }

    fun focusTrailingBlock() {
        val current = _uiState.value
        val next = BlockEditorReducer.onFocusTrailingParagraph(
            state = current.toBlockEditorState(),
            idProvider = idGenerator::newId,
            nextToken = nextFocusToken(),
        )
        val serialized = RichMarkdownCodec.serializeBlocksToMarkdown(next.blocks)
        if (serialized != current.bodyMarkdown) {
            updateDraftableState {
                withBlockEditorState(next, syncBodyMarkdown = true)
            }
        } else {
            _uiState.update { state ->
                state.withBlockEditorState(next, syncBodyMarkdown = false)
            }
        }
    }

    fun consumeFocusRequest(token: Long) {
        _uiState.update { current ->
            if (current.pendingFocusRequest?.token == token) {
                current.copy(pendingFocusRequest = null)
            } else {
                current
            }
        }
    }

    fun toggleMood(level: Int?) {
        val mood = Mood.fromLevel(level)
        updateDraftableState { copy(selectedMood = mood) }
    }

    fun toggleFavorite() {
        updateDraftableState { copy(isFavorite = !isFavorite) }
    }

    fun addTag(rawName: String) {
        val cleaned = rawName.trim().trimStart('#').trim()
        if (cleaned.isEmpty()) return
        updateDraftableState {
            if (tags.any { it.name.equals(cleaned, ignoreCase = true) }) {
                this
            } else {
                val existing = availableTags.firstOrNull {
                    it.name.equals(cleaned, ignoreCase = true)
                }
                val newTag = existing ?: Tag(
                    id = idGenerator.newId(),
                    name = cleaned,
                )
                copy(tags = tags + newTag)
            }
        }
    }

    fun removeTag(name: String) {
        updateDraftableState {
            copy(tags = tags.filterNot { it.name.equals(name, ignoreCase = true) })
        }
    }

    fun onMediaSelected(uriStrings: List<String>) {
        if (uriStrings.isEmpty()) return
        viewModelScope.launch {
            val stateSnapshot = _uiState.value
            val imported = mutableListOf<MediaAttachment>()
            var nextOrder = stateSnapshot.attachments.size
            var firstError: String? = null

            for (uri in uriStrings) {
                when (
                    val result = importMediaUseCase(
                        entryId = stateSnapshot.entryId,
                        sourceUriString = uri,
                        displayOrder = nextOrder,
                    )
                ) {
                    is Try.Success -> {
                        imported.add(result.value)
                        nextOrder++
                    }
                    is Try.Failure -> {
                        if (firstError == null) {
                            firstError = result.error.message
                        }
                    }
                }
            }

            if (imported.isNotEmpty()) {
                updateDraftableState {
                    copy(
                        attachments = attachments + imported,
                        errorMessage = firstError,
                    )
                }
            } else if (firstError != null) {
                _uiState.update { it.copy(errorMessage = firstError) }
            }
        }
    }

    fun removeAttachment(id: String) {
        updateDraftableState {
            copy(attachments = attachments.filterNot { it.id == id })
        }
    }

    fun openAudioRecorder() {
        _uiState.update { it.copy(showAudioRecorderSheet = true) }
    }

    fun dismissAudioRecorder() {
        _uiState.update { it.copy(showAudioRecorderSheet = false) }
    }

    fun onAudioRecorded(filePath: String, durationMs: Long) {
        viewModelScope.launch {
            val snapshot = _uiState.value
            when (
                val result = registerRecordedAudioUseCase(
                    entryId = snapshot.entryId,
                    filePath = filePath,
                    durationMs = durationMs,
                    displayOrder = snapshot.attachments.size,
                )
            ) {
                is Try.Success -> {
                    updateDraftableState {
                        copy(
                            attachments = attachments + result.value,
                            showAudioRecorderSheet = false,
                        )
                    }
                }
                is Try.Failure -> {
                    _uiState.update {
                        it.copy(
                            showAudioRecorderSheet = false,
                            errorMessage = result.error.message,
                        )
                    }
                }
            }
        }
    }

    fun openCamera() {
        _uiState.update { it.copy(showCameraDialog = true) }
    }

    fun dismissCamera() {
        _uiState.update { it.copy(showCameraDialog = false) }
    }

    fun openInkDialog(existing: InkDrawing? = null) {
        _uiState.update {
            it.copy(
                showInkDialog = true,
                editingDrawing = existing,
            )
        }
    }

    fun dismissInkDialog() {
        _uiState.update {
            it.copy(
                showInkDialog = false,
                editingDrawing = null,
            )
        }
    }

    fun onDrawingSaved(drawing: InkDrawing) {
        updateDraftableState {
            val existingIndex = drawings.indexOfFirst { it.id == drawing.id }
            val updatedDrawings = if (existingIndex >= 0) {
                drawings.toMutableList().apply { set(existingIndex, drawing) }
            } else {
                drawings + drawing
            }
            copy(
                drawings = updatedDrawings,
                showInkDialog = false,
                editingDrawing = null,
            )
        }
    }

    fun removeDrawing(drawingId: String) {
        updateDraftableState {
            copy(drawings = drawings.filterNot { it.id == drawingId })
        }
    }

    fun openAiSheet() {
        _uiState.update { it.copy(showAiSheet = true) }
    }

    fun dismissAiSheet() {
        _uiState.update { it.copy(showAiSheet = false) }
    }

    fun applyAutoFormattedBody(formatted: String) {
        val cleaned = formatted.trim()
        if (cleaned.isEmpty()) return
        updateDraftableState {
            val editorState = BlockEditorReducer.fromMarkdown(
                markdown = cleaned,
                idProvider = idGenerator::newId,
                focusEnd = false,
            )
            copy(
                bodyMarkdown = cleaned,
                showAiSheet = false,
                errorMessage = null,
            ).withBlockEditorState(editorState, syncBodyMarkdown = false)
        }
    }

    fun insertReflectionBlock(reflection: String, heading: String = DEFAULT_REFLECTION_HEADING) {
        val cleaned = reflection.trim()
        if (cleaned.isEmpty()) return
        val quotedBody = cleaned.lines().joinToString("\n") { line ->
            if (line.isBlank()) ">" else "> $line"
        }
        val block = "> **$heading**\n$quotedBody"
        updateDraftableState {
            val nextBody = if (bodyMarkdown.isBlank()) {
                block
            } else {
                "${bodyMarkdown.trimEnd()}\n\n$block"
            }
            val editorState = BlockEditorReducer.fromMarkdown(
                markdown = nextBody,
                idProvider = idGenerator::newId,
                focusEnd = true,
                token = nextFocusToken(),
            )
            copy(
                bodyMarkdown = nextBody,
                showAiSheet = false,
                errorMessage = null,
            ).withBlockEditorState(editorState, syncBodyMarkdown = false)
        }
    }

    fun onPhotoCaptured(
        tempFilePath: String,
        saveToDeviceGallery: Boolean = _uiState.value.saveCapturedPhotosToGallery,
    ) {
        viewModelScope.launch {
            val snapshot = _uiState.value
            when (
                val result = importCapturedPhotoUseCase(
                    entryId = snapshot.entryId,
                    tempFilePath = tempFilePath,
                    displayOrder = snapshot.attachments.size,
                    saveToDeviceGallery = saveToDeviceGallery,
                )
            ) {
                is Try.Success -> {
                    updateDraftableState {
                        copy(
                            attachments = attachments + result.value,
                            showCameraDialog = false,
                        )
                    }
                }
                is Try.Failure -> {
                    _uiState.update {
                        it.copy(
                            showCameraDialog = false,
                            errorMessage = result.error.message,
                        )
                    }
                }
            }
        }
    }

    fun openLocationSheet() {
        _uiState.update { it.copy(showLocationSheet = true) }
    }

    fun dismissLocationSheet() {
        _uiState.update { it.copy(showLocationSheet = false, isLoadingLocation = false) }
    }

    fun fetchCurrentLocation() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingLocation = true, errorMessage = null) }
            when (val result = getCurrentLocationUseCase()) {
                is Try.Success -> {
                    updateDraftableState {
                        copy(
                            location = result.value,
                            isLoadingLocation = false,
                        )
                    }
                }
                is Try.Failure -> {
                    _uiState.update {
                        it.copy(
                            isLoadingLocation = false,
                            errorMessage = result.error.message,
                        )
                    }
                }
            }
        }
    }

    fun setLocation(snapshot: LocationSnapshot) {
        updateDraftableState {
            copy(
                location = snapshot.copy(placeName = snapshot.placeName.trim()),
                showLocationSheet = false,
            )
        }
    }

    fun clearLocation() {
        updateDraftableState {
            copy(
                location = null,
                showLocationSheet = false,
            )
        }
    }

    fun openHealthSheet() {
        _uiState.update { it.copy(showHealthSheet = true) }
        viewModelScope.launch {
            val availability = checkHealthAvailabilityUseCase()
            _uiState.update { it.copy(healthAvailability = availability) }
        }
    }

    fun dismissHealthSheet() {
        _uiState.update { it.copy(showHealthSheet = false, isLoadingHealth = false) }
    }

    fun importHealthFromConnect() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingHealth = true, errorMessage = null) }
            when (val result = fetchDailyHealthSnapshotUseCase(_uiState.value.createdAtEpochMs)) {
                is Try.Success -> {
                    val snapshot = result.value
                    if (snapshot != null && snapshot.hasData) {
                        updateDraftableState {
                            copy(
                                health = snapshot,
                                isLoadingHealth = false,
                                showHealthSheet = false,
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoadingHealth = false,
                                errorMessageRes = StringsR.string.editor_health_no_data,
                            )
                        }
                    }
                }
                is Try.Failure -> {
                    _uiState.update {
                        it.copy(
                            isLoadingHealth = false,
                            errorMessage = result.error.message,
                        )
                    }
                }
            }
        }
    }

    fun saveManualHealth(steps: Int, sleepMinutes: Int, activeMinutes: Int) {
        val safeSteps = steps.coerceAtLeast(0)
        val safeSleep = sleepMinutes.coerceAtLeast(0)
        val safeActive = activeMinutes.coerceAtLeast(0)
        val snapshot = HealthSnapshot(
            stepsCount = safeSteps,
            sleepMinutes = safeSleep,
            activeMinutes = safeActive,
            source = HealthSource.MANUAL,
        ).takeIf { it.hasData }
        updateDraftableState {
            copy(
                health = snapshot,
                showHealthSheet = false,
            )
        }
    }

    fun clearHealth() {
        updateDraftableState {
            copy(
                health = null,
                showHealthSheet = false,
            )
        }
    }

    fun openPromptSheet() {
        val current = _uiState.value
        val context = buildReflectionContext(
            categoryFilter = current.promptCategoryFilter,
            seedOffset = current.promptRefreshSeed,
        )
        _uiState.update {
            it.copy(
                showPromptSheet = true,
                suggestedPrompts = getReflectionPromptsUseCase.suggestPrompts(context),
                templates = getReflectionPromptsUseCase.getTemplates(),
            )
        }
    }

    fun dismissPromptSheet() {
        _uiState.update { it.copy(showPromptSheet = false) }
    }

    fun filterPromptCategory(category: PromptCategory?) {
        val nextSeed = 0
        val context = buildReflectionContext(
            categoryFilter = category,
            seedOffset = nextSeed,
        )
        _uiState.update {
            it.copy(
                promptCategoryFilter = category,
                promptRefreshSeed = nextSeed,
                suggestedPrompts = getReflectionPromptsUseCase.suggestPrompts(context),
            )
        }
    }

    fun refreshPrompts() {
        val current = _uiState.value
        val nextSeed = current.promptRefreshSeed + 1
        val context = buildReflectionContext(
            categoryFilter = current.promptCategoryFilter,
            seedOffset = nextSeed,
        )
        _uiState.update {
            it.copy(
                promptRefreshSeed = nextSeed,
                suggestedPrompts = getReflectionPromptsUseCase.suggestPrompts(context),
            )
        }
    }

    fun insertPromptText(prompt: WritingPrompt) {
        val insertion = if (prompt.isTemplate) {
            prompt.text
        } else {
            "> ${prompt.text}\n\n"
        }
        updateDraftableState {
            val nextBody = if (bodyMarkdown.isBlank()) {
                insertion
            } else {
                "${bodyMarkdown.trimEnd()}\n\n$insertion"
            }
            val editorState = BlockEditorReducer.fromMarkdown(
                markdown = nextBody,
                idProvider = idGenerator::newId,
                focusEnd = true,
                token = nextFocusToken(),
            )
            copy(
                bodyMarkdown = nextBody,
                showPromptSheet = false,
                errorMessage = null,
            ).withBlockEditorState(editorState, syncBodyMarkdown = false)
        }
    }

    fun setTagSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showTagSheet = visible) }
    }

    fun openCollectionSheet() {
        _uiState.update { it.copy(showCollectionSheet = true) }
    }

    fun dismissCollectionSheet() {
        _uiState.update { it.copy(showCollectionSheet = false) }
    }

    fun toggleCollection(collectionId: String) {
        updateDraftableState {
            val updatedIds = if (collectionId in selectedCollectionIds) {
                selectedCollectionIds - collectionId
            } else {
                selectedCollectionIds + collectionId
            }
            copy(selectedCollectionIds = updatedIds)
        }
    }

    fun setMoodSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showMoodSheet = visible) }
    }

    fun openAddElementSheet() {
        _uiState.update { it.copy(showAddElementSheet = true) }
    }

    fun dismissAddElementSheet() {
        _uiState.update { it.copy(showAddElementSheet = false) }
    }

    fun openPersonalizationSheet() {
        _uiState.update { it.copy(showPersonalizationSheet = true) }
    }

    fun dismissPersonalizationSheet() {
        _uiState.update { it.copy(showPersonalizationSheet = false) }
    }

    fun updateFontStyle(fontStyle: EntryFontStyle) {
        updateDraftableState {
            copy(entryStyle = entryStyle.copy(fontStyle = fontStyle))
        }
    }

    fun updateColorTheme(colorTheme: EntryColorTheme) {
        updateDraftableState {
            copy(entryStyle = entryStyle.copy(colorTheme = colorTheme))
        }
    }

    fun updateLayoutStyle(layoutStyle: EntryLayoutStyle) {
        updateDraftableState {
            copy(entryStyle = entryStyle.copy(layoutStyle = layoutStyle))
        }
    }

    fun updateBackgroundStyle(backgroundStyle: EntryBackgroundStyle) {
        updateDraftableState {
            copy(entryStyle = entryStyle.copy(backgroundStyle = backgroundStyle))
        }
    }

    fun resetEntryStyle() {
        updateDraftableState {
            copy(entryStyle = EntryStyle())
        }
    }

    fun dismissUnsavedDialog() {
        _uiState.update { it.copy(showUnsavedDialog = false) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null, errorMessageRes = null) }
    }

    fun save() {
        val current = _uiState.value
        if (current.isSaving) return
        autoSaveJob?.cancel()
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSaving = true,
                    showUnsavedDialog = false,
                    errorMessage = null,
                )
            }
            val entry = current.toDomainEntry(isDraft = false, nowEpochMs = clock.nowEpochMillis())
            when (val result = saveEntryUseCase(entry)) {
                is Try.Success -> {
                    syncCollectionsForEntry(entry.id, current.selectedCollectionIds)
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            isDraftSavedIndicator = false,
                            hasUnsavedChanges = false,
                            savedSuccessfully = true,
                        )
                    }
                    initialSnapshot = _uiState.value.toSnapshot()
                }
                is Try.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = result.error.message,
                        )
                    }
                }
            }
        }
    }

    fun saveDraftImmediately() {
        val current = _uiState.value
        if (current.isEditingExisting || current.isSaving || current.savedSuccessfully) return
        if (!current.hasUnsavedChanges) return
        autoSaveJob?.cancel()
        viewModelScope.launch {
            persistDraft(current)
        }
    }

    fun requestExit() {
        autoSaveJob?.cancel()
        val current = _uiState.value
        if (current.isSaving || current.savedSuccessfully) {
            _events.trySend(EditorEvent.Exit)
            return
        }
        viewModelScope.launch {
            if (current.hasUnsavedChanges) {
                val draftEntry = current.toDomainEntry(
                    isDraft = true,
                    nowEpochMs = clock.nowEpochMillis(),
                )
                if (draftEntry.hasContent) {
                    if (saveDraftUseCase(draftEntry) is Try.Success) {
                        syncCollectionsForEntry(draftEntry.id, current.selectedCollectionIds)
                    }
                } else if (!current.isEditingExisting) {
                    discardDraftUseCase(current.entryId)
                }
            }
            _events.send(EditorEvent.Exit)
        }
    }

    fun discardAndExit() {
        autoSaveJob?.cancel()
        val current = _uiState.value
        _uiState.update { it.copy(showUnsavedDialog = false) }
        viewModelScope.launch {
            if (!current.isEditingExisting) {
                discardDraftUseCase(current.entryId)
            }
            _events.send(EditorEvent.Exit)
        }
    }

    fun saveAsDraftAndExit() {
        autoSaveJob?.cancel()
        val current = _uiState.value
        _uiState.update { it.copy(showUnsavedDialog = false) }
        viewModelScope.launch {
            if (!current.isEditingExisting) {
                persistDraft(current)
            }
            _events.send(EditorEvent.Exit)
        }
    }

    private fun buildReflectionContext(
        categoryFilter: PromptCategory?,
        seedOffset: Int,
    ): ReflectionContext {
        val hourOfDay = Instant.ofEpochMilli(clock.nowEpochMillis())
            .atZone(ZoneId.systemDefault())
            .hour
        return ReflectionContext(
            hourOfDay = hourOfDay,
            selectedGoals = selectedGoals,
            recentAverageMood = _uiState.value.selectedMood?.level?.toFloat(),
            categoryFilter = categoryFilter,
            seedOffset = seedOffset,
        )
    }

    private fun nextFocusToken(): Long = ++focusTokenCounter

    private fun EditorUiState.toBlockEditorState(): BlockEditorState = BlockEditorState(
        blocks = blocks,
        focusedBlockId = focusedBlockId,
        selectionStart = focusedSelectionStart,
        selectionEnd = focusedSelectionEnd,
        activeInlineStyles = activeInlineStyles,
        focusRequest = pendingFocusRequest,
    )

    private fun EditorUiState.withBlockEditorState(
        editorState: BlockEditorState,
        syncBodyMarkdown: Boolean,
    ): EditorUiState = copy(
        blocks = editorState.blocks,
        focusedBlockId = editorState.focusedBlockId,
        focusedSelectionStart = editorState.selectionStart,
        focusedSelectionEnd = editorState.selectionEnd,
        activeInlineStyles = editorState.activeInlineStyles,
        pendingFocusRequest = editorState.focusRequest,
        bodyMarkdown = if (syncBodyMarkdown) {
            RichMarkdownCodec.serializeBlocksToMarkdown(editorState.blocks)
        } else {
            bodyMarkdown
        },
    )

    private fun updateDraftableState(transform: EditorUiState.() -> EditorUiState) {
        var changed = false
        _uiState.update { current ->
            val updated = current.transform()
            if (updated == current) {
                current
            } else {
                changed = true
                val unsaved = updated.toSnapshot() != initialSnapshot
                updated.copy(
                    hasUnsavedChanges = unsaved,
                    isDraftSavedIndicator = if (unsaved) false else updated.isDraftSavedIndicator,
                )
            }
        }
        if (changed) {
            scheduleAutoSave()
        }
    }

    private fun scheduleAutoSave() {
        val current = _uiState.value
        if (current.isEditingExisting || current.savedSuccessfully) return
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(DRAFT_AUTO_SAVE_DELAY_MS)
            persistDraft(_uiState.value)
        }
    }

    private suspend fun persistDraft(snapshot: EditorUiState) {
        if (snapshot.isEditingExisting || snapshot.savedSuccessfully) return
        val draft = snapshot.toDomainEntry(isDraft = true, nowEpochMs = clock.nowEpochMillis())
        when (saveDraftUseCase(draft)) {
            is Try.Success -> {
                if (draft.hasContent) {
                    syncCollectionsForEntry(draft.id, snapshot.selectedCollectionIds)
                }
                _uiState.update {
                    it.copy(isDraftSavedIndicator = draft.hasContent)
                }
            }
            is Try.Failure -> {
                // Keep unsaved state intact without interrupting writing flow.
            }
        }
    }

    private suspend fun syncCollectionsForEntry(entryId: String, desiredIds: Set<String>) {
        val persistedIds = runCatching {
            observeEntryCollectionIdsUseCase(entryId).first()
        }.getOrElse { persistedCollectionIds }
        val diffIds = (persistedIds - desiredIds) + (desiredIds - persistedIds)
        for (collectionId in diffIds) {
            when (val result = toggleEntryCollectionUseCase(entryId, collectionId)) {
                is Try.Success -> {
                    persistedCollectionIds = if (result.value) {
                        persistedCollectionIds + collectionId
                    } else {
                        persistedCollectionIds - collectionId
                    }
                }
                is Try.Failure -> {
                    // Ignore collection sync failures if a collection was removed concurrently.
                }
            }
        }
    }

    fun openSongPickerSheet() {
        _uiState.update {
            it.copy(
                showSongPickerSheet = true,
                songPickerError = null,
                resolvedSongDraft = null,
            )
        }
    }

    fun dismissSongPickerSheet() {
        songSearchJob?.cancel()
        _uiState.update {
            it.copy(
                showSongPickerSheet = false,
                isSearchingSongs = false,
                isResolvingSongLink = false,
                songPickerError = null,
                resolvedSongDraft = null,
            )
        }
    }

    fun selectPreferredMusicProvider(provider: MusicProvider) {
        _uiState.update { it.copy(preferredMusicProvider = provider) }
        viewModelScope.launch {
            setPreferredMusicProviderUseCase(provider)
        }
    }

    fun onSongSearchQueryChanged(query: String) {
        songSearchJob?.cancel()
        _uiState.update {
            it.copy(
                songSearchQuery = query,
                songPickerError = null,
                isSearchingSongs = query.trim().length >= SearchSongsUseCase.MIN_QUERY_LENGTH,
                songSearchResults = if (query.trim().length < SearchSongsUseCase.MIN_QUERY_LENGTH) {
                    emptyList()
                } else {
                    it.songSearchResults
                },
            )
        }
        if (query.trim().length < SearchSongsUseCase.MIN_QUERY_LENGTH) return
        songSearchJob = viewModelScope.launch {
            delay(SONG_SEARCH_DEBOUNCE_MS)
            when (val result = searchSongsUseCase(query)) {
                is Try.Success -> _uiState.update {
                    it.copy(
                        songSearchResults = result.value,
                        isSearchingSongs = false,
                        songPickerError = null,
                    )
                }
                is Try.Failure -> _uiState.update {
                    it.copy(
                        songSearchResults = emptyList(),
                        isSearchingSongs = false,
                        songPickerError = result.error.message,
                    )
                }
            }
        }
    }

    fun requestSongPreviewThumbnail(artworkUrl: String) {
        if (artworkUrl in _uiState.value.songPreviewThumbnails) return
        viewModelScope.launch {
            val localPath = fetchSongPreviewThumbnailUseCase(artworkUrl) ?: return@launch
            _uiState.update { state ->
                state.copy(songPreviewThumbnails = state.songPreviewThumbnails + (artworkUrl to localPath))
            }
        }
    }

    fun attachSongFromSearch(candidate: SongSearchCandidate) {
        val current = _uiState.value
        if (current.isAttachingSong) return
        viewModelScope.launch {
            _uiState.update { it.copy(isAttachingSong = true, songPickerError = null) }
            when (
                val result = attachSongToEntryUseCase.fromSearchCandidate(
                    entryId = current.entryId,
                    candidate = candidate,
                    provider = current.preferredMusicProvider,
                    currentCount = current.songs.size,
                )
            ) {
                is Try.Success -> {
                    val attached = result.value
                    updateDraftableState {
                        copy(
                            songs = songs + attached,
                            showSongPickerSheet = false,
                            isAttachingSong = false,
                            songSearchQuery = "",
                            songSearchResults = emptyList(),
                            songPickerError = null,
                            resolvedSongDraft = null,
                        )
                    }
                }
                is Try.Failure -> _uiState.update {
                    it.copy(
                        isAttachingSong = false,
                        songPickerError = result.error.message,
                    )
                }
            }
        }
    }

    fun resolveSongLink(rawUrl: String) {
        if (_uiState.value.isResolvingSongLink) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isResolvingSongLink = true,
                    songPickerError = null,
                    resolvedSongDraft = null,
                )
            }
            when (val result = resolveSongLinkUseCase(rawUrl)) {
                is Try.Success -> _uiState.update {
                    it.copy(
                        isResolvingSongLink = false,
                        resolvedSongDraft = result.value,
                        preferredMusicProvider = result.value.provider,
                    )
                }
                is Try.Failure -> _uiState.update {
                    it.copy(
                        isResolvingSongLink = false,
                        songPickerError = result.error.message,
                    )
                }
            }
        }
    }

    fun clearResolvedSongDraft() {
        _uiState.update { it.copy(resolvedSongDraft = null, songPickerError = null) }
    }

    fun attachSongFromDraft(draft: ResolvedSongDraft) {
        val current = _uiState.value
        if (current.isAttachingSong) return
        viewModelScope.launch {
            _uiState.update { it.copy(isAttachingSong = true, songPickerError = null) }
            when (
                val result = attachSongToEntryUseCase.fromDraft(
                    entryId = current.entryId,
                    draft = draft,
                    currentCount = current.songs.size,
                )
            ) {
                is Try.Success -> {
                    val attached = result.value
                    updateDraftableState {
                        copy(
                            songs = songs + attached,
                            showSongPickerSheet = false,
                            isAttachingSong = false,
                            resolvedSongDraft = null,
                            songPickerError = null,
                        )
                    }
                }
                is Try.Failure -> _uiState.update {
                    it.copy(
                        isAttachingSong = false,
                        songPickerError = result.error.message,
                    )
                }
            }
        }
    }

    fun removeSong(songId: String) {
        updateDraftableState {
            copy(
                songs = songs
                    .filterNot { it.id == songId }
                    .mapIndexed { index, song -> song.copy(displayOrder = index) },
            )
        }
    }

    private fun EditorUiState.toDomainEntry(
        isDraft: Boolean,
        nowEpochMs: Long,
    ): JournalEntry = JournalEntry(
        id = entryId,
        title = title,
        bodyMarkdown = bodyMarkdown,
        mood = selectedMood,
        tags = tags,
        attachments = attachments,
        isFavorite = isFavorite,
        isDraft = isDraft,
        createdAtEpochMs = createdAtEpochMs,
        updatedAtEpochMs = nowEpochMs,
        location = location,
        health = health,
        drawings = drawings,
        songs = songs,
        style = entryStyle,
    )

    private fun EditorUiState.toSnapshot(): EntrySnapshot = EntrySnapshot(
        title = title,
        bodyMarkdown = bodyMarkdown,
        mood = selectedMood,
        tagNames = tags.mapTo(mutableSetOf()) { it.name.lowercase() },
        collectionIds = selectedCollectionIds,
        attachmentIds = attachments.mapTo(mutableSetOf()) { it.id },
        drawingSignatures = drawings.mapTo(mutableSetOf()) {
            "${it.id}:${it.strokesJsonPath}:${it.previewPath}:${it.strokeCount}"
        },
        songSignatures = songs.mapTo(mutableSetOf()) {
            "${it.id}:${it.provider.name}:${it.title}:${it.artist}:${it.externalUrl}"
        },
        location = location,
        health = health,
        isFavorite = isFavorite,
        entryStyle = entryStyle,
    )

    companion object {
        const val DRAFT_AUTO_SAVE_DELAY_MS = 3_000L
        const val SONG_SEARCH_DEBOUNCE_MS = 380L
        private const val DEFAULT_REFLECTION_HEADING = "AI reflection"
    }
}
