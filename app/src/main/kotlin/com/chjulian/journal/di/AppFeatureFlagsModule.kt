package com.chjulian.journal.di

import com.chjulian.journal.BuildConfig
import com.chjulian.journal.core.config.JournalFeatureFlags
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppFeatureFlagsModule {

    @Provides
    @Singleton
    fun provideJournalFeatureFlags(): JournalFeatureFlags = JournalFeatureFlags(
        cloudBackupEnabled = BuildConfig.CLOUD_BACKUP_ENABLED,
        appVersionName = BuildConfig.VERSION_NAME,
        appVersionCode = BuildConfig.VERSION_CODE,
        distributionFlavor = BuildConfig.FLAVOR,
    )
}
