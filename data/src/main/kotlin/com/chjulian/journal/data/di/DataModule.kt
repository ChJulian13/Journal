package com.chjulian.journal.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.chjulian.journal.core.coroutines.DispatcherProvider
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.core.time.IdGenerator
import com.chjulian.journal.core.time.SystemClock
import com.chjulian.journal.core.time.UuidGenerator
import com.chjulian.journal.data.ai.LocalAiRepositoryImpl
import com.chjulian.journal.data.assistant.LocalReflectionAssistant
import com.chjulian.journal.data.backup.BackupRepositoryImpl
import com.chjulian.journal.data.export.ExportRepositoryImpl
import com.chjulian.journal.data.health.HealthConnectRepositoryImpl
import com.chjulian.journal.data.i18n.JournalTextProviderImpl
import com.chjulian.journal.data.local.CollectionDao
import com.chjulian.journal.data.local.ContextSnapshotDao
import com.chjulian.journal.data.local.EntrySongDao
import com.chjulian.journal.data.local.HabitDao
import com.chjulian.journal.data.local.InkDrawingDao
import com.chjulian.journal.data.local.JournalDao
import com.chjulian.journal.data.local.JournalDatabase
import com.chjulian.journal.data.local.MediaAttachmentDao
import com.chjulian.journal.data.local.ProfileDao
import com.chjulian.journal.data.local.TagDao
import com.chjulian.journal.data.local.TimeCapsuleDao
import com.chjulian.journal.data.location.FusedLocationRepositoryImpl
import com.chjulian.journal.data.music.MusicRepositoryImpl
import com.chjulian.journal.data.preferences.PreferencesDataStore
import com.chjulian.journal.data.reminder.ReminderRepositoryImpl
import com.chjulian.journal.data.repository.CollectionRepositoryImpl
import com.chjulian.journal.data.repository.HabitRepositoryImpl
import com.chjulian.journal.data.repository.JournalRepositoryImpl
import com.chjulian.journal.data.repository.MediaRepositoryImpl
import com.chjulian.journal.data.repository.PreferencesRepositoryImpl
import com.chjulian.journal.data.repository.ProfileRepositoryImpl
import com.chjulian.journal.data.repository.SecurityRepositoryImpl
import com.chjulian.journal.data.repository.TimeCapsuleRepositoryImpl
import com.chjulian.journal.data.security.SqlCipherKeyManager
import com.chjulian.journal.data.update.AppUpdateRepositoryImpl
import com.chjulian.journal.domain.i18n.JournalTextProvider
import com.chjulian.journal.domain.repository.AppUpdateRepository
import com.chjulian.journal.domain.repository.BackupRepository
import com.chjulian.journal.domain.repository.CollectionRepository
import com.chjulian.journal.domain.repository.ExportRepository
import com.chjulian.journal.domain.repository.HabitRepository
import com.chjulian.journal.domain.repository.HealthRepository
import com.chjulian.journal.domain.repository.JournalRepository
import com.chjulian.journal.domain.repository.LocalAiRepository
import com.chjulian.journal.domain.repository.LocationRepository
import com.chjulian.journal.domain.repository.MediaRepository
import com.chjulian.journal.domain.repository.MusicRepository
import com.chjulian.journal.domain.repository.PreferencesRepository
import com.chjulian.journal.domain.repository.ProfileRepository
import com.chjulian.journal.domain.repository.ReflectionAssistant
import com.chjulian.journal.domain.repository.ReminderRepository
import com.chjulian.journal.domain.repository.SecurityRepository
import com.chjulian.journal.domain.repository.TimeCapsuleRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import javax.inject.Singleton

private class DefaultDispatcherProvider : DispatcherProvider {
    override val main: CoroutineDispatcher = Dispatchers.Main
    override val io: CoroutineDispatcher = Dispatchers.IO
    override val default: CoroutineDispatcher = Dispatchers.Default
}

@Module
@InstallIn(SingletonComponent::class)
object DataProvidesModule {

    @Provides
    @Singleton
    fun provideDispatcherProvider(): DispatcherProvider = DefaultDispatcherProvider()

    @Provides
    @Singleton
    fun provideClock(): Clock = SystemClock()

