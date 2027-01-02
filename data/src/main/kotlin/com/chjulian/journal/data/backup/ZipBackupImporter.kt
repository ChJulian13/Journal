package com.chjulian.journal.data.backup

import androidx.room.withTransaction
import com.chjulian.journal.core.time.IdGenerator
import com.chjulian.journal.data.capsule.TimeCapsuleScheduler
import com.chjulian.journal.data.export.ExportManifest
import com.chjulian.journal.data.export.ExportManifestPreferences
import com.chjulian.journal.data.export.ExportManifestProfile
import com.chjulian.journal.data.export.MemoriesAndHabitsExportData
import com.chjulian.journal.data.export.ZipExportGenerator
import com.chjulian.journal.data.local.CollectionDao
import com.chjulian.journal.data.local.ContextSnapshotDao
import com.chjulian.journal.data.local.EntryCollectionCrossRef
import com.chjulian.journal.data.local.EntrySongDao
import com.chjulian.journal.data.local.EntryTagCrossRef
import com.chjulian.journal.data.local.HabitActionPlanEntity
import com.chjulian.journal.data.local.HabitDao
import com.chjulian.journal.data.local.HabitEntity
import com.chjulian.journal.data.local.HabitLogEntity
import com.chjulian.journal.data.local.InkDrawingDao
import com.chjulian.journal.data.local.JournalCollectionEntity
import com.chjulian.journal.data.local.JournalDao
import com.chjulian.journal.data.local.JournalDatabase
import com.chjulian.journal.data.local.MediaAttachmentDao
import com.chjulian.journal.data.local.ProfileDao
import com.chjulian.journal.data.local.TagDao
import com.chjulian.journal.data.local.TagEntity
import com.chjulian.journal.data.local.TimeCapsuleDao
import com.chjulian.journal.data.local.TimeCapsuleEntity
import com.chjulian.journal.data.local.UserProfileEntity
import com.chjulian.journal.data.local.WeeklyGoalHistoryEntity
import com.chjulian.journal.data.mapper.encodeHabitReminderPerDayConfig
import com.chjulian.journal.data.mapper.encodeScheduleHistory
import com.chjulian.journal.data.mapper.encodeScheduledDaysCsv
import com.chjulian.journal.data.mapper.normalizeTagName
import com.chjulian.journal.data.mapper.parseHabitReminderSchedule
import com.chjulian.journal.data.mapper.parseScheduleHistory
import com.chjulian.journal.data.mapper.parseScheduledDaysCsv
import com.chjulian.journal.data.mapper.toDomain
import com.chjulian.journal.data.mapper.toEntity
import com.chjulian.journal.data.media.LocalMediaStore
import com.chjulian.journal.data.preferences.PreferencesDataStore
import com.chjulian.journal.data.reminder.HabitReminderScheduler
import com.chjulian.journal.data.reminder.ReminderConfigDto
import com.chjulian.journal.data.reminder.ReminderScheduler
import com.chjulian.journal.data.reminder.toDomain
import com.chjulian.journal.domain.model.AppColorScheme
import com.chjulian.journal.domain.model.AppFontFamily
import com.chjulian.journal.domain.model.AppStartDestination
import com.chjulian.journal.domain.model.AppThemeMode
import com.chjulian.journal.domain.model.AvatarMode
import com.chjulian.journal.domain.model.BackupImportSummary
import com.chjulian.journal.domain.model.CollectionIconKey
import com.chjulian.journal.domain.model.EntriesLayoutMode
import com.chjulian.journal.domain.model.EntryBackgroundStyle
import com.chjulian.journal.domain.model.EntryColorTheme
import com.chjulian.journal.domain.model.EntryFontStyle
import com.chjulian.journal.domain.model.EntryLayoutStyle
import com.chjulian.journal.domain.model.EntryStyle
import com.chjulian.journal.domain.model.HabitDirection
import com.chjulian.journal.domain.model.HabitIconKey
import com.chjulian.journal.domain.model.HabitType
import com.chjulian.journal.domain.model.HealthSnapshot
import com.chjulian.journal.domain.model.HealthSource
import com.chjulian.journal.domain.model.InkDrawing
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.LocationSnapshot
import com.chjulian.journal.domain.model.MediaAttachment
import com.chjulian.journal.domain.model.MediaLayoutMode
import com.chjulian.journal.domain.model.MediaType
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.model.MusicProvider
import com.chjulian.journal.domain.model.ProfileAvatarIconKey
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.domain.model.SongReference
import com.chjulian.journal.domain.model.Tag
import com.chjulian.journal.domain.model.UserGoal
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.util.zip.ZipInputStream
import javax.inject.Inject
import javax.inject.Singleton

