package com.chjulian.journal.data.export

import com.chjulian.journal.data.reminder.ReminderConfigDto
import com.chjulian.journal.data.reminder.ReminderSlotDto
import com.chjulian.journal.domain.model.HealthSnapshot
import com.chjulian.journal.domain.model.HealthSource
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.LocationSnapshot
import com.chjulian.journal.domain.model.MediaAttachment
import com.chjulian.journal.domain.model.MediaType
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.model.Tag
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipInputStream

class ZipExportGeneratorTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val generator = ZipExportGenerator(json)

    @Test
    fun `writeExport creates valid zip with html, markdown, manifest and escapes html`() = runTest {
        val imageFile = tempFolder.newFile("sample.jpg").apply {
            writeBytes(byteArrayOf(1, 2, 3, 4, 5))
        }
        val entry = JournalEntry(
            id = "abcdef12-3456-7890-abcd-ef1234567890",
            title = "Título <script>alert('xss')</script> & \"notas\"",
            bodyMarkdown = "Texto con <b>HTML</b> & comillas 'simples'.",
            mood = Mood.GOOD,
            tags = listOf(Tag(id = "t1", name = "reflexión")),
            attachments = listOf(
                MediaAttachment(
                    id = "m1",
                    entryId = "abcdef12-3456-7890-abcd-ef1234567890",
                    type = MediaType.IMAGE,
                    relativePath = "images/sample.jpg",
                    thumbnailPath = null,
                    mimeType = "image/jpeg",
                    sizeBytes = 5L,
                    durationMs = 0L,
                    displayOrder = 0,
                )
            ),
            isFavorite = true,
            isDraft = false,
            createdAtEpochMs = 1_700_000_000_000L,
            updatedAtEpochMs = 1_700_000_050_000L,
        )

        val output = ByteArrayOutputStream()
        val summary = generator.writeExport(
            entries = listOf(entry),
            includeMedia = true,
            exportedAtEpochMs = 1_700_000_100_000L,
            outputStream = output,
            mediaFileResolver = { imageFile },
        )

        assertEquals(1, summary.entryCount)
        assertEquals(1, summary.mediaCount)
        assertTrue(summary.totalBytes > 0L)

        val files = unzipToMap(output.toByteArray())
        val indexHtml = files[ZipExportGenerator.INDEX_FILE_NAME]
        val manifestJson = files[ZipExportGenerator.MANIFEST_FILE_NAME]
        val mdEntry = files.entries.firstOrNull { it.key.startsWith("entries/") && it.key.endsWith(".md") }
        val mediaEntry = files.entries.firstOrNull { it.key.startsWith("media/") }

        assertNotNull(indexHtml)
        assertNotNull(manifestJson)
        assertNotNull(mdEntry)
        assertNotNull(mediaEntry)

        assertFalse(indexHtml!!.contains("<script>alert('xss')</script>"))
        assertTrue(indexHtml.contains("&lt;script&gt;alert(&#39;xss&#39;)&lt;/script&gt; &amp; &quot;notas&quot;"))
        assertTrue(indexHtml.contains("&lt;b&gt;HTML&lt;/b&gt;"))

        val decodedManifest = json.decodeFromString<ExportManifest>(manifestJson!!)
        assertEquals(1, decodedManifest.schemaVersion)
        assertEquals(1, decodedManifest.entryCount)
        assertEquals(1, decodedManifest.mediaCount)
        assertEquals(listOf("reflexión"), decodedManifest.entries.first().tags)

        assertTrue(mdEntry!!.value.contains("favorite: true"))
        assertTrue(mdEntry.value.contains("Texto con <b>HTML</b>"))
    }

    @Test
    fun `writeExport omits media files when includeMedia is false`() = runTest {
        val imageFile = tempFolder.newFile("skip.jpg").apply {
            writeBytes(byteArrayOf(9, 8, 7))
        }
        val entry = JournalEntry(
            id = "entry-no-media",
            title = "Solo texto",
            bodyMarkdown = "Sin archivos adjuntos en el zip.",
            mood = Mood.NEUTRAL,
            tags = emptyList(),
            attachments = listOf(
                MediaAttachment(
                    id = "m2",
                    entryId = "entry-no-media",
                    type = MediaType.IMAGE,
                    relativePath = "images/skip.jpg",
                    thumbnailPath = null,
                    mimeType = "image/jpeg",
                    sizeBytes = 3L,
                )
            ),
            isFavorite = false,
            isDraft = false,
            createdAtEpochMs = 1_700_000_000_000L,
            updatedAtEpochMs = 1_700_000_000_000L,
        )

        val output = ByteArrayOutputStream()
        val summary = generator.writeExport(
            entries = listOf(entry),
            includeMedia = false,
            exportedAtEpochMs = 1_700_000_100_000L,
            outputStream = output,
            mediaFileResolver = { imageFile },
        )

        assertEquals(1, summary.entryCount)
        assertEquals(0, summary.mediaCount)

        val files = unzipToMap(output.toByteArray())
        assertTrue(files.keys.none { it.startsWith("media/") })
        assertTrue(files.containsKey(ZipExportGenerator.INDEX_FILE_NAME))
        assertTrue(files.containsKey(ZipExportGenerator.MANIFEST_FILE_NAME))
    }

    @Test
    fun `writeExport includes location, health summary and audio tag`() = runTest {
        val audioFile = tempFolder.newFile("note.m4a").apply {
            writeBytes(byteArrayOf(4, 5, 6, 7))
        }
        val entry = JournalEntry(
            id = "ctx-entry-1234",
            title = "Día en la montaña",
            bodyMarkdown = "Una caminata larga.",
            mood = Mood.GREAT,
            tags = listOf(Tag(id = "t1", name = "naturaleza")),
            attachments = listOf(
                MediaAttachment(
                    id = "a1",
                    entryId = "ctx-entry-1234",
                    type = MediaType.AUDIO,
                    relativePath = "audio/note.m4a",
                    thumbnailPath = null,
                    mimeType = "audio/mp4",
                    sizeBytes = 4L,
                    durationMs = 9_000L,
                    displayOrder = 0,
                )
            ),
            isFavorite = false,
            isDraft = false,
            createdAtEpochMs = 1_700_000_000_000L,
            updatedAtEpochMs = 1_700_000_000_000L,
            location = LocationSnapshot(
                latitude = 40.7831,
                longitude = -3.9912,
                placeName = "Sierra de Guadarrama",
            ),
            health = HealthSnapshot(
                stepsCount = 12_340,
                sleepMinutes = 480,
                activeMinutes = 95,
                source = HealthSource.HEALTH_CONNECT,
            ),
        )

        val output = ByteArrayOutputStream()
        val summary = generator.writeExport(
            entries = listOf(entry),
            includeMedia = true,
            exportedAtEpochMs = 1_700_000_100_000L,
            outputStream = output,
            mediaFileResolver = { audioFile },
        )

        assertEquals(1, summary.entryCount)
        assertEquals(1, summary.mediaCount)

        val files = unzipToMap(output.toByteArray())
        val indexHtml = files[ZipExportGenerator.INDEX_FILE_NAME]!!
        val manifestJson = files[ZipExportGenerator.MANIFEST_FILE_NAME]!!
        val mdContent = files.entries.first { it.key.startsWith("entries/") && it.key.endsWith(".md") }.value

        assertTrue(indexHtml.contains("Sierra de Guadarrama"))
        assertTrue(indexHtml.contains("12340 pasos"))
        assertTrue(indexHtml.contains("480 min sueño"))
        assertTrue(indexHtml.contains("95 min activos"))
        assertTrue(indexHtml.contains("<audio controls src=\"media/"))

        assertTrue(mdContent.contains("placeName: \"Sierra de Guadarrama\""))
        assertTrue(mdContent.contains("steps: 12340"))
        assertTrue(mdContent.contains("[Nota de voz]"))

        val manifest = json.decodeFromString<ExportManifest>(manifestJson)
        val manifestEntry = manifest.entries.single()
        assertEquals("Sierra de Guadarrama", manifestEntry.location?.placeName)
        assertEquals(40.7831, manifestEntry.location?.latitude ?: 0.0, 0.0001)
        assertEquals(12_340, manifestEntry.health?.stepsCount)
        assertEquals("HEALTH_CONNECT", manifestEntry.health?.source)
        assertEquals("AUDIO", manifestEntry.attachments.single().type)
    }

    @Test
    fun `writeExport packages draft flag, profile avatar photo, preferences and reminders`() = runTest {
        val avatarFile = tempFolder.newFile("my_avatar.jpg").apply {
            writeBytes(byteArrayOf(11, 22, 33))
        }
        val draft = JournalEntry(
            id = "draft-1",
            title = "Idea rápida",
            bodyMarkdown = "Texto en borrador",
            mood = null,
            tags = emptyList(),
            attachments = emptyList(),
            isFavorite = false,
            isDraft = true,
            createdAtEpochMs = 1_700_000_000_000L,
            updatedAtEpochMs = 1_700_000_001_000L,
        )
        val output = ByteArrayOutputStream()
        val summary = generator.writeExport(
            entries = listOf(draft),
            includeMedia = true,
            exportedAtEpochMs = 1_700_000_002_000L,
            outputStream = output,
            mediaFileResolver = { path -> if (path == "profile/my_avatar.jpg") avatarFile else null },
            profile = ExportManifestProfile(
                displayName = "Julián",
                avatarMode = "PHOTO",
            ),
            avatarPhotoRelativePath = "profile/my_avatar.jpg",
            preferences = ExportManifestPreferences(themeMode = "DARK", entriesLayoutMode = "MASONRY"),
            reminders = ReminderConfigDto(
                slots = listOf(ReminderSlotDto(id = "morning", label = "Mañana", hour = 8, minute = 0, enabled = true)),
                skipIfWrittenToday = true,
            ),
        )

        assertEquals(1, summary.entryCount)
        assertEquals(1, summary.mediaCount)
        val files = unzipToMap(output.toByteArray())
        val mdContent = files.entries.first { it.key.startsWith("entries/") && it.key.endsWith(".md") }.value
        assertTrue(mdContent.contains("draft: true"))

        val manifest = json.decodeFromString<ExportManifest>(files[ZipExportGenerator.MANIFEST_FILE_NAME]!!)
        assertTrue(manifest.entries.single().isDraft)
        val avatarArchivePath = manifest.profile?.avatarPhotoArchivePath
        assertNotNull(avatarArchivePath)
        assertTrue(files.containsKey(avatarArchivePath))
        assertEquals("DARK", manifest.preferences?.themeMode)
        assertEquals("MASONRY", manifest.preferences?.entriesLayoutMode)
        assertEquals(8, manifest.reminders?.slots?.single()?.hour)
    }

    private fun unzipToMap(bytes: ByteArray): Map<String, String> {
        val result = linkedMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var zipEntry = zis.nextEntry
            while (zipEntry != null) {
                val content = zis.readBytes().toString(StandardCharsets.UTF_8)
                result[zipEntry.name] = content
                zis.closeEntry()
                zipEntry = zis.nextEntry
            }
        }
        return result
    }
}
