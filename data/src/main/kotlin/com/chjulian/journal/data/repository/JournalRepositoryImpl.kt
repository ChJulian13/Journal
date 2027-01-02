package com.chjulian.journal.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.chjulian.journal.core.coroutines.DispatcherProvider
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.result.tryCatching
import com.chjulian.journal.core.time.IdGenerator
import com.chjulian.journal.data.i18n.LocalizedContextHelper
import com.chjulian.journal.data.local.ContextSnapshotDao
import com.chjulian.journal.data.local.EntrySongDao
import com.chjulian.journal.data.local.EntrySongEntity
import com.chjulian.journal.data.local.EntryTagCrossRef
import com.chjulian.journal.data.local.InkDrawingDao
import com.chjulian.journal.data.local.InkDrawingEntity
import com.chjulian.journal.data.local.JournalDao
import com.chjulian.journal.data.local.JournalDatabase
import com.chjulian.journal.data.local.MediaAttachmentDao
import com.chjulian.journal.data.local.MediaAttachmentEntity
import com.chjulian.journal.data.local.TagDao
import com.chjulian.journal.data.local.TagEntity
import com.chjulian.journal.data.mapper.normalizeTagName
import com.chjulian.journal.data.mapper.toDomain
import com.chjulian.journal.data.mapper.toEntity
import com.chjulian.journal.data.media.LocalMediaStore
import com.chjulian.journal.domain.model.EntryFilter
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.Tag
import com.chjulian.journal.domain.repository.JournalRepository
import com.chjulian.journal.domain.repository.WidgetSyncNotifier
import com.chjulian.journal.domain.usecase.FtsQuerySanitizer
import com.chjulian.journal.resources.R as StringsR
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JournalRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: JournalDatabase,
    private val journalDao: JournalDao,
    private val mediaAttachmentDao: MediaAttachmentDao,
    private val inkDrawingDao: InkDrawingDao,
    private val entrySongDao: EntrySongDao,
    private val tagDao: TagDao,
    private val contextSnapshotDao: ContextSnapshotDao,
    private val localMediaStore: LocalMediaStore,
    private val widgetSyncNotifier: WidgetSyncNotifier,
    private val idGenerator: IdGenerator,
    private val dispatcherProvider: DispatcherProvider,
) : JournalRepository {

    private fun localized(): Context = LocalizedContextHelper.wrap(context)

    override fun observeActiveEntries(filter: EntryFilter): Flow<List<JournalEntry>> {
        val sanitizedQuery = FtsQuerySanitizer.sanitize(filter.query)
        val sourceFlow = if (sanitizedQuery.isNotBlank()) {
            val likeQuery = "%${escapeLikePattern(filter.query.trim())}%"
            journalDao.searchActiveEntries(sanitizedQuery, likeQuery)
        } else {
            journalDao.observeActiveEntries()
        }
        val normalizedFilterTags = filter.tagNames
            .map { normalizeTagName(it) }
            .filter { it.isNotBlank() }
            .toSet()

        return sourceFlow
            .map { rows ->
                rows.asSequence()
                    .map { it.toDomain() }
                    .filter { entry -> matchesFilter(entry, filter, normalizedFilterTags) }
                    .toList()
            }
            .flowOn(dispatcherProvider.io)
    }

    override fun observeTrashEntries(): Flow<List<JournalEntry>> =
        journalDao.observeTrashEntries()
            .map { rows -> rows.map { it.toDomain() } }
            .flowOn(dispatcherProvider.io)

    override fun observeActiveDraft(): Flow<JournalEntry?> =
        journalDao.observeActiveDraft()
            .map { it?.toDomain() }
            .flowOn(dispatcherProvider.io)

    override fun observeAllTags(): Flow<List<Tag>> =
        tagDao.observeAllTags()
            .map { rows -> rows.map { it.toDomain() } }
            .flowOn(dispatcherProvider.io)

    override fun observeEntryById(entryId: String): Flow<JournalEntry?> =
        journalDao.observeEntryById(entryId)
            .map { it?.toDomain() }
            .flowOn(dispatcherProvider.io)

    override suspend fun getEntryById(entryId: String): Try<JournalEntry> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Database(localized().getString(StringsR.string.data_entry_err_read)) }) {
                journalDao.getEntryById(entryId)?.toDomain()
            }.let { result ->
                when (result) {
                    is Try.Success -> result.value?.let { Try.Success(it) }
                        ?: Try.Failure(AppError.NotFound(localized().getString(StringsR.string.data_entry_err_not_found)))
                    is Try.Failure -> result
                }
            }
        }

    override suspend fun saveEntry(entry: JournalEntry): Try<Unit> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Database(localized().getString(StringsR.string.data_entry_err_save)) }) {
                val removedMediaPaths = database.withTransaction {
                    val previousAttachments = mediaAttachmentDao.getAttachmentsForEntry(entry.id)
                    val previousDrawings = inkDrawingDao.getDrawingsForEntry(entry.id)
                    val previousSongs = entrySongDao.getSongsForEntry(entry.id)
                    val previousPaths = buildList {
                        addAll(previousAttachments.collectMediaPaths())
                        addAll(previousDrawings.collectDrawingPaths())
                        addAll(previousSongs.collectSongArtworkPaths())
                    }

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

                    val attachmentEntities = entry.attachments.mapIndexed { index, attachment ->
                        attachment.copy(
                            entryId = entry.id,
                            displayOrder = index,
                        ).toEntity()
                    }
                    mediaAttachmentDao.replaceAttachmentsForEntry(entry.id, attachmentEntities)

                    val drawingEntities = entry.drawings.map { drawing ->
                        drawing.copy(entryId = entry.id).toEntity()
                    }
                    inkDrawingDao.replaceDrawingsForEntry(entry.id, drawingEntities)

                    val songEntities = entry.songs.mapIndexed { index, song ->
                        song.copy(
                            entryId = entry.id,
                            displayOrder = index,
                        ).toEntity()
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

                    val newPaths = buildSet {
                        addAll(attachmentEntities.collectMediaPaths())
                        addAll(drawingEntities.collectDrawingPaths())
                        addAll(songEntities.collectSongArtworkPaths())
                    }
                    previousPaths.filterNot { it in newPaths }
                }

                if (removedMediaPaths.isNotEmpty()) {
                    localMediaStore.deleteMediaFiles(removedMediaPaths)
                }
                notifyWidgetChanged()
            }
        }

    override suspend fun discardDraft(draftId: String): Try<Unit> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Database(localized().getString(StringsR.string.data_entry_err_discard_draft)) }) {
                val pathsToDelete = database.withTransaction {
                    val draft = journalDao.getEntryById(draftId)
                    if (draft != null && draft.entry.isDraft) {
                        val paths = buildList {
                            addAll(draft.attachments.collectMediaPaths())
                            addAll(draft.drawings.collectDrawingPaths())
                            addAll(draft.songs.collectSongArtworkPaths())
                        }
                        journalDao.deleteDraftById(draftId)
                        paths
                    } else {
                        emptyList()
                    }
                }
                if (pathsToDelete.isNotEmpty()) {
                    localMediaStore.deleteMediaFiles(pathsToDelete)
                }
            }
        }

    override suspend fun setFavorite(entryId: String, isFavorite: Boolean): Try<Unit> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Database(localized().getString(StringsR.string.data_entry_err_favorite)) }) {
                journalDao.setFavorite(entryId, isFavorite)
                Unit
            }
        }

    override suspend fun moveToTrash(entryId: String, deletedAtEpochMs: Long): Try<Unit> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Database(localized().getString(StringsR.string.data_entry_err_trash)) }) {
                journalDao.moveToTrash(entryId, deletedAtEpochMs)
                notifyWidgetChanged()
                Unit
            }
        }

    override suspend fun restoreFromTrash(entryId: String): Try<Unit> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Database(localized().getString(StringsR.string.data_entry_err_restore)) }) {
                journalDao.restoreFromTrash(entryId)
                notifyWidgetChanged()
                Unit
            }
        }

    override suspend fun deletePermanently(entryId: String): Try<List<String>> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Database(localized().getString(StringsR.string.data_entry_err_delete)) }) {
                val mediaPaths = database.withTransaction {
                    val entry = journalDao.getEntryById(entryId)
                    val paths = buildList {
                        addAll(entry?.attachments?.collectMediaPaths().orEmpty())
                        addAll(entry?.drawings?.collectDrawingPaths().orEmpty())
                        addAll(entry?.songs?.collectSongArtworkPaths().orEmpty())
                    }
                    journalDao.deleteEntryById(entryId)
                    paths
                }
                notifyWidgetChanged()
                mediaPaths
            }
        }

    override suspend fun purgeExpiredTrash(cutoffEpochMs: Long): Try<Int> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Database(localized().getString(StringsR.string.data_entry_err_purge_trash)) }) {
                val (deletedCount, pathsToDelete) = database.withTransaction {
                    val expired = journalDao.getExpiredTrashEntries(cutoffEpochMs)
                    val paths = expired.flatMap { entry ->
                        entry.attachments.collectMediaPaths() +
                            entry.drawings.collectDrawingPaths() +
                            entry.songs.collectSongArtworkPaths()
                    }
                    val count = journalDao.deleteExpiredTrash(cutoffEpochMs)
                    count to paths
                }
                if (pathsToDelete.isNotEmpty()) {
                    localMediaStore.deleteMediaFiles(pathsToDelete)
                }
                notifyWidgetChanged()
                deletedCount
            }
        }

    private suspend fun notifyWidgetChanged() {
        runCatching { widgetSyncNotifier.notifyEntriesChanged() }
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
        return if (rowId != -1L) {
            candidate.id
        } else {
            tagDao.findByName(tag.name)?.id ?: candidate.id
        }
    }

    private fun matchesFilter(
        entry: JournalEntry,
        filter: EntryFilter,
        normalizedFilterTags: Set<String>,
    ): Boolean {
        if (filter.moods.isNotEmpty() && entry.mood !in filter.moods) return false
        if (filter.favoritesOnly && !entry.isFavorite) return false
        if (filter.withAttachmentsOnly && entry.attachments.isEmpty()) return false
        if (filter.draftsOnly && !entry.isDraft) return false
        if (filter.fromEpochMs != null && entry.createdAtEpochMs < filter.fromEpochMs!!) return false
        if (filter.toEpochMs != null && entry.createdAtEpochMs > filter.toEpochMs!!) return false
        val exactEpochDay = filter.exactEpochDay
        if (exactEpochDay != null) {
            val entryEpochDay = Instant.ofEpochMilli(entry.createdAtEpochMs)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .toEpochDay()
            if (entryEpochDay != exactEpochDay) return false
        }
        if (normalizedFilterTags.isNotEmpty()) {
            val entryTagNames = entry.tags.map { normalizeTagName(it.name) }
            if (entryTagNames.none { it in normalizedFilterTags }) return false
        }
        return true
    }

    private fun List<MediaAttachmentEntity>.collectMediaPaths(): List<String> = buildList {
        for (attachment in this@collectMediaPaths) {
            add(attachment.relativePath)
            attachment.thumbnailPath?.let { add(it) }
        }
    }

    private fun List<InkDrawingEntity>.collectDrawingPaths(): List<String> = buildList {
        for (drawing in this@collectDrawingPaths) {
            if (drawing.strokesJsonPath.isNotBlank()) add(drawing.strokesJsonPath)
            if (drawing.previewPath.isNotBlank()) add(drawing.previewPath)
        }
    }

    private fun List<EntrySongEntity>.collectSongArtworkPaths(): List<String> =
        mapNotNull { it.artworkRelativePath?.takeIf { path -> path.isNotBlank() } }

    private fun escapeLikePattern(raw: String): String = raw
        .replace("\\", "\\\\")
        .replace("%", "\\%")
        .replace("_", "\\_")
}
