package com.chjulian.journal.data.repository

import android.content.Context
import com.chjulian.journal.core.coroutines.DispatcherProvider
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.result.tryCatching
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.data.i18n.LocalizedContextHelper
import com.chjulian.journal.data.local.HabitDao
import com.chjulian.journal.data.mapper.toDomain
import com.chjulian.journal.data.mapper.toEntity
import com.chjulian.journal.data.reminder.HabitReminderScheduler
import com.chjulian.journal.domain.model.Habit
import com.chjulian.journal.domain.model.HabitActionPlan
import com.chjulian.journal.domain.model.HabitLog
import com.chjulian.journal.domain.model.HabitSchedulePeriod
import com.chjulian.journal.domain.repository.HabitRepository
import com.chjulian.journal.domain.repository.WidgetSyncNotifier
import com.chjulian.journal.resources.R as StringsR
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HabitRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val habitDao: HabitDao,
    private val habitReminderScheduler: HabitReminderScheduler,
    private val widgetSyncNotifier: WidgetSyncNotifier,
    private val clock: Clock,
    private val dispatcherProvider: DispatcherProvider,
) : HabitRepository {

    private fun localized(): Context = LocalizedContextHelper.wrap(context)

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
            tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_habit_err_save)) }) {
                val nowMs = clock.nowEpochMillis()
                val zoneId = ZoneId.systemDefault()
                val todayEpochDay = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate().toEpochDay()
                val existing = habitDao.getHabitById(habit.id)?.toDomain()
                val updatedHistory = computeUpdatedScheduleHistory(
                    existing = existing,
                    newScheduledDays = habit.scheduledDays,
                    explicitHistory = habit.scheduleHistory,
                    todayEpochDay = todayEpochDay,
                    zoneId = zoneId,
                )
                val normalized = habit.copy(
                    name = habit.name.trim(),
                    description = habit.description.trim(),
                    unit = habit.unit.trim(),
                    targetCount = habit.targetCount.coerceAtLeast(1),
                    scheduleHistory = updatedHistory,
                    createdAtEpochMs = existing?.createdAtEpochMs?.takeIf { it > 0L }
                        ?: habit.createdAtEpochMs.takeIf { it > 0L }
                        ?: nowMs,
                    updatedAtEpochMs = nowMs,
                )
                habitDao.upsertHabit(normalized.toEntity())
                runCatching { habitReminderScheduler.rescheduleHabit(normalized) }
                runCatching { widgetSyncNotifier.notifyHabitsChanged() }
                Unit
            }
        }

    private fun computeUpdatedScheduleHistory(
        existing: Habit?,
        newScheduledDays: Set<Int>,
        explicitHistory: List<HabitSchedulePeriod>,
        todayEpochDay: Long,
        zoneId: ZoneId,
    ): List<HabitSchedulePeriod> {
        if (existing == null) {
            return explicitHistory.ifEmpty {
                listOf(HabitSchedulePeriod(todayEpochDay, newScheduledDays))
            }
        }
        val existingCreatedDay = if (existing.createdAtEpochMs > 0L) {
            Instant.ofEpochMilli(existing.createdAtEpochMs).atZone(zoneId).toLocalDate().toEpochDay()
        } else {
            todayEpochDay
        }
        val baseHistory = existing.scheduleHistory
            .ifEmpty { listOf(HabitSchedulePeriod(existingCreatedDay, existing.scheduledDays)) }
            .sortedBy { it.effectiveFromEpochDay }
        if (newScheduledDays == existing.scheduledDays) {
            return baseHistory
        }
        val prior = baseHistory.filter { it.effectiveFromEpochDay < todayEpochDay }
        return if (prior.lastOrNull()?.scheduledDays == newScheduledDays) {
            prior
        } else {
            prior + HabitSchedulePeriod(todayEpochDay, newScheduledDays)
        }
    }

    override suspend fun saveHabitActionPlan(
        habitId: String,
        actionPlan: HabitActionPlan,
    ): Try<Unit> = withContext(dispatcherProvider.io) {
        tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_habit_err_save_plan)) }) {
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
            tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_habit_err_archive)) }) {
                habitDao.archiveHabit(habitId, clock.nowEpochMillis())
                runCatching { habitReminderScheduler.cancelHabit(habitId) }
                runCatching { widgetSyncNotifier.notifyHabitsChanged() }
                Unit
            }
        }

    override suspend fun unarchiveHabit(habitId: String): Try<Unit> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_habit_err_unarchive)) }) {
                habitDao.unarchiveHabit(habitId, clock.nowEpochMillis())
                runCatching {
                    habitDao.getHabitById(habitId)?.toDomain()?.let {
                        habitReminderScheduler.rescheduleHabit(it)
                    }
                }
                runCatching { widgetSyncNotifier.notifyHabitsChanged() }
                Unit
            }
        }

    override suspend fun deleteHabit(habitId: String): Try<Unit> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_habit_err_delete)) }) {
                habitDao.deleteHabitById(habitId)
                runCatching { habitReminderScheduler.cancelHabit(habitId) }
                runCatching { widgetSyncNotifier.notifyHabitsChanged() }
                Unit
            }
        }

    override suspend fun upsertHabitLog(log: HabitLog): Try<Unit> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_habit_err_log)) }) {
                val nowMs = clock.nowEpochMillis()
                val normalized = log.copy(
                    completedValue = log.completedValue.coerceAtLeast(0),
                    updatedAtEpochMs = log.updatedAtEpochMs.takeIf { it > 0L } ?: nowMs,
                )
                habitDao.upsertLog(normalized.toEntity())
                runCatching { widgetSyncNotifier.notifyHabitsChanged() }
                Unit
            }
        }

    override suspend fun deleteHabitLog(habitId: String, epochDay: Long): Try<Unit> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_habit_err_update_log)) }) {
                habitDao.deleteLog(habitId, epochDay)
                runCatching { widgetSyncNotifier.notifyHabitsChanged() }
                Unit
            }
        }
}
