package com.chjulian.journal.feature.memories

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.core.time.IdGenerator
import com.chjulian.journal.domain.model.CollectionIconKey
import com.chjulian.journal.domain.model.JournalCollection
import com.chjulian.journal.domain.model.JournalEntry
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
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class MemoriesTab(@StringRes val labelRes: Int) {
    GALLERY(StringsR.string.memories_tab_gallery),
    MAP(StringsR.string.memories_tab_map),
    COLLECTIONS(StringsR.string.memories_tab_collections),
    CAPSULES(StringsR.string.memories_tab_capsules),
}

enum class GalleryMediaFilter(@StringRes val labelRes: Int) {
    ALL(StringsR.string.memories_filter_all),
    PHOTOS(StringsR.string.memories_filter_photos),
    VIDEOS(StringsR.string.memories_filter_videos),
    DRAWINGS(StringsR.string.memories_filter_drawings),
}

sealed interface MemoriesStatusMessage {
    data class Resource(@StringRes val resId: Int) : MemoriesStatusMessage
    data class Text(val value: String) : MemoriesStatusMessage
}

// Not annotated @Immutable / @Stable because it holds List collections.
data class MemoriesUiState(
    val activeTab: MemoriesTab = MemoriesTab.GALLERY,
    val galleryFilter: GalleryMediaFilter = GalleryMediaFilter.ALL,
    val overview: MemoriesOverview = MemoriesOverview(),
    val selectedMapPinId: String? = null,
    val selectedCollection: JournalCollection? = null,
    val entriesInSelectedCollection: List<JournalEntry> = emptyList(),
    val allPublishedEntries: List<JournalEntry> = emptyList(),
    val editingCollection: JournalCollection? = null,
    val showCollectionEditorSheet: Boolean = false,
    val showSealCapsuleSheet: Boolean = false,
    val openedCapsule: TimeCapsule? = null,
    val nowEpochMs: Long = 0L,
    val isLoading: Boolean = true,
    val statusMessage: MemoriesStatusMessage? = null,
)

