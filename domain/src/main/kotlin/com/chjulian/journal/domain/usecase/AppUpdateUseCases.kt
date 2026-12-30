package com.chjulian.journal.domain.usecase

import com.chjulian.journal.core.result.Try
import com.chjulian.journal.domain.model.AppReleaseInfo
import com.chjulian.journal.domain.model.AppUpdatePreferences
import com.chjulian.journal.domain.model.AppUpdateStatus
import com.chjulian.journal.domain.repository.AppUpdateRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveAppUpdateStatusUseCase @Inject constructor(
    private val repository: AppUpdateRepository,
) {
    operator fun invoke(): Flow<AppUpdateStatus> = repository.observeUpdateStatus()
}

class ObserveAppUpdatePreferencesUseCase @Inject constructor(
    private val repository: AppUpdateRepository,
) {
    operator fun invoke(): Flow<AppUpdatePreferences> = repository.observeUpdatePreferences()
}

class SetAutoCheckUpdatesUseCase @Inject constructor(
    private val repository: AppUpdateRepository,
) {
    suspend operator fun invoke(enabled: Boolean): Try<Unit> =
        repository.setAutoCheckEnabled(enabled)
}

class CheckForAppUpdatesUseCase @Inject constructor(
    private val repository: AppUpdateRepository,
) {
    suspend operator fun invoke(force: Boolean): Try<AppUpdateStatus> =
        repository.checkForUpdates(force)
}

class DownloadAppUpdateUseCase @Inject constructor(
    private val repository: AppUpdateRepository,
) {
    suspend operator fun invoke(release: AppReleaseInfo): Try<String> =
        repository.downloadUpdate(release)

    fun cancel() = repository.cancelDownload()
}

object AppVersionComparator {
    fun normalizeVersion(raw: String): String {
        val trimmed = raw.trim()
        val withoutPrefix = if (trimmed.startsWith("v", ignoreCase = true)) {
            trimmed.substring(1)
        } else {
            trimmed
        }
        return withoutPrefix
            .substringBefore('-')
            .substringBefore('+')
            .trim()
    }

    fun isRemoteNewer(currentVersionName: String, remoteVersionName: String): Boolean {
        val currentParts = parseNumericSegments(normalizeVersion(currentVersionName)) ?: return false
        val remoteParts = parseNumericSegments(normalizeVersion(remoteVersionName)) ?: return false
        val maxLen = maxOf(currentParts.size, remoteParts.size)
        for (i in 0 until maxLen) {
            val c = currentParts.getOrElse(i) { 0 }
            val r = remoteParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    private fun parseNumericSegments(version: String): List<Int>? {
        if (version.isBlank()) return null
        val parts = version.split('.')
        val parsed = ArrayList<Int>(parts.size)
        for (part in parts) {
            val value = part.toIntOrNull() ?: return null
            if (value < 0) return null
            parsed.add(value)
        }
        return parsed.takeIf { it.isNotEmpty() }
    }
}
