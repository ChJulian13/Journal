package com.chjulian.journal.data.export

import com.chjulian.journal.data.reminder.ReminderConfigDto
import com.chjulian.journal.domain.model.ExportSummary
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.MediaAttachment
import com.chjulian.journal.domain.model.MediaType
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FilterOutputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class ExportManifestWeeklyGoal(
    val weekStartEpochDay: Long,
    val targetDays: Int,
    val completedDays: Int,
    val metGoal: Boolean,
)

@Serializable
data class ExportManifestProfile(
    val displayName: String = "",
    val motto: String = "",
    val avatarMode: String = "INITIALS",
    val avatarIconKey: String = "SPA",
    val avatarShape: String = "COOKIE_9",
    val avatarPhotoArchivePath: String? = null,
    val weeklyGoalDays: Int = 4,
    val selectedGoals: List<String> = emptyList(),
    val weeklyGoalHistory: List<ExportManifestWeeklyGoal> = emptyList(),
)

@Serializable
data class ExportManifestPreferences(
    val themeMode: String = "SYSTEM",
    val colorScheme: String = "DYNAMIC",
    val pureBlackDark: Boolean = false,
    val appFontFamily: String = "GOOGLE_SANS_FLEX",
    val entriesLayoutMode: String = "CARDS",
    val mediaLayoutMode: String = "COMPACT",
    val startDestination: String = "HOME",
    val preferredMusicProvider: String = "SPOTIFY",
    val saveCapturedPhotosToGallery: Boolean = true,
)

@Serializable
data class ExportManifestCollection(
    val id: String,
    val name: String,
    val description: String = "",
    val shapeToken: String = "COOKIE_9",
    val colorSeedArgb: Long = 0xFFB0C6FFL,
    val iconKey: String = "BOOK",
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
)

@Serializable
data class ExportManifestEntryCollection(
    val entryId: String,
    val collectionId: String,
    val addedAtEpochMs: Long = 0L,
)

@Serializable
data class ExportManifestTimeCapsule(
    val id: String,
    val title: String,
    val bodyMarkdown: String,
    val moodLevel: Int? = null,
    val createdAtEpochMs: Long = 0L,
    val unlockAtEpochMs: Long = 0L,
    val openedAtEpochMs: Long? = null,
    val convertedEntryId: String? = null,
)

@Serializable
data class ExportManifestHabitActionPlan(
    val identityStatement: String = "",
    val cuePlan: String = "",
    val motivationPlan: String = "",
    val frictionPlan: String = "",
    val rewardPlan: String = "",
    val updatedAtEpochMs: Long = 0L,
)

@Serializable
data class ExportManifestHabit(
    val id: String,
    val name: String,
    val description: String = "",
    val direction: String = "BUILD",
    val type: String = "BINARY",
    val targetCount: Int = 1,
    val unit: String = "",
    val scheduledDaysCsv: String = "1,2,3,4,5,6,7",
    val scheduleHistory: String = "",
    val shapeToken: String = "CLOVER_4",
    val colorSeedArgb: Long = 0xFF82D5C7L,
    val iconKey: String = "CHECK_CIRCLE",
    val actionPlan: ExportManifestHabitActionPlan? = null,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
)

@Serializable
data class ExportManifestHabitLog(
    val habitId: String,
    val epochDay: Long,
    val completedValue: Int = 0,
    val isCompleted: Boolean = false,
    val updatedAtEpochMs: Long = 0L,
)

data class MemoriesAndHabitsExportData(
    val collections: List<ExportManifestCollection> = emptyList(),
    val entryCollections: List<ExportManifestEntryCollection> = emptyList(),
    val timeCapsules: List<ExportManifestTimeCapsule> = emptyList(),
    val habits: List<ExportManifestHabit> = emptyList(),
    val habitLogs: List<ExportManifestHabitLog> = emptyList(),
    val preferences: ExportManifestPreferences? = null,
    val reminders: ReminderConfigDto? = null,
)

