package com.chjulian.journal.domain.repository

import com.chjulian.journal.core.result.Try
import com.chjulian.journal.domain.model.Habit
import com.chjulian.journal.domain.model.HabitActionPlan
import com.chjulian.journal.domain.model.HabitLog
import com.chjulian.journal.domain.model.JournalCollection
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.TimeCapsule
import kotlinx.coroutines.flow.Flow

interface CollectionRepository {
    fun observeCollections(): Flow<List<JournalCollection>>
    fun observeCollectionIdsForEntry(entryId: String): Flow<Set<String>>
    fun observeEntriesInCollection(collectionId: String): Flow<List<JournalEntry>>
    suspend fun saveCollection(collection: JournalCollection): Try<Unit>
    suspend fun deleteCollection(collectionId: String): Try<Unit>
    suspend fun setCollectionsForEntry(entryId: String, collectionIds: Set<String>): Try<Unit>
    suspend fun toggleEntryInCollection(entryId: String, collectionId: String): Try<Boolean>
}

interface TimeCapsuleRepository {
    fun observeCapsules(): Flow<List<TimeCapsule>>
    suspend fun getCapsuleById(id: String): Try<TimeCapsule>
    suspend fun sealCapsule(capsule: TimeCapsule): Try<Unit>
    suspend fun markCapsuleOpened(id: String, openedAtEpochMs: Long): Try<Unit>
    suspend fun markCapsuleConverted(id: String, entryId: String): Try<Unit>
    suspend fun deleteCapsule(id: String): Try<Unit>
}

interface HabitRepository {
    fun observeActiveHabits(): Flow<List<Habit>>
    fun observeArchivedHabits(): Flow<List<Habit>>
    fun observeHabitById(habitId: String): Flow<Habit?>
    fun observeLogsInRange(fromEpochDay: Long, toEpochDay: Long): Flow<List<HabitLog>>
    fun observeLogsForHabit(habitId: String): Flow<List<HabitLog>>
    fun observeAllLogs(): Flow<List<HabitLog>>
    suspend fun saveHabit(habit: Habit): Try<Unit>
    suspend fun saveHabitActionPlan(habitId: String, actionPlan: HabitActionPlan): Try<Unit>
    suspend fun archiveHabit(habitId: String): Try<Unit>
    suspend fun unarchiveHabit(habitId: String): Try<Unit>
    suspend fun deleteHabit(habitId: String): Try<Unit>
    suspend fun upsertHabitLog(log: HabitLog): Try<Unit>
    suspend fun deleteHabitLog(habitId: String, epochDay: Long): Try<Unit>
}
