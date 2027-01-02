package com.chjulian.journal.data.repository

import android.content.Context
import com.chjulian.journal.core.coroutines.DispatcherProvider
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.result.tryCatching
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.data.i18n.LocalizedContextHelper
import com.chjulian.journal.data.local.CollectionDao
import com.chjulian.journal.data.local.EntryCollectionCrossRef
import com.chjulian.journal.data.local.JournalDao
import com.chjulian.journal.data.local.JournalEntryWithRelations
import com.chjulian.journal.data.mapper.toDomain
import com.chjulian.journal.data.mapper.toEntity
import com.chjulian.journal.domain.model.JournalCollection
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.MediaType
import com.chjulian.journal.domain.repository.CollectionRepository
import com.chjulian.journal.resources.R as StringsR
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CollectionRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val collectionDao: CollectionDao,
    private val journalDao: JournalDao,
    private val clock: Clock,
    private val dispatcherProvider: DispatcherProvider,
) : CollectionRepository {

    private fun localized(): Context = LocalizedContextHelper.wrap(context)

    override fun observeCollections(): Flow<List<JournalCollection>> =
        combine(
            collectionDao.observeAllCollections(),
            collectionDao.observeAllCrossRefs(),
            journalDao.observeActiveEntries(),
        ) { collections, crossRefs, entries ->
            val publishedEntriesById = entries
                .asSequence()
                .filter { !it.entry.isDraft && it.entry.deletedAtEpochMs == null }
                .associateBy { it.entry.id }

            val entryIdsByCollection = crossRefs
                .groupBy(keySelector = { it.collectionId }, valueTransform = { it.entryId })

            collections.map { entity ->
                val activeEntriesInCollection = entryIdsByCollection[entity.id]
                    .orEmpty()
                    .distinct()
                    .mapNotNull { publishedEntriesById[it] }
                    .sortedByDescending { it.entry.createdAtEpochMs }

                val coverPath = activeEntriesInCollection
                    .firstNotNullOfOrNull(::pickCoverMediaPath)

                entity.toDomain(
                    entryCount = activeEntriesInCollection.size,
                    coverMediaPath = coverPath,
                )
            }
        }.flowOn(dispatcherProvider.io)

    override fun observeCollectionIdsForEntry(entryId: String): Flow<Set<String>> =
        collectionDao.observeCollectionIdsForEntry(entryId)
            .map { it.toSet() }
            .flowOn(dispatcherProvider.io)

    override fun observeEntriesInCollection(collectionId: String): Flow<List<JournalEntry>> =
        collectionDao.observeEntriesInCollection(collectionId)
            .map { rows -> rows.map { it.toDomain() } }
            .flowOn(dispatcherProvider.io)

    override suspend fun saveCollection(collection: JournalCollection): Try<Unit> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_collection_err_save)) }) {
                val nowMs = clock.nowEpochMillis()
                val normalized = collection.copy(
                    name = collection.name.trim(),
                    description = collection.description.trim(),
                    createdAtEpochMs = collection.createdAtEpochMs.takeIf { it > 0L } ?: nowMs,
                    updatedAtEpochMs = nowMs,
                )
                collectionDao.upsertCollection(normalized.toEntity())
            }
        }

    override suspend fun deleteCollection(collectionId: String): Try<Unit> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_collection_err_delete)) }) {
                collectionDao.deleteCollectionById(collectionId)
                Unit
            }
        }

    override suspend fun setCollectionsForEntry(
        entryId: String,
        collectionIds: Set<String>,
    ): Try<Unit> = withContext(dispatcherProvider.io) {
        tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_collection_err_update_entry_list)) }) {
            val nowMs = clock.nowEpochMillis()
            val crossRefs = collectionIds.map { collectionId ->
                EntryCollectionCrossRef(
                    entryId = entryId,
                    collectionId = collectionId,
                    addedAtEpochMs = nowMs,
                )
            }
            collectionDao.replaceCrossRefsForEntry(entryId, crossRefs)
        }
    }

    override suspend fun toggleEntryInCollection(
        entryId: String,
        collectionId: String,
    ): Try<Boolean> = withContext(dispatcherProvider.io) {
        tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_collection_err_toggle_entry)) }) {
            if (collectionDao.hasCrossRef(entryId, collectionId)) {
                collectionDao.deleteCrossRef(entryId, collectionId)
                false
            } else {
                collectionDao.insertCrossRef(
                    EntryCollectionCrossRef(
                        entryId = entryId,
                        collectionId = collectionId,
                        addedAtEpochMs = clock.nowEpochMillis(),
                    ),
                )
                true
            }
        }
    }

    private fun pickCoverMediaPath(entryWithRelations: JournalEntryWithRelations): String? {
        val visualAttachment = entryWithRelations.attachments
            .asSequence()
            .filter { it.type != MediaType.AUDIO.name }
            .sortedBy { it.displayOrder }
            .firstNotNullOfOrNull { att ->
                att.thumbnailPath?.takeIf { it.isNotBlank() }
                    ?: att.relativePath.takeIf { it.isNotBlank() }
            }
        if (visualAttachment != null) return visualAttachment

        return entryWithRelations.drawings
            .asSequence()
            .sortedByDescending { it.createdAtEpochMs }
            .firstNotNullOfOrNull { drawing ->
                drawing.previewPath.takeIf { it.isNotBlank() }
            }
    }
}
