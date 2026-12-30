package com.chjulian.journal.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.data.local.InkDrawingDao
import com.chjulian.journal.data.local.MediaAttachmentDao
import com.chjulian.journal.data.media.LocalMediaStore
import com.chjulian.journal.domain.usecase.PurgeExpiredTrashUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

@HiltWorker
class TrashPurgeWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val purgeExpiredTrashUseCase: PurgeExpiredTrashUseCase,
    private val mediaAttachmentDao: MediaAttachmentDao,
    private val inkDrawingDao: InkDrawingDao,
    private val localMediaStore: LocalMediaStore,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return when (purgeExpiredTrashUseCase(PurgeExpiredTrashUseCase.DEFAULT_RETENTION_DAYS)) {
            is Try.Success -> {
                runCatching {
                    val referencedPaths = buildSet {
                        addAll(mediaAttachmentDao.getAllRelativePaths())
                        addAll(mediaAttachmentDao.getAllThumbnailPaths())
                        addAll(inkDrawingDao.getAllDrawingPaths())
                    }
                    localMediaStore.deleteOrphanedFiles(referencedPaths)
                }
                Result.success()
            }

            is Try.Failure -> Result.retry()
        }
    }

    companion object {
        const val WORK_NAME = "journal_periodic_trash_purge"
        private const val REPEAT_INTERVAL_HOURS = 24L

        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<TrashPurgeWorker>(
                REPEAT_INTERVAL_HOURS,
                TimeUnit.HOURS,
            ).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
