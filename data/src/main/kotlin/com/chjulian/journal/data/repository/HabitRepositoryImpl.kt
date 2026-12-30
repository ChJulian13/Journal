package com.chjulian.journal.data.repository

import com.chjulian.journal.core.coroutines.DispatcherProvider
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.result.tryCatching
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.data.local.HabitDao
import com.chjulian.journal.data.mapper.toDomain
import com.chjulian.journal.data.mapper.toEntity
import com.chjulian.journal.domain.model.Habit
import com.chjulian.journal.domain.model.HabitActionPlan
import com.chjulian.journal.domain.model.HabitLog
import com.chjulian.journal.domain.repository.HabitRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HabitRepositoryImpl @Inject constructor(
    private val habitDao: HabitDao,
    private val clock: Clock,
    private val dispatcherProvider: DispatcherProvider,
) : HabitRepository {

    override fun observeActiveHabits(): Flow<List<Habit>> =
        habitDao.observeActiveHabits()
            .map { rows -> rows.map { it.toDomain() } }
            .flowOn(dispatcherProvider.io)

    override fun observeArchivedHabits(): Flow<List<Habit>> =
        habitDao.observeArchivedHabits()
            .map { rows -> rows.map { it.toDomain() } }
            .flowOn(dispatcherProvider.io)

    override fun observeHabitById(habitId: String): Flow<Habit?> =
        habitDao.observeHabitById(habitId)
            .map { row -> row?.toDomain() }
            .flowOn(dispatcherProvider.io)

    override fun observeLogsInRange(fromEpochDay: Long, toEpochDay: Long): Flow<List<HabitLog>> =
        habitDao.observeLogsInRange(fromEpochDay, toEpochDay)
            .map { rows -> rows.map { it.toDomain() } }
            .flowOn(dispatcherProvider.io)

    override fun observeLogsForHabit(habitId: String): Flow<List<HabitLog>> =
        habitDao.observeLogsForHabit(habitId)
            .map { rows -> rows.map { it.toDomain() } }
            .flowOn(dispatcherProvider.io)

    override fun observeAllLogs(): Flow<List<HabitLog>> =
        habitDao.observeAllLogs()
            .map { rows -> rows.map { it.toDomain() } }
            .flowOn(dispatcherProvider.io)

    override suspend fun saveHabit(habit: Habit): Try<Unit> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Storage("No se pudo guardar el hábito.") }) {
                val nowMs = clock.nowEpochMillis()
                val normalized = habit.copy(
                    name = habit.name.trim(),
                    description = habit.description.trim(),
                    unit = habit.unit.trim(),
                    targetCount = habit.targetCount.coerceAtLeast(1),
                    createdAtEpochMs = habit.createdAtEpochMs.takeIf { it > 0L } ?: nowMs,
                    updatedAtEpochMs = nowMs,
                )
                habitDao.upsertHabit(normalized.toEntity())
            }
        }

    override suspend fun saveHabitActionPlan(
        habitId: String,
        actionPlan: HabitActionPlan,
    ): Try<Unit> = withContext(dispatcherProvider.io) {
        tryCatching(errorMapper = { AppError.Storage("No se pudo guardar el plan de acción.") }) {
            if (actionPlan.hasAnyContent) {
                habitDao.upsertActionPlan(
                    actionPlan.toEntity(
                        habitId = habitId,
                        updatedAtEpochMs = clock.nowEpochMillis(),
                    ),
                )
            } else {
                habitDao.deleteActionPlan(habitId)
            }
            Unit
        }
    }

    override suspend fun archiveHabit(habitId: String): Try<Unit> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Storage("No se pudo archivar el hábito.") }) {
                habitDao.archiveHabit(habitId, clock.nowEpochMillis())
                Unit
            }
        }

    override suspend fun unarchiveHabit(habitId: String): Try<Unit> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Storage("No se pudo restaurar el hábito.") }) {
                habitDao.unarchiveHabit(habitId, clock.nowEpochMillis())
                Unit
            }
        }

    override suspend fun deleteHabit(habitId: String): Try<Unit> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Storage("No se pudo eliminar el hábito.") }) {
                habitDao.deleteHabitById(habitId)
                Unit
            }
        }

    override suspend fun upsertHabitLog(log: HabitLog): Try<Unit> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Storage("No se pudo registrar el hábito.") }) {
                val nowMs = clock.nowEpochMillis()
                val normalized = log.copy(
                    completedValue = log.completedValue.coerceAtLeast(0),
                    updatedAtEpochMs = log.updatedAtEpochMs.takeIf { it > 0L } ?: nowMs,
                )
                habitDao.upsertLog(normalized.toEntity())
            }
        }

    override suspend fun deleteHabitLog(habitId: String, epochDay: Long): Try<Unit> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Storage("No se pudo actualizar el registro del hábito.") }) {
                habitDao.deleteLog(habitId, epochDay)
                Unit
            }
        }
}
