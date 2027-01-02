package com.chjulian.journal.data.export

import android.content.Context
import android.net.Uri
import com.chjulian.journal.core.coroutines.DispatcherProvider
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.data.i18n.LocalizedContextHelper
import com.chjulian.journal.data.local.CollectionDao
import com.chjulian.journal.resources.R as StringsR
import com.chjulian.journal.data.local.HabitDao
import com.chjulian.journal.data.local.JournalDao
import com.chjulian.journal.data.local.ProfileDao
import com.chjulian.journal.data.local.TimeCapsuleDao
import com.chjulian.journal.data.mapper.toDomain
import com.chjulian.journal.data.media.LocalMediaStore
import com.chjulian.journal.data.preferences.PreferencesDataStore
import com.chjulian.journal.data.reminder.toDto
import com.chjulian.journal.domain.model.ExportOptions
import com.chjulian.journal.domain.model.ExportProgress
import com.chjulian.journal.domain.repository.ExportRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject
import javax.inject.Singleton

internal suspend fun buildExportManifestProfile(
    profileDao: ProfileDao,
    preferencesDataStore: PreferencesDataStore,
): ExportManifestProfile {
    val profile = profileDao.getProfile()
    val history = profileDao.getAllWeeklyGoalHistory()
    val selectedGoals = preferencesDataStore.userPreferencesFlow.first().selectedGoals
    return ExportManifestProfile(
        displayName = profile?.displayName.orEmpty(),
        motto = profile?.motto.orEmpty(),
        avatarMode = profile?.avatarMode ?: "INITIALS",
        avatarIconKey = profile?.avatarIconKey?.ifBlank { "SPA" } ?: "SPA",
        avatarShape = profile?.avatarShape ?: "COOKIE_9",
        weeklyGoalDays = profile?.weeklyGoalDays?.coerceIn(1, 7) ?: 4,
        selectedGoals = selectedGoals.map { it.name }.sorted(),
        weeklyGoalHistory = history.map { row ->
            ExportManifestWeeklyGoal(
                weekStartEpochDay = row.weekStartEpochDay,
                targetDays = row.targetDays,
                completedDays = row.completedDays,
                metGoal = row.metGoal,
            )
        },
    )
}

internal suspend fun buildExportManifestPreferences(
    preferencesDataStore: PreferencesDataStore,
): ExportManifestPreferences {
    val prefs = preferencesDataStore.userPreferencesFlow.first()
    return ExportManifestPreferences(
        themeMode = prefs.themeMode.name,
        colorScheme = prefs.colorScheme.name,
        pureBlackDark = prefs.pureBlackDark,
        appFontFamily = prefs.appFontFamily.name,
        entriesLayoutMode = prefs.entriesLayoutMode.name,
        mediaLayoutMode = prefs.mediaLayoutMode.name,
        startDestination = prefs.startDestination.name,
        preferredMusicProvider = prefs.preferredMusicProvider.name,
        saveCapturedPhotosToGallery = prefs.saveCapturedPhotosToGallery,
    )
}

