package com.chjulian.journal.data.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.chjulian.journal.core.coroutines.DispatcherProvider
import com.chjulian.journal.data.local.HabitDao
import com.chjulian.journal.data.mapper.toDomain
import com.chjulian.journal.domain.model.HabitDirection
import com.chjulian.journal.domain.model.HabitType
import com.chjulian.journal.domain.repository.WidgetSyncNotifier
import com.chjulian.journal.domain.usecase.ToggleOrIncrementHabitUseCase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class HabitReminderActionReceiver : BroadcastReceiver() {

    @Inject
    lateinit var habitDao: HabitDao

    @Inject
    lateinit var toggleOrIncrementHabitUseCase: ToggleOrIncrementHabitUseCase

    @Inject
    lateinit var widgetSyncNotifier: WidgetSyncNotifier

    @Inject
    lateinit var dispatcherProvider: DispatcherProvider

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent?.action != ACTION_QUICK_LOG) return
        val habitId = intent.getStringExtra(EXTRA_HABIT_ID).orEmpty()
        val epochDay = intent.getLongExtra(EXTRA_EPOCH_DAY, Long.MIN_VALUE)
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        if (habitId.isBlank() || epochDay == Long.MIN_VALUE) return

        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + dispatcherProvider.io).launch {
            try {
                val habit = habitDao.getHabitById(habitId)?.toDomain() ?: return@launch
                val currentLog = habitDao.getLogForHabitOnDay(habitId, epochDay)
                val targetNotificationId = if (notificationId >= 0) {
                    notificationId
                } else {
                    HabitReminderWorker.notificationIdForHabit(habitId)
                }

                if (habit.type == HabitType.BINARY) {
                    toggleOrIncrementHabitUseCase.setValue(
                        habit = habit,
                        epochDay = epochDay,
                        newValue = 1,
                    )
                    NotificationManagerCompat.from(appContext).cancel(targetNotificationId)
                } else {
                    val nextValue = (currentLog?.completedValue ?: 0) + 1
                    toggleOrIncrementHabitUseCase.setValue(
                        habit = habit,
                        epochDay = epochDay,
                        newValue = nextValue,
                    )
                    if (habit.direction == HabitDirection.BUILD && nextValue >= habit.targetCount) {
                        NotificationManagerCompat.from(appContext).cancel(targetNotificationId)
                    } else {
                        HabitReminderWorker.postHabitNotification(
                            context = appContext,
                            habit = habit,
                            epochDay = epochDay,
                            currentValue = nextValue,
                            onlyAlertOnce = true,
                        )
                    }
                }
                runCatching { widgetSyncNotifier.notifyHabitsChanged() }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_QUICK_LOG = "com.chjulian.journal.ACTION_HABIT_QUICK_LOG"
        const val EXTRA_HABIT_ID = "extra_habit_id"
        const val EXTRA_EPOCH_DAY = "extra_epoch_day"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
