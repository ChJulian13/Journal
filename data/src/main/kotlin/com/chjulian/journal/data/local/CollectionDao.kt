package com.chjulian.journal.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface CollectionDao {

    @Query("SELECT * FROM journal_collections ORDER BY updatedAtEpochMs DESC, name ASC")
    fun observeAllCollections(): Flow<List<JournalCollectionEntity>>

    @Query("SELECT * FROM journal_collections ORDER BY updatedAtEpochMs DESC, name ASC")
    suspend fun getAllCollections(): List<JournalCollectionEntity>

    @Query("SELECT * FROM entry_collection_cross_ref")
    fun observeAllCrossRefs(): Flow<List<EntryCollectionCrossRef>>

    @Query("SELECT * FROM entry_collection_cross_ref")
    suspend fun getAllCrossRefs(): List<EntryCollectionCrossRef>

    @Query("SELECT collectionId FROM entry_collection_cross_ref WHERE entryId = :entryId")
    fun observeCollectionIdsForEntry(entryId: String): Flow<List<String>>

    @Transaction
    @Query(
        """
        SELECT journal_entries.* FROM journal_entries
        INNER JOIN entry_collection_cross_ref
            ON journal_entries.id = entry_collection_cross_ref.entryId
        WHERE entry_collection_cross_ref.collectionId = :collectionId
          AND journal_entries.deletedAtEpochMs IS NULL
          AND journal_entries.isDraft = 0
        ORDER BY journal_entries.updatedAtEpochMs DESC, journal_entries.createdAtEpochMs DESC
        """,
    )
    fun observeEntriesInCollection(collectionId: String): Flow<List<JournalEntryWithRelations>>

    @Upsert
    suspend fun upsertCollection(collection: JournalCollectionEntity)

    @Upsert
    suspend fun upsertCollections(collections: List<JournalCollectionEntity>)

    @Upsert
    suspend fun upsertCrossRefs(crossRefs: List<EntryCollectionCrossRef>)

    @Query("DELETE FROM journal_collections WHERE id = :collectionId")
    suspend fun deleteCollectionById(collectionId: String): Int

    @Query("DELETE FROM entry_collection_cross_ref WHERE entryId = :entryId")
    suspend fun deleteCrossRefsForEntry(entryId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCrossRef(crossRef: EntryCollectionCrossRef)

    @Query("DELETE FROM entry_collection_cross_ref WHERE entryId = :entryId AND collectionId = :collectionId")
    suspend fun deleteCrossRef(entryId: String, collectionId: String): Int

    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM entry_collection_cross_ref
            WHERE entryId = :entryId AND collectionId = :collectionId
        )
        """,
    )
    suspend fun hasCrossRef(entryId: String, collectionId: String): Boolean

    @Transaction
    suspend fun replaceCrossRefsForEntry(
        entryId: String,
        crossRefs: List<EntryCollectionCrossRef>,
    ) {
        deleteCrossRefsForEntry(entryId)
        if (crossRefs.isNotEmpty()) {
            upsertCrossRefs(crossRefs)
        }
    }
}
