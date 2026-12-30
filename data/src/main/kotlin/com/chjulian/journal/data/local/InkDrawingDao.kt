package com.chjulian.journal.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert

@Dao
interface InkDrawingDao {

    @Query("SELECT * FROM ink_drawings WHERE entryId = :entryId ORDER BY createdAtEpochMs ASC")
    suspend fun getDrawingsForEntry(entryId: String): List<InkDrawingEntity>

    @Query(
        """
        SELECT strokesJsonPath FROM ink_drawings
        UNION
        SELECT previewPath FROM ink_drawings
        """
    )
    suspend fun getAllDrawingPaths(): List<String>

    @Upsert
    suspend fun upsertDrawings(drawings: List<InkDrawingEntity>)

    @Query("DELETE FROM ink_drawings WHERE entryId = :entryId")
    suspend fun deleteDrawingsForEntry(entryId: String)

    @Transaction
    suspend fun replaceDrawingsForEntry(
        entryId: String,
        drawings: List<InkDrawingEntity>,
    ) {
        deleteDrawingsForEntry(entryId)
        if (drawings.isNotEmpty()) {
            upsertDrawings(drawings)
        }
    }
}
