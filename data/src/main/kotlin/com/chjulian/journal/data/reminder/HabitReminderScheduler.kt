package com.chjulian.journal.data.reminder

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.chjulian.journal.domain.model.Habit
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HabitReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun rescheduleAll(
        habits: List<Habit>,
        now: LocalDateTime = LocalDateTime.now(),
    ) {
        for (habit in habits) {
            rescheduleHabit(habit, now)
        }
    }

    fun rescheduleHabit(
        habit: Habit,
        now: LocalDateTime = LocalDateTime.now(),
    ) {
        val workManager = WorkManager.getInstance(context)
        val workName = workNameForHabit(habit.id)
        val nextDateTime = computeNextTriggerDateTime(habit, now)

        if (nextDateTime == null) {
            workManager.cancelUniqueWork(workName)
            return
        }

        val delayMs = Duration.between(now, nextDateTime).toMillis().coerceAtLeast(1_000L)
        val request = OneTimeWorkRequestBuilder<HabitReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    HabitReminderWorker.KEY_HABIT_ID to habit.id,
                    HabitReminderWorker.KEY_TARGET_EPOCH_DAY to nextDateTime.toLocalDate().toEpochDay(),
                ),
            )
            .addTag(WORK_TAG_HABIT_REMINDERS)
            .addTag(workName)
            .build()

        workManager.enqueueUniqueWork(
            workName,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun cancelHabit(habitId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(workNameForHabit(habitId))
    }

    fun computeNextTriggerDateTime(
        habit: Habit,
        now: LocalDateTime = LocalDateTime.now(),
    ): LocalDateTime? {
        if (habit.isArchived || !habit.reminderSchedule.enabled || habit.scheduledDays.isEmpty()) {
            return null
        }

        for (dayOffset in 0..7) {
            val candidateDate = now.toLocalDate().plusDays(dayOffset.toLong())
            val isoDay = candidateDate.dayOfWeek.value
            val time = habit.reminderSchedule.timeForDay(isoDay, habit.scheduledDays) ?: continue
            val candidateDateTime = candidateDate.atTime(time.normalizedHour, time.normalizedMinute)
            if (candidateDateTime.isAfter(now)) {
                return candidateDateTime
            }
        }
        return null
    }

    fun computeNextDelayMillis(
        habit: Habit,
        now: LocalDateTime = LocalDateTime.now(),
    ): Long? {
        val next = computeNextTriggerDateTime(habit, now) ?: return null
        return Duration.between(now, next).toMillis().coerceAtLeast(1_000L)
    }

    companion object {
        const val WORK_NAME_PREFIX = "journal_habit_reminder_"
        const val WORK_TAG_HABIT_REMINDERS = "journal_habit_reminders"

        fun workNameForHabit(habitId: String): String = "$WORK_NAME_PREFIX$habitId"
    }
}
