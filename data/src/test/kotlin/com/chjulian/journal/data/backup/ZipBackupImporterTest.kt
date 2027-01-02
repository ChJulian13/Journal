package com.chjulian.journal.data.backup

import com.chjulian.journal.core.time.IdGenerator
import com.chjulian.journal.data.capsule.TimeCapsuleScheduler
import com.chjulian.journal.data.export.ExportManifestCollection
import com.chjulian.journal.data.export.ExportManifestEntryCollection
import com.chjulian.journal.data.export.ExportManifestHabit
import com.chjulian.journal.data.export.ExportManifestHabitActionPlan
import com.chjulian.journal.data.export.ExportManifestHabitLog
import com.chjulian.journal.data.export.ExportManifestPreferences
import com.chjulian.journal.data.export.ExportManifestProfile
import com.chjulian.journal.data.export.ExportManifestTimeCapsule
import com.chjulian.journal.data.export.ExportManifestWeeklyGoal
import com.chjulian.journal.data.export.MemoriesAndHabitsExportData
import com.chjulian.journal.data.export.ZipExportGenerator
import com.chjulian.journal.data.local.CollectionDao
import com.chjulian.journal.data.local.ContextSnapshotDao
import com.chjulian.journal.data.local.EntryCollectionCrossRef
import com.chjulian.journal.data.local.EntrySongDao
import com.chjulian.journal.data.local.HabitActionPlanEntity
import com.chjulian.journal.data.local.HabitDao
import com.chjulian.journal.data.local.HabitEntity
import com.chjulian.journal.data.local.HabitLogEntity
import com.chjulian.journal.data.local.HabitWithActionPlan
import com.chjulian.journal.data.local.InkDrawingDao
import com.chjulian.journal.data.local.JournalCollectionEntity
import com.chjulian.journal.data.local.JournalDao
import com.chjulian.journal.data.local.JournalDatabase
import com.chjulian.journal.data.local.JournalEntryWithRelations
import com.chjulian.journal.data.local.MediaAttachmentDao
import com.chjulian.journal.data.local.ProfileDao
import com.chjulian.journal.data.local.TagDao
import com.chjulian.journal.data.local.TimeCapsuleDao
import com.chjulian.journal.data.local.TimeCapsuleEntity
import com.chjulian.journal.data.local.UserProfileEntity
import com.chjulian.journal.data.local.WeeklyGoalHistoryEntity
import com.chjulian.journal.data.preferences.PreferencesDataStore
import com.chjulian.journal.data.reminder.ReminderConfigDto
import com.chjulian.journal.data.reminder.HabitReminderScheduler
import com.chjulian.journal.data.reminder.ReminderScheduler
import com.chjulian.journal.data.reminder.ReminderSlotDto
import com.chjulian.journal.domain.model.AppColorScheme
import com.chjulian.journal.domain.model.AppFontFamily
import com.chjulian.journal.domain.model.AppStartDestination
import com.chjulian.journal.domain.model.AppThemeMode
import com.chjulian.journal.domain.model.AvatarMode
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
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.domain.model.SongReference
import com.chjulian.journal.domain.model.Tag
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ZipBackupImporterTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private var generatedCounter = 0
    private val fakeIdGenerator = object : IdGenerator {
        override fun newId(): String = "gen-${++generatedCounter}"
    }

    private val exporter = ZipExportGenerator(json)

    private val journalDao = mockk<JournalDao>(relaxed = true)
    private val entrySongDao = mockk<EntrySongDao>(relaxed = true)
    private val profileDao = mockk<ProfileDao>(relaxed = true)
    private val collectionDao = mockk<CollectionDao>(relaxed = true)
    private val timeCapsuleDao = mockk<TimeCapsuleDao>(relaxed = true)
    private val habitDao = mockk<HabitDao>(relaxed = true)
    private val timeCapsuleScheduler = mockk<TimeCapsuleScheduler>(relaxed = true)
    private val reminderScheduler = mockk<ReminderScheduler>(relaxed = true)
    private val habitReminderScheduler = mockk<HabitReminderScheduler>(relaxed = true)
    private val preferencesDataStore = mockk<PreferencesDataStore>(relaxed = true)

    private val importer = ZipBackupImporter(
        database = mockk<JournalDatabase>(relaxed = true),
        journalDao = journalDao,
        mediaAttachmentDao = mockk<MediaAttachmentDao>(relaxed = true),
        inkDrawingDao = mockk<InkDrawingDao>(relaxed = true),
        entrySongDao = entrySongDao,
        tagDao = mockk<TagDao>(relaxed = true),
        contextSnapshotDao = mockk<ContextSnapshotDao>(relaxed = true),
        profileDao = profileDao,
        collectionDao = collectionDao,
        timeCapsuleDao = timeCapsuleDao,
        habitDao = habitDao,
        timeCapsuleScheduler = timeCapsuleScheduler,
        reminderScheduler = reminderScheduler,
        habitReminderScheduler = habitReminderScheduler,
        preferencesDataStore = preferencesDataStore,
        idGenerator = fakeIdGenerator,
        json = json,
    )

    @Test
    fun `roundtrip ZipExportGenerator to ZipBackupImporter restores entry, media and drawings`() = runTest {
        val sourceRoot = tempFolder.newFolder("export_source")
        val imageFile = File(sourceRoot, "photo.jpg").apply { writeBytes(byteArrayOf(1, 2, 3, 4)) }
        val strokesFile = File(sourceRoot, "d1_strokes.json").apply { writeText("{\"strokes\":[]}") }
        val previewFile = File(sourceRoot, "d1_preview.png").apply { writeBytes(byteArrayOf(9, 8, 7)) }
        val songArtFile = File(sourceRoot, "song1.jpg").apply { writeBytes(byteArrayOf(5, 6, 7, 8)) }

        val entry = JournalEntry(
            id = "entry-roundtrip-1",
            title = "Paseo de tarde",
            bodyMarkdown = "Hoy el cielo estaba despejado.\n\nMe sentí tranquilo.",
            mood = Mood.GREAT,
            tags = listOf(Tag(id = "t1", name = "calma")),
            attachments = listOf(
                MediaAttachment(
                    id = "m1",
                    entryId = "entry-roundtrip-1",
                    type = MediaType.IMAGE,
                    relativePath = "images/photo.jpg",
                    thumbnailPath = null,
                    mimeType = "image/jpeg",
                    sizeBytes = 4L,
                    durationMs = 0L,
                    displayOrder = 0,
                ),
            ),
            isFavorite = true,
            isDraft = false,
            createdAtEpochMs = 1_700_000_000_000L,
            updatedAtEpochMs = 1_700_000_050_000L,
            location = LocationSnapshot(
                latitude = 40.4168,
                longitude = -3.7038,
                placeName = "Madrid",
            ),
            health = HealthSnapshot(
                stepsCount = 8_500,
                sleepMinutes = 450,
                activeMinutes = 45,
                source = HealthSource.HEALTH_CONNECT,
            ),
            drawings = listOf(
                InkDrawing(
                    id = "d1",
                    entryId = "entry-roundtrip-1",
                    strokesJsonPath = "drawings/d1_strokes.json",
                    previewPath = "drawings/d1_preview.png",
                    strokeCount = 12,
                    createdAtEpochMs = 1_700_000_010_000L,
                ),
            ),
            songs = listOf(
                SongReference(
                    id = "song-1",
                    entryId = "entry-roundtrip-1",
                    title = "Instant Crush",
                    artist = "Daft Punk",
                    album = "Random Access Memories",
                    provider = MusicProvider.SPOTIFY,
                    externalUrl = "https://open.spotify.com/track/2cGxRwrMyEAp8dEbuZaVv6",
                    artworkRelativePath = "music/song1.jpg",
                    durationSeconds = 337,
                    displayOrder = 0,
                    createdAtEpochMs = 1_700_000_020_000L,
                ),
            ),
            style = EntryStyle(
                fontStyle = EntryFontStyle.SERIF,
                colorTheme = EntryColorTheme.SAGE,
                layoutStyle = EntryLayoutStyle.MEDIA_FIRST,
                backgroundStyle = EntryBackgroundStyle.SUNSET_ARCHES,
            ),
        )

        val zipOutput = ByteArrayOutputStream()
        exporter.writeExport(
            entries = listOf(entry),
            includeMedia = true,
            exportedAtEpochMs = 1_700_000_100_000L,
            outputStream = zipOutput,
            mediaFileResolver = { rel ->
                when (rel) {
                    "images/photo.jpg" -> imageFile
                    "drawings/d1_strokes.json" -> strokesFile
                    "drawings/d1_preview.png" -> previewFile
                    "music/song1.jpg" -> songArtFile
                    else -> null
                }
            },
        )

        val targetMediaRoot = tempFolder.newFolder("import_media")
        val parsed = importer.parseArchive(
            inputStream = ByteArrayInputStream(zipOutput.toByteArray()),
            mediaRootDir = targetMediaRoot,
        )

        assertEquals(4, parsed.extractedMediaCount)
        assertEquals(1, parsed.entries.size)

        val restored = parsed.entries.single()
        assertEquals(entry.id, restored.id)
        assertEquals(entry.title, restored.title)
        assertEquals(entry.bodyMarkdown, restored.bodyMarkdown)
        assertEquals(Mood.GREAT, restored.mood)
        assertTrue(restored.isFavorite)
        assertEquals(listOf("calma"), restored.tags.map { it.name })
        assertEquals("Madrid", restored.location?.placeName)
        assertEquals(8_500, restored.health?.stepsCount)
        assertEquals(entry.style, restored.style)

        assertEquals(1, restored.attachments.size)
        val restoredImage = File(targetMediaRoot, restored.attachments.single().relativePath)
        assertTrue(restoredImage.exists())
        assertTrue(restored.attachments.single().relativePath.startsWith("images/"))

        assertEquals(1, restored.drawings.size)
        val restoredDrawing = restored.drawings.single()
        assertEquals(12, restoredDrawing.strokeCount)
        assertTrue(restoredDrawing.strokesJsonPath.startsWith("drawings/"))
        assertTrue(restoredDrawing.previewPath.startsWith("drawings/"))
        assertTrue(File(targetMediaRoot, restoredDrawing.strokesJsonPath).exists())
        assertTrue(File(targetMediaRoot, restoredDrawing.previewPath).exists())

        assertEquals(1, restored.songs.size)
        val restoredSong = restored.songs.single()
        assertEquals("Instant Crush", restoredSong.title)
        assertEquals("Daft Punk", restoredSong.artist)
        assertEquals(MusicProvider.SPOTIFY, restoredSong.provider)
        assertTrue(restoredSong.artworkRelativePath?.startsWith("music/") == true)
        assertTrue(File(targetMediaRoot, restoredSong.artworkRelativePath!!).exists())
    }

    @Test
    fun `parseArchive rejects zip-slip path traversal`() {
        val maliciousZip = ByteArrayOutputStream()
        ZipOutputStream(maliciousZip).use { zip ->
            zip.putNextEntry(ZipEntry("media/../../evil.txt"))
            zip.write("malicious".toByteArray())
            zip.closeEntry()
        }

        val targetMediaRoot = tempFolder.newFolder("safe_target")
        assertThrows(SecurityException::class.java) {
            importer.parseArchive(
                inputStream = ByteArrayInputStream(maliciousZip.toByteArray()),
                mediaRootDir = targetMediaRoot,
            )
        }
    }

    @Test
    fun `validateArchiveEntryPath rejects absolute and parent traversal paths`() {
        assertThrows(SecurityException::class.java) {
            ZipBackupImporter.validateArchiveEntryPath("../secret.txt")
        }
        assertThrows(SecurityException::class.java) {
            ZipBackupImporter.validateArchiveEntryPath("/etc/passwd")
        }
        assertThrows(SecurityException::class.java) {
            ZipBackupImporter.validateArchiveEntryPath("media\\..\\escape.jpg")
        }
        assertEquals(
            "media/ok_file.jpg",
            ZipBackupImporter.validateArchiveEntryPath("media/ok_file.jpg"),
        )
    }

    @Test
    fun `roundtrip preserves profile and weekly goal history and keeps local avatar photo path`() = runTest {
        val exportProfile = ExportManifestProfile(
            displayName = "Julián",
            motto = "Escribir cada día",
            avatarMode = AvatarMode.PHOTO.name,
            avatarIconKey = "SPA",
            avatarShape = ProfileAvatarShape.FLOWER.name,
            weeklyGoalDays = 5,
            selectedGoals = listOf("MINDFULNESS", "GRATITUDE"),
            weeklyGoalHistory = listOf(
                ExportManifestWeeklyGoal(
                    weekStartEpochDay = 20_000L,
                    targetDays = 5,
                    completedDays = 5,
                    metGoal = true,
                ),
                ExportManifestWeeklyGoal(
                    weekStartEpochDay = 19_993L,
                    targetDays = 4,
                    completedDays = 2,
                    metGoal = false,
                ),
            ),
        )

        val zipOutput = ByteArrayOutputStream()
        exporter.writeExport(
            entries = emptyList(),
            includeMedia = false,
            exportedAtEpochMs = 1_700_000_100_000L,
            outputStream = zipOutput,
            mediaFileResolver = { null },
            profile = exportProfile,
        )

        val targetMediaRoot = tempFolder.newFolder("import_profile")
        val parsed = importer.parseArchive(
            inputStream = ByteArrayInputStream(zipOutput.toByteArray()),
            mediaRootDir = targetMediaRoot,
        )

        assertEquals(exportProfile, parsed.profile)

        val existingLocalProfile = UserProfileEntity(
            displayName = "Viejo",
            avatarPhotoRelativePath = "profile/local_avatar.jpg",
        )
        coEvery { profileDao.getProfile() } returns existingLocalProfile
        val capturedProfile = slot<UserProfileEntity>()
        val capturedGoals = slot<List<WeeklyGoalHistoryEntity>>()

        importer.restoreProfile(parsed.profile!!, nowMs = 1_700_000_200_000L)

        coVerify { profileDao.upsertProfile(capture(capturedProfile)) }
        coVerify { profileDao.upsertWeeklyGoals(capture(capturedGoals)) }

        assertEquals("Julián", capturedProfile.captured.displayName)
        assertEquals("Escribir cada día", capturedProfile.captured.motto)
        assertEquals(AvatarMode.PHOTO.name, capturedProfile.captured.avatarMode)
        assertEquals("profile/local_avatar.jpg", capturedProfile.captured.avatarPhotoRelativePath)
        assertEquals(ProfileAvatarShape.FLOWER.name, capturedProfile.captured.avatarShape)
        assertEquals(5, capturedProfile.captured.weeklyGoalDays)
        assertEquals(2, capturedGoals.captured.size)
        assertEquals(20_000L, capturedGoals.captured[0].weekStartEpochDay)
        assertTrue(capturedGoals.captured[0].metGoal)
    }

    @Test
    fun `restoreProfile falls back to INITIALS when PHOTO mode has no local photo`() = runTest {
        coEvery { profileDao.getProfile() } returns null
        val capturedProfile = slot<UserProfileEntity>()

        importer.restoreProfile(
            incoming = ExportManifestProfile(
                displayName = "Ana",
                avatarMode = AvatarMode.PHOTO.name,
                avatarShape = "UNKNOWN_SHAPE",
                weeklyGoalDays = 99,
            ),
            nowMs = 1_700_000_200_000L,
        )

        coVerify { profileDao.upsertProfile(capture(capturedProfile)) }
        assertEquals(AvatarMode.INITIALS.name, capturedProfile.captured.avatarMode)
        assertNull(capturedProfile.captured.avatarPhotoRelativePath)
        assertEquals(ProfileAvatarShape.COOKIE_9.name, capturedProfile.captured.avatarShape)
        assertEquals(7, capturedProfile.captured.weeklyGoalDays)
    }

    @Test
    fun `legacy manifest without profile field remains backward compatible`() {
        val legacyManifest = """
            {
              "schemaVersion": 1,
              "exportedAtEpochMs": 1700000100000,
              "exportedAtIso": "2023-11-14T22:15:00Z",
              "includeMedia": false,
              "entryCount": 0,
              "mediaCount": 0,
              "entries": []
            }
        """.trimIndent()

        val legacyZip = ByteArrayOutputStream()
        ZipOutputStream(legacyZip).use { zip ->
            zip.putNextEntry(ZipEntry(ZipExportGenerator.MANIFEST_FILE_NAME))
            zip.write(legacyManifest.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }

        val targetMediaRoot = tempFolder.newFolder("import_legacy")
        val parsed = importer.parseArchive(
            inputStream = ByteArrayInputStream(legacyZip.toByteArray()),
            mediaRootDir = targetMediaRoot,
        )

        assertTrue(parsed.entries.isEmpty())
        assertNull(parsed.profile)
        assertTrue(parsed.memoriesAndHabits.collections.isEmpty())
        assertTrue(parsed.memoriesAndHabits.entryCollections.isEmpty())
        assertTrue(parsed.memoriesAndHabits.timeCapsules.isEmpty())
        assertTrue(parsed.memoriesAndHabits.habits.isEmpty())
        assertTrue(parsed.memoriesAndHabits.habitLogs.isEmpty())
    }

    @Test
    fun `roundtrip preserves collections, cross-refs, time capsules, habits and habit logs`() = runTest {
        val exportData = MemoriesAndHabitsExportData(
            collections = listOf(
                ExportManifestCollection(
                    id = "col-1",
                    name = "Viajes",
                    description = "Escapadas",
                    shapeToken = ProfileAvatarShape.FLOWER.name,
                    colorSeedArgb = 0xFFB0C6FFL,
                    iconKey = CollectionIconKey.FLIGHT.name,
                    createdAtEpochMs = 1_700_000_000_000L,
                    updatedAtEpochMs = 1_700_000_010_000L,
                ),
            ),
            entryCollections = listOf(
                ExportManifestEntryCollection(
                    entryId = "entry-exists",
                    collectionId = "col-1",
                    addedAtEpochMs = 1_700_000_020_000L,
                ),
                ExportManifestEntryCollection(
                    entryId = "entry-missing",
                    collectionId = "col-1",
                    addedAtEpochMs = 1_700_000_020_000L,
                ),
            ),
            timeCapsules = listOf(
                ExportManifestTimeCapsule(
                    id = "cap-1",
                    title = "Carta al futuro",
                    bodyMarkdown = "Espero que sigas escribiendo.",
                    moodLevel = 5,
                    createdAtEpochMs = 1_700_000_000_000L,
                    unlockAtEpochMs = 1_800_000_000_000L,
                    openedAtEpochMs = null,
                    convertedEntryId = null,
                ),
            ),
            habits = listOf(
                ExportManifestHabit(
                    id = "hab-1",
                    name = "Leer",
                    description = "Antes de dormir",
                    direction = HabitDirection.QUIT.name,
                    type = HabitType.QUANTITATIVE.name,
                    targetCount = 20,
                    unit = "págs",
                    scheduledDaysCsv = "1,3,5,9",
                    shapeToken = ProfileAvatarShape.CLOVER_4.name,
                    colorSeedArgb = 0xFF82D5C7L,
                    iconKey = HabitIconKey.MENU_BOOK.name,
                    actionPlan = ExportManifestHabitActionPlan(
                        identityStatement = "Elijo descansar mejor",
                        cuePlan = "Dejar el móvil fuera del cuarto",
                        motivationPlan = "Despertar con energía",
                        frictionPlan = "Cerrar sesión a las 22:00",
                        rewardPlan = "Leer un capítulo en papel",
                        updatedAtEpochMs = 1_700_000_020_000L,
                    ),
                    isArchived = false,
                    sortOrder = 2,
                    createdAtEpochMs = 1_700_000_000_000L,
                    updatedAtEpochMs = 1_700_000_010_000L,
                ),
            ),
            habitLogs = listOf(
                ExportManifestHabitLog(
                    habitId = "hab-1",
                    epochDay = 20_001L,
                    completedValue = 20,
                    isCompleted = true,
                    updatedAtEpochMs = 1_700_000_030_000L,
                ),
                ExportManifestHabitLog(
                    habitId = "hab-orphan",
                    epochDay = 20_001L,
                    completedValue = 1,
                    isCompleted = true,
                    updatedAtEpochMs = 1_700_000_030_000L,
                ),
            ),
        )

        val zipOutput = ByteArrayOutputStream()
        exporter.writeExport(
            entries = emptyList(),
            includeMedia = false,
            exportedAtEpochMs = 1_700_000_100_000L,
            outputStream = zipOutput,
            mediaFileResolver = { null },
            memoriesAndHabits = exportData,
        )

        val targetMediaRoot = tempFolder.newFolder("import_memories_habits")
        val parsed = importer.parseArchive(
            inputStream = ByteArrayInputStream(zipOutput.toByteArray()),
            mediaRootDir = targetMediaRoot,
        )
        assertEquals(exportData, parsed.memoriesAndHabits)

        val capturedCollections = slot<List<JournalCollectionEntity>>()
        val capturedCrossRefs = slot<List<EntryCollectionCrossRef>>()
        val capturedCapsules = slot<List<TimeCapsuleEntity>>()
        val capturedHabits = slot<List<HabitEntity>>()
        val capturedPlans = slot<List<HabitActionPlanEntity>>()
        val capturedLogs = slot<List<HabitLogEntity>>()

        coEvery { collectionDao.getAllCollections() } returns listOf(
            JournalCollectionEntity(
                id = "col-1",
                name = "Viajes",
                description = "Escapadas",
                shapeToken = ProfileAvatarShape.FLOWER.name,
                colorSeedArgb = 0xFFB0C6FFL,
                iconKey = CollectionIconKey.FLIGHT.name,
                createdAtEpochMs = 1_700_000_000_000L,
                updatedAtEpochMs = 1_700_000_010_000L,
            ),
        )
        coEvery { journalDao.getEntryById("entry-exists") } returns mockk<JournalEntryWithRelations>(relaxed = true)
        coEvery { journalDao.getEntryById("entry-missing") } returns null
        coEvery { habitDao.getAllHabits() } returns listOf(
            HabitWithActionPlan(
                habit = HabitEntity(
                    id = "hab-1",
                    name = "Leer",
                    description = "Antes de dormir",
                    direction = HabitDirection.QUIT.name,
                    type = HabitType.QUANTITATIVE.name,
                    targetCount = 20,
                    unit = "págs",
                    scheduledDaysCsv = "1,3,5",
                    shapeToken = ProfileAvatarShape.CLOVER_4.name,
                    colorSeedArgb = 0xFF82D5C7L,
                    iconKey = HabitIconKey.MENU_BOOK.name,
                    isArchived = false,
                    sortOrder = 2,
                    createdAtEpochMs = 1_700_000_000_000L,
                    updatedAtEpochMs = 1_700_000_010_000L,
                ),
            ),
        )

        val pendingCapsules = importer.restoreMemoriesAndHabits(parsed.memoriesAndHabits)

        coVerify { collectionDao.upsertCollections(capture(capturedCollections)) }
        coVerify { collectionDao.upsertCrossRefs(capture(capturedCrossRefs)) }
        coVerify { timeCapsuleDao.upsertCapsules(capture(capturedCapsules)) }
        coVerify { habitDao.upsertHabits(capture(capturedHabits)) }
        coVerify { habitDao.upsertActionPlans(capture(capturedPlans)) }
        coVerify { habitDao.upsertLogs(capture(capturedLogs)) }

        assertEquals(1, capturedCollections.captured.size)
        assertEquals(CollectionIconKey.FLIGHT.name, capturedCollections.captured.single().iconKey)
        assertEquals(listOf("entry-exists"), capturedCrossRefs.captured.map { it.entryId })
        assertEquals(1, capturedCapsules.captured.size)
        assertEquals(5, capturedCapsules.captured.single().moodLevel)
        assertEquals(1, pendingCapsules.size)
        assertEquals("1,3,5", capturedHabits.captured.single().scheduledDaysCsv)
        assertEquals(HabitDirection.QUIT.name, capturedHabits.captured.single().direction)
        assertEquals("Elijo descansar mejor", capturedPlans.captured.single().identityStatement)
        assertEquals(listOf("hab-1"), capturedLogs.captured.map { it.habitId })
    }

    @Test
    fun `roundtrip restores drafts, profile avatar photo, preferences and reminders`() = runTest {
        val sourceRoot = tempFolder.newFolder("full_backup_source")
        val avatarFile = File(sourceRoot, "avatar.jpg").apply { writeBytes(byteArrayOf(7, 8, 9, 10)) }
        val draftEntry = JournalEntry(
            id = "draft-roundtrip-1",
            title = "Borrador pendiente",
            bodyMarkdown = "Aún escribiendo esta idea.",
            mood = Mood.NEUTRAL,
            tags = emptyList(),
            attachments = emptyList(),
            isFavorite = false,
            isDraft = true,
            createdAtEpochMs = 1_700_000_000_000L,
            updatedAtEpochMs = 1_700_000_050_000L,
        )
        val profile = ExportManifestProfile(
            displayName = "Julián",
            motto = "Calma",
            avatarMode = AvatarMode.PHOTO.name,
            avatarIconKey = "SPA",
            avatarShape = ProfileAvatarShape.FLOWER.name,
            weeklyGoalDays = 5,
        )
        val prefs = ExportManifestPreferences(
            themeMode = AppThemeMode.DARK.name,
            colorScheme = AppColorScheme.TEAL.name,
            pureBlackDark = true,
            appFontFamily = AppFontFamily.LORA.name,
            entriesLayoutMode = EntriesLayoutMode.MASONRY.name,
            mediaLayoutMode = MediaLayoutMode.FULL.name,
            startDestination = AppStartDestination.NEW_ENTRY.name,
            preferredMusicProvider = MusicProvider.YOUTUBE_MUSIC.name,
            saveCapturedPhotosToGallery = false,
        )
        val reminders = ReminderConfigDto(
            slots = listOf(
                ReminderSlotDto(
                    id = "night",
                    label = "Noche",
                    hour = 21,
                    minute = 30,
                    enabled = true,
                    daysOfWeek = listOf(1, 2, 3, 4, 5),
                ),
            ),
            skipIfWrittenToday = false,
        )

        val zipBytes = ByteArrayOutputStream().also { out ->
            exporter.writeExport(
                entries = listOf(draftEntry),
                includeMedia = true,
                exportedAtEpochMs = 1_700_000_100_000L,
                outputStream = out,
                mediaFileResolver = { path -> if (path == "profile/avatar.jpg") avatarFile else null },
                profile = profile,
                avatarPhotoRelativePath = "profile/avatar.jpg",
                preferences = prefs,
                reminders = reminders,
            )
        }.toByteArray()

        val targetMediaRoot = tempFolder.newFolder("full_restore_media")
        val capturedProfile = slot<UserProfileEntity>()
        coEvery { profileDao.getProfile() } returns null

        val parsed = importer.parseArchive(
            inputStream = ByteArrayInputStream(zipBytes),
            mediaRootDir = targetMediaRoot,
        )

        assertEquals(1, parsed.entries.size)
        assertTrue(parsed.entries.single().isDraft)
        assertEquals("draft-roundtrip-1", parsed.entries.single().id)
        assertEquals(1, parsed.extractedMediaCount)
        assertTrue(parsed.restoredAvatarPhotoPath.orEmpty().startsWith("profile/"))
        assertTrue(File(targetMediaRoot, parsed.restoredAvatarPhotoPath!!).exists())

        importer.restoreProfile(
            incoming = parsed.profile!!,
            nowMs = 1_700_000_200_000L,
            restoredAvatarPhotoPath = parsed.restoredAvatarPhotoPath,
        )
        coVerify { profileDao.upsertProfile(capture(capturedProfile)) }
        assertEquals(AvatarMode.PHOTO.name, capturedProfile.captured.avatarMode)
        assertEquals(parsed.restoredAvatarPhotoPath, capturedProfile.captured.avatarPhotoRelativePath)

        val parsedPrefs = parsed.preferences!!
        assertEquals(AppThemeMode.DARK.name, parsedPrefs.themeMode)
        assertEquals(AppColorScheme.TEAL.name, parsedPrefs.colorScheme)
        assertTrue(parsedPrefs.pureBlackDark)
        assertEquals(AppFontFamily.LORA.name, parsedPrefs.appFontFamily)
        assertEquals(EntriesLayoutMode.MASONRY.name, parsedPrefs.entriesLayoutMode)
        assertEquals(MediaLayoutMode.FULL.name, parsedPrefs.mediaLayoutMode)
        assertEquals(AppStartDestination.NEW_ENTRY.name, parsedPrefs.startDestination)
        assertEquals(MusicProvider.YOUTUBE_MUSIC.name, parsedPrefs.preferredMusicProvider)
        assertEquals(false, parsedPrefs.saveCapturedPhotosToGallery)

        val parsedReminders = parsed.reminders!!
        assertEquals(false, parsedReminders.skipIfWrittenToday)
        assertEquals(1, parsedReminders.slots.size)
        assertEquals(true, parsedReminders.slots.single().enabled)
        assertEquals(21, parsedReminders.slots.single().hour)
        assertEquals(30, parsedReminders.slots.single().minute)
    }
}
