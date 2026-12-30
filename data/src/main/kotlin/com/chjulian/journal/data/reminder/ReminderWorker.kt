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
import com.chjulian.journal.domain.repository.ReminderRepository
import com.chjulian.journal.domain.usecase.ShouldSendReminderTodayUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val shouldSendReminderTodayUseCase: ShouldSendReminderTodayUseCase,
    private val reminderRepository: ReminderRepository,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val slotId = inputData.getString(KEY_SLOT_ID).orEmpty().ifBlank { "default" }
        try {
            if (shouldSendReminderTodayUseCase() && hasNotificationPermission()) {
                ensureNotificationChannel()
                postReminderNotification(slotId)
            }
        } finally {
            reminderRepository.rescheduleAll()
        }
        return Result.success()
    }

    private fun hasNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            applicationContext,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun ensureNotificationChannel() {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE)
            as? NotificationManager ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = CHANNEL_DESCRIPTION
            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        }
        manager.createNotificationChannel(channel)
    }

    private fun postReminderNotification(slotId: String) {
        val launchIntent = applicationContext.packageManager
            .getLaunchIntentForPackage(applicationContext.packageName)
            ?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_EDITOR_PROMPTS, true)
            }

        val pendingIntent = launchIntent?.let { intent ->
            PendingIntent.getActivity(
                applicationContext,
                slotId.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_edit)
            .setContentTitle(NOTIFICATION_TITLE)
            .setContentText(NOTIFICATION_TEXT)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .apply {
                if (pendingIntent != null) {
                    setContentIntent(pendingIntent)
                }
            }
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(
                NOTIFICATION_ID_BASE + (slotId.hashCode() and 0x0FFF),
                notification,
            )
        }
    }

    companion object {
        const val CHANNEL_ID = "journal_reminders"
        const val KEY_SLOT_ID = "slot_id"
        const val EXTRA_OPEN_EDITOR_PROMPTS = "com.chjulian.journal.EXTRA_OPEN_EDITOR_PROMPTS"
        private const val CHANNEL_NAME = "Recordatorios del diario"
        private const val CHANNEL_DESCRIPTION = "Avisos diarios para reservar un momento de escritura."
        private const val NOTIFICATION_TITLE = "Tu momento de escribir"
        private const val NOTIFICATION_TEXT = "Tómate unos minutos para registrar tu día"
        private const val NOTIFICATION_ID_BASE = 4100
    }
}
