package com.chjulian.journal.data.mapper

import com.chjulian.journal.data.local.JournalEntryWithRelations
import com.chjulian.journal.domain.model.AvatarMode
import com.chjulian.journal.domain.model.CollectionIconKey
import com.chjulian.journal.domain.model.EntryColorTheme
import com.chjulian.journal.domain.model.EntryFontStyle
import com.chjulian.journal.domain.model.EntryLayoutStyle
import com.chjulian.journal.domain.model.EntryStyle
import com.chjulian.journal.domain.model.Habit
import com.chjulian.journal.domain.model.HabitIconKey
import com.chjulian.journal.domain.model.HabitLog
import com.chjulian.journal.domain.model.HabitType
import com.chjulian.journal.domain.model.JournalCollection
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.MediaAttachment
import com.chjulian.journal.domain.model.MediaType
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.model.MusicProvider
import com.chjulian.journal.domain.model.ProfileAvatarIconKey
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.domain.model.SongReference
import com.chjulian.journal.domain.model.Tag
import com.chjulian.journal.domain.model.TimeCapsule
import com.chjulian.journal.domain.model.UserProfile
import com.chjulian.journal.domain.model.WeeklyGoalRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EntryMappersTest {

    @Test
    fun `roundtrip entity to domain to entity preserves fields and ordering`() {
        val original = JournalEntry(
            id = "entry-1",
            title = "Un gran día",
            bodyMarkdown = "Hoy salí a caminar por el **parque**.",
            mood = Mood.GREAT,
            tags = listOf(
                Tag(id = "t1", name = "calma", colorHex = "#4A7C59"),
                Tag(id = "t2", name = "gratitud", colorHex = null),
            ),
            attachments = listOf(
                MediaAttachment(
                    id = "m1",
                    entryId = "entry-1",
                    type = MediaType.IMAGE,
                    relativePath = "images/m1.jpg",
                    thumbnailPath = "thumbnails/m1.jpg",
                    mimeType = "image/jpeg",
                    sizeBytes = 2048L,
                    durationMs = 0L,
                    displayOrder = 0,
                ),
                MediaAttachment(
                    id = "m2",
                    entryId = "entry-1",
                    type = MediaType.VIDEO,
                    relativePath = "videos/m2.mp4",
                    thumbnailPath = "thumbnails/m2.jpg",
                    mimeType = "video/mp4",
                    sizeBytes = 8192L,
                    durationMs = 15_000L,
                    displayOrder = 1,
                ),
            ),
            isFavorite = true,
            isDraft = false,
            createdAtEpochMs = 1_700_000_000_000L,
            updatedAtEpochMs = 1_700_000_100_000L,
            deletedAtEpochMs = null,
            style = EntryStyle(
                fontStyle = EntryFontStyle.SERIF,
                colorTheme = EntryColorTheme.LAVENDER,
                layoutStyle = EntryLayoutStyle.CENTERED,
            ),
        )

        val entity = original.toEntity()
        assertNull(entity.moodEmoji)
        val withRelations = JournalEntryWithRelations(
            entry = entity,
            tags = original.tags.reversed().map { it.toEntity() },
            attachments = original.attachments.reversed().map { it.toEntity() },
        )

        val roundtripped = withRelations.toDomain()
        assertEquals(original, roundtripped)
        assertEquals(entity, roundtripped.toEntity())
    }

    @Test
    fun `mapping normalizes tag name and handles null mood and deleted timestamp`() {
        val tag = Tag(id = "t3", name = "  MindFulness ", colorHex = "#123456")
        assertEquals("mindfulness", tag.toEntity().name)

        val entry = JournalEntry(
            id = "draft-1",
            title = "",
            bodyMarkdown = "Notas rápidas",
            mood = null,
            tags = emptyList(),
            attachments = emptyList(),
            isFavorite = false,
            isDraft = true,
            createdAtEpochMs = 1_700_000_000_000L,
            updatedAtEpochMs = 1_700_000_000_000L,
            deletedAtEpochMs = 1_700_000_500_000L,
        )

        val entity = entry.toEntity()
        assertNull(entity.moodLevel)
        assertNull(entity.moodEmoji)

        val domain = JournalEntryWithRelations(
            entry = entity,
            tags = emptyList(),
            attachments = emptyList(),
        ).toDomain()

        assertNull(domain.mood)
        assertEquals(1_700_000_500_000L, domain.deletedAtEpochMs)
        assertEquals(true, domain.isDraft)
    }

    @Test
    fun `unknown stored media type defaults safely to IMAGE`() {
        val attachment = MediaAttachment(
            id = "m9",
            entryId = "e9",
            type = MediaType.IMAGE,
            relativePath = "images/m9.jpg",
            thumbnailPath = null,
            mimeType = "image/jpeg",
            sizeBytes = 100L,
        ).toEntity().copy(type = "UNKNOWN_FUTURE_TYPE")

        assertEquals(MediaType.IMAGE, attachment.toDomain().type)
    }

    @Test
    fun `unknown stored entry style values default safely`() {
        val entity = JournalEntry(
            id = "style-1",
            title = "",
            bodyMarkdown = "",
            mood = null,
            tags = emptyList(),
            attachments = emptyList(),
            isFavorite = false,
            isDraft = false,
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 1L,
        ).toEntity().copy(
            fontStyle = "UNKNOWN_FONT",
            colorTheme = "UNKNOWN_COLOR",
            layoutStyle = "UNKNOWN_LAYOUT",
        )

        val mappedStyle = JournalEntryWithRelations(
            entry = entity,
            tags = emptyList(),
            attachments = emptyList(),
        ).toDomain().style

        assertEquals(EntryFontStyle.SANS, mappedStyle.fontStyle)
        assertEquals(EntryColorTheme.DEFAULT, mappedStyle.colorTheme)
        assertEquals(EntryLayoutStyle.STANDARD, mappedStyle.layoutStyle)
    }

    @Test
    fun `user profile and weekly goal mappers roundtrip and fallback safely`() {
        val profile = UserProfile(
            displayName = "Julián",
            motto = "Calma diaria",
            avatarMode = AvatarMode.ICON,
            avatarIconKey = ProfileAvatarIconKey.NIGHTS_STAY,
            avatarPhotoRelativePath = "profile/avatar_1.jpg",
            avatarShape = ProfileAvatarShape.HEART,
            weeklyGoalDays = 6,
        )
        val entity = profile.toEntity(updatedAtEpochMs = 42L)
        assertEquals(profile, entity.toDomain())

        val legacyEmoji = entity.copy(avatarMode = "EMOJI").toDomain()
        assertEquals(AvatarMode.ICON, legacyEmoji.avatarMode)

        val corrupted = entity.copy(
            avatarMode = "FUTURE_MODE",
            avatarShape = "FUTURE_SHAPE",
            avatarIconKey = "",
            weeklyGoalDays = 0,
        ).toDomain()
        assertEquals(AvatarMode.INITIALS, corrupted.avatarMode)
        assertEquals(ProfileAvatarShape.COOKIE_9, corrupted.avatarShape)
        assertEquals(ProfileAvatarIconKey.SPA, corrupted.avatarIconKey)
        assertEquals(1, corrupted.weeklyGoalDays)

        val record = WeeklyGoalRecord(
            weekStartEpochDay = 20_000L,
            targetDays = 4,
            completedDays = 4,
            metGoal = true,
        )
        assertEquals(record, record.toEntity(updatedAtEpochMs = 99L).toDomain())
    }

    @Test
    fun `collection, time capsule, habit and habit log mappers roundtrip and fallback safely`() {
        val collection = JournalCollection(
            id = "col-1",
            name = "Naturaleza",
            description = "Paseos por el bosque",
            shapeToken = ProfileAvatarShape.FLOWER,
            colorSeedArgb = 0xFF82D5C7L,
            iconKey = CollectionIconKey.NATURE,
            entryCount = 0,
            coverMediaPath = null,
            createdAtEpochMs = 100L,
            updatedAtEpochMs = 200L,
        )
        val collectionEntity = collection.toEntity()
        assertEquals(collection, collectionEntity.toDomain())
        val fallbackCollection = collectionEntity.copy(
            shapeToken = "INVALID_SHAPE",
            iconKey = "INVALID_ICON",
        ).toDomain(entryCount = 3, coverMediaPath = "images/cover.jpg")
        assertEquals(ProfileAvatarShape.COOKIE_9, fallbackCollection.shapeToken)
        assertEquals(CollectionIconKey.BOOK, fallbackCollection.iconKey)
        assertEquals(3, fallbackCollection.entryCount)
        assertEquals("images/cover.jpg", fallbackCollection.coverMediaPath)

        val capsule = TimeCapsule(
            id = "cap-1",
            title = "Para mi yo del futuro",
            bodyMarkdown = "Recuerda respirar.",
            mood = Mood.GOOD,
            createdAtEpochMs = 10L,
            unlockAtEpochMs = 20L,
            openedAtEpochMs = 30L,
            convertedEntryId = "entry-9",
        )
        val capsuleEntity = capsule.toEntity()
        assertEquals(capsule, capsuleEntity.toDomain())
        assertNull(capsuleEntity.copy(moodLevel = 99).toDomain().mood)

        val habit = Habit(
            id = "hab-1",
            name = "Beber agua",
            description = "8 vasos",
            type = HabitType.QUANTITATIVE,
            targetCount = 8,
            unit = "vasos",
            scheduledDays = setOf(1, 3, 5),
            shapeToken = ProfileAvatarShape.HEART,
            colorSeedArgb = 0xFFB0C6FFL,
            iconKey = HabitIconKey.WATER_DROP,
            isArchived = false,
            sortOrder = 1,
            createdAtEpochMs = 50L,
            updatedAtEpochMs = 60L,
        )
        val habitEntity = habit.toEntity()
        assertEquals("1,3,5", habitEntity.scheduledDaysCsv)
        assertEquals(habit, habitEntity.toDomain())

        val fallbackHabit = habitEntity.copy(
            type = "UNKNOWN_TYPE",
            targetCount = 0,
            scheduledDaysCsv = "0, 8, foo",
            shapeToken = "UNKNOWN_SHAPE",
            iconKey = "UNKNOWN_ICON",
        ).toDomain()
        assertEquals(HabitType.BINARY, fallbackHabit.type)
        assertEquals(1, fallbackHabit.targetCount)
        assertEquals(Habit.ALL_WEEK_DAYS, fallbackHabit.scheduledDays)
        assertEquals(ProfileAvatarShape.CLOVER_4, fallbackHabit.shapeToken)
        assertEquals(HabitIconKey.CHECK_CIRCLE, fallbackHabit.iconKey)

        val log = HabitLog(
            habitId = "hab-1",
            epochDay = 20_050L,
            completedValue = 6,
            isCompleted = false,
            updatedAtEpochMs = 70L,
        )
        assertEquals(log, log.toEntity().toDomain())
        assertEquals(0, log.copy(completedValue = -5).toEntity().completedValue)
    }

    @Test
    fun `song reference mapper roundtrips and defaults unknown provider safely`() {
        val song = SongReference(
            id = "song-1",
            entryId = "entry-1",
            title = "Instant Crush",
            artist = "Daft Punk",
            album = "Random Access Memories",
            provider = MusicProvider.YOUTUBE_MUSIC,
            externalUrl = "https://music.youtube.com/watch?v=a5uQMwRMHcs",
            artworkRelativePath = "music/song-1.jpg",
            durationSeconds = 337,
            displayOrder = 0,
            createdAtEpochMs = 1_700_000_000_000L,
        )
        val entity = song.toEntity()
        assertEquals(song, entity.toDomain())
        assertEquals(MusicProvider.SPOTIFY, entity.copy(provider = "UNKNOWN").toDomain().provider)

        val baseEntry = JournalEntry(
            id = "entry-1",
            title = "T",
            bodyMarkdown = "B",
            mood = null,
            tags = emptyList(),
            attachments = emptyList(),
            isFavorite = false,
            isDraft = false,
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 1L,
        )
        val secondSong = song.copy(id = "song-2", displayOrder = 1)
        val mapped = JournalEntryWithRelations(
            entry = baseEntry.toEntity(),
            tags = emptyList(),
            attachments = emptyList(),
            songs = listOf(secondSong.toEntity(), entity),
        ).toDomain()
        assertEquals(listOf(song, secondSong), mapped.songs)
    }
}
