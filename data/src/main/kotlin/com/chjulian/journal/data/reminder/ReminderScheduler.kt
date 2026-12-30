package com.chjulian.journal.data.reminder

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.chjulian.journal.domain.model.ReminderConfig
import com.chjulian.journal.domain.model.ReminderSlot
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun rescheduleAll(
        config: ReminderConfig,
        now: LocalDateTime = LocalDateTime.now(),
    ) {
        for (slot in config.slots) {
            scheduleSlot(slot, now)
        }
    }

    fun scheduleSlot(
        slot: ReminderSlot,
        now: LocalDateTime = LocalDateTime.now(),
    ) {
        val workManager = WorkManager.getInstance(context)
        val workName = workNameForSlot(slot.id)
        val delayMs = computeNextDelayMillis(slot, now)

        if (delayMs == null) {
            workManager.cancelUniqueWork(workName)
            return
        }

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(ReminderWorker.KEY_SLOT_ID to slot.id))
            .addTag(WORK_TAG_REMINDERS)
            .addTag(workName)
            .build()

        workManager.enqueueUniqueWork(
            workName,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun computeNextDelayMillis(
        slot: ReminderSlot,
        now: LocalDateTime = LocalDateTime.now(),
    ): Long? {
        if (!slot.enabled || slot.daysOfWeek.isEmpty()) return null
        val targetHour = slot.hour.coerceIn(0, 23)
        val targetMinute = slot.minute.coerceIn(0, 59)

        for (dayOffset in 0..7) {
            val candidateDate = now.toLocalDate().plusDays(dayOffset.toLong())
            val isoDay = candidateDate.dayOfWeek.value
            if (isoDay !in slot.daysOfWeek) continue
            val candidateDateTime = candidateDate.atTime(targetHour, targetMinute)
            if (candidateDateTime.isAfter(now)) {
                return Duration.between(now, candidateDateTime).toMillis().coerceAtLeast(1_000L)
            }
        }
        return null
    }

    companion object {
        const val WORK_NAME_PREFIX = "journal_reminder_"
        const val WORK_TAG_REMINDERS = "journal_reminders"

        fun workNameForSlot(slotId: String): String = "$WORK_NAME_PREFIX$slotId"
    }
}
