package com.chjulian.journal.data.reminder

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.data.capsule.TimeCapsuleScheduler
import com.chjulian.journal.data.local.HabitDao
import com.chjulian.journal.data.local.TimeCapsuleDao
import com.chjulian.journal.data.mapper.toDomain
import com.chjulian.journal.domain.repository.ReminderRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class ReminderRescheduleWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val reminderRepository: ReminderRepository,
    private val timeCapsuleDao: TimeCapsuleDao,
    private val timeCapsuleScheduler: TimeCapsuleScheduler,
    private val habitDao: HabitDao,
    private val habitReminderScheduler: HabitReminderScheduler,
    private val clock: Clock,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val reminderResult = reminderRepository.rescheduleAll()
        runCatching {
            val nowMs = clock.nowEpochMillis()
            val pendingCapsules = timeCapsuleDao
                .getPendingSealedCapsules(nowMs)
                .map { it.toDomain() }
            timeCapsuleScheduler.reschedulePending(pendingCapsules, nowMs)
        }
        runCatching {
            val habits = habitDao.getAllHabits().map { it.toDomain() }
            habitReminderScheduler.rescheduleAll(habits)
        }
        return when (reminderResult) {
            is Try.Success -> Result.success()
            is Try.Failure -> Result.retry()
        }
    }

    companion object {
        const val WORK_NAME = "journal_reminders_reschedule_after_boot"
    }
}
