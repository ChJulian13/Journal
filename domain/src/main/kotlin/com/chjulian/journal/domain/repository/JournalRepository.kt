package com.chjulian.journal.domain.repository

import com.chjulian.journal.core.result.Try
import com.chjulian.journal.domain.model.EntryFilter
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.Tag
import kotlinx.coroutines.flow.Flow

interface JournalRepository {
    fun observeActiveEntries(filter: EntryFilter = EntryFilter()): Flow<List<JournalEntry>>
    fun observeTrashEntries(): Flow<List<JournalEntry>>
    fun observeActiveDraft(): Flow<JournalEntry?>
    fun observeAllTags(): Flow<List<Tag>>
    fun observeEntryById(entryId: String): Flow<JournalEntry?>
    suspend fun getEntryById(entryId: String): Try<JournalEntry>
    suspend fun saveEntry(entry: JournalEntry): Try<Unit>
    suspend fun discardDraft(draftId: String): Try<Unit>
    suspend fun setFavorite(entryId: String, isFavorite: Boolean): Try<Unit>
    suspend fun moveToTrash(entryId: String, deletedAtEpochMs: Long): Try<Unit>
    suspend fun restoreFromTrash(entryId: String): Try<Unit>
    suspend fun deletePermanently(entryId: String): Try<List<String>>
    suspend fun purgeExpiredTrash(cutoffEpochMs: Long): Try<Int>
}
