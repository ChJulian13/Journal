package com.chjulian.journal.data.ai

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.chjulian.journal.core.coroutines.DispatcherProvider
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.result.tryCatching
import com.chjulian.journal.data.i18n.LocalizedContextHelper
import com.chjulian.journal.data.preferences.PreferencesDataStore
import com.chjulian.journal.domain.model.LocalAiModelOption
import com.chjulian.journal.domain.model.LocalAiModelStatus
import com.chjulian.journal.resources.R as StringsR
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages downloading, importing, and deleting external `.litertlm` model files in `filesDir/models/`.
 * Models are NEVER bundled inside the APK or `assets/`.
 */
@Singleton
class LocalAiModelDownloader @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesDataStore: PreferencesDataStore,
    private val dispatcherProvider: DispatcherProvider,
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatcherProvider.io)
    private val _status = MutableStateFlow<LocalAiModelStatus>(LocalAiModelStatus.NotInstalled)
    val status: StateFlow<LocalAiModelStatus> = _status.asStateFlow()

    private val cancelRequested = AtomicBoolean(false)
    private val activeConnection = AtomicReference<HttpURLConnection?>(null)

    private val modelsDir: File
        get() = File(context.filesDir, MODELS_DIR_NAME).apply { if (!exists()) mkdirs() }

    private fun localized(): Context = LocalizedContextHelper.wrap(context)

    init {
        scope.launch {
            refreshStatus()
        }
    }

    suspend fun refreshStatus() {
        val storedPath = preferencesDataStore.getLocalAiModelPath()
        val storedOption = preferencesDataStore.getLocalAiModelOption()
        if (storedPath != null) {
            val file = File(storedPath)
            if (file.exists() && file.isFile && file.length() > 0L) {
                _status.value = LocalAiModelStatus.Ready(
                    modelPath = file.absolutePath,
                    modelLabel = storedOption?.displayName ?: file.nameWithoutExtension,
                    option = storedOption,
                    fileSizeBytes = file.length(),
                )
                return
            } else {
                preferencesDataStore.clearLocalAiModel()
            }
        }
        _status.value = LocalAiModelStatus.NotInstalled
    }

    suspend fun downloadModel(option: LocalAiModelOption): Try<Unit> =
        withContext(dispatcherProvider.io) {
            cancelRequested.set(false)
            val targetFile = File(modelsDir, option.fileName)
            val tempFile = File(modelsDir, "${option.fileName}.tmp")

            try {
                if (tempFile.exists()) tempFile.delete()
                _status.value = LocalAiModelStatus.Downloading(
                    option = option,
                    bytesDownloaded = 0L,
                    totalBytes = option.approxSizeBytes,
                )

                val connection = openFollowingRedirects(option.downloadUrl)
                activeConnection.set(connection)

                try {
                    val responseCode = connection.responseCode
                    if (responseCode !in 200..299) {
                        val message = localized().getString(StringsR.string.data_ai_err_download_status, responseCode)
                        _status.value = LocalAiModelStatus.Error(message)
                        return@withContext Try.Failure(AppError.Storage(message))
                    }

                    val contentLength = connection.contentLengthLong
                    val totalBytes = if (contentLength > 0L) contentLength else option.approxSizeBytes
                    var downloadedBytes = 0L
                    var lastReportBytes = 0L

                    connection.inputStream.use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buffer = ByteArray(DOWNLOAD_BUFFER_SIZE)
                            while (true) {
                                currentCoroutineContext().ensureActive()
                                if (cancelRequested.get()) {
                                    throw CancellationException(localized().getString(StringsR.string.data_ai_err_download_cancelled))
                                }
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloadedBytes += read
                                if (downloadedBytes - lastReportBytes >= PROGRESS_STEP_BYTES) {
                                    lastReportBytes = downloadedBytes
                                    _status.value = LocalAiModelStatus.Downloading(
                                        option = option,
                                        bytesDownloaded = downloadedBytes,
                                        totalBytes = totalBytes,
                                    )
                                }
                            }
                            output.flush()
                        }
                    }

                    if (downloadedBytes <= 0L || (contentLength > 0L && downloadedBytes != contentLength)) {
                        tempFile.delete()
                        val message = localized().getString(StringsR.string.data_ai_err_download_incomplete)
                        _status.value = LocalAiModelStatus.Error(message)
                        return@withContext Try.Failure(AppError.Storage(message))
                    }

                    if (targetFile.exists()) targetFile.delete()
                    val renamed = tempFile.renameTo(targetFile)
                    if (!renamed) {
                        tempFile.copyTo(targetFile, overwrite = true)
                        tempFile.delete()
                    }

                    preferencesDataStore.saveLocalAiModel(
                        path = targetFile.absolutePath,
                        option = option,
                    )
                    _status.value = LocalAiModelStatus.Ready(
                        modelPath = targetFile.absolutePath,
                        modelLabel = option.displayName,
                        option = option,
                        fileSizeBytes = targetFile.length(),
                    )
                    Try.Success(Unit)
                } finally {
                    activeConnection.set(null)
                    connection.disconnect()
                }
            } catch (ce: CancellationException) {
                tempFile.delete()
                refreshStatus()
                throw ce
            } catch (_: Throwable) {
                tempFile.delete()
                val message = localized().getString(StringsR.string.data_ai_err_download_failed)
                _status.value = LocalAiModelStatus.Error(message)
                Try.Failure(AppError.Storage(message))
            }
        }

    fun cancelDownload() {
        cancelRequested.set(true)
        activeConnection.getAndSet(null)?.let { conn ->
            scope.launch {
                runCatching { conn.disconnect() }
            }
        }
    }

    suspend fun importLocalModel(sourceUriString: String): Try<Unit> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_ai_err_import_failed)) }) {
                val uri = Uri.parse(sourceUriString)
                val displayName = resolveDisplayName(uri) ?: "local_model.litertlm"
                val sanitizedName = displayName
                    .replace(Regex("[^A-Za-z0-9._-]"), "_")
                    .let { if (it.endsWith(".litertlm", ignoreCase = true)) it else "$it.litertlm" }

                val tempFile = File(modelsDir, "$sanitizedName.tmp")
                val targetFile = File(modelsDir, sanitizedName)
                val inputStream = context.contentResolver.openInputStream(uri)
                    ?: error(localized().getString(StringsR.string.data_ai_err_import_open))

                try {
                    inputStream.use { input ->
                        FileOutputStream(tempFile).use { output ->
                            input.copyTo(output, bufferSize = DOWNLOAD_BUFFER_SIZE)
                            output.flush()
                        }
                    }
                    if (tempFile.length() <= 0L) {
                        error(localized().getString(StringsR.string.data_ai_err_import_empty))
                    }
                    if (targetFile.exists()) targetFile.delete()
                    if (!tempFile.renameTo(targetFile)) {
                        tempFile.copyTo(targetFile, overwrite = true)
                        tempFile.delete()
                    }
                } catch (t: Throwable) {
                    if (tempFile.exists()) tempFile.delete()
                    throw t
                }

                val matchedOption = LocalAiModelOption.entries.firstOrNull {
                    it.fileName.equals(sanitizedName, ignoreCase = true)
                }
                preferencesDataStore.saveLocalAiModel(
                    path = targetFile.absolutePath,
                    option = matchedOption,
                )
                _status.value = LocalAiModelStatus.Ready(
                    modelPath = targetFile.absolutePath,
                    modelLabel = matchedOption?.displayName ?: targetFile.nameWithoutExtension,
                    option = matchedOption,
                    fileSizeBytes = targetFile.length(),
                )
            }
        }

    suspend fun deleteModel(): Try<Unit> = withContext(dispatcherProvider.io) {
        tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_ai_err_delete_failed)) }) {
            cancelDownload()
            val storedPath = preferencesDataStore.getLocalAiModelPath()
            if (storedPath != null) {
                File(storedPath).takeIf { it.exists() }?.delete()
            }
            modelsDir.listFiles()?.forEach { file ->
                if (file.isFile) file.delete()
            }
            preferencesDataStore.clearLocalAiModel()
            _status.value = LocalAiModelStatus.NotInstalled
        }
    }

    suspend fun getReadyModelPath(): String? {
        val storedPath = preferencesDataStore.getLocalAiModelPath() ?: return null
        val file = File(storedPath)
        return if (file.exists() && file.isFile && file.length() > 0L) file.absolutePath else null
    }

    private fun openFollowingRedirects(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        var redirects = 0
        while (redirects < MAX_REDIRECTS) {
            val connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
            }
            val code = connection.responseCode
            if (code in REDIRECT_CODES) {
                val location = connection.getHeaderField("Location")
                connection.disconnect()
                if (location.isNullOrBlank()) {
                    error(localized().getString(StringsR.string.data_ai_err_redirect_invalid))
                }
                currentUrl = URL(URL(currentUrl), location).toString()
                redirects++
            } else {
                return connection
            }
        }
        error(localized().getString(StringsR.string.data_ai_err_too_many_redirects))
    }

    private fun resolveDisplayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
    }.getOrNull()

    companion object {
        const val MODELS_DIR_NAME = "models"
        private const val DOWNLOAD_BUFFER_SIZE = 64 * 1024
        private const val PROGRESS_STEP_BYTES = 512 * 1024L
        private const val CONNECT_TIMEOUT_MS = 20_000
        private const val READ_TIMEOUT_MS = 60_000
        private const val MAX_REDIRECTS = 5
        private val REDIRECT_CODES = setOf(
            HttpURLConnection.HTTP_MOVED_PERM,
            HttpURLConnection.HTTP_MOVED_TEMP,
            HttpURLConnection.HTTP_SEE_OTHER,
            307,
            308,
        )
    }
}