@HiltViewModel
class MemoriesViewModel @Inject constructor(
    private val observeMemoriesOverview: ObserveMemoriesOverviewUseCase,
    private val observeEntriesInCollection: ObserveEntriesInCollectionUseCase,
    private val observeEntries: ObserveEntriesUseCase,
    private val saveCollectionUseCase: SaveCollectionUseCase,
    private val deleteCollectionUseCase: DeleteCollectionUseCase,
    private val toggleEntryCollectionUseCase: ToggleEntryCollectionUseCase,
    private val sealTimeCapsuleUseCase: SealTimeCapsuleUseCase,
    private val openTimeCapsuleUseCase: OpenTimeCapsuleUseCase,
    private val convertCapsuleToEntryUseCase: ConvertCapsuleToEntryUseCase,
    private val deleteTimeCapsuleUseCase: DeleteTimeCapsuleUseCase,
    private val clock: Clock,
    private val idGenerator: IdGenerator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MemoriesUiState(nowEpochMs = clock.nowEpochMillis()))
    val uiState: StateFlow<MemoriesUiState> = _uiState.asStateFlow()

    private var collectionEntriesJob: Job? = null

    init {
        viewModelScope.launch {
            observeMemoriesOverview().collect { overview ->
                val now = clock.nowEpochMillis()
                _uiState.update { state ->
                    val nextSelectedPinId = when {
                        state.selectedMapPinId != null &&
                            overview.mapPins.any { it.entryId == state.selectedMapPinId } ->
                            state.selectedMapPinId
                        else -> overview.mapPins.firstOrNull()?.entryId
                    }
                    val updatedSelectedCollection = state.selectedCollection?.let { current ->
                        overview.collections.firstOrNull { it.id == current.id }
                    }
                    val updatedOpenedCapsule = state.openedCapsule?.let { current ->
                        overview.capsules.firstOrNull { it.id == current.id } ?: current
                    }
                    state.copy(
                        overview = overview,
                        selectedMapPinId = nextSelectedPinId,
                        selectedCollection = updatedSelectedCollection,
                        openedCapsule = updatedOpenedCapsule,
                        nowEpochMs = now,
                        isLoading = false,
                    )
                }
            }
        }
        viewModelScope.launch {
            observeEntries().collect { entries ->
                val published = entries
                    .filter { !it.isDraft && it.deletedAtEpochMs == null }
                    .sortedByDescending { it.createdAtEpochMs }
                _uiState.update { it.copy(allPublishedEntries = published) }
            }
        }
    }

    fun selectTab(tab: MemoriesTab) {
        _uiState.update { it.copy(activeTab = tab, nowEpochMs = clock.nowEpochMillis()) }
    }

    fun selectGalleryFilter(filter: GalleryMediaFilter) {
        _uiState.update { it.copy(galleryFilter = filter) }
    }

    fun selectMapPin(pinId: String?) {
        _uiState.update { it.copy(selectedMapPinId = pinId) }
    }

    fun openNewCollectionEditor() {
        _uiState.update {
            it.copy(
                editingCollection = null,
                showCollectionEditorSheet = true,
            )
        }
    }

    fun openEditCollectionEditor(collection: JournalCollection) {
        _uiState.update {
            it.copy(
                editingCollection = collection,
                showCollectionEditorSheet = true,
            )
        }
    }

    fun dismissCollectionEditor() {
        _uiState.update {
            it.copy(
                editingCollection = null,
                showCollectionEditorSheet = false,
            )
        }
    }

    fun saveCollection(
        name: String,
        description: String,
        shapeToken: ProfileAvatarShape,
        colorSeedArgb: Long,
        iconKey: CollectionIconKey,
    ) {
        val existing = _uiState.value.editingCollection
        val now = clock.nowEpochMillis()
        val target = JournalCollection(
            id = existing?.id ?: idGenerator.newId(),
            name = name,
            description = description,
            shapeToken = shapeToken,
            colorSeedArgb = colorSeedArgb,
            iconKey = iconKey,
            entryCount = existing?.entryCount ?: 0,
            coverMediaPath = existing?.coverMediaPath,
            createdAtEpochMs = existing?.createdAtEpochMs ?: now,
            updatedAtEpochMs = now,
        )
        viewModelScope.launch {
            when (val result = saveCollectionUseCase(target)) {
                is Try.Success -> _uiState.update {
                    it.copy(
                        editingCollection = null,
                        showCollectionEditorSheet = false,
                        statusMessage = MemoriesStatusMessage.Resource(
                            if (existing == null) {
                                StringsR.string.memories_status_collection_created
                            } else {
                                StringsR.string.memories_status_collection_updated
                            },
                        ),
                    )
                }

                is Try.Failure -> _uiState.update {
                    it.copy(statusMessage = MemoriesStatusMessage.Text(result.error.message))
                }
            }
        }
    }

    fun deleteCollection(collectionId: String) {
        viewModelScope.launch {
            when (val result = deleteCollectionUseCase(collectionId)) {
                is Try.Success -> {
                    if (_uiState.value.selectedCollection?.id == collectionId) {
                        collectionEntriesJob?.cancel()
                        collectionEntriesJob = null
                    }
                    _uiState.update { state ->
                        state.copy(
                            editingCollection = null,
                            showCollectionEditorSheet = false,
                            selectedCollection = if (state.selectedCollection?.id == collectionId) null else state.selectedCollection,
                            entriesInSelectedCollection = if (state.selectedCollection?.id == collectionId) emptyList() else state.entriesInSelectedCollection,
                            statusMessage = MemoriesStatusMessage.Resource(StringsR.string.memories_status_collection_deleted),
                        )
                    }
                }

                is Try.Failure -> _uiState.update {
                    it.copy(statusMessage = MemoriesStatusMessage.Text(result.error.message))
                }
            }
        }
    }

    fun openCollectionDetail(collection: JournalCollection) {
        collectionEntriesJob?.cancel()
        _uiState.update {
            it.copy(
                selectedCollection = collection,
                entriesInSelectedCollection = emptyList(),
            )
        }
        collectionEntriesJob = viewModelScope.launch {
            observeEntriesInCollection(collection.id).collect { entries ->
                _uiState.update { state ->
                    if (state.selectedCollection?.id == collection.id) {
                        state.copy(entriesInSelectedCollection = entries)
                    } else {
                        state
                    }
                }
            }
        }
    }

    fun dismissCollectionDetail() {
        collectionEntriesJob?.cancel()
        collectionEntriesJob = null
        _uiState.update {
            it.copy(
                selectedCollection = null,
                entriesInSelectedCollection = emptyList(),
            )
        }
    }

    fun toggleEntryInSelectedCollection(entryId: String) {
        val collectionId = _uiState.value.selectedCollection?.id ?: return
        viewModelScope.launch {
            when (val result = toggleEntryCollectionUseCase(entryId = entryId, collectionId = collectionId)) {
                is Try.Success -> Unit
                is Try.Failure -> _uiState.update {
                    it.copy(statusMessage = MemoriesStatusMessage.Text(result.error.message))
                }
            }
        }
    }

    fun openSealCapsuleSheet() {
        _uiState.update {
            it.copy(
                showSealCapsuleSheet = true,
                nowEpochMs = clock.nowEpochMillis(),
            )
        }
    }

    fun dismissSealCapsuleSheet() {
        _uiState.update { it.copy(showSealCapsuleSheet = false) }
    }

    fun sealCapsule(
        title: String,
        body: String,
        mood: Mood?,
        unlockAtEpochMs: Long,
    ) {
        val now = clock.nowEpochMillis()
        val capsule = TimeCapsule(
            id = idGenerator.newId(),
            title = title,
            bodyMarkdown = body,
            mood = mood,
            createdAtEpochMs = now,
            unlockAtEpochMs = unlockAtEpochMs,
            openedAtEpochMs = null,
            convertedEntryId = null,
        )
        viewModelScope.launch {
            when (val result = sealTimeCapsuleUseCase(capsule)) {
                is Try.Success -> _uiState.update {
                    it.copy(
                        showSealCapsuleSheet = false,
                        nowEpochMs = clock.nowEpochMillis(),
                        statusMessage = MemoriesStatusMessage.Resource(StringsR.string.memories_status_capsule_sealed),
                    )
                }

                is Try.Failure -> _uiState.update {
                    it.copy(statusMessage = MemoriesStatusMessage.Text(result.error.message))
                }
            }
        }
    }

    fun openCapsule(capsuleId: String) {
        viewModelScope.launch {
            when (val result = openTimeCapsuleUseCase(capsuleId)) {
                is Try.Success -> _uiState.update {
                    it.copy(
                        openedCapsule = result.value,
                        nowEpochMs = clock.nowEpochMillis(),
                    )
                }

                is Try.Failure -> _uiState.update {
                    it.copy(
                        nowEpochMs = clock.nowEpochMillis(),
                        statusMessage = MemoriesStatusMessage.Text(result.error.message),
                    )
                }
            }
        }
    }

    fun dismissOpenedCapsule() {
        _uiState.update { it.copy(openedCapsule = null) }
    }

    fun convertCapsuleToEntry(
        capsuleId: String,
        onEntryCreated: (String) -> Unit,
    ) {
        viewModelScope.launch {
            when (val result = convertCapsuleToEntryUseCase(capsuleId)) {
                is Try.Success -> {
                    _uiState.update {
                        it.copy(
                            openedCapsule = null,
                            statusMessage = MemoriesStatusMessage.Resource(StringsR.string.memories_status_capsule_converted),
                        )
                    }
                    onEntryCreated(result.value)
                }

                is Try.Failure -> _uiState.update {
                    it.copy(statusMessage = MemoriesStatusMessage.Text(result.error.message))
                }
            }
        }
    }

    fun deleteCapsule(capsuleId: String) {
        viewModelScope.launch {
            when (val result = deleteTimeCapsuleUseCase(capsuleId)) {
                is Try.Success -> _uiState.update { state ->
                    state.copy(
                        openedCapsule = if (state.openedCapsule?.id == capsuleId) null else state.openedCapsule,
                        statusMessage = MemoriesStatusMessage.Resource(StringsR.string.memories_status_capsule_deleted),
                    )
                }

                is Try.Failure -> _uiState.update {
                    it.copy(statusMessage = MemoriesStatusMessage.Text(result.error.message))
                }
            }
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
