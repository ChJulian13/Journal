package com.chjulian.journal.feature.entries.trash

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.usecase.DeleteEntryPermanentlyUseCase
import com.chjulian.journal.domain.usecase.ObserveTrashEntriesUseCase
import com.chjulian.journal.domain.usecase.RestoreEntryUseCase
import com.chjulian.journal.feature.entries.ui.computeRemainingTrashDays
import com.chjulian.journal.resources.R as StringsR
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TrashEntryUi(
    val entry: JournalEntry,
    val remainingDays: Int,
)

data class TrashUiState(
    val items: List<TrashEntryUi> = emptyList(),
    val isLoading: Boolean = true,
)

sealed interface TrashEvent {
    data class ShowMessage(@param:StringRes val messageRes: Int) : TrashEvent
    data class ShowError(val message: String, val error: AppError? = null) : TrashEvent
}

@HiltViewModel
class TrashViewModel @Inject constructor(
    observeTrashEntriesUseCase: ObserveTrashEntriesUseCase,
    private val restoreEntryUseCase: RestoreEntryUseCase,
    private val deleteEntryPermanentlyUseCase: DeleteEntryPermanentlyUseCase,
    private val clock: Clock,
) : ViewModel() {

    private val _events = Channel<TrashEvent>(Channel.BUFFERED)
    val events: Flow<TrashEvent> = _events.receiveAsFlow()

    val uiState: StateFlow<TrashUiState> = observeTrashEntriesUseCase()
        .map { entries ->
            val now = clock.nowEpochMillis()
            TrashUiState(
                items = entries.map { entry ->
                    TrashEntryUi(
                        entry = entry,
                        remainingDays = computeRemainingTrashDays(
                            deletedAtEpochMs = entry.deletedAtEpochMs,
                            nowEpochMs = now,
                        ),
                    )
                },
                isLoading = false,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = TrashUiState(),
        )

    fun restore(entryId: String) {
        viewModelScope.launch {
            when (val result = restoreEntryUseCase(entryId)) {
                is Try.Success -> _events.send(
                    TrashEvent.ShowMessage(StringsR.string.entries_trash_restored),
                )
                is Try.Failure -> _events.send(
                    TrashEvent.ShowError(result.error.message, result.error),
                )
            }
        }
    }

    fun deletePermanently(entryId: String) {
        viewModelScope.launch {
            when (val result = deleteEntryPermanentlyUseCase(entryId)) {
                is Try.Success -> _events.send(
                    TrashEvent.ShowMessage(StringsR.string.entries_trash_deleted_permanently),
                )

                is Try.Failure -> _events.send(
                    TrashEvent.ShowError(result.error.message, result.error),
                )
            }
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}