    @Provides
    @Singleton
    fun provideIdGenerator(): IdGenerator = UuidGenerator()

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Provides
    @Singleton
    fun provideJournalDatabase(
        @ApplicationContext context: Context,
        keyManager: SqlCipherKeyManager,
    ): JournalDatabase {
        keyManager.ensureSqlCipherLoaded()
        val passphrase = keyManager.getOrCreatePassphrase()
        val factory = SupportOpenHelperFactory(passphrase)
        return Room.databaseBuilder(
            context,
            JournalDatabase::class.java,
            JournalDatabase.DATABASE_NAME,
        )
            .openHelperFactory(factory)
            .addMigrations(
                JournalDatabase.MIGRATION_1_2,
                JournalDatabase.MIGRATION_2_3,
                JournalDatabase.MIGRATION_3_4,
                JournalDatabase.MIGRATION_4_5,
                JournalDatabase.MIGRATION_5_6,
                JournalDatabase.MIGRATION_6_7,
                JournalDatabase.MIGRATION_7_8,
                JournalDatabase.MIGRATION_8_9,
                JournalDatabase.MIGRATION_9_10,
                JournalDatabase.MIGRATION_10_11,
                JournalDatabase.MIGRATION_11_12,
            )
            .build()
    }

    @Provides
    fun provideJournalDao(database: JournalDatabase): JournalDao = database.journalDao()

    @Provides
    fun provideMediaAttachmentDao(database: JournalDatabase): MediaAttachmentDao =
        database.mediaAttachmentDao()

    @Provides
    fun provideInkDrawingDao(database: JournalDatabase): InkDrawingDao =
        database.inkDrawingDao()

    @Provides
    fun provideEntrySongDao(database: JournalDatabase): EntrySongDao =
        database.entrySongDao()

    @Provides
    fun provideTagDao(database: JournalDatabase): TagDao = database.tagDao()

    @Provides
    fun provideContextSnapshotDao(database: JournalDatabase): ContextSnapshotDao =
        database.contextSnapshotDao()

    @Provides
    fun provideProfileDao(database: JournalDatabase): ProfileDao =
        database.profileDao()

    @Provides
    fun provideCollectionDao(database: JournalDatabase): CollectionDao =
        database.collectionDao()

    @Provides
    fun provideTimeCapsuleDao(database: JournalDatabase): TimeCapsuleDao =
        database.timeCapsuleDao()

    @Provides
    fun provideHabitDao(database: JournalDatabase): HabitDao =
        database.habitDao()

    @Provides
    @Singleton
    fun providePreferencesDataStore(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        produceFile = {
            context.preferencesDataStoreFile(PreferencesDataStore.DATA_STORE_FILE_NAME)
        },
    )
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DataBindingsModule {

    @Binds
    @Singleton
    abstract fun bindJournalRepository(impl: JournalRepositoryImpl): JournalRepository

    @Binds
    @Singleton
    abstract fun bindMediaRepository(impl: MediaRepositoryImpl): MediaRepository

    @Binds
    @Singleton
    abstract fun bindSecurityRepository(impl: SecurityRepositoryImpl): SecurityRepository

    @Binds
    @Singleton
    abstract fun bindExportRepository(impl: ExportRepositoryImpl): ExportRepository

    @Binds
    @Singleton
    abstract fun bindPreferencesRepository(impl: PreferencesRepositoryImpl): PreferencesRepository

    @Binds
    @Singleton
    abstract fun bindProfileRepository(impl: ProfileRepositoryImpl): ProfileRepository

    @Binds
    @Singleton
    abstract fun bindReflectionAssistant(impl: LocalReflectionAssistant): ReflectionAssistant

    @Binds
    @Singleton
    abstract fun bindLocationRepository(impl: FusedLocationRepositoryImpl): LocationRepository

    @Binds
    @Singleton
    abstract fun bindHealthRepository(impl: HealthConnectRepositoryImpl): HealthRepository

    @Binds
    @Singleton
    abstract fun bindReminderRepository(impl: ReminderRepositoryImpl): ReminderRepository

    @Binds
    @Singleton
    abstract fun bindBackupRepository(impl: BackupRepositoryImpl): BackupRepository

    @Binds
    @Singleton
    abstract fun bindLocalAiRepository(impl: LocalAiRepositoryImpl): LocalAiRepository

    @Binds
    @Singleton
    abstract fun bindCollectionRepository(impl: CollectionRepositoryImpl): CollectionRepository

    @Binds
    @Singleton
    abstract fun bindTimeCapsuleRepository(impl: TimeCapsuleRepositoryImpl): TimeCapsuleRepository

    @Binds
    @Singleton
    abstract fun bindHabitRepository(impl: HabitRepositoryImpl): HabitRepository

    @Binds
    @Singleton
    abstract fun bindMusicRepository(impl: MusicRepositoryImpl): MusicRepository

    @Binds
    @Singleton
    abstract fun bindAppUpdateRepository(impl: AppUpdateRepositoryImpl): AppUpdateRepository

    @Binds
    @Singleton
    abstract fun bindJournalTextProvider(impl: JournalTextProviderImpl): JournalTextProvider
}