internal suspend fun buildMemoriesAndHabitsExportData(
    collectionDao: CollectionDao,
    timeCapsuleDao: TimeCapsuleDao,
    habitDao: HabitDao,
    exportedEntryIds: Set<String>,
): MemoriesAndHabitsExportData {
    val collections = collectionDao.getAllCollections().map { entity ->
        ExportManifestCollection(
            id = entity.id,
            name = entity.name,
            description = entity.description,
            shapeToken = entity.shapeToken,
            colorSeedArgb = entity.colorSeedArgb,
            iconKey = entity.iconKey,
            createdAtEpochMs = entity.createdAtEpochMs,
            updatedAtEpochMs = entity.updatedAtEpochMs,
        )
    }
    val entryCollections = collectionDao.getAllCrossRefs()
        .filter { it.entryId in exportedEntryIds }
        .map { ref ->
            ExportManifestEntryCollection(
                entryId = ref.entryId,
                collectionId = ref.collectionId,
                addedAtEpochMs = ref.addedAtEpochMs,
            )
        }
    val timeCapsules = timeCapsuleDao.getAllCapsules().map { entity ->
        ExportManifestTimeCapsule(
            id = entity.id,
            title = entity.title,
            bodyMarkdown = entity.bodyMarkdown,
            moodLevel = entity.moodLevel,
            createdAtEpochMs = entity.createdAtEpochMs,
            unlockAtEpochMs = entity.unlockAtEpochMs,
            openedAtEpochMs = entity.openedAtEpochMs,
            convertedEntryId = entity.convertedEntryId,
        )
    }
    val habits = habitDao.getAllHabits().map { row ->
        val entity = row.habit
        val plan = row.actionPlan
        ExportManifestHabit(
            id = entity.id,
            name = entity.name,
            description = entity.description,
            direction = entity.direction,
            type = entity.type,
            targetCount = entity.targetCount,
            unit = entity.unit,
            scheduledDaysCsv = entity.scheduledDaysCsv,
            scheduleHistory = entity.scheduleHistory,
            reminderEnabled = entity.reminderEnabled,
            reminderDefaultMinutes = entity.reminderDefaultMinutes,
            reminderPerDayConfig = entity.reminderPerDayConfig,
            shapeToken = entity.shapeToken,
            colorSeedArgb = entity.colorSeedArgb,
            iconKey = entity.iconKey,
            actionPlan = plan?.let {
                ExportManifestHabitActionPlan(
                    identityStatement = it.identityStatement,
                    cuePlan = it.cuePlan,
                    motivationPlan = it.motivationPlan,
                    frictionPlan = it.frictionPlan,
                    rewardPlan = it.rewardPlan,
                    updatedAtEpochMs = it.updatedAtEpochMs,
                )
            },
            isArchived = entity.isArchived,
            sortOrder = entity.sortOrder,
            createdAtEpochMs = entity.createdAtEpochMs,
            updatedAtEpochMs = entity.updatedAtEpochMs,
        )
    }
    val habitLogs = habitDao.getAllLogs().map { entity ->
        ExportManifestHabitLog(
            habitId = entity.habitId,
            epochDay = entity.epochDay,
            completedValue = entity.completedValue,
            isCompleted = entity.isCompleted,
            updatedAtEpochMs = entity.updatedAtEpochMs,
        )
    }
    return MemoriesAndHabitsExportData(
        collections = collections,
        entryCollections = entryCollections,
        timeCapsules = timeCapsules,
        habits = habits,
        habitLogs = habitLogs,
    )
}

@Singleton
class ExportRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val journalDao: JournalDao,
    private val profileDao: ProfileDao,
    private val collectionDao: CollectionDao,
    private val timeCapsuleDao: TimeCapsuleDao,
    private val habitDao: HabitDao,
    private val preferencesDataStore: PreferencesDataStore,
    private val localMediaStore: LocalMediaStore,
    private val zipExportGenerator: ZipExportGenerator,
    private val clock: Clock,
    private val dispatcherProvider: DispatcherProvider,
) : ExportRepository {

    override fun exportJournal(options: ExportOptions): Flow<ExportProgress> = flow {
        emit(ExportProgress.Preparing)
        try {
            currentCoroutineContext().ensureActive()
            val entries = journalDao
                .getEntriesForExport(includeTrash = options.includeTrash)
                .map { it.toDomain() }
            val exportProfile = buildExportManifestProfile(profileDao, preferencesDataStore)
            val profilePhotoPath = profileDao.getProfile()?.avatarPhotoRelativePath
            val exportPreferences = buildExportManifestPreferences(preferencesDataStore)
            val exportReminders = preferencesDataStore.reminderConfigFlow.first().toDto()
            val memoriesAndHabits = buildMemoriesAndHabitsExportData(
                collectionDao = collectionDao,
                timeCapsuleDao = timeCapsuleDao,
                habitDao = habitDao,
                exportedEntryIds = entries.map { it.id }.toSet(),
            )

            val destinationUri = Uri.parse(options.destinationUriString)
            val localized = LocalizedContextHelper.wrap(context)
            val outputStream = context.contentResolver.openOutputStream(destinationUri)
                ?: error(localized.getString(StringsR.string.data_export_err_open_destination))

            val summary = outputStream.use { stream ->
                zipExportGenerator.writeExport(
                    entries = entries,
                    includeMedia = options.includeMedia,
                    exportedAtEpochMs = clock.nowEpochMillis(),
                    outputStream = stream,
                    mediaFileResolver = { relativePath ->
                        runCatching { localMediaStore.resolveMediaFile(relativePath) }.getOrNull()
                    },
                    onProgress = { processed, total, message ->
                        emit(ExportProgress.InProgress(processed, total, message))
                    },
                    profile = exportProfile,
                    memoriesAndHabits = memoriesAndHabits,
                    avatarPhotoRelativePath = profilePhotoPath,
                    preferences = exportPreferences,
                    reminders = exportReminders,
                )
            }
            emit(ExportProgress.Completed(summary))
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            val localized = LocalizedContextHelper.wrap(context)
            emit(
                ExportProgress.Failed(
                    message = t.message ?: localized.getString(StringsR.string.data_export_err_failed),
                )
            )
        }
    }.flowOn(dispatcherProvider.io)
}
