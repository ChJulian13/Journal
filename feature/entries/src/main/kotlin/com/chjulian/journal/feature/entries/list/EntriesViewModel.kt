package com.chjulian.journal.feature.entries.list

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.domain.model.EntriesLayoutMode
import com.chjulian.journal.domain.model.EntryFilter
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.MediaLayoutMode
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.model.OnThisDayMemory
import com.chjulian.journal.domain.model.Tag
import com.chjulian.journal.domain.model.UserProfile
import com.chjulian.journal.domain.usecase.MoveToTrashUseCase
import com.chjulian.journal.domain.usecase.ObserveOnThisDayMemoriesUseCase
import com.chjulian.journal.domain.usecase.ObserveTagsUseCase
import com.chjulian.journal.domain.usecase.ObserveUserPreferencesUseCase
import com.chjulian.journal.domain.usecase.ObserveUserProfileUseCase
import com.chjulian.journal.domain.usecase.RestoreEntryUseCase
import com.chjulian.journal.domain.usecase.SearchEntriesUseCase
import com.chjulian.journal.domain.usecase.ToggleFavoriteUseCase
import com.chjulian.journal.resources.R as StringsR
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EntriesUiState(
    val entries: List<JournalEntry> = emptyList(),
    val availableTags: List<Tag> = emptyList(),
    val onThisDayMemories: List<OnThisDayMemory> = emptyList(),
    val filter: EntryFilter = EntryFilter(),
    val mediaLayoutMode: MediaLayoutMode = MediaLayoutMode.COMPACT,
    val entriesLayoutMode: EntriesLayoutMode = EntriesLayoutMode.CARDS,
    val userProfile: UserProfile = UserProfile(),
    val isLoading: Boolean = true,
    val selectedEntryId: String? = null,
)

sealed interface EntriesEvent {
    data class ShowUndoTrash(
        val entryId: String,
        @param:StringRes val messageRes: Int = StringsR.string.entries_moved_to_trash,
    ) : EntriesEvent
    data class ShowError(val message: String, val error: AppError? = null) : EntriesEvent
}

@HiltViewModel
class EntriesViewModel @Inject constructor(
    private val searchEntriesUseCase: SearchEntriesUseCase,
    observeTagsUseCase: ObserveTagsUseCase,
    observeUserPreferencesUseCase: ObserveUserPreferencesUseCase,
    observeOnThisDayMemoriesUseCase: ObserveOnThisDayMemoriesUseCase,
    observeUserProfileUseCase: ObserveUserProfileUseCase,
    private val toggleFavoriteUseCase: ToggleFavoriteUseCase,
    private val moveToTrashUseCase: MoveToTrashUseCase,
    private val restoreEntryUseCase: RestoreEntryUseCase,
) : ViewModel() {

    private val _filter = MutableStateFlow(EntryFilter())
    private val _selectedEntryId = MutableStateFlow<String?>(null)
    private val _events = Channel<EntriesEvent>(Channel.BUFFERED)
    val events: Flow<EntriesEvent> = _events.receiveAsFlow()

    @OptIn(FlowPreview::class)
    private val debouncedQuery: Flow<String> = _filter
        .map { it.query }
        .distinctUntilChanged()
        .debounce { query -> if (query.isBlank()) 0L else SEARCH_DEBOUNCE_MS }

    private val nonQueryFilter: Flow<EntryFilter> = _filter
        .map { it.copy(query = "") }
        .distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val entriesFlow: Flow<List<JournalEntry>> = combine(
        debouncedQuery,
        nonQueryFilter,
    ) { query, baseFilter ->
        baseFilter.copy(query = query)
    }.flatMapLatest { activeFilter ->
        searchEntriesUseCase(activeFilter)
    }

    val uiState: StateFlow<EntriesUiState> = combine(
        combine(
            _filter,
            _selectedEntryId,
            entriesFlow,
        ) { filter, selectedEntryId, entries ->
            Triple(filter, selectedEntryId, entries)
        },
        observeTagsUseCase(),
        observeUserPreferencesUseCase(),
        observeOnThisDayMemoriesUseCase(),
        observeUserProfileUseCase(),
    ) { (filter, selectedEntryId, entries), tags, preferences, memories, userProfile ->
        EntriesUiState(
            entries = entries,
            availableTags = tags,
            onThisDayMemories = memories,
            filter = filter,
            mediaLayoutMode = preferences.mediaLayoutMode,
            entriesLayoutMode = preferences.entriesLayoutMode,
            userProfile = userProfile,
            isLoading = false,
            selectedEntryId = selectedEntryId,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = EntriesUiState(),
    )

    fun updateQuery(query: String) {
        _filter.update { it.copy(query = query) }
    }

    fun toggleFavoritesOnly() {
        _filter.update { it.copy(favoritesOnly = !it.favoritesOnly) }
    }

    fun toggleWithAttachmentsOnly() {
        _filter.update { it.copy(withAttachmentsOnly = !it.withAttachmentsOnly) }
    }

    fun toggleDraftsOnly() {
        _filter.update { it.copy(draftsOnly = !it.draftsOnly) }
    }

    fun toggleMood(mood: Mood) {
        _filter.update { current ->
            val updated = if (mood in current.moods) current.moods - mood else current.moods + mood
            current.copy(moods = updated)
        }
    }

    fun toggleTag(tagName: String) {
        _filter.update { current ->
            val updated = if (tagName in current.tagNames) {
                current.tagNames - tagName
            } else {
                current.tagNames + tagName
            }
            current.copy(tagNames = updated)
        }
    }

    fun filterByEpochDay(epochDay: Long) {
        _filter.update { it.copy(exactEpochDay = epochDay) }
    }

    fun clearDayFilter() {
        _filter.update { it.copy(exactEpochDay = null) }
    }

    fun clearFilters() {
        _filter.value = EntryFilter()
    }

    fun applyQuickFilter(favoritesOnly: Boolean, draftsOnly: Boolean) {
        _filter.value = EntryFilter(favoritesOnly = favoritesOnly, draftsOnly = draftsOnly)
    }

    fun selectEntry(entryId: String?) {
        _selectedEntryId.value = entryId
    }

    fun toggleFavorite(entryId: String, currentlyFavorite: Boolean) {
        viewModelScope.launch {
            val result = toggleFavoriteUseCase(entryId, !currentlyFavorite)
            if (result is Try.Failure) {
                _events.send(EntriesEvent.ShowError(result.error.message, result.error))
            }
        }
    }

    fun moveToTrash(entryId: String) {
        viewModelScope.launch {
            when (val result = moveToTrashUseCase(entryId)) {
                is Try.Success -> {
                    if (_selectedEntryId.value == entryId) {
                        _selectedEntryId.value = null
                    }
                    _events.send(
                        EntriesEvent.ShowUndoTrash(
                            entryId = entryId,
                            messageRes = StringsR.string.entries_moved_to_trash,
                        ),
                    )
                }

                is Try.Failure -> {
                    _events.send(EntriesEvent.ShowError(result.error.message, result.error))
                }
            }
        }
    }

    fun undoTrash(entryId: String) {
        viewModelScope.launch {
            val result = restoreEntryUseCase(entryId)
            if (result is Try.Failure) {
                _events.send(EntriesEvent.ShowError(result.error.message, result.error))
            }
        }
    }

    companion object {
        const val SEARCH_DEBOUNCE_MS = 200L
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}
