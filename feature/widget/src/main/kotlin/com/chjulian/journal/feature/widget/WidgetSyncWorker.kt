package com.chjulian.journal.feature.widget

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.chjulian.journal.domain.repository.WidgetSyncNotifier
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class WidgetSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val widgetSyncNotifier: WidgetSyncNotifier,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        widgetSyncNotifier.notifyEntriesChanged()
        return Result.success()
    }
}
