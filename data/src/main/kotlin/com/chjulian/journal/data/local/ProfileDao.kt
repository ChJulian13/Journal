package com.chjulian.journal.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {

    @Query("SELECT * FROM user_profile WHERE id = :id LIMIT 1")
    fun observeProfile(id: String = UserProfileEntity.DEFAULT_ID): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = :id LIMIT 1")
    suspend fun getProfile(id: String = UserProfileEntity.DEFAULT_ID): UserProfileEntity?

    @Upsert
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Query("SELECT * FROM weekly_goal_history ORDER BY weekStartEpochDay DESC LIMIT :limit")
    fun observeWeeklyGoalHistory(limit: Int): Flow<List<WeeklyGoalHistoryEntity>>

    @Query("SELECT * FROM weekly_goal_history ORDER BY weekStartEpochDay DESC")
    suspend fun getAllWeeklyGoalHistory(): List<WeeklyGoalHistoryEntity>

    @Upsert
    suspend fun upsertWeeklyGoals(records: List<WeeklyGoalHistoryEntity>)
}
