package com.chjulian.journal.data.capsule

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.chjulian.journal.domain.model.TimeCapsule
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TimeCapsuleScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun schedule(
        capsule: TimeCapsule,
        nowMs: Long = System.currentTimeMillis(),
    ) {
        if (capsule.isOpened) {
            cancel(capsule.id)
            return
        }

        val workName = workNameForCapsule(capsule.id)
        val delayMs = (capsule.unlockAtEpochMs - nowMs).coerceAtLeast(1_000L)

        val request = OneTimeWorkRequestBuilder<TimeCapsuleUnlockWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(TimeCapsuleUnlockWorker.KEY_CAPSULE_ID to capsule.id))
            .addTag(WORK_TAG_CAPSULES)
            .addTag(workName)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            workName,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun cancel(capsuleId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(workNameForCapsule(capsuleId))
    }

    fun reschedulePending(
        capsules: List<TimeCapsule>,
        nowMs: Long = System.currentTimeMillis(),
    ) {
        for (capsule in capsules) {
            if (!capsule.isOpened && capsule.unlockAtEpochMs > nowMs) {
                schedule(capsule, nowMs)
            }
        }
    }

    companion object {
        const val WORK_NAME_PREFIX = "journal_time_capsule_"
        const val WORK_TAG_CAPSULES = "journal_time_capsules"

        fun workNameForCapsule(capsuleId: String): String = "$WORK_NAME_PREFIX$capsuleId"
    }
}
