package com.chjulian.journal.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface ContextSnapshotDao {

    @Upsert
    suspend fun upsertLocation(location: LocationSnapshotEntity)

    @Query("DELETE FROM location_snapshots WHERE entryId = :entryId")
    suspend fun deleteLocation(entryId: String)

    @Upsert
    suspend fun upsertHealth(health: HealthSnapshotEntity)

    @Query("DELETE FROM health_snapshots WHERE entryId = :entryId")
    suspend fun deleteHealth(entryId: String)
}
