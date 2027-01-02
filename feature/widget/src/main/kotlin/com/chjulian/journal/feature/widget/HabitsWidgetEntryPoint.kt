package com.chjulian.journal.feature.widget

import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.domain.repository.WidgetSyncNotifier
import com.chjulian.journal.domain.usecase.ObserveHabitsOverviewUseCase
import com.chjulian.journal.domain.usecase.ToggleOrIncrementHabitUseCase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface HabitsWidgetEntryPoint {
    fun observeHabitsOverviewUseCase(): ObserveHabitsOverviewUseCase
    fun toggleOrIncrementHabitUseCase(): ToggleOrIncrementHabitUseCase
    fun widgetSyncNotifier(): WidgetSyncNotifier
    fun clock(): Clock
}