@Serializable
data class ExportManifest(
    val schemaVersion: Int = 1,
    val exportedAtEpochMs: Long,
    val exportedAtIso: String,
    val includeMedia: Boolean,
    val entryCount: Int,
    val mediaCount: Int,
    val entries: List<ExportManifestEntry>,
    val profile: ExportManifestProfile? = null,
    val collections: List<ExportManifestCollection> = emptyList(),
    val entryCollections: List<ExportManifestEntryCollection> = emptyList(),
    val timeCapsules: List<ExportManifestTimeCapsule> = emptyList(),
    val habits: List<ExportManifestHabit> = emptyList(),
    val habitLogs: List<ExportManifestHabitLog> = emptyList(),
    val preferences: ExportManifestPreferences? = null,
    val reminders: ReminderConfigDto? = null,
)

@Serializable
data class ExportManifestLocation(
    val placeName: String,
    val latitude: Double,
    val longitude: Double,
)

@Serializable
data class ExportManifestHealth(
    val stepsCount: Int,
    val sleepMinutes: Int,
    val activeMinutes: Int,
    val source: String,
)

@Serializable
data class ExportManifestEntry(
    val id: String,
    val title: String,
    val markdownPath: String,
    val moodLevel: Int?,
    val moodLabel: String?,
    val isFavorite: Boolean,
    val isDraft: Boolean = false,
    val isDeleted: Boolean,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val createdAtIso: String,
    val tags: List<String>,
    val attachments: List<ExportManifestAttachment>,
    val location: ExportManifestLocation? = null,
    val health: ExportManifestHealth? = null,
    val drawings: List<ExportManifestDrawing> = emptyList(),
    val songs: List<ExportManifestSong> = emptyList(),
    val fontStyle: String = "SANS",
    val colorTheme: String = "DEFAULT",
    val layoutStyle: String = "STANDARD",
    val backgroundStyle: String = "NONE",
)

@Serializable
data class ExportManifestSong(
    val id: String,
    val title: String,
    val artist: String = "",
    val album: String = "",
    val provider: String = "SPOTIFY",
    val externalUrl: String = "",
    val artworkArchivePath: String? = null,
    val durationSeconds: Int = 0,
    val displayOrder: Int = 0,
    val createdAtEpochMs: Long = 0L,
)

@Serializable
data class ExportManifestAttachment(
    val id: String,
    val type: String,
    val mimeType: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val archivePath: String?,
)

@Serializable
data class ExportManifestDrawing(
    val id: String,
    val strokesArchivePath: String? = null,
    val previewArchivePath: String? = null,
    val strokeCount: Int = 0,
    val createdAtEpochMs: Long = 0L,
)

