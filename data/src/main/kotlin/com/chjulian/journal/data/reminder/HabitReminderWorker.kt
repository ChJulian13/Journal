package com.chjulian.journal.data.reminder

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.data.i18n.LocalizedContextHelper
import com.chjulian.journal.data.local.HabitDao
import com.chjulian.journal.data.mapper.toDomain
import com.chjulian.journal.domain.model.Habit
import com.chjulian.journal.domain.model.HabitDirection
import com.chjulian.journal.domain.model.HabitType
import com.chjulian.journal.resources.R as StringsR
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@HiltWorker
class HabitReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val habitDao: HabitDao,
    private val habitReminderScheduler: HabitReminderScheduler,
    private val clock: Clock,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val habitId = inputData.getString(KEY_HABIT_ID).orEmpty()
        if (habitId.isBlank()) return Result.success()

        val habit = habitDao.getHabitById(habitId)?.toDomain() ?: run {
            habitReminderScheduler.cancelHabit(habitId)
            return Result.success()
        }

        try {
            if (!habit.isArchived && habit.reminderSchedule.enabled && hasNotificationPermission(applicationContext)) {
                val todayDate = Instant.ofEpochMilli(clock.nowEpochMillis())
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
                val todayEpochDay = todayDate.toEpochDay()
                val todayIsoDay = todayDate.dayOfWeek.value

                val scheduledTime = habit.reminderSchedule.timeForDay(todayIsoDay, habit.scheduledDays)
                if (scheduledTime != null) {
                    val todayLog = habitDao.getLogForHabitOnDay(habit.id, todayEpochDay)
                    val shouldSkip = todayLog?.isCompleted == true
                    if (!shouldSkip) {
                        val currentValue = todayLog?.completedValue ?: 0
                        postHabitNotification(
                            context = applicationContext,
                            habit = habit,
                            epochDay = todayEpochDay,
                            currentValue = currentValue,
                            onlyAlertOnce = false,
                        )
                    }
                }
            }
        } finally {
            habitReminderScheduler.rescheduleHabit(habit)
        }
        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "journal_habit_reminders"
        const val KEY_HABIT_ID = "habit_id"
        const val KEY_TARGET_EPOCH_DAY = "target_epoch_day"
        const val EXTRA_OPEN_HABIT_ID = "com.chjulian.journal.EXTRA_OPEN_HABIT_ID"
        private const val NOTIFICATION_ID_BASE = 4500

        fun notificationIdForHabit(habitId: String): Int =
            NOTIFICATION_ID_BASE + (habitId.hashCode() and 0x0FFF)

        internal fun hasNotificationPermission(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        }

        internal fun ensureNotificationChannel(context: Context) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE)
                as? NotificationManager ?: return
            val localized = LocalizedContextHelper.wrap(context)

            val channel = NotificationChannel(
                CHANNEL_ID,
                localized.getString(StringsR.string.notif_habit_reminder_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = localized.getString(StringsR.string.notif_habit_reminder_channel_desc)
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
            }
            manager.createNotificationChannel(channel)
        }

        internal fun postHabitNotification(
            context: Context,
            habit: Habit,
            epochDay: Long,
            currentValue: Int,
            onlyAlertOnce: Boolean,
        ) {
            if (!hasNotificationPermission(context)) return
            ensureNotificationChannel(context)
            val localized = LocalizedContextHelper.wrap(context)
            val notificationId = notificationIdForHabit(habit.id)

            val contentText = buildNotificationContentText(
                localized = localized,
                habit = habit,
                currentValue = currentValue,
            )

            val launchIntent = context.packageManager
                .getLaunchIntentForPackage(context.packageName)
                ?.apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(EXTRA_OPEN_HABIT_ID, habit.id)
                }

            val contentPendingIntent = launchIntent?.let { intent ->
                PendingIntent.getActivity(
                    context,
                    notificationId,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            }

            val actionIntent = Intent(context, HabitReminderActionReceiver::class.java).apply {
                action = HabitReminderActionReceiver.ACTION_QUICK_LOG
                putExtra(HabitReminderActionReceiver.EXTRA_HABIT_ID, habit.id)
                putExtra(HabitReminderActionReceiver.EXTRA_EPOCH_DAY, epochDay)
                putExtra(HabitReminderActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            }
            val actionPendingIntent = PendingIntent.getBroadcast(
                context,
                notificationId,
                actionIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val actionLabel = localized.getString(
                if (habit.type == HabitType.QUANTITATIVE) {
                    StringsR.string.notif_habit_action_increment
                } else {
                    StringsR.string.notif_habit_action_complete
                },
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(habit.name)
                .setContentText(contentText)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setOnlyAlertOnce(onlyAlertOnce)
                .setAutoCancel(true)
                .addAction(0, actionLabel, actionPendingIntent)
                .apply {
                    if (contentPendingIntent != null) {
                        setContentIntent(contentPendingIntent)
                    }
                }
                .build()

            runCatching {
                NotificationManagerCompat.from(context).notify(notificationId, notification)
            }
        }

        private fun buildNotificationContentText(
            localized: Context,
            habit: Habit,
            currentValue: Int,
        ): String {
            val planHint = habit.actionPlan.cardReminderHint(habit.direction)
            if (!planHint.isNullOrBlank() && currentValue == 0) {
                return planHint
            }
            return when {
                habit.type == HabitType.QUANTITATIVE && habit.direction == HabitDirection.QUIT -> {
                    val unitSuffix = if (habit.unit.isNotBlank()) " ${habit.unit}" else ""
                    localized.getString(
                        StringsR.string.notif_habit_reminder_text_quant_quit,
                        currentValue,
                        habit.targetCount,
                        unitSuffix,
                    )
                }
                habit.type == HabitType.QUANTITATIVE -> {
                    val unitSuffix = if (habit.unit.isNotBlank()) " ${habit.unit}" else ""
                    localized.getString(
                        StringsR.string.notif_habit_reminder_text_quant,
                        currentValue,
                        habit.targetCount,
                        unitSuffix,
                    )
                }
                habit.direction == HabitDirection.QUIT ->
                    localized.getString(StringsR.string.notif_habit_reminder_text_quit)
                else ->
                    localized.getString(StringsR.string.notif_habit_reminder_text_build)
            }
        }
    }
}
