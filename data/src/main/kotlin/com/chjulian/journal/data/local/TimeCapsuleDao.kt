package com.chjulian.journal.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TimeCapsuleDao {

    @Query("SELECT * FROM time_capsules ORDER BY unlockAtEpochMs ASC")
    fun observeAllCapsules(): Flow<List<TimeCapsuleEntity>>

    @Query("SELECT * FROM time_capsules ORDER BY unlockAtEpochMs ASC")
    suspend fun getAllCapsules(): List<TimeCapsuleEntity>

    @Query("SELECT * FROM time_capsules WHERE id = :id LIMIT 1")
    suspend fun getCapsuleById(id: String): TimeCapsuleEntity?

    @Query(
        """
        SELECT * FROM time_capsules
        WHERE openedAtEpochMs IS NULL AND unlockAtEpochMs > :nowMs
        ORDER BY unlockAtEpochMs ASC
        """,
    )
    suspend fun getPendingSealedCapsules(nowMs: Long): List<TimeCapsuleEntity>

    @Upsert
    suspend fun upsertCapsule(capsule: TimeCapsuleEntity)

    @Upsert
    suspend fun upsertCapsules(capsules: List<TimeCapsuleEntity>)

    @Query("UPDATE time_capsules SET openedAtEpochMs = :openedAtEpochMs WHERE id = :id")
    suspend fun markOpened(id: String, openedAtEpochMs: Long): Int

    @Query("UPDATE time_capsules SET convertedEntryId = :entryId WHERE id = :id")
    suspend fun markConverted(id: String, entryId: String): Int

    @Query("DELETE FROM time_capsules WHERE id = :id")
    suspend fun deleteCapsuleById(id: String): Int
}
