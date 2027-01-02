package com.chjulian.journal.feature.entries.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.richtext.RichBlockType
import com.chjulian.journal.core.richtext.RichMarkdownCodec
import com.chjulian.journal.domain.model.JournalCollection
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.MediaLayoutMode
import com.chjulian.journal.domain.usecase.MoveToTrashUseCase
import com.chjulian.journal.domain.usecase.ObserveCollectionsUseCase
import com.chjulian.journal.domain.usecase.ObserveEntryByIdUseCase
import com.chjulian.journal.domain.usecase.ObserveEntryCollectionIdsUseCase
import com.chjulian.journal.domain.usecase.ObserveUserPreferencesUseCase
import com.chjulian.journal.domain.usecase.SaveEntryUseCase
import com.chjulian.journal.domain.usecase.ToggleEntryCollectionUseCase
import com.chjulian.journal.domain.usecase.ToggleFavoriteUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

// Not annotated @Immutable / @Stable because it holds collections.
data class EntryDetailUiState(
    val entry: JournalEntry? = null,
    val mediaLayoutMode: MediaLayoutMode = MediaLayoutMode.COMPACT,
    val allCollections: List<JournalCollection> = emptyList(),
    val entryCollectionIds: Set<String> = emptySet(),
    val showCollectionsSheet: Boolean = false,
    val isLoading: Boolean = true,
    val notFound: Boolean = false,
)

sealed interface EntryDetailEvent {
    data object MovedToTrash : EntryDetailEvent
    data class ShowError(val message: String, val error: AppError? = null) : EntryDetailEvent
}

@HiltViewModel
class EntryDetailViewModel @Inject constructor(
    private val observeEntryByIdUseCase: ObserveEntryByIdUseCase,
    observeUserPreferencesUseCase: ObserveUserPreferencesUseCase,
    observeCollectionsUseCase: ObserveCollectionsUseCase,
    private val observeEntryCollectionIdsUseCase: ObserveEntryCollectionIdsUseCase,
    private val toggleEntryCollectionUseCase: ToggleEntryCollectionUseCase,
    private val toggleFavoriteUseCase: ToggleFavoriteUseCase,
    private val moveToTrashUseCase: MoveToTrashUseCase,
    private val saveEntryUseCase: SaveEntryUseCase,
) : ViewModel() {

    private val _entryId = MutableStateFlow<String?>(null)
    private val _showCollectionsSheet = MutableStateFlow(false)
    private val _events = Channel<EntryDetailEvent>(Channel.BUFFERED)
    val events: Flow<EntryDetailEvent> = _events.receiveAsFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val entryFlow: Flow<JournalEntry?> = _entryId
        .filterNotNull()
        .flatMapLatest { entryId -> observeEntryByIdUseCase(entryId) }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val entryCollectionIdsFlow: Flow<Set<String>> = _entryId
        .filterNotNull()
        .flatMapLatest { entryId -> observeEntryCollectionIdsUseCase(entryId) }

    val uiState: StateFlow<EntryDetailUiState> = combine(
        entryFlow,
        observeUserPreferencesUseCase(),
        observeCollectionsUseCase(),
        entryCollectionIdsFlow,
        _showCollectionsSheet,
    ) { entry, preferences, allCollections, entryCollectionIds, showCollectionsSheet ->
        EntryDetailUiState(
            entry = entry,
            mediaLayoutMode = preferences.mediaLayoutMode,
            allCollections = allCollections,
            entryCollectionIds = entryCollectionIds,
            showCollectionsSheet = showCollectionsSheet,
            isLoading = false,
            notFound = entry == null,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = EntryDetailUiState(),
    )

    fun loadEntry(entryId: String) {
        _entryId.value = entryId
    }

    fun openCollectionsSheet() {
        _showCollectionsSheet.value = true
    }

    fun dismissCollectionsSheet() {
        _showCollectionsSheet.value = false
    }

    fun toggleCollection(collectionId: String) {
        val currentEntryId = uiState.value.entry?.id ?: return
        viewModelScope.launch {
            val result = toggleEntryCollectionUseCase(currentEntryId, collectionId)
            if (result is Try.Failure) {
                _events.send(EntryDetailEvent.ShowError(result.error.message, result.error))
            }
        }
    }

    fun toggleFavorite() {
        val current = uiState.value.entry ?: return
        viewModelScope.launch {
            val result = toggleFavoriteUseCase(current.id, !current.isFavorite)
            if (result is Try.Failure) {
                _events.send(EntryDetailEvent.ShowError(result.error.message, result.error))
            }
        }
    }

    fun toggleChecklistItem(blockIndex: Int, checked: Boolean) {
        val current = uiState.value.entry ?: return
        val blocks = RichMarkdownCodec.parseMarkdownToBlocks(current.bodyMarkdown)
        if (blockIndex !in blocks.indices || blocks[blockIndex].type != RichBlockType.CHECKLIST) return
        val updatedBlocks = blocks.toMutableList().apply {
            this[blockIndex] = this[blockIndex].copy(checked = checked)
        }
        val updatedMarkdown = RichMarkdownCodec.serializeBlocksToMarkdown(updatedBlocks)
        viewModelScope.launch {
            val result = saveEntryUseCase(current.copy(bodyMarkdown = updatedMarkdown))
            if (result is Try.Failure) {
                _events.send(EntryDetailEvent.ShowError(result.error.message, result.error))
            }
        }
    }

    fun moveToTrash() {
        val current = uiState.value.entry ?: return
        viewModelScope.launch {
            when (val result = moveToTrashUseCase(current.id)) {
                is Try.Success -> _events.send(EntryDetailEvent.MovedToTrash)
                is Try.Failure -> _events.send(
                    EntryDetailEvent.ShowError(result.error.message, result.error),
                )
            }
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}
