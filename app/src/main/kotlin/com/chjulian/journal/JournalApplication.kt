package com.chjulian.journal

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.chjulian.journal.core.config.JournalFeatureFlags
import com.chjulian.journal.data.backup.CloudBackupScheduler
import com.chjulian.journal.data.worker.TrashPurgeWorker
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class JournalApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var featureFlags: JournalFeatureFlags

    @Inject
    lateinit var cloudBackupScheduler: CloudBackupScheduler

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        TrashPurgeWorker.schedulePeriodic(this)
        if (!featureFlags.cloudBackupEnabled) {
            cloudBackupScheduler.cancel()
        }
    }
}
