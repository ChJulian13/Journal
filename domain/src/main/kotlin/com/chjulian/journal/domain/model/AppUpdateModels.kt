package com.chjulian.journal.domain.model

data class AppReleaseInfo(
    val versionName: String,
    val tagName: String,
    val releaseName: String,
    val releaseNotes: String,
    val publishedAtIso: String,
    val releasePageUrl: String,
    val apkDownloadUrl: String?,
    val apkFileName: String?,
    val apkSizeBytes: Long,
)

data class AppUpdatePreferences(
    val autoCheckEnabled: Boolean = true,
    val lastCheckEpochMs: Long = 0L,
)

sealed interface AppUpdateStatus {
    data object Idle : AppUpdateStatus
    data object Checking : AppUpdateStatus
    data class UpToDate(
        val currentVersionName: String,
        val checkedAtEpochMs: Long,
    ) : AppUpdateStatus

    data class UpdateAvailable(
        val release: AppReleaseInfo,
    ) : AppUpdateStatus

    data class Downloading(
        val release: AppReleaseInfo,
        val bytesDownloaded: Long,
        val totalBytes: Long,
    ) : AppUpdateStatus {
        val fraction: Float
            get() = if (totalBytes <= 0L) 0f else (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
    }

    data class ReadyToInstall(
        val release: AppReleaseInfo,
        val apkFilePath: String,
    ) : AppUpdateStatus

    data class Error(
        val message: String,
        val release: AppReleaseInfo? = null,
    ) : AppUpdateStatus
}
