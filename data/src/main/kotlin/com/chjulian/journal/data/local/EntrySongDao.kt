package com.chjulian.journal.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert

@Dao
interface EntrySongDao {

    @Query("SELECT * FROM entry_songs WHERE entryId = :entryId ORDER BY displayOrder ASC")
    suspend fun getSongsForEntry(entryId: String): List<EntrySongEntity>

    @Query("DELETE FROM entry_songs WHERE entryId = :entryId")
    suspend fun deleteSongsForEntry(entryId: String)

    @Upsert
    suspend fun upsertSongs(songs: List<EntrySongEntity>)

    @Transaction
    suspend fun replaceSongsForEntry(entryId: String, songs: List<EntrySongEntity>) {
        deleteSongsForEntry(entryId)
        if (songs.isNotEmpty()) {
            upsertSongs(songs)
        }
    }
}