data class ParsedBackup(
    val entries: List<JournalEntry>,
    val extractedMediaCount: Int,
    val profile: ExportManifestProfile? = null,
    val restoredAvatarPhotoPath: String? = null,
    val memoriesAndHabits: MemoriesAndHabitsExportData = MemoriesAndHabitsExportData(),
    val preferences: ExportManifestPreferences? = null,
    val reminders: ReminderConfigDto? = null,
)

@Singleton
class ZipBackupImporter @Inject constructor(
    private val database: JournalDatabase,
    private val journalDao: JournalDao,
    private val mediaAttachmentDao: MediaAttachmentDao,
    private val inkDrawingDao: InkDrawingDao,
    private val entrySongDao: EntrySongDao,
    private val tagDao: TagDao,
    private val contextSnapshotDao: ContextSnapshotDao,
    private val profileDao: ProfileDao,
    private val collectionDao: CollectionDao,
    private val timeCapsuleDao: TimeCapsuleDao,
    private val habitDao: HabitDao,
    private val timeCapsuleScheduler: TimeCapsuleScheduler,
    private val reminderScheduler: ReminderScheduler,
    private val habitReminderScheduler: HabitReminderScheduler,
    private val preferencesDataStore: PreferencesDataStore,
    private val idGenerator: IdGenerator,
    private val json: Json,
) {
    suspend fun importFromStream(
        inputStream: InputStream,
        mediaRootDir: File,
    ): BackupImportSummary {
        val parsed = parseArchive(inputStream = inputStream, mediaRootDir = mediaRootDir)
        var importedCount = 0
        var updatedCount = 0
        var skippedCount = 0
        val nowMs = System.currentTimeMillis()

        val pendingCapsulesToSchedule = database.withTransaction {
            for (entry in parsed.entries) {
                val existing = journalDao.getEntryById(entry.id)
                when {
                    existing == null -> {
                        persistEntry(entry)
                        importedCount++
                    }

                    entry.updatedAtEpochMs > existing.entry.updatedAtEpochMs -> {
                        persistEntry(entry)
                        updatedCount++
                    }

                    else -> skippedCount++
                }
            }

            parsed.profile?.let { incomingProfile ->
                restoreProfile(
                    incoming = incomingProfile,
                    nowMs = nowMs,
                    restoredAvatarPhotoPath = parsed.restoredAvatarPhotoPath,
                )
            }

            restoreMemoriesAndHabits(parsed.memoriesAndHabits)
        }

        if (pendingCapsulesToSchedule.isNotEmpty()) {
            runCatching {
                timeCapsuleScheduler.reschedulePending(
                    capsules = pendingCapsulesToSchedule.map { it.toDomain() },
                    nowMs = nowMs,
                )
            }
        }

        parsed.profile?.let { incomingProfile ->
            val restoredGoals = incomingProfile.selectedGoals
                .mapNotNull { name -> UserGoal.entries.firstOrNull { it.name == name } }
                .toSet()
            if (restoredGoals.isNotEmpty()) {
                preferencesDataStore.updateSelectedGoals(restoredGoals)
            }
        }

        parsed.preferences?.let { incomingPrefs ->
            preferencesDataStore.restoreBackupPreferences(
                themeMode = AppThemeMode.entries.firstOrNull { it.name == incomingPrefs.themeMode }
                    ?: AppThemeMode.SYSTEM,
                colorScheme = AppColorScheme.entries.firstOrNull { it.name == incomingPrefs.colorScheme }
                    ?: AppColorScheme.DYNAMIC,
                pureBlackDark = incomingPrefs.pureBlackDark,
                appFontFamily = AppFontFamily.entries.firstOrNull { it.name == incomingPrefs.appFontFamily }
                    ?: AppFontFamily.GOOGLE_SANS_FLEX,
                entriesLayoutMode = EntriesLayoutMode.entries.firstOrNull { it.name == incomingPrefs.entriesLayoutMode }
                    ?: EntriesLayoutMode.CARDS,
                mediaLayoutMode = MediaLayoutMode.entries.firstOrNull { it.name == incomingPrefs.mediaLayoutMode }
                    ?: MediaLayoutMode.COMPACT,
                startDestination = AppStartDestination.entries.firstOrNull { it.name == incomingPrefs.startDestination }
                    ?: AppStartDestination.HOME,
                preferredMusicProvider = MusicProvider.entries.firstOrNull { it.name == incomingPrefs.preferredMusicProvider }
                    ?: MusicProvider.SPOTIFY,
                saveCapturedPhotosToGallery = incomingPrefs.saveCapturedPhotosToGallery,
            )
        }

        parsed.reminders?.let { incomingReminders ->
            val restoredReminders = incomingReminders.toDomain()
            preferencesDataStore.saveReminderConfig(restoredReminders)
            runCatching { reminderScheduler.rescheduleAll(restoredReminders) }
        }

        if (parsed.memoriesAndHabits.habits.isNotEmpty()) {
            runCatching {
                habitReminderScheduler.rescheduleAll(habitDao.getAllHabits().map { it.toDomain() })
            }
        }

        return BackupImportSummary(
            importedCount = importedCount,
            updatedCount = updatedCount,
            skippedCount = skippedCount,
            mediaCount = parsed.extractedMediaCount,
        )
    }

    internal suspend fun restoreMemoriesAndHabits(
        data: MemoriesAndHabitsExportData,
    ): List<TimeCapsuleEntity> {
        if (data.collections.isNotEmpty()) {
            val collectionEntities = data.collections
                .filter { it.id.isNotBlank() && it.name.isNotBlank() }
                .map { item ->
                    val safeShape = ProfileAvatarShape.entries
                        .firstOrNull { it.name == item.shapeToken }
                        ?: ProfileAvatarShape.COOKIE_9
                    val safeIcon = CollectionIconKey.entries
                        .firstOrNull { it.name == item.iconKey }
                        ?: CollectionIconKey.BOOK
                    JournalCollectionEntity(
                        id = item.id,
                        name = item.name.trim(),
                        description = item.description.trim(),
                        shapeToken = safeShape.name,
                        colorSeedArgb = item.colorSeedArgb,
                        iconKey = safeIcon.name,
                        createdAtEpochMs = item.createdAtEpochMs,
                        updatedAtEpochMs = item.updatedAtEpochMs,
                    )
                }
            if (collectionEntities.isNotEmpty()) {
                collectionDao.upsertCollections(collectionEntities)
            }
        }

        if (data.entryCollections.isNotEmpty()) {
            val existingCollectionIds = collectionDao.getAllCollections().map { it.id }.toSet()
            val entryExistenceCache = mutableMapOf<String, Boolean>()
            val validCrossRefs = data.entryCollections.filter { ref ->
                if (ref.collectionId !in existingCollectionIds) return@filter false
                entryExistenceCache.getOrPut(ref.entryId) {
                    journalDao.getEntryById(ref.entryId) != null
                }
            }.map { ref ->
                EntryCollectionCrossRef(
                    entryId = ref.entryId,
                    collectionId = ref.collectionId,
                    addedAtEpochMs = ref.addedAtEpochMs,
                )
            }
            if (validCrossRefs.isNotEmpty()) {
                collectionDao.upsertCrossRefs(validCrossRefs)
            }
        }

        val capsuleEntities = if (data.timeCapsules.isNotEmpty()) {
            data.timeCapsules
                .filter { it.id.isNotBlank() }
                .map { item ->
                    TimeCapsuleEntity(
                        id = item.id,
                        title = item.title.trim(),
                        bodyMarkdown = item.bodyMarkdown,
                        moodLevel = Mood.fromLevel(item.moodLevel)?.level,
                        createdAtEpochMs = item.createdAtEpochMs,
                        unlockAtEpochMs = item.unlockAtEpochMs,
                        openedAtEpochMs = item.openedAtEpochMs,
                        convertedEntryId = item.convertedEntryId,
                    )
                }.also { entities ->
                    if (entities.isNotEmpty()) {
                        timeCapsuleDao.upsertCapsules(entities)
                    }
                }
        } else {
            emptyList()
        }

        if (data.habits.isNotEmpty()) {
            val validHabits = data.habits.filter { it.id.isNotBlank() && it.name.isNotBlank() }
            val habitEntities = validHabits.map { item ->
                val safeDirection = HabitDirection.entries
                    .firstOrNull { it.name == item.direction }
                    ?: HabitDirection.BUILD
                val safeType = HabitType.entries
                    .firstOrNull { it.name == item.type }
                    ?: HabitType.BINARY
                val safeShape = ProfileAvatarShape.entries
                    .firstOrNull { it.name == item.shapeToken }
                    ?: ProfileAvatarShape.CLOVER_4
                val safeIcon = HabitIconKey.entries
                    .firstOrNull { it.name == item.iconKey }
                    ?: HabitIconKey.CHECK_CIRCLE
                val sanitizedReminder = parseHabitReminderSchedule(
                    enabled = item.reminderEnabled,
                    defaultMinutes = item.reminderDefaultMinutes,
                    perDayConfig = item.reminderPerDayConfig,
                )
                HabitEntity(
                    id = item.id,
                    name = item.name.trim(),
                    description = item.description.trim(),
                    direction = safeDirection.name,
                    type = safeType.name,
                    targetCount = item.targetCount.coerceAtLeast(1),
                    unit = item.unit.trim(),
                    scheduledDaysCsv = encodeScheduledDaysCsv(parseScheduledDaysCsv(item.scheduledDaysCsv)),
                    scheduleHistory = encodeScheduleHistory(parseScheduleHistory(item.scheduleHistory)),
                    reminderEnabled = sanitizedReminder.enabled,
                    reminderDefaultMinutes = sanitizedReminder.defaultTime.toMinutesOfDay(),
                    reminderPerDayConfig = encodeHabitReminderPerDayConfig(sanitizedReminder),
                    shapeToken = safeShape.name,
                    colorSeedArgb = item.colorSeedArgb,
                    iconKey = safeIcon.name,
                    isArchived = item.isArchived,
                    sortOrder = item.sortOrder,
                    createdAtEpochMs = item.createdAtEpochMs,
                    updatedAtEpochMs = item.updatedAtEpochMs,
                )
            }
            if (habitEntities.isNotEmpty()) {
                habitDao.upsertHabits(habitEntities)
            }
            val actionPlans = validHabits.mapNotNull { item ->
                val plan = item.actionPlan ?: return@mapNotNull null
                val entity = HabitActionPlanEntity(
                    habitId = item.id,
                    identityStatement = plan.identityStatement.trim(),
                    cuePlan = plan.cuePlan.trim(),
                    motivationPlan = plan.motivationPlan.trim(),
                    frictionPlan = plan.frictionPlan.trim(),
                    rewardPlan = plan.rewardPlan.trim(),
                    updatedAtEpochMs = plan.updatedAtEpochMs.takeIf { it > 0L } ?: item.updatedAtEpochMs.takeIf { it > 0L } ?: System.currentTimeMillis(),
                )
                entity.takeIf {
                    it.identityStatement.isNotBlank() ||
                        it.cuePlan.isNotBlank() ||
                        it.motivationPlan.isNotBlank() ||
                        it.frictionPlan.isNotBlank() ||
                        it.rewardPlan.isNotBlank()
                }
            }
            if (actionPlans.isNotEmpty()) {
                habitDao.upsertActionPlans(actionPlans)
            }
        }

        if (data.habitLogs.isNotEmpty()) {
            val existingHabitIds = habitDao.getAllHabits().map { it.habit.id }.toSet()
            val validLogs = data.habitLogs
                .filter { it.habitId in existingHabitIds }
                .map { item ->
                    HabitLogEntity(
                        habitId = item.habitId,
                        epochDay = item.epochDay,
                        completedValue = item.completedValue.coerceAtLeast(0),
                        isCompleted = item.isCompleted,
                        updatedAtEpochMs = item.updatedAtEpochMs,
                    )
                }
            if (validLogs.isNotEmpty()) {
                habitDao.upsertLogs(validLogs)
            }
        }

        return capsuleEntities.filter { it.openedAtEpochMs == null }
    }

    internal suspend fun restoreProfile(
        incoming: ExportManifestProfile,
        nowMs: Long,
        restoredAvatarPhotoPath: String? = null,
    ) {
        val existing = profileDao.getProfile()
        val finalPhotoPath = restoredAvatarPhotoPath ?: existing?.avatarPhotoRelativePath
        val resolvedMode = when (incoming.avatarMode) {
            "EMOJI" -> AvatarMode.ICON
            else -> AvatarMode.entries.firstOrNull { it.name == incoming.avatarMode }
                ?: AvatarMode.INITIALS
        }
        val safeMode = if (resolvedMode == AvatarMode.PHOTO && finalPhotoPath.isNullOrBlank()) {
            AvatarMode.INITIALS
        } else {
            resolvedMode
        }
        val safeIconKey = ProfileAvatarIconKey.entries
            .firstOrNull { it.name == incoming.avatarIconKey }
            ?.name
            ?: ProfileAvatarIconKey.SPA.name
        val safeShape = ProfileAvatarShape.entries
            .firstOrNull { it.name == incoming.avatarShape }
            ?: ProfileAvatarShape.COOKIE_9

        profileDao.upsertProfile(
            UserProfileEntity(
                id = UserProfileEntity.DEFAULT_ID,
                displayName = incoming.displayName,
                motto = incoming.motto,
                avatarMode = safeMode.name,
                avatarIconKey = safeIconKey,
                avatarPhotoRelativePath = finalPhotoPath,
                avatarShape = safeShape.name,
                weeklyGoalDays = incoming.weeklyGoalDays.coerceIn(1, 7),
                updatedAtEpochMs = nowMs,
            ),
        )

        if (incoming.weeklyGoalHistory.isNotEmpty()) {
            val goalEntities = incoming.weeklyGoalHistory.map { goal ->
                WeeklyGoalHistoryEntity(
                    weekStartEpochDay = goal.weekStartEpochDay,
                    targetDays = goal.targetDays.coerceIn(1, 7),
                    completedDays = goal.completedDays.coerceAtLeast(0),
                    metGoal = goal.metGoal,
                    updatedAtEpochMs = nowMs,
                )
            }
            profileDao.upsertWeeklyGoals(goalEntities)
        }
    }

    /**
     * Reads a backup ZIP stream, safely extracts `media/` entries into [mediaRootDir],
     * parses `manifest.json` (with graceful fallback to `entries/` Markdown files), and returns
     * domain entries ready to merge into Room.
     */
    fun parseArchive(
        inputStream: InputStream,
        mediaRootDir: File,
    ): ParsedBackup {
        if (!mediaRootDir.exists()) mediaRootDir.mkdirs()
        val mediaRootCanonical = mediaRootDir.canonicalFile.toPath()

        var manifestRaw: String? = null
        val markdownFiles = linkedMapOf<String, String>()
        val extractedTempFiles = linkedMapOf<String, File>()
        val stagingDir = File(mediaRootDir, STAGING_DIR_NAME).apply {
            if (exists()) deleteRecursively()
            mkdirs()
        }

        try {
            ZipInputStream(inputStream).use { zip ->
                var zipEntry = zip.nextEntry
                while (zipEntry != null) {
                    val safeName = validateArchiveEntryPath(zipEntry.name)
                    if (!zipEntry.isDirectory && safeName.isNotEmpty()) {
                        when {
                            safeName == ZipExportGenerator.MANIFEST_FILE_NAME -> {
                                manifestRaw = zip.readBytes().toString(StandardCharsets.UTF_8)
                            }

                            safeName.startsWith("entries/") && safeName.endsWith(".md") -> {
                                markdownFiles[safeName] = zip.readBytes().toString(StandardCharsets.UTF_8)
                            }

                            safeName.startsWith("media/") -> {
                                val relativeFileName = safeName.removePrefix("media/")
                                if (relativeFileName.isNotBlank()) {
                                    val stagingRoot = stagingDir.canonicalFile.toPath()
                                    val targetFile = File(stagingDir, relativeFileName).canonicalFile
                                    if (!targetFile.toPath().startsWith(stagingRoot)) {
                                        throw SecurityException("Archive entry path escapes staging directory.")
                                    }
                                    targetFile.parentFile?.mkdirs()
                                    FileOutputStream(targetFile).use { output ->
                                        zip.copyTo(output, COPY_BUFFER_SIZE)
                                        output.flush()
                                    }
                                    extractedTempFiles[safeName] = targetFile
                                }
                            }
                        }
                    }
                    zip.closeEntry()
                    zipEntry = zip.nextEntry
                }
            }

            val manifest = manifestRaw?.let { raw ->
                runCatching { json.decodeFromString<ExportManifest>(raw) }.getOrNull()
            }

            val mediaPathMap = mutableMapOf<String, String>()
            var extractedMediaCount = 0

            val folderHints = buildMediaFolderHints(manifest)
            for ((archivePath, tempFile) in extractedTempFiles) {
                val targetFolder = folderHints[archivePath] ?: inferFolderFromExtension(tempFile.extension)
                val safeFileName = sanitizeFileName(tempFile.name)
                val targetDir = File(mediaRootDir, targetFolder).apply { mkdirs() }
                val destination = File(targetDir, safeFileName).canonicalFile
                if (!destination.toPath().startsWith(mediaRootCanonical)) {
                    throw SecurityException("Archive destination path escapes private storage.")
                }
                if (tempFile.absolutePath != destination.absolutePath) {
                    tempFile.copyTo(destination, overwrite = true)
                }
                mediaPathMap[archivePath] = "$targetFolder/$safeFileName"
                extractedMediaCount++
            }

            val entries = if (manifest != null) {
                buildEntriesFromManifest(manifest, markdownFiles, mediaPathMap)
            } else {
                buildEntriesFromMarkdownFallback(markdownFiles)
            }

            return ParsedBackup(
                entries = entries,
                extractedMediaCount = extractedMediaCount,
                profile = manifest?.profile,
                restoredAvatarPhotoPath = manifest?.profile?.avatarPhotoArchivePath?.let { mediaPathMap[it] },
                memoriesAndHabits = manifest?.let { m ->
                    MemoriesAndHabitsExportData(
                        collections = m.collections,
                        entryCollections = m.entryCollections,
                        timeCapsules = m.timeCapsules,
                        habits = m.habits,
                        habitLogs = m.habitLogs,
                    )
                } ?: MemoriesAndHabitsExportData(),
                preferences = manifest?.preferences,
                reminders = manifest?.reminders,
            )
        } finally {
            runCatching { stagingDir.deleteRecursively() }
        }
    }

    private fun buildEntriesFromManifest(
        manifest: ExportManifest,
        markdownFiles: Map<String, String>,
        mediaPathMap: Map<String, String>,
    ): List<JournalEntry> = manifest.entries.map { item ->
        val rawMarkdown = markdownFiles[item.markdownPath].orEmpty()
        val bodyMarkdown = extractBodyFromMarkdown(rawMarkdown, item.title)

        val attachments = item.attachments.mapIndexedNotNull { index, att ->
            val archivePath = att.archivePath
            val localRelativePath = archivePath?.let { mediaPathMap[it] } ?: return@mapIndexedNotNull null
            val mediaType = MediaType.entries.firstOrNull { it.name == att.type } ?: MediaType.IMAGE
            MediaAttachment(
                id = att.id.ifBlank { idGenerator.newId() },
                entryId = item.id,
                type = mediaType,
                relativePath = localRelativePath,
                thumbnailPath = null,
                mimeType = att.mimeType,
                sizeBytes = att.sizeBytes,
                durationMs = att.durationMs,
                displayOrder = index,
            )
        }

        val drawings = item.drawings.mapNotNull { drawing ->
            val strokesPath = drawing.strokesArchivePath?.let { mediaPathMap[it] }.orEmpty()
            val previewPath = drawing.previewArchivePath?.let { mediaPathMap[it] }.orEmpty()
            if (strokesPath.isBlank() && previewPath.isBlank()) return@mapNotNull null
            InkDrawing(
                id = drawing.id.ifBlank { idGenerator.newId() },
                entryId = item.id,
                strokesJsonPath = strokesPath,
                previewPath = previewPath,
                strokeCount = drawing.strokeCount,
                createdAtEpochMs = drawing.createdAtEpochMs,
            )
        }

        val songs = item.songs.mapIndexedNotNull { index, song ->
            val cleanTitle = song.title.trim()
            if (cleanTitle.isBlank()) return@mapIndexedNotNull null
            val safeProvider = MusicProvider.entries
                .firstOrNull { it.name == song.provider }
                ?: MusicProvider.SPOTIFY
            SongReference(
                id = song.id.ifBlank { idGenerator.newId() },
                entryId = item.id,
                title = cleanTitle,
                artist = song.artist.trim(),
                album = song.album.trim(),
                provider = safeProvider,
                externalUrl = song.externalUrl.trim(),
                artworkRelativePath = song.artworkArchivePath?.let { mediaPathMap[it] },
                durationSeconds = song.durationSeconds.coerceAtLeast(0),
                displayOrder = index,
                createdAtEpochMs = song.createdAtEpochMs,
            )
        }

        JournalEntry(
            id = item.id.ifBlank { idGenerator.newId() },
            title = item.title,
            bodyMarkdown = bodyMarkdown,
            mood = Mood.fromLevel(item.moodLevel),
            tags = item.tags
                .map { normalizeTagName(it) }
                .filter { it.isNotBlank() }
                .distinct()
                .map { name -> Tag(id = idGenerator.newId(), name = name) },
            attachments = attachments,
            isFavorite = item.isFavorite,
            isDraft = item.isDraft,
            createdAtEpochMs = item.createdAtEpochMs,
            updatedAtEpochMs = item.updatedAtEpochMs,
            deletedAtEpochMs = if (item.isDeleted) item.updatedAtEpochMs else null,
            location = item.location?.let { loc ->
                LocationSnapshot(
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    placeName = loc.placeName,
                )
            },
            health = item.health?.let { h ->
                HealthSnapshot(
                    stepsCount = h.stepsCount,
                    sleepMinutes = h.sleepMinutes,
                    activeMinutes = h.activeMinutes,
                    source = HealthSource.entries.firstOrNull { it.name == h.source } ?: HealthSource.MANUAL,
                )
            },
            drawings = drawings,
            songs = songs,
            style = EntryStyle(
                fontStyle = EntryFontStyle.entries.firstOrNull { it.name == item.fontStyle }
                    ?: EntryFontStyle.SANS,
                colorTheme = EntryColorTheme.entries.firstOrNull { it.name == item.colorTheme }
                    ?: EntryColorTheme.DEFAULT,
                layoutStyle = EntryLayoutStyle.entries.firstOrNull { it.name == item.layoutStyle }
                    ?: EntryLayoutStyle.STANDARD,
                backgroundStyle = EntryBackgroundStyle.entries.firstOrNull { it.name == item.backgroundStyle }
                    ?: EntryBackgroundStyle.NONE,
            ),
        )
    }

    private fun buildEntriesFromMarkdownFallback(
        markdownFiles: Map<String, String>,
    ): List<JournalEntry> = markdownFiles.entries.map { (path, rawContent) ->
        val (frontmatter, bodyWithoutFrontmatter) = splitFrontmatter(rawContent)
        val id = frontmatter["id"]?.takeIf { it.isNotBlank() }
            ?: path.substringAfterLast('/').substringBeforeLast('.').ifBlank { idGenerator.newId() }
        val title = frontmatter["title"].orEmpty()
        val createdAtMs = frontmatter["createdAt"]
            ?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() }
            ?: System.currentTimeMillis()
        val updatedAtMs = frontmatter["updatedAt"]
            ?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() }
            ?: createdAtMs
        val moodLevel = frontmatter["moodLevel"]?.toIntOrNull()
        val isFavorite = frontmatter["favorite"]?.toBooleanStrictOrNull() ?: false
        val isDraft = frontmatter["draft"]?.toBooleanStrictOrNull() ?: false
        val inTrash = frontmatter["inTrash"]?.toBooleanStrictOrNull() ?: false
        val tags = parseInlineTags(frontmatter["tags"])
            .map { name -> Tag(id = idGenerator.newId(), name = normalizeTagName(name)) }

        JournalEntry(
            id = id,
            title = title,
            bodyMarkdown = cleanMarkdownBody(bodyWithoutFrontmatter, title),
            mood = Mood.fromLevel(moodLevel),
            tags = tags,
            attachments = emptyList(),
            isFavorite = isFavorite,
            isDraft = isDraft,
            createdAtEpochMs = createdAtMs,
            updatedAtEpochMs = updatedAtMs,
            deletedAtEpochMs = if (inTrash) updatedAtMs else null,
        )
    }

    private suspend fun persistEntry(entry: JournalEntry) {
        journalDao.upsertEntry(entry.toEntity())

        val distinctTags = entry.tags
            .map { it.copy(name = normalizeTagName(it.name)) }
            .filter { it.name.isNotBlank() }
            .distinctBy { it.name }

        val crossRefs = distinctTags.map { tag ->
            val resolvedTagId = resolveOrCreateTagId(tag)
            EntryTagCrossRef(entryId = entry.id, tagId = resolvedTagId)
        }
        tagDao.replaceCrossRefsForEntry(entry.id, crossRefs)

        val attachmentEntities = entry.attachments.mapIndexed { index, att ->
            att.copy(entryId = entry.id, displayOrder = index).toEntity()
        }
        mediaAttachmentDao.replaceAttachmentsForEntry(entry.id, attachmentEntities)

        val drawingEntities = entry.drawings.map { it.copy(entryId = entry.id).toEntity() }
        inkDrawingDao.replaceDrawingsForEntry(entry.id, drawingEntities)

        val songEntities = entry.songs.mapIndexed { index, song ->
            song.copy(entryId = entry.id, displayOrder = index).toEntity()
        }
        entrySongDao.replaceSongsForEntry(entry.id, songEntities)

        val location = entry.location
        if (location != null) {
            contextSnapshotDao.upsertLocation(location.toEntity(entry.id))
        } else {
            contextSnapshotDao.deleteLocation(entry.id)
        }

        val health = entry.health
        if (health != null) {
            contextSnapshotDao.upsertHealth(health.toEntity(entry.id))
        } else {
            contextSnapshotDao.deleteHealth(entry.id)
        }
    }

    private suspend fun resolveOrCreateTagId(tag: Tag): String {
        val existing = tagDao.findByName(tag.name)
        if (existing != null) return existing.id
        val candidate = TagEntity(
            id = tag.id.ifBlank { idGenerator.newId() },
            name = tag.name,
            colorHex = tag.colorHex,
        )
        val rowId = tagDao.insertTagIgnore(candidate)
        return if (rowId != -1L) candidate.id else tagDao.findByName(tag.name)?.id ?: candidate.id
    }

    private fun buildMediaFolderHints(manifest: ExportManifest?): Map<String, String> {
        if (manifest == null) return emptyMap()
        return buildMap {
            manifest.profile?.avatarPhotoArchivePath?.let { put(it, LocalMediaStore.PROFILE_DIR) }
            for (entry in manifest.entries) {
                for (att in entry.attachments) {
                    val path = att.archivePath ?: continue
                    val folder = when (MediaType.entries.firstOrNull { it.name == att.type }) {
                        MediaType.VIDEO -> LocalMediaStore.VIDEOS_DIR
                        MediaType.AUDIO -> LocalMediaStore.AUDIO_DIR
                        MediaType.IMAGE, null -> LocalMediaStore.IMAGES_DIR
                    }
                    put(path, folder)
                }
                for (drawing in entry.drawings) {
                    drawing.strokesArchivePath?.let { put(it, LocalMediaStore.DRAWINGS_DIR) }
                    drawing.previewArchivePath?.let { put(it, LocalMediaStore.DRAWINGS_DIR) }
                }
                for (song in entry.songs) {
                    song.artworkArchivePath?.let { put(it, LocalMediaStore.MUSIC_DIR) }
                }
            }
        }
    }

    private fun inferFolderFromExtension(ext: String): String = when (ext.lowercase()) {
        "mp4", "mov", "webm", "mkv" -> LocalMediaStore.VIDEOS_DIR
        "m4a", "mp3", "wav", "ogg", "aac" -> LocalMediaStore.AUDIO_DIR
        "json" -> LocalMediaStore.DRAWINGS_DIR
        else -> LocalMediaStore.IMAGES_DIR
    }

    private fun sanitizeFileName(raw: String): String {
        val base = raw.substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
        val ext = raw.substringAfterLast('.', "").replace(Regex("[^A-Za-z0-9]"), "").lowercase()
        val safeBase = base.ifBlank { idGenerator.newId() }
        return if (ext.isNotBlank()) "$safeBase.$ext" else safeBase
    }

    companion object {
        private const val COPY_BUFFER_SIZE = 16 * 1024
        private const val STAGING_DIR_NAME = ".backup_staging"

        /**
         * Normalizes and validates a ZIP entry path, throwing [SecurityException] on path traversal.
         */
        fun validateArchiveEntryPath(rawName: String): String {
            val normalized = rawName.replace('\\', '/')
            if (normalized.startsWith("/") || normalized.contains(':')) {
                throw SecurityException("Absolute paths are not allowed inside the ZIP archive.")
            }
            val segments = normalized.split('/')
            if (segments.any { it == ".." }) {
                throw SecurityException("Path traversal detected in the ZIP archive.")
            }
            return segments.filter { it.isNotBlank() && it != "." }.joinToString("/")
        }

        fun extractBodyFromMarkdown(rawMarkdown: String, title: String): String {
            if (rawMarkdown.isBlank()) return ""
            val (_, withoutFrontmatter) = splitFrontmatter(rawMarkdown)
            return cleanMarkdownBody(withoutFrontmatter, title)
        }

        private fun splitFrontmatter(raw: String): Pair<Map<String, String>, String> {
            val normalized = raw.replace("\r\n", "\n")
            if (!normalized.startsWith("---\n")) return emptyMap<String, String>() to normalized
            val endIndex = normalized.indexOf("\n---\n", startIndex = 4)
            if (endIndex == -1) return emptyMap<String, String>() to normalized
            val frontmatterBlock = normalized.substring(4, endIndex)
            val body = normalized.substring(endIndex + 5)
            val fields = linkedMapOf<String, String>()
            for (line in frontmatterBlock.lines()) {
                if (line.startsWith(" ") || line.startsWith("\t") || line.startsWith("-")) continue
                val sepIndex = line.indexOf(':')
                if (sepIndex <= 0) continue
                val key = line.substring(0, sepIndex).trim()
                val value = unquoteYaml(line.substring(sepIndex + 1).trim())
                if (key.isNotBlank() && value.isNotBlank()) {
                    fields[key] = value
                }
            }
            return fields to body
        }

        private fun cleanMarkdownBody(bodyWithoutFrontmatter: String, title: String): String {
            var body = bodyWithoutFrontmatter.trimStart('\n')
            if (title.isNotBlank() && body.startsWith("# $title\n")) {
                body = body.removePrefix("# $title\n").trimStart('\n')
            } else if (title.isNotBlank() && body.trimEnd() == "# $title") {
                body = ""
            }
            body = stripGeneratedFooterSection(body, "\n## Música\n")
            body = stripGeneratedFooterSection(body, "\n## Music\n")
            body = stripGeneratedFooterSection(body, "\n## Dibujos\n")
            body = stripGeneratedFooterSection(body, "\n## Drawings\n")
            body = stripGeneratedFooterSection(body, "\n## Archivos adjuntos\n")
            body = stripGeneratedFooterSection(body, "\n## Attachments\n")
            if (body.startsWith("## Música\n") ||
                body.startsWith("## Music\n") ||
                body.startsWith("## Dibujos\n") ||
                body.startsWith("## Drawings\n") ||
                body.startsWith("## Archivos adjuntos\n") ||
                body.startsWith("## Attachments\n")
            ) {
                body = ""
            }
            return body.trimEnd()
        }

        private fun stripGeneratedFooterSection(text: String, marker: String): String {
            val idx = text.lastIndexOf(marker)
            return if (idx >= 0) text.substring(0, idx) else text
        }

        private fun parseInlineTags(raw: String?): List<String> {
            if (raw.isNullOrBlank()) return emptyList()
            val trimmed = raw.trim().removePrefix("[").removeSuffix("]")
            if (trimmed.isBlank()) return emptyList()
            return trimmed.split(',')
                .map { unquoteYaml(it.trim()) }
                .filter { it.isNotBlank() }
        }

        private fun unquoteYaml(raw: String): String {
            if (raw.length >= 2 && raw.startsWith("\"") && raw.endsWith("\"")) {
                return raw.substring(1, raw.length - 1)
                    .replace("\\\"", "\"")
                    .replace("\\\\", "\\")
            }
            return raw
        }
    }
}
