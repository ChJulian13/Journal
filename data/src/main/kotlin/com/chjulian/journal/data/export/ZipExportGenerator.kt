package com.chjulian.journal.data.export

import android.content.Context
import android.text.format.DateFormat
import com.chjulian.journal.data.i18n.LocalizedContextHelper
import com.chjulian.journal.data.reminder.ReminderConfigDto
import com.chjulian.journal.domain.model.ExportSummary
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.MediaAttachment
import com.chjulian.journal.domain.model.MediaType
import com.chjulian.journal.resources.R as StringsR
import dagger.hilt.android.qualifiers.ApplicationContext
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
import java.time.format.FormatStyle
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
    val reminderEnabled: Boolean = false,
    val reminderDefaultMinutes: Int = 540,
    val reminderPerDayConfig: String = "",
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
class ZipExportGenerator internal constructor(
    private val json: Json,
    private val contextProvider: (() -> Context)?,
) {
    @Inject
    constructor(
        json: Json,
        @ApplicationContext context: Context,
    ) : this(json = json, contextProvider = { context })

    constructor(json: Json) : this(json = json, contextProvider = null)

    private val fileDateFormatter: DateTimeFormatter = DateTimeFormatter
        .ofPattern("yyyy-MM-dd", Locale.US)
        .withZone(ZoneId.systemDefault())

    private fun resolveLocalizedContext(): Context? =
        contextProvider?.invoke()?.let { LocalizedContextHelper.wrap(it) }

    private fun resolveActiveLocale(): Locale =
        contextProvider?.invoke()?.let { LocalizedContextHelper.activeLocale(it) }
            ?: Locale.getDefault()

    private fun createDisplayDateFormatter(locale: Locale): DateTimeFormatter =
        try {
            val pattern = DateFormat.getBestDateTimePattern(locale, "yMMMdHm")
            DateTimeFormatter.ofPattern(pattern, locale)
        } catch (_: Throwable) {
            DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
                .withLocale(locale)
        }.withZone(ZoneId.systemDefault())

    private fun text(ctx: Context?, resId: Int, fallback: String): String =
        ctx?.getString(resId) ?: fallback

    private fun quantityText(
        ctx: Context?,
        pluralsId: Int,
        quantity: Int,
        singularFallback: String,
        otherFallback: String,
    ): String = ctx?.resources?.getQuantityString(pluralsId, quantity, quantity)
        ?: if (quantity == 1) singularFallback else otherFallback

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
        val localized = resolveLocalizedContext()
        val activeLocale = resolveActiveLocale()
        val displayDateFormatter = createDisplayDateFormatter(activeLocale)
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
                        onProgress(
                            processed,
                            totalSteps,
                            text(localized, StringsR.string.export_progress_media, "Packaging media files…"),
                        )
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
                        onProgress(
                            processed,
                            totalSteps,
                            text(localized, StringsR.string.export_progress_drawings, "Packaging drawings…"),
                        )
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
                        onProgress(
                            processed,
                            totalSteps,
                            text(localized, StringsR.string.export_progress_music, "Packaging song artwork…"),
                        )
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

                val markdownContent = buildEntryMarkdown(
                    entry = entry,
                    mediaLinks = mediaLinksForEntry,
                    drawingPreviewLinks = drawingPreviewLinks,
                    localized = localized,
                )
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

                htmlCards.add(
                    buildEntryHtmlCard(
                        entry = entry,
                        markdownPath = markdownPath,
                        mediaLinks = mediaLinksForEntry,
                        drawingPreviewLinks = drawingPreviewLinks,
                        localized = localized,
                        displayDateFormatter = displayDateFormatter,
                    ),
                )

                processed++
                onProgress(
                    processed,
                    totalSteps,
                    text(localized, StringsR.string.export_progress_entries, "Exporting entries…"),
                )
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
                onProgress(
                    processed,
                    totalSteps,
                    text(localized, StringsR.string.export_progress_avatar, "Packaging profile photo…"),
                )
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
            onProgress(
                processed,
                totalSteps,
                text(localized, StringsR.string.export_progress_manifest, "Creating backup summary…"),
            )

            currentCoroutineContext().ensureActive()
            val indexHtml = buildIndexHtml(
                exportedAtEpochMs = exportedAtEpochMs,
                entryCount = entries.size,
                mediaCount = exportedMediaCount,
                cardsHtml = htmlCards.joinToString("\n"),
                localized = localized,
                activeLocale = activeLocale,
                displayDateFormatter = displayDateFormatter,
            )
            writeTextZipEntry(zip, INDEX_FILE_NAME, indexHtml)
            processed++
            onProgress(
                processed,
                totalSteps,
                text(localized, StringsR.string.export_progress_index, "Creating HTML index…"),
            )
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
        localized: Context? = null,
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
                appendLine("## ${text(localized, StringsR.string.export_section_attachments, "Attachments")}")
                appendLine()
                mediaLinks.forEach { (attachment, path) ->
                    val relativeFromEntries = "../$path"
                    when (attachment.type) {
                        MediaType.IMAGE ->
                            appendLine("![${text(localized, StringsR.string.export_media_image_alt, "Attached image")}]($relativeFromEntries)")
                        MediaType.VIDEO ->
                            appendLine("[${text(localized, StringsR.string.export_media_video_label, "Attached video")}]($relativeFromEntries)")
                        MediaType.AUDIO ->
                            appendLine("[${text(localized, StringsR.string.export_media_audio_label, "Voice note")}]($relativeFromEntries)")
                    }
                }
            }
            if (drawingPreviewLinks.isNotEmpty()) {
                appendLine()
                appendLine("## ${text(localized, StringsR.string.export_section_drawings, "Drawings")}")
                appendLine()
                val drawingLabel = text(localized, StringsR.string.export_drawing_label, "Drawing")
                drawingPreviewLinks.forEach { path ->
                    appendLine("![$drawingLabel](../$path)")
                }
            }
            if (entry.songs.isNotEmpty()) {
                appendLine()
                appendLine("## ${text(localized, StringsR.string.export_section_music, "Music")}")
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
        localized: Context? = null,
        displayDateFormatter: DateTimeFormatter,
    ): String {
        val displayTitle = entry.title.ifBlank {
            text(localized, StringsR.string.export_untitled_entry, "Untitled entry")
        }
        val formattedDate = displayDateFormatter.format(Instant.ofEpochMilli(entry.createdAtEpochMs))
        val moodHtml = entry.mood?.let {
            """<span class="badge mood">${escapeHtml(it.emoji)} ${escapeHtml(it.label)}</span>"""
        }.orEmpty()
        val favoriteHtml = if (entry.isFavorite) {
            """<span class="badge fav">★ ${escapeHtml(text(localized, StringsR.string.export_badge_favorite, "Favorite"))}</span>"""
        } else {
            ""
        }
        val trashHtml = if (entry.deletedAtEpochMs != null) {
            """<span class="badge trash">${escapeHtml(text(localized, StringsR.string.export_badge_trash, "Trash"))}</span>"""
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
            val imageAlt = escapeHtml(text(localized, StringsR.string.export_media_image_alt, "Attached image"))
            val drawingAlt = escapeHtml(text(localized, StringsR.string.export_drawing_alt, "Freehand drawing"))
            val attachmentItems = mediaLinks.map { (attachment, archivePath) ->
                val escapedPath = escapeHtml(archivePath)
                when (attachment.type) {
                    MediaType.IMAGE ->
                        """<figure class="media-item"><img src="$escapedPath" alt="$imageAlt" loading="lazy"></figure>"""
                    MediaType.VIDEO ->
                        """<figure class="media-item"><video controls preload="metadata" src="$escapedPath"></video></figure>"""
                    MediaType.AUDIO ->
                        """<figure class="media-item media-audio"><audio controls src="$escapedPath"></audio></figure>"""
                }
            }
            val drawingItems = drawingPreviewLinks.map { archivePath ->
                val escapedPath = escapeHtml(archivePath)
                """<figure class="media-item"><img src="$escapedPath" alt="$drawingAlt" loading="lazy"></figure>"""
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
                if (h.stepsCount > 0) {
                    add(
                        quantityText(
                            localized,
                            StringsR.plurals.export_health_steps,
                            h.stepsCount,
                            "${h.stepsCount} step",
                            "${h.stepsCount} steps",
                        ),
                    )
                }
                if (h.sleepMinutes > 0) {
                    add(
                        localized?.getString(StringsR.string.export_health_sleep, h.sleepMinutes)
                            ?: "${h.sleepMinutes} min sleep",
                    )
                }
                if (h.activeMinutes > 0) {
                    add(
                        localized?.getString(StringsR.string.export_health_active, h.activeMinutes)
                            ?: "${h.activeMinutes} min active",
                    )
                }
            }
            """<span class="context-chip">❤️ ${escapeHtml(parts.joinToString(" · "))}</span>"""
        }.orEmpty()
        val contextHtml = if (locationHtml.isNotEmpty() || healthHtml.isNotEmpty()) {
            """<div class="context-row">$locationHtml$healthHtml</div>"""
        } else {
            ""
        }
        val escapedBody = escapeHtml(entry.bodyMarkdown).replace("\n", "<br>\n")
        val viewMarkdownLabel = escapeHtml(text(localized, StringsR.string.export_link_markdown, "View Markdown"))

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
            <a class="md-link" href="${escapeHtml(markdownPath)}">$viewMarkdownLabel</a>
          </footer>
        </article>
        """.trimIndent()
    }

    private fun buildIndexHtml(
        exportedAtEpochMs: Long,
        entryCount: Int,
        mediaCount: Int,
        cardsHtml: String,
        localized: Context? = null,
        activeLocale: Locale = Locale.getDefault(),
        displayDateFormatter: DateTimeFormatter,
    ): String {
        val exportedDate = displayDateFormatter.format(Instant.ofEpochMilli(exportedAtEpochMs))
        val entriesLabel = quantityText(
            localized,
            StringsR.plurals.export_entries_count,
            entryCount,
            "$entryCount entry",
            "$entryCount entries",
        )
        val mediaLabel = quantityText(
            localized,
            StringsR.plurals.export_media_count,
            mediaCount,
            "$mediaCount media file",
            "$mediaCount media files",
        )
        val summaryMeta = localized?.getString(
            StringsR.string.export_summary_meta,
            exportedDate,
            entriesLabel,
            mediaLabel,
        ) ?: "Exported on $exportedDate · $entriesLabel · $mediaLabel"
        val htmlTitle = escapeHtml(text(localized, StringsR.string.export_html_title, "Exported Journal"))
        val htmlHeading = escapeHtml(text(localized, StringsR.string.export_html_heading, "My Journal"))
        val emptyText = escapeHtml(text(localized, StringsR.string.export_empty, "No entries were found in this export."))
        val content = if (cardsHtml.isBlank()) {
            """<p class="empty">$emptyText</p>"""
        } else {
            cardsHtml
        }
        return """
        <!DOCTYPE html>
        <html lang="${escapeHtml(activeLocale.toLanguageTag())}">
        <head>
          <meta charset="UTF-8">
          <meta name="viewport" content="width=device-width, initial-scale=1.0">
          <title>$htmlTitle</title>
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
              <h1>$htmlHeading</h1>
              <p class="meta">${escapeHtml(summaryMeta)}</p>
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
