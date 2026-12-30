package com.chjulian.journal.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface JournalDao {

    @Transaction
    @Query(
        """
        SELECT * FROM journal_entries
        WHERE deletedAtEpochMs IS NULL
        ORDER BY isDraft DESC, updatedAtEpochMs DESC, createdAtEpochMs DESC
        """
    )
    fun observeActiveEntries(): Flow<List<JournalEntryWithRelations>>

    @Transaction
    @Query(
        """
        SELECT journal_entries.* FROM journal_entries
        WHERE journal_entries.deletedAtEpochMs IS NULL
          AND (
            journal_entries.rowid IN (
              SELECT docid FROM journal_entries_fts WHERE journal_entries_fts MATCH :ftsQuery
            )
            OR EXISTS (
              SELECT 1 FROM entry_songs
              WHERE entry_songs.entryId = journal_entries.id
                AND (
                  entry_songs.title LIKE :likeQuery ESCAPE '\'
                  OR entry_songs.artist LIKE :likeQuery ESCAPE '\'
                )
            )
          )
        ORDER BY journal_entries.isDraft DESC, journal_entries.updatedAtEpochMs DESC, journal_entries.createdAtEpochMs DESC
        """
    )
    fun searchActiveEntries(ftsQuery: String, likeQuery: String): Flow<List<JournalEntryWithRelations>>

    @Transaction
    @Query(
        """
        SELECT * FROM journal_entries
        WHERE deletedAtEpochMs IS NOT NULL
        ORDER BY deletedAtEpochMs DESC
        """
    )
    fun observeTrashEntries(): Flow<List<JournalEntryWithRelations>>

    @Transaction
    @Query(
        """
        SELECT * FROM journal_entries
        WHERE isDraft = 1 AND deletedAtEpochMs IS NULL
        ORDER BY updatedAtEpochMs DESC
        LIMIT 1
        """
    )
    fun observeActiveDraft(): Flow<JournalEntryWithRelations?>

    @Transaction
    @Query("SELECT * FROM journal_entries WHERE id = :entryId LIMIT 1")
    fun observeEntryById(entryId: String): Flow<JournalEntryWithRelations?>

    @Transaction
    @Query("SELECT * FROM journal_entries WHERE id = :entryId LIMIT 1")
    suspend fun getEntryById(entryId: String): JournalEntryWithRelations?

    @Transaction
    @Query(
        """
        SELECT * FROM journal_entries
        WHERE (:includeTrash = 1 OR deletedAtEpochMs IS NULL)
        ORDER BY createdAtEpochMs DESC
        """
    )
    suspend fun getEntriesForExport(includeTrash: Boolean): List<JournalEntryWithRelations>

    @Transaction
    @Query(
        """
        SELECT * FROM journal_entries
        WHERE deletedAtEpochMs IS NOT NULL AND deletedAtEpochMs <= :cutoffEpochMs
        """
    )
    suspend fun getExpiredTrashEntries(cutoffEpochMs: Long): List<JournalEntryWithRelations>

    @Upsert
    suspend fun upsertEntry(entry: JournalEntryEntity)

    @Query("UPDATE journal_entries SET isFavorite = :isFavorite WHERE id = :entryId")
    suspend fun setFavorite(entryId: String, isFavorite: Boolean): Int

    @Query("UPDATE journal_entries SET deletedAtEpochMs = :deletedAtEpochMs WHERE id = :entryId")
    suspend fun moveToTrash(entryId: String, deletedAtEpochMs: Long): Int

    @Query("UPDATE journal_entries SET deletedAtEpochMs = NULL WHERE id = :entryId")
    suspend fun restoreFromTrash(entryId: String): Int

    @Query("DELETE FROM journal_entries WHERE id = :entryId")
    suspend fun deleteEntryById(entryId: String): Int

    @Query("DELETE FROM journal_entries WHERE id = :draftId AND isDraft = 1")
    suspend fun deleteDraftById(draftId: String): Int

    @Query(
        """
        DELETE FROM journal_entries
        WHERE deletedAtEpochMs IS NOT NULL AND deletedAtEpochMs <= :cutoffEpochMs
        """
    )
    suspend fun deleteExpiredTrash(cutoffEpochMs: Long): Int
}
