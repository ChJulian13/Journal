package com.chjulian.journal.domain.repository

import com.chjulian.journal.core.result.Try
import com.chjulian.journal.domain.model.AppReleaseInfo
import com.chjulian.journal.domain.model.AppUpdatePreferences
import com.chjulian.journal.domain.model.AppUpdateStatus
import kotlinx.coroutines.flow.Flow

interface AppUpdateRepository {
    fun observeUpdateStatus(): Flow<AppUpdateStatus>
    fun observeUpdatePreferences(): Flow<AppUpdatePreferences>
    suspend fun setAutoCheckEnabled(enabled: Boolean): Try<Unit>
    suspend fun checkForUpdates(force: Boolean): Try<AppUpdateStatus>
    suspend fun downloadUpdate(release: AppReleaseInfo): Try<String>
    fun cancelDownload()
}
