package com.chjulian.journal.data.update

import android.content.Context
import com.chjulian.journal.core.config.JournalFeatureFlags
import com.chjulian.journal.core.coroutines.DispatcherProvider
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.result.tryCatching
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.data.i18n.LocalizedContextHelper
import com.chjulian.journal.data.preferences.PreferencesDataStore
import com.chjulian.journal.domain.model.AppReleaseInfo
import com.chjulian.journal.domain.model.AppUpdatePreferences
import com.chjulian.journal.domain.model.AppUpdateStatus
import com.chjulian.journal.domain.repository.AppUpdateRepository
import com.chjulian.journal.domain.usecase.AppVersionComparator
import com.chjulian.journal.resources.R as StringsR
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
internal data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    @SerialName("published_at") val publishedAt: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubReleaseAssetDto> = emptyList(),
)

@Serializable
internal data class GitHubReleaseAssetDto(
    val name: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
    val size: Long = 0L,
    @SerialName("content_type") val contentType: String = "",
)

@Singleton
class AppUpdateRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesDataStore: PreferencesDataStore,
    private val featureFlags: JournalFeatureFlags,
    private val clock: Clock,
    private val json: Json,
    private val dispatcherProvider: DispatcherProvider,
) : AppUpdateRepository {

    private val _status = MutableStateFlow<AppUpdateStatus>(AppUpdateStatus.Idle)
    private val cancelRequested = AtomicBoolean(false)
    private val activeConnection = AtomicReference<HttpURLConnection?>(null)

    private val updatesDir: File
        get() = File(context.cacheDir, UPDATES_DIR_NAME).apply { if (!exists()) mkdirs() }

    private fun localized(): Context = LocalizedContextHelper.wrap(context)

    override fun observeUpdateStatus(): Flow<AppUpdateStatus> = _status.asStateFlow()

    override fun observeUpdatePreferences(): Flow<AppUpdatePreferences> =
        preferencesDataStore.appUpdatePreferencesFlow

    override suspend fun setAutoCheckEnabled(enabled: Boolean): Try<Unit> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_update_err_save_pref)) }) {
                preferencesDataStore.setAutoCheckUpdates(enabled)
            }
        }

    override suspend fun checkForUpdates(force: Boolean): Try<AppUpdateStatus> =
        withContext(dispatcherProvider.io) {
            if (_status.value is AppUpdateStatus.Downloading) {
                return@withContext Try.Success(_status.value)
            }

            val now = clock.nowEpochMillis()
            if (!force) {
                val prefs = preferencesDataStore.getAppUpdatePreferences()
                val elapsed = now - prefs.lastCheckEpochMs
                if (!prefs.autoCheckEnabled || (prefs.lastCheckEpochMs > 0L && elapsed < AUTO_CHECK_INTERVAL_MS)) {
                    return@withContext Try.Success(_status.value)
                }
            }

            _status.value = AppUpdateStatus.Checking
            val endpoint = "https://api.github.com/repos/${featureFlags.githubOwner}/${featureFlags.githubRepo}/releases/latest"
            val connection = runCatching {
                (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "Journal-Android/${featureFlags.appVersionName}")
                }
            }.getOrElse {
                val message = localized().getString(StringsR.string.data_update_err_check_connection)
                _status.value = if (force) AppUpdateStatus.Error(message) else AppUpdateStatus.Idle
                return@withContext Try.Failure(AppError.Unknown(message))
            }

            try {
                val code = connection.responseCode
                if (code !in 200..299) {
                    val message = when (code) {
                        HttpURLConnection.HTTP_NOT_FOUND ->
                            localized().getString(StringsR.string.data_update_err_no_public_release)
                        HttpURLConnection.HTTP_FORBIDDEN,
                        HTTP_TOO_MANY_REQUESTS,
                        -> localized().getString(StringsR.string.data_update_err_check_later)
                        else -> localized().getString(StringsR.string.data_update_err_check_connection)
                    }
                    if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                        preferencesDataStore.saveLastUpdateCheckEpochMs(now)
                    }
                    _status.value = if (force) AppUpdateStatus.Error(message) else AppUpdateStatus.Idle
                    return@withContext Try.Failure(AppError.Unknown(message))
                }

                val body = connection.inputStream.use { it.readBytes().toString(StandardCharsets.UTF_8) }
                val dto = json.decodeFromString<GitHubReleaseDto>(body)
                preferencesDataStore.saveLastUpdateCheckEpochMs(now)

                val normalizedCurrent = AppVersionComparator.normalizeVersion(featureFlags.appVersionName)
                    .ifBlank { featureFlags.appVersionName }
                val normalizedRemote = AppVersionComparator.normalizeVersion(dto.tagName.ifBlank { dto.name })

                if (dto.draft ||
                    dto.prerelease ||
                    normalizedRemote.isBlank() ||
                    !AppVersionComparator.isRemoteNewer(featureFlags.appVersionName, normalizedRemote)
                ) {
                    cleanUpdatesDir()
                    val upToDate = AppUpdateStatus.UpToDate(
                        currentVersionName = normalizedCurrent,
                        checkedAtEpochMs = now,
                    )
                    _status.value = upToDate
                    return@withContext Try.Success(upToDate)
                }

                val selectedAsset = selectBestApkAsset(dto.assets, featureFlags.distributionFlavor)
                val fallbackPageUrl = "https://github.com/${featureFlags.githubOwner}/${featureFlags.githubRepo}/releases/latest"
                val releasePageUrl = dto.htmlUrl.takeIf { it.startsWith("https://") } ?: fallbackPageUrl
                val release = AppReleaseInfo(
                    versionName = normalizedRemote,
                    tagName = dto.tagName.ifBlank { "v$normalizedRemote" },
                    releaseName = dto.name.ifBlank { "Journal $normalizedRemote" },
                    releaseNotes = dto.body.trim(),
                    publishedAtIso = dto.publishedAt,
                    releasePageUrl = releasePageUrl,
                    apkDownloadUrl = selectedAsset?.browserDownloadUrl,
                    apkFileName = selectedAsset?.name,
                    apkSizeBytes = selectedAsset?.size ?: 0L,
                )

                val existingApk = apkFileForVersion(normalizedRemote)
                val nextStatus = if (isValidApkFile(existingApk, release.apkSizeBytes)) {
                    AppUpdateStatus.ReadyToInstall(release = release, apkFilePath = existingApk.absolutePath)
                } else {
                    AppUpdateStatus.UpdateAvailable(release = release)
                }
                _status.value = nextStatus
                Try.Success(nextStatus)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                val message = localized().getString(StringsR.string.data_update_err_check_connection)
                _status.value = if (force) AppUpdateStatus.Error(message) else AppUpdateStatus.Idle
                Try.Failure(AppError.Unknown(message))
            } finally {
                connection.disconnect()
            }
        }

    override suspend fun downloadUpdate(release: AppReleaseInfo): Try<String> =
        withContext(dispatcherProvider.io) {
            val downloadUrl = release.apkDownloadUrl
            if (downloadUrl.isNullOrBlank() || !isAllowedDownloadUrl(downloadUrl)) {
                val message = localized().getString(StringsR.string.data_update_err_no_safe_file)
                _status.value = AppUpdateStatus.Error(message = message, release = release)
                return@withContext Try.Failure(AppError.Security(message))
            }

            cancelRequested.set(false)
            val targetFile = apkFileForVersion(release.versionName)
            val tempFile = File(updatesDir, "${targetFile.name}.tmp")

            try {
                if (tempFile.exists()) tempFile.delete()
                _status.value = AppUpdateStatus.Downloading(
                    release = release,
                    bytesDownloaded = 0L,
                    totalBytes = release.apkSizeBytes,
                )

                val connection = openFollowingAllowedRedirects(downloadUrl)
                activeConnection.set(connection)

                try {
                    val code = connection.responseCode
                    if (code !in 200..299) {
                        val message = localized().getString(StringsR.string.data_update_err_download)
                        _status.value = AppUpdateStatus.Error(message = message, release = release)
                        return@withContext Try.Failure(AppError.Unknown(message))
                    }

                    val contentLength = connection.contentLengthLong
                    val totalBytes = if (contentLength > 0L) contentLength else release.apkSizeBytes
                    var downloadedBytes = 0L
                    var lastReportedBytes = 0L

                    connection.inputStream.use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buffer = ByteArray(DOWNLOAD_BUFFER_SIZE)
                            while (true) {
                                currentCoroutineContext().ensureActive()
                                if (cancelRequested.get()) {
                                    throw CancellationException(localized().getString(StringsR.string.data_update_err_download_cancelled))
                                }
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloadedBytes += read
                                if (downloadedBytes - lastReportedBytes >= PROGRESS_REPORT_STEP_BYTES) {
                                    lastReportedBytes = downloadedBytes
                                    _status.value = AppUpdateStatus.Downloading(
                                        release = release,
                                        bytesDownloaded = downloadedBytes,
                                        totalBytes = totalBytes,
                                    )
                                }
                            }
                            output.flush()
                        }
                    }

                    if (!hasApkMagicHeader(tempFile)) {
                        tempFile.delete()
                        val message = localized().getString(StringsR.string.data_update_err_invalid_file)
                        _status.value = AppUpdateStatus.Error(message = message, release = release)
                        return@withContext Try.Failure(AppError.Storage(message))
                    }

                    if (targetFile.exists()) targetFile.delete()
                    if (!tempFile.renameTo(targetFile)) {
                        tempFile.delete()
                        val message = localized().getString(StringsR.string.data_update_err_save_file)
                        _status.value = AppUpdateStatus.Error(message = message, release = release)
                        return@withContext Try.Failure(AppError.Storage(message))
                    }

                    _status.value = AppUpdateStatus.ReadyToInstall(
                        release = release,
                        apkFilePath = targetFile.absolutePath,
                    )
                    Try.Success(targetFile.absolutePath)
                } finally {
                    activeConnection.compareAndSet(connection, null)
                    connection.disconnect()
                }
            } catch (_: CancellationException) {
                if (tempFile.exists()) tempFile.delete()
                _status.value = AppUpdateStatus.UpdateAvailable(release = release)
                Try.Failure(AppError.Validation(localized().getString(StringsR.string.data_update_err_download_cancelled)))
            } catch (_: Exception) {
                if (tempFile.exists()) tempFile.delete()
                val message = localized().getString(StringsR.string.data_update_err_download_connection)
                _status.value = AppUpdateStatus.Error(message = message, release = release)
                Try.Failure(AppError.Unknown(message))
            }
        }

    override fun cancelDownload() {
        cancelRequested.set(true)
        activeConnection.getAndSet(null)?.disconnect()
    }

    private fun openFollowingAllowedRedirects(startUrl: String): HttpURLConnection {
        var currentUrl = startUrl
        repeat(MAX_REDIRECTS + 1) {
            if (!isAllowedDownloadUrl(currentUrl)) {
                throw SecurityException(localized().getString(StringsR.string.data_update_err_disallowed_origin))
            }
            val connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = DOWNLOAD_READ_TIMEOUT_MS
                setRequestProperty("User-Agent", "Journal-Android/${featureFlags.appVersionName}")
            }
            val code = connection.responseCode
            if (code in 300..399) {
                val location = connection.getHeaderField("Location")
                connection.disconnect()
                if (location.isNullOrBlank()) {
                    throw IllegalStateException(localized().getString(StringsR.string.data_update_err_redirect_empty))
                }
                currentUrl = URI(currentUrl).resolve(location).toString()
            } else {
                return connection
            }
        }
        throw IllegalStateException(localized().getString(StringsR.string.data_update_err_too_many_redirects))
    }

    private fun apkFileForVersion(versionName: String): File {
        val safeVersion = versionName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        return File(updatesDir, "journal_update_$safeVersion.apk")
    }

    private fun isValidApkFile(file: File, expectedSizeBytes: Long): Boolean {
        if (!file.exists() || !file.isFile || file.length() <= 4L) return false
        if (expectedSizeBytes > 0L && file.length() != expectedSizeBytes) return false
        return hasApkMagicHeader(file)
    }

    private fun hasApkMagicHeader(file: File): Boolean {
        if (!file.exists() || file.length() < 4L) return false
        return runCatching {
            FileInputStream(file).use { input ->
                val header = ByteArray(4)
                val read = input.read(header)
                read == 4 &&
                    header[0] == 0x50.toByte() &&
                    header[1] == 0x4B.toByte() &&
                    header[2] == 0x03.toByte() &&
                    header[3] == 0x04.toByte()
            }
        }.getOrDefault(false)
    }

    private fun cleanUpdatesDir() {
        val dir = updatesDir
        dir.listFiles()?.forEach { file ->
            if (file.isFile) file.delete()
        }
    }

    companion object {
        private const val UPDATES_DIR_NAME = "updates"
        private const val AUTO_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1_000L
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 20_000
        private const val DOWNLOAD_READ_TIMEOUT_MS = 60_000
        private const val DOWNLOAD_BUFFER_SIZE = 16 * 1024
        private const val PROGRESS_REPORT_STEP_BYTES = 128L * 1024L
        private const val MAX_REDIRECTS = 5
        private const val HTTP_TOO_MANY_REQUESTS = 429

        private val ALLOWED_HOSTS = setOf(
            "github.com",
            "objects.githubusercontent.com",
            "release-assets.githubusercontent.com",
            "github-releases.githubusercontent.com",
        )

        private val KNOWN_FLAVORS = setOf("public", "personal")

        internal fun isAllowedDownloadUrl(urlString: String): Boolean {
            val uri = runCatching { URI(urlString) }.getOrNull() ?: return false
            if (!uri.scheme.equals("https", ignoreCase = true)) return false
            val host = uri.host?.lowercase(Locale.US) ?: return false
            return host in ALLOWED_HOSTS || host.endsWith(".githubusercontent.com")
        }

        internal fun selectBestApkAsset(
            assets: List<GitHubReleaseAssetDto>,
            flavor: String,
        ): GitHubReleaseAssetDto? {
            val apkAssets = assets.filter { asset ->
                asset.name.lowercase(Locale.US).endsWith(".apk") &&
                    isAllowedDownloadUrl(asset.browserDownloadUrl)
            }
            if (apkAssets.isEmpty()) return null
            val targetFlavor = flavor.lowercase(Locale.US)
            val otherFlavors = KNOWN_FLAVORS - targetFlavor
            return apkAssets.firstOrNull { asset ->
                asset.name.lowercase(Locale.US).contains(targetFlavor)
            } ?: apkAssets.firstOrNull { asset ->
                val lowerName = asset.name.lowercase(Locale.US)
                otherFlavors.none { other -> lowerName.contains(other) }
            }
        }
    }
}
