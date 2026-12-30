package com.chjulian.journal.feature.widget.di

import com.chjulian.journal.domain.repository.WidgetSyncNotifier
import com.chjulian.journal.feature.widget.JournalWidgetSyncNotifier
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class WidgetDiModule {

    @Binds
    @Singleton
    abstract fun bindWidgetSyncNotifier(
        impl: JournalWidgetSyncNotifier,
    ): WidgetSyncNotifier
}