@Singleton
class ZipExportGenerator @Inject constructor(
    private val json: Json,
) {
    private val fileDateFormatter: DateTimeFormatter = DateTimeFormatter
        .ofPattern("yyyy-MM-dd", Locale.US)
        .withZone(ZoneId.systemDefault())

    private val displayDateFormatter: DateTimeFormatter = DateTimeFormatter
        .ofPattern("dd MMM yyyy, HH:mm", Locale.forLanguageTag("es"))
        .withZone(ZoneId.systemDefault())

    suspend fun writeExport(
        entries: List<JournalEntry>,
        includeMedia: Boolean,
        exportedAtEpochMs: Long,
        outputStream: OutputStream,
        mediaFileResolver: (String) -> File?,
        onProgress: suspend (processed: Int, total: Int, message: String) -> Unit = { _, _, _ -> },
        profile: ExportManifestProfile? = null,
        memoriesAndHabits: MemoriesAndHabitsExportData = MemoriesAndHabitsExportData(),
        avatarPhotoRelativePath: String? = null,
        preferences: ExportManifestPreferences? = null,
        reminders: ReminderConfigDto? = null,
    ): ExportSummary {
        val countingStream = CountingOutputStream(outputStream)
        val hasAvatarCandidate = includeMedia && !avatarPhotoRelativePath.isNullOrBlank()
        val totalMediaCandidates = if (includeMedia) {
            entries.sumOf { it.attachments.size + it.drawings.size + it.songs.size } +
                if (hasAvatarCandidate) 1 else 0
        } else {
            0
        }
        val totalSteps = entries.size + totalMediaCandidates + 2
        var processed = 0
        var exportedMediaCount = 0

        val usedMarkdownNames = mutableSetOf<String>()
        val usedMediaNames = mutableSetOf<String>()
        val manifestEntries = mutableListOf<ExportManifestEntry>()
        val htmlCards = mutableListOf<String>()

        ZipOutputStream(countingStream).use { zip ->
            for (entry in entries) {
                currentCoroutineContext().ensureActive()
                val shortId = sanitizeFileSegment(entry.id.take(8)).ifBlank { "entry" }
                val datePart = fileDateFormatter.format(Instant.ofEpochMilli(entry.createdAtEpochMs))
                val markdownPath = uniqueArchivePath(
                    folder = "entries",
                    baseName = "${datePart}_$shortId",
                    extension = "md",
                    used = usedMarkdownNames,
                )

                val exportedAttachments = mutableListOf<ExportManifestAttachment>()
                val mediaLinksForEntry = mutableListOf<Pair<MediaAttachment, String>>()

                for (attachment in entry.attachments) {
                    currentCoroutineContext().ensureActive()
                    var archivePath: String? = null
                    if (includeMedia) {
                        val file = runCatching { mediaFileResolver(attachment.relativePath) }.getOrNull()
                        if (file != null && file.exists() && file.isFile) {
                            val ext = file.extension.lowercase().ifBlank {
                                when (attachment.type) {
                                    MediaType.VIDEO -> "mp4"
                                    MediaType.AUDIO -> "m4a"
                                    MediaType.IMAGE -> "jpg"
                                }
                            }
                            val base = sanitizeFileSegment("${shortId}_${file.nameWithoutExtension}")
                            val candidatePath = uniqueArchivePath(
                                folder = "media",
                                baseName = base,
                                extension = ext,
                                used = usedMediaNames,
                            )
                            zip.putNextEntry(ZipEntry(candidatePath))
                            file.inputStream().use { input -> input.copyTo(zip, COPY_BUFFER_SIZE) }
                            zip.closeEntry()
                            archivePath = candidatePath
                            exportedMediaCount++
                            mediaLinksForEntry.add(attachment to candidatePath)
                        }
                        processed++
                        onProgress(processed, totalSteps, "Empaquetando archivos multimedia...")
                    }

                    exportedAttachments.add(
                        ExportManifestAttachment(
                            id = attachment.id,
                            type = attachment.type.name,
                            mimeType = attachment.mimeType,
                            sizeBytes = attachment.sizeBytes,
                            durationMs = attachment.durationMs,
                            archivePath = archivePath,
                        )
                    )
                }

                val exportedDrawings = mutableListOf<ExportManifestDrawing>()
                val drawingPreviewLinks = mutableListOf<String>()

                for (drawing in entry.drawings) {
                    currentCoroutineContext().ensureActive()
                    var strokesArchivePath: String? = null
                    var previewArchivePath: String? = null
                    if (includeMedia) {
                        val strokesFile = runCatching {
                            mediaFileResolver(drawing.strokesJsonPath)
                        }.getOrNull()
                        if (strokesFile != null && strokesFile.exists() && strokesFile.isFile) {
                            val ext = strokesFile.extension.lowercase().ifBlank { "json" }
                            val base = sanitizeFileSegment("${shortId}_${strokesFile.nameWithoutExtension}")
                            val candidatePath = uniqueArchivePath(
                                folder = "media",
                                baseName = base,
                                extension = ext,
                                used = usedMediaNames,
                            )
                            zip.putNextEntry(ZipEntry(candidatePath))
                            strokesFile.inputStream().use { input -> input.copyTo(zip, COPY_BUFFER_SIZE) }
                            zip.closeEntry()
                            strokesArchivePath = candidatePath
                            exportedMediaCount++
                        }

                        val previewFile = runCatching {
                            mediaFileResolver(drawing.previewPath)
                        }.getOrNull()
                        if (previewFile != null && previewFile.exists() && previewFile.isFile) {
                            val ext = previewFile.extension.lowercase().ifBlank { "png" }
                            val base = sanitizeFileSegment("${shortId}_${previewFile.nameWithoutExtension}")
                            val candidatePath = uniqueArchivePath(
                                folder = "media",
                                baseName = base,
                                extension = ext,
                                used = usedMediaNames,
                            )
                            zip.putNextEntry(ZipEntry(candidatePath))
                            previewFile.inputStream().use { input -> input.copyTo(zip, COPY_BUFFER_SIZE) }
                            zip.closeEntry()
                            previewArchivePath = candidatePath
                            drawingPreviewLinks.add(candidatePath)
                            exportedMediaCount++
                        }
                        processed++
                        onProgress(processed, totalSteps, "Empaquetando dibujos...")
                    }

                    exportedDrawings.add(
                        ExportManifestDrawing(
                            id = drawing.id,
                            strokesArchivePath = strokesArchivePath,
                            previewArchivePath = previewArchivePath,
                            strokeCount = drawing.strokeCount,
                            createdAtEpochMs = drawing.createdAtEpochMs,
                        ),
                    )
                }

                val exportedSongs = mutableListOf<ExportManifestSong>()
                for ((songIndex, song) in entry.songs.withIndex()) {
                    currentCoroutineContext().ensureActive()
                    var artworkArchivePath: String? = null
                    if (includeMedia) {
                        val artworkPath = song.artworkRelativePath
                        if (!artworkPath.isNullOrBlank()) {
                            val artworkFile = runCatching { mediaFileResolver(artworkPath) }.getOrNull()
                            if (artworkFile != null && artworkFile.exists() && artworkFile.isFile) {
                                val ext = artworkFile.extension.lowercase().ifBlank { "jpg" }
                                val base = sanitizeFileSegment("${shortId}_song_${artworkFile.nameWithoutExtension}")
                                val candidatePath = uniqueArchivePath(
                                    folder = "media",
                                    baseName = base,
                                    extension = ext,
                                    used = usedMediaNames,
                                )
                                zip.putNextEntry(ZipEntry(candidatePath))
                                artworkFile.inputStream().use { input -> input.copyTo(zip, COPY_BUFFER_SIZE) }
                                zip.closeEntry()
                                artworkArchivePath = candidatePath
                                exportedMediaCount++
                            }
                        }
                        processed++
                        onProgress(processed, totalSteps, "Empaquetando carátulas musicales...")
                    }
                    exportedSongs.add(
                        ExportManifestSong(
                            id = song.id,
                            title = song.title,
                            artist = song.artist,
                            album = song.album,
                            provider = song.provider.name,
                            externalUrl = song.externalUrl,
                            artworkArchivePath = artworkArchivePath,
                            durationSeconds = song.durationSeconds,
                            displayOrder = songIndex,
                            createdAtEpochMs = song.createdAtEpochMs,
                        ),
                    )
                }

                val markdownContent = buildEntryMarkdown(entry, mediaLinksForEntry, drawingPreviewLinks)
                writeTextZipEntry(zip, markdownPath, markdownContent)

                manifestEntries.add(
                    ExportManifestEntry(
                        id = entry.id,
                        title = entry.title,
                        markdownPath = markdownPath,
                        moodLevel = entry.mood?.level,
                        moodLabel = entry.mood?.label,
                        isFavorite = entry.isFavorite,
                        isDraft = entry.isDraft,
                        isDeleted = entry.deletedAtEpochMs != null,
                        createdAtEpochMs = entry.createdAtEpochMs,
                        updatedAtEpochMs = entry.updatedAtEpochMs,
                        createdAtIso = Instant.ofEpochMilli(entry.createdAtEpochMs).toString(),
                        tags = entry.tags.map { it.name },
                        attachments = exportedAttachments,
                        location = entry.location?.let { loc ->
                            ExportManifestLocation(
                                placeName = loc.placeName,
                                latitude = loc.latitude,
                                longitude = loc.longitude,
                            )
                        },
                        health = entry.health?.let { h ->
                            ExportManifestHealth(
                                stepsCount = h.stepsCount,
                                sleepMinutes = h.sleepMinutes,
                                activeMinutes = h.activeMinutes,
                                source = h.source.name,
                            )
                        },
                        drawings = exportedDrawings,
                        songs = exportedSongs,
                        fontStyle = entry.style.fontStyle.name,
                        colorTheme = entry.style.colorTheme.name,
                        layoutStyle = entry.style.layoutStyle.name,
                        backgroundStyle = entry.style.backgroundStyle.name,
                    )
                )

                htmlCards.add(buildEntryHtmlCard(entry, markdownPath, mediaLinksForEntry, drawingPreviewLinks))

                processed++
                onProgress(processed, totalSteps, "Exportando entradas...")
            }

            currentCoroutineContext().ensureActive()
            var avatarPhotoArchivePath: String? = null
            if (includeMedia && !avatarPhotoRelativePath.isNullOrBlank()) {
                val avatarFile = runCatching { mediaFileResolver(avatarPhotoRelativePath) }.getOrNull()
                if (avatarFile != null && avatarFile.exists() && avatarFile.isFile) {
                    val ext = avatarFile.extension.lowercase().ifBlank { "jpg" }
                    val candidatePath = uniqueArchivePath(
                        folder = "media",
                        baseName = "profile_avatar",
                        extension = ext,
                        used = usedMediaNames,
                    )
                    zip.putNextEntry(ZipEntry(candidatePath))
                    avatarFile.inputStream().use { input -> input.copyTo(zip, COPY_BUFFER_SIZE) }
                    zip.closeEntry()
                    avatarPhotoArchivePath = candidatePath
                    exportedMediaCount++
                }
                processed++
                onProgress(processed, totalSteps, "Empaquetando foto de perfil...")
            }
            val effectiveProfile = if (avatarPhotoArchivePath != null) {
                profile?.copy(avatarPhotoArchivePath = avatarPhotoArchivePath)
            } else {
                profile
            }

            currentCoroutineContext().ensureActive()
            val manifest = ExportManifest(
                schemaVersion = 1,
                exportedAtEpochMs = exportedAtEpochMs,
                exportedAtIso = Instant.ofEpochMilli(exportedAtEpochMs).toString(),
                includeMedia = includeMedia,
                entryCount = entries.size,
                mediaCount = exportedMediaCount,
                entries = manifestEntries,
                profile = effectiveProfile,
                collections = memoriesAndHabits.collections,
                entryCollections = memoriesAndHabits.entryCollections,
                timeCapsules = memoriesAndHabits.timeCapsules,
                habits = memoriesAndHabits.habits,
                habitLogs = memoriesAndHabits.habitLogs,
                preferences = preferences,
                reminders = reminders,
            )
            writeTextZipEntry(zip, MANIFEST_FILE_NAME, json.encodeToString(manifest))
            processed++
            onProgress(processed, totalSteps, "Generando manifiesto...")

            currentCoroutineContext().ensureActive()
            val indexHtml = buildIndexHtml(
                exportedAtEpochMs = exportedAtEpochMs,
                entryCount = entries.size,
                mediaCount = exportedMediaCount,
                cardsHtml = htmlCards.joinToString("\n"),
            )
            writeTextZipEntry(zip, INDEX_FILE_NAME, indexHtml)
            processed++
            onProgress(processed, totalSteps, "Generando índice HTML...")
            zip.finish()
        }

        countingStream.flush()
        return ExportSummary(
            entryCount = entries.size,
            mediaCount = exportedMediaCount,
            totalBytes = countingStream.bytesWritten,
        )
    }

    private fun buildEntryMarkdown(
        entry: JournalEntry,
        mediaLinks: List<Pair<MediaAttachment, String>>,
        drawingPreviewLinks: List<String> = emptyList(),
    ): String {
        val createdIso = Instant.ofEpochMilli(entry.createdAtEpochMs).toString()
        val updatedIso = Instant.ofEpochMilli(entry.updatedAtEpochMs).toString()
        return buildString {
            appendLine("---")
            appendLine("id: ${yamlQuote(entry.id)}")
            appendLine("title: ${yamlQuote(entry.title)}")
            appendLine("createdAt: $createdIso")
            appendLine("updatedAt: $updatedIso")
            entry.mood?.let { mood ->
                appendLine("mood: ${yamlQuote("${mood.emoji} ${mood.label}")}")
                appendLine("moodLevel: ${mood.level}")
            }
            appendLine("favorite: ${entry.isFavorite}")
            if (entry.isDraft) {
                appendLine("draft: true")
            }
            if (entry.deletedAtEpochMs != null) {
                appendLine("inTrash: true")
            }
            if (entry.tags.isNotEmpty()) {
                appendLine("tags: [${entry.tags.joinToString(", ") { yamlQuote(it.name) }}]")
            }
            entry.location?.let { loc ->
                appendLine("location:")
                appendLine("  placeName: ${yamlQuote(loc.placeName)}")
                appendLine("  latitude: ${loc.latitude}")
                appendLine("  longitude: ${loc.longitude}")
            }
            entry.health?.let { h ->
                appendLine("health:")
                appendLine("  steps: ${h.stepsCount}")
                appendLine("  sleepMinutes: ${h.sleepMinutes}")
                appendLine("  activeMinutes: ${h.activeMinutes}")
                appendLine("  source: ${yamlQuote(h.source.name)}")
            }
            if (mediaLinks.isNotEmpty()) {
                appendLine("attachments:")
                mediaLinks.forEach { (_, path) ->
                    appendLine("  - ${yamlQuote(path)}")
                }
            }
            appendLine("---")
            appendLine()
            if (entry.title.isNotBlank()) {
                appendLine("# ${entry.title}")
                appendLine()
            }
            if (entry.bodyMarkdown.isNotBlank()) {
                appendLine(entry.bodyMarkdown)
                appendLine()
            }
            if (mediaLinks.isNotEmpty()) {
                appendLine("## Archivos adjuntos")
                appendLine()
                mediaLinks.forEach { (attachment, path) ->
                    val relativeFromEntries = "../$path"
                    when (attachment.type) {
                        MediaType.IMAGE -> appendLine("![Imagen adjunta]($relativeFromEntries)")
                        MediaType.VIDEO -> appendLine("[Video adjunto]($relativeFromEntries)")
                        MediaType.AUDIO -> appendLine("[Nota de voz]($relativeFromEntries)")
                    }
                }
            }
            if (drawingPreviewLinks.isNotEmpty()) {
                appendLine()
                appendLine("## Dibujos")
                appendLine()
                drawingPreviewLinks.forEach { path ->
                    appendLine("![Dibujo](../$path)")
                }
            }
            if (entry.songs.isNotEmpty()) {
                appendLine()
                appendLine("## Música")
                appendLine()
                entry.songs.forEach { song ->
                    val artistPart = if (song.artist.isNotBlank()) " — ${song.artist}" else ""
                    val url = song.resolveLaunchUrl()
                    appendLine("- [${song.title}$artistPart (${song.provider.shortLabel})]($url)")
                }
            }
        }
    }

    private fun buildEntryHtmlCard(
        entry: JournalEntry,
        markdownPath: String,
        mediaLinks: List<Pair<MediaAttachment, String>>,
        drawingPreviewLinks: List<String> = emptyList(),
    ): String {
        val displayTitle = entry.title.ifBlank { "Entrada sin título" }
        val formattedDate = displayDateFormatter.format(Instant.ofEpochMilli(entry.createdAtEpochMs))
        val moodHtml = entry.mood?.let {
            """<span class="badge mood">${escapeHtml(it.emoji)} ${escapeHtml(it.label)}</span>"""
        }.orEmpty()
        val favoriteHtml = if (entry.isFavorite) {
            """<span class="badge fav">★ Favorita</span>"""
        } else {
            ""
        }
        val trashHtml = if (entry.deletedAtEpochMs != null) {
            """<span class="badge trash">Papelera</span>"""
        } else {
            ""
        }
        val tagsHtml = if (entry.tags.isNotEmpty()) {
            entry.tags.joinToString(" ") { tag ->
                """<span class="tag">#${escapeHtml(tag.name)}</span>"""
            }
        } else {
            ""
        }
        val mediaHtml = if (mediaLinks.isNotEmpty() || drawingPreviewLinks.isNotEmpty()) {
            val attachmentItems = mediaLinks.map { (attachment, archivePath) ->
                val escapedPath = escapeHtml(archivePath)
                when (attachment.type) {
                    MediaType.IMAGE ->
                        """<figure class="media-item"><img src="$escapedPath" alt="Imagen adjunta" loading="lazy"></figure>"""
                    MediaType.VIDEO ->
                        """<figure class="media-item"><video controls preload="metadata" src="$escapedPath"></video></figure>"""
                    MediaType.AUDIO ->
                        """<figure class="media-item media-audio"><audio controls src="$escapedPath"></audio></figure>"""
                }
            }
            val drawingItems = drawingPreviewLinks.map { archivePath ->
                val escapedPath = escapeHtml(archivePath)
                """<figure class="media-item"><img src="$escapedPath" alt="Dibujo a mano alzada" loading="lazy"></figure>"""
            }
            """<div class="media-grid">${(attachmentItems + drawingItems).joinToString("\n")}</div>"""
        } else {
            ""
        }
        val locationHtml = entry.location?.let { loc ->
            val coords = String.format(Locale.US, "%.4f, %.4f", loc.latitude, loc.longitude)
            """<span class="context-chip">📍 ${escapeHtml(loc.placeName)} (${escapeHtml(coords)})</span>"""
        }.orEmpty()
        val healthHtml = entry.health?.takeIf { it.hasData }?.let { h ->
            val parts = buildList {
                if (h.stepsCount > 0) add("${h.stepsCount} pasos")
                if (h.sleepMinutes > 0) add("${h.sleepMinutes} min sueño")
                if (h.activeMinutes > 0) add("${h.activeMinutes} min activos")
            }
            """<span class="context-chip">❤️ ${escapeHtml(parts.joinToString(" · "))}</span>"""
        }.orEmpty()
        val contextHtml = if (locationHtml.isNotEmpty() || healthHtml.isNotEmpty()) {
            """<div class="context-row">$locationHtml$healthHtml</div>"""
        } else {
            ""
        }
        val escapedBody = escapeHtml(entry.bodyMarkdown).replace("\n", "<br>\n")

        return """
        <article class="card">
          <header class="card-header">
            <div>
              <h2>${escapeHtml(displayTitle)}</h2>
              <time datetime="${escapeHtml(Instant.ofEpochMilli(entry.createdAtEpochMs).toString())}">${escapeHtml(formattedDate)}</time>
            </div>
            <div class="badges">$moodHtml$favoriteHtml$trashHtml</div>
          </header>
          $contextHtml
          <div class="body">$escapedBody</div>
          $mediaHtml
          <footer class="card-footer">
            <div class="tags">$tagsHtml</div>
            <a class="md-link" href="${escapeHtml(markdownPath)}">Ver Markdown</a>
          </footer>
        </article>
        """.trimIndent()
    }

    private fun buildIndexHtml(
        exportedAtEpochMs: Long,
        entryCount: Int,
        mediaCount: Int,
        cardsHtml: String,
    ): String {
        val exportedDate = displayDateFormatter.format(Instant.ofEpochMilli(exportedAtEpochMs))
        val content = if (cardsHtml.isBlank()) {
            """<p class="empty">No se encontraron entradas en esta exportación.</p>"""
        } else {
            cardsHtml
        }
        return """
        <!DOCTYPE html>
        <html lang="es">
        <head>
          <meta charset="UTF-8">
          <meta name="viewport" content="width=device-width, initial-scale=1.0">
          <title>Diario exportado</title>
          <style>
            :root {
              color-scheme: light dark;
              --bg: #f6f4f0;
              --surface: #ffffff;
              --text: #1f1e1b;
              --muted: #66635c;
              --border: #e4e0d8;
              --accent: #3d634f;
              --badge-bg: #eef2ef;
              --trash-bg: #fceaea;
              --trash-text: #8c2a2a;
            }
            @media (prefers-color-scheme: dark) {
              :root {
                --bg: #141513;
                --surface: #1e201d;
                --text: #ecebe6;
                --muted: #a6a39a;
                --border: #32352f;
                --accent: #90bfa3;
                --badge-bg: #29332d;
                --trash-bg: #3b2222;
                --trash-text: #f3b1b1;
              }
            }
            * { box-sizing: border-box; }
            body {
              margin: 0;
              font-family: system-ui, -apple-system, "Segoe UI", Roboto, sans-serif;
              background: var(--bg);
              color: var(--text);
              line-height: 1.6;
            }
            main {
              max-width: 820px;
              margin: 0 auto;
              padding: 32px 16px 64px;
            }
            .page-header {
              margin-bottom: 24px;
              border-bottom: 1px solid var(--border);
              padding-bottom: 16px;
            }
            .page-header h1 { margin: 0 0 6px; font-size: 1.9rem; }
            .meta { color: var(--muted); font-size: 0.95rem; margin: 0; }
            .card {
              background: var(--surface);
              border: 1px solid var(--border);
              border-radius: 18px;
              padding: 20px;
              margin-bottom: 18px;
            }
            .card-header {
              display: flex;
              flex-wrap: wrap;
              justify-content: space-between;
              gap: 10px;
              align-items: flex-start;
              margin-bottom: 12px;
            }
            .card-header h2 { margin: 0; font-size: 1.25rem; }
            .card-header time { color: var(--muted); font-size: 0.88rem; }
            .badges { display: flex; flex-wrap: wrap; gap: 6px; }
            .badge {
              display: inline-block;
              padding: 4px 10px;
              border-radius: 999px;
              background: var(--badge-bg);
              font-size: 0.82rem;
              font-weight: 500;
            }
            .badge.trash { background: var(--trash-bg); color: var(--trash-text); }
            .body { word-break: break-word; margin-bottom: 14px; }
            .media-grid {
              display: grid;
              grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
              gap: 10px;
              margin: 14px 0;
            }
            .context-row {
              display: flex;
              flex-wrap: wrap;
              gap: 6px;
              margin-bottom: 12px;
            }
            .context-chip {
              font-size: 0.82rem;
              color: var(--muted);
              background: var(--badge-bg);
              padding: 3px 10px;
              border-radius: 999px;
            }
            .media-item { margin: 0; }
            .media-audio { grid-column: 1 / -1; }
            .media-item audio { width: 100%; }
            .media-item img, .media-item video {
              width: 100%;
              border-radius: 12px;
              display: block;
              max-height: 360px;
              object-fit: cover;
            }
            .card-footer {
              display: flex;
              flex-wrap: wrap;
              justify-content: space-between;
              align-items: center;
              gap: 10px;
              padding-top: 10px;
              border-top: 1px solid var(--border);
            }
            .tags { display: flex; flex-wrap: wrap; gap: 6px; }
            .tag {
              font-size: 0.82rem;
              color: var(--accent);
              background: var(--badge-bg);
              padding: 2px 8px;
              border-radius: 999px;
            }
            .md-link {
              color: var(--accent);
              text-decoration: none;
              font-weight: 600;
              font-size: 0.88rem;
            }
            .md-link:hover { text-decoration: underline; }
            .empty { color: var(--muted); text-align: center; padding: 48px 0; }
          </style>
        </head>
        <body>
          <main>
            <header class="page-header">
              <h1>Mi Diario</h1>
              <p class="meta">Exportado el ${escapeHtml(exportedDate)} · $entryCount entradas · $mediaCount archivos multimedia</p>
            </header>
            $content
          </main>
        </body>
        </html>
        """.trimIndent()
    }

    private fun writeTextZipEntry(zip: ZipOutputStream, path: String, content: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(content.toByteArray(StandardCharsets.UTF_8))
        zip.closeEntry()
    }

    private fun uniqueArchivePath(
        folder: String,
        baseName: String,
        extension: String,
        used: MutableSet<String>,
    ): String {
        var attempt = "$folder/$baseName.$extension"
        var index = 1
        while (!used.add(attempt)) {
            attempt = "$folder/${baseName}_$index.$extension"
            index++
        }
        return attempt
    }

    private fun sanitizeFileSegment(raw: String): String =
        raw.replace(Regex("[^A-Za-z0-9_-]"), "_")

    private fun yamlQuote(value: String): String {
        val escaped = value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\r", " ")
            .replace("\n", " ")
        return "\"$escaped\""
    }

    private class CountingOutputStream(target: OutputStream) : FilterOutputStream(target) {
        var bytesWritten: Long = 0L
            private set

        override fun write(b: Int) {
            out.write(b)
            bytesWritten++
        }

        override fun write(b: ByteArray, off: Int, len: Int) {
            out.write(b, off, len)
            bytesWritten += len
        }
    }

    companion object {
        const val INDEX_FILE_NAME = "index.html"
        const val MANIFEST_FILE_NAME = "manifest.json"
        private const val COPY_BUFFER_SIZE = 16 * 1024

        fun escapeHtml(input: String): String = buildString(input.length) {
            for (ch in input) {
                when (ch) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    '"' -> append("&quot;")
                    '\'' -> append("&#39;")
                    else -> append(ch)
                }
            }
        }
    }
}
