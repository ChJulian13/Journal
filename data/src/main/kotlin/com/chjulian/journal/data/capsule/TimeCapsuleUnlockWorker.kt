package com.chjulian.journal.data.capsule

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
import com.chjulian.journal.data.local.TimeCapsuleDao
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class TimeCapsuleUnlockWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val timeCapsuleDao: TimeCapsuleDao,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val capsuleId = inputData.getString(KEY_CAPSULE_ID).orEmpty()
        if (capsuleId.isBlank()) return Result.success()

        val capsule = timeCapsuleDao.getCapsuleById(capsuleId) ?: return Result.success()
        if (capsule.openedAtEpochMs != null) return Result.success()

        if (hasNotificationPermission()) {
            ensureNotificationChannel()
            postUnlockNotification(capsuleId)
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
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return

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

    private fun postUnlockNotification(capsuleId: String) {
        val launchIntent = applicationContext.packageManager
            .getLaunchIntentForPackage(applicationContext.packageName)
            ?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_MEMORIES_CAPSULES, true)
            }

        val pendingIntent = launchIntent?.let { intent ->
            PendingIntent.getActivity(
                applicationContext,
                capsuleId.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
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
                NOTIFICATION_ID_BASE + (capsuleId.hashCode() and 0x0FFF),
                notification,
            )
        }
    }

    companion object {
        const val CHANNEL_ID = "journal_capsules"
        const val KEY_CAPSULE_ID = "capsule_id"
        const val EXTRA_OPEN_MEMORIES_CAPSULES = "com.chjulian.journal.EXTRA_OPEN_MEMORIES_CAPSULES"
        private const val CHANNEL_NAME = "Cápsulas del tiempo"
        private const val CHANNEL_DESCRIPTION = "Avisos cuando una cápsula del tiempo está lista para abrirse."
        private const val NOTIFICATION_TITLE = "Tu cápsula del tiempo ya se puede abrir"
        private const val NOTIFICATION_TEXT = "Tienes un recuerdo listo para descubrir en Recuerdos"
        private const val NOTIFICATION_ID_BASE = 4500
    }
}
