package com.chjulian.journal.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {

    @Transaction
    @Query(
        """
        SELECT * FROM habits
        WHERE isArchived = 0
        ORDER BY sortOrder ASC, createdAtEpochMs ASC
        """,
    )
    fun observeActiveHabits(): Flow<List<HabitWithActionPlan>>

    @Transaction
    @Query(
        """
        SELECT * FROM habits
        WHERE isArchived = 1
        ORDER BY updatedAtEpochMs DESC, createdAtEpochMs DESC
        """,
    )
    fun observeArchivedHabits(): Flow<List<HabitWithActionPlan>>

    @Transaction
    @Query("SELECT * FROM habits WHERE id = :id LIMIT 1")
    fun observeHabitById(id: String): Flow<HabitWithActionPlan?>

    @Transaction
    @Query("SELECT * FROM habits WHERE id = :id LIMIT 1")
    suspend fun getHabitById(id: String): HabitWithActionPlan?

    @Transaction
    @Query("SELECT * FROM habits ORDER BY sortOrder ASC, createdAtEpochMs ASC")
    suspend fun getAllHabits(): List<HabitWithActionPlan>

    @Query("SELECT * FROM habit_action_plans")
    suspend fun getAllActionPlans(): List<HabitActionPlanEntity>

    @Query(
        """
        SELECT * FROM habit_logs
        WHERE epochDay BETWEEN :fromEpochDay AND :toEpochDay
        ORDER BY epochDay ASC
        """,
    )
    fun observeLogsInRange(fromEpochDay: Long, toEpochDay: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId ORDER BY epochDay ASC")
    fun observeLogsForHabit(habitId: String): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND epochDay = :epochDay LIMIT 1")
    suspend fun getLogForHabitOnDay(habitId: String, epochDay: Long): HabitLogEntity?

    @Query("SELECT * FROM habit_logs ORDER BY epochDay ASC")
    fun observeAllLogs(): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs ORDER BY epochDay ASC")
    suspend fun getAllLogs(): List<HabitLogEntity>

    @Upsert
    suspend fun upsertHabit(habit: HabitEntity)

    @Upsert
    suspend fun upsertHabits(habits: List<HabitEntity>)

    @Upsert
    suspend fun upsertActionPlan(plan: HabitActionPlanEntity)

    @Upsert
    suspend fun upsertActionPlans(plans: List<HabitActionPlanEntity>)

    @Query("DELETE FROM habit_action_plans WHERE habitId = :habitId")
    suspend fun deleteActionPlan(habitId: String): Int

    @Query("UPDATE habits SET isArchived = 1, updatedAtEpochMs = :updatedAtEpochMs WHERE id = :id")
    suspend fun archiveHabit(id: String, updatedAtEpochMs: Long): Int

    @Query("UPDATE habits SET isArchived = 0, updatedAtEpochMs = :updatedAtEpochMs WHERE id = :id")
    suspend fun unarchiveHabit(id: String, updatedAtEpochMs: Long): Int

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabitById(id: String): Int

    @Upsert
    suspend fun upsertLog(log: HabitLogEntity)

    @Upsert
    suspend fun upsertLogs(logs: List<HabitLogEntity>)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND epochDay = :epochDay")
    suspend fun deleteLog(habitId: String, epochDay: Long): Int
}
