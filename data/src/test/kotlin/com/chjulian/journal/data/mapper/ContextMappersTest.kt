package com.chjulian.journal.data.mapper

import com.chjulian.journal.data.local.JournalEntryWithRelations
import com.chjulian.journal.domain.model.HealthSnapshot
import com.chjulian.journal.domain.model.HealthSource
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.LocationSnapshot
import com.chjulian.journal.domain.model.MediaAttachment
import com.chjulian.journal.domain.model.MediaType
import com.chjulian.journal.domain.model.Mood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ContextMappersTest {

    @Test
    fun `roundtrip location, health and AUDIO attachment preserves all fields`() {
        val location = LocationSnapshot(
            latitude = 40.4168,
            longitude = -3.7038,
            placeName = "Parque del Retiro, Madrid",
        )
        val health = HealthSnapshot(
            stepsCount = 8_420,
            sleepMinutes = 455,
            activeMinutes = 42,
            source = HealthSource.HEALTH_CONNECT,
        )
        val audioAttachment = MediaAttachment(
            id = "aud-1",
            entryId = "entry-ctx-1",
            type = MediaType.AUDIO,
            relativePath = "audio/aud-1.m4a",
            thumbnailPath = null,
            mimeType = "audio/mp4",
            sizeBytes = 64_000L,
            durationMs = 12_500L,
            displayOrder = 0,
        )
        val entry = JournalEntry(
            id = "entry-ctx-1",
            title = "Paseo de tarde",
            bodyMarkdown = "Nota de voz y datos del día.",
            mood = Mood.GOOD,
            tags = emptyList(),
            attachments = listOf(audioAttachment),
            isFavorite = false,
            isDraft = false,
            createdAtEpochMs = 1_700_000_000_000L,
            updatedAtEpochMs = 1_700_000_060_000L,
            location = location,
            health = health,
        )

        val withRelations = JournalEntryWithRelations(
            entry = entry.toEntity(),
            tags = emptyList(),
            attachments = entry.attachments.map { it.toEntity() },
            location = location.toEntity(entry.id),
            health = health.toEntity(entry.id),
        )

        val mapped = withRelations.toDomain()
        assertEquals(entry, mapped)
        assertEquals(location, mapped.location)
        assertEquals(health, mapped.health)
        assertEquals(MediaType.AUDIO, mapped.attachments.single().type)
        assertNull(mapped.attachments.single().thumbnailPath)
    }

    @Test
    fun `unknown stored health source defaults safely to MANUAL`() {
        val entity = HealthSnapshot(
            stepsCount = 3_000,
            sleepMinutes = 390,
            activeMinutes = 15,
            source = HealthSource.HEALTH_CONNECT,
        ).toEntity("entry-2").copy(source = "UNKNOWN_SOURCE")

        assertEquals(HealthSource.MANUAL, entity.toDomain().source)
    }

    @Test
    fun `null location and health map cleanly to null`() {
        val entry = JournalEntry(
            id = "entry-plain",
            title = "Sin contexto",
            bodyMarkdown = "Solo texto.",
            mood = null,
            tags = emptyList(),
            attachments = emptyList(),
            isFavorite = false,
            isDraft = false,
            createdAtEpochMs = 1_700_000_000_000L,
            updatedAtEpochMs = 1_700_000_000_000L,
        )

        val mapped = JournalEntryWithRelations(
            entry = entry.toEntity(),
            tags = emptyList(),
            attachments = emptyList(),
            location = null,
            health = null,
        ).toDomain()

        assertNull(mapped.location)
        assertNull(mapped.health)
    }
}
