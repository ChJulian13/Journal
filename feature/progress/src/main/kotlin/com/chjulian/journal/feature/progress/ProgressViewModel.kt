package com.chjulian.journal.feature.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chjulian.journal.domain.model.HabitMoodCorrelation
import com.chjulian.journal.domain.model.ProgressPeriod
import com.chjulian.journal.domain.model.ProgressSnapshot
import com.chjulian.journal.domain.usecase.ObserveHabitMoodCorrelationsUseCase
import com.chjulian.journal.domain.usecase.ObserveProgressUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.YearMonth
import javax.inject.Inject

data class ProgressUiState(
    val period: ProgressPeriod = ProgressPeriod.MONTH,
    val displayedMonth: YearMonth = YearMonth.now(),
    val snapshot: ProgressSnapshot = ProgressSnapshot(period = ProgressPeriod.MONTH),
    val habitMoodCorrelations: List<HabitMoodCorrelation> = emptyList(),
    val isLoading: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ProgressViewModel @Inject constructor(
    private val observeProgressUseCase: ObserveProgressUseCase,
    observeHabitMoodCorrelationsUseCase: ObserveHabitMoodCorrelationsUseCase,
) : ViewModel() {

    private val _period = MutableStateFlow(ProgressPeriod.MONTH)
    private val _displayedMonth = MutableStateFlow(YearMonth.now())

    private val progressFlow = combine(_period, _displayedMonth) { period, month ->
        period to month
    }.flatMapLatest { (period, month) ->
        observeProgressUseCase(
            period = period,
            displayedMonth = month,
        ).map { snapshot ->
            Triple(period, month, snapshot)
        }
    }

    val uiState: StateFlow<ProgressUiState> = combine(
        progressFlow,
        observeHabitMoodCorrelationsUseCase(),
    ) { (period, month, snapshot), correlations ->
        ProgressUiState(
            period = period,
            displayedMonth = month,
            snapshot = snapshot,
            habitMoodCorrelations = correlations,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProgressUiState(),
    )

    fun selectPeriod(period: ProgressPeriod) {
        _period.value = period
    }

    fun previousMonth() {
        _displayedMonth.update { it.minusMonths(1) }
    }

    fun nextMonth() {
        _displayedMonth.update { it.plusMonths(1) }
    }
}
