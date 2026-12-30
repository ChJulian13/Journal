package com.chjulian.journal.data.backup

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.chjulian.journal.domain.model.CloudBackupConfig
import com.chjulian.journal.domain.model.CloudBackupFrequency
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CloudBackupScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun syncSchedule(config: CloudBackupConfig) {
        if (!config.frequency.isAutomatic || !config.connected || !config.hasSavedAutoPassphrase) {
            cancel()
            return
        }

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(
                if (config.wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED,
            )
            .setRequiresBatteryNotLow(true)
            .build()

        val flexHours = when (config.frequency) {
            CloudBackupFrequency.DAILY -> 4L
            CloudBackupFrequency.WEEKLY -> 12L
            CloudBackupFrequency.MONTHLY -> 24L
            CloudBackupFrequency.MANUAL_ONLY,
            CloudBackupFrequency.DISABLED,
            -> 0L
        }

        val request = PeriodicWorkRequestBuilder<CloudBackupWorker>(
            config.frequency.intervalDays,
            TimeUnit.DAYS,
            flexHours,
            TimeUnit.HOURS,
        )
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            CloudBackupWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(CloudBackupWorker.WORK_NAME)
    }
}
