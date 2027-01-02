package com.chjulian.journal.data.backup

import android.content.Context
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.data.i18n.LocalizedContextHelper
import com.chjulian.journal.resources.R as StringsR
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class DriveFileListResponse(
    val files: List<DriveFileMetadata> = emptyList(),
)

@Serializable
private data class DriveFileMetadata(
    val id: String,
    val name: String = "",
    val size: String? = null,
    val modifiedTime: String? = null,
)

class DriveHttpException(val appError: AppError) : RuntimeException(appError.message)

/**
 * Lightweight REST client for Google Drive `appDataFolder` scope using [HttpURLConnection].
 * Never logs OAuth tokens, file contents, or user journal data.
 */
@Singleton
class GoogleDriveAppDataClient @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json,
) {
    private fun localized(): Context = LocalizedContextHelper.wrap(context)

    fun uploadBackup(accessToken: String, encryptedBytes: ByteArray): Long {
        require(accessToken.isNotBlank()) { localized().getString(StringsR.string.data_drive_err_no_session) }
        val existingFileId = findBackupFileId(accessToken)
        if (existingFileId != null) {
            updateExistingBackup(accessToken, existingFileId, encryptedBytes)
        } else {
            createNewBackup(accessToken, encryptedBytes)
        }
        return encryptedBytes.size.toLong()
    }

    fun downloadBackup(accessToken: String): ByteArray {
        require(accessToken.isNotBlank()) { localized().getString(StringsR.string.data_drive_err_no_session) }
        val fileId = findBackupFileId(accessToken)
            ?: throw DriveHttpException(
                AppError.NotFound(localized().getString(StringsR.string.data_drive_err_not_found)),
            )
        val url = URL("$FILES_BASE_URL/$fileId?alt=media")
        val connection = openConnection(url, "GET", accessToken)
        return try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw mapHttpError(code)
            }
            connection.inputStream.use { input ->
                val buffer = ByteArrayOutputStream()
                input.copyTo(buffer)
                buffer.toByteArray()
            }
        } finally {
            connection.disconnect()
        }
    }

    fun deleteBackup(accessToken: String): Boolean {
        require(accessToken.isNotBlank()) { localized().getString(StringsR.string.data_drive_err_no_session) }
        val fileId = findBackupFileId(accessToken) ?: return false
        val url = URL("$FILES_BASE_URL/$fileId")
        val connection = openConnection(url, "DELETE", accessToken)
        return try {
            val code = connection.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                return false
            }
            if (code !in 200..299) {
                throw mapHttpError(code)
            }
            true
        } finally {
            connection.disconnect()
        }
    }

    private fun findBackupFileId(accessToken: String): String? {
        val query = URLEncoder.encode(
            "name='$BACKUP_FILE_NAME' and trashed=false",
            StandardCharsets.UTF_8.name(),
        )
        val url = URL(
            "$FILES_BASE_URL?spaces=appDataFolder&q=$query&fields=files(id,name,size,modifiedTime)&pageSize=1",
        )
        val connection = openConnection(url, "GET", accessToken)
        return try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw mapHttpError(code)
            }
            val body = connection.inputStream.use { it.readBytes().toString(StandardCharsets.UTF_8) }
            val response = json.decodeFromString<DriveFileListResponse>(body)
            response.files.firstOrNull()?.id
        } finally {
            connection.disconnect()
        }
    }

    private fun createNewBackup(accessToken: String, encryptedBytes: ByteArray) {
        val boundary = "journal_backup_${UUID.randomUUID().toString().replace("-", "")}"
        val url = URL("$UPLOAD_BASE_URL?uploadType=multipart&fields=id")
        val connection = openConnection(url, "POST", accessToken).apply {
            doOutput = true
            setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
        }
        try {
            val metadataJson = """{"name":"$BACKUP_FILE_NAME","parents":["appDataFolder"]}"""
            val prefix = buildString {
                append("--$boundary\r\n")
                append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                append(metadataJson)
                append("\r\n--$boundary\r\n")
                append("Content-Type: application/octet-stream\r\n\r\n")
            }.toByteArray(StandardCharsets.UTF_8)
            val suffix = "\r\n--$boundary--\r\n".toByteArray(StandardCharsets.UTF_8)

            connection.outputStream.use { output ->
                output.write(prefix)
                output.write(encryptedBytes)
                output.write(suffix)
                output.flush()
            }

            val code = connection.responseCode
            if (code !in 200..299) {
                throw mapHttpError(code)
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun updateExistingBackup(
        accessToken: String,
        fileId: String,
        encryptedBytes: ByteArray,
    ) {
        val url = URL("$UPLOAD_BASE_URL/$fileId?uploadType=media")
        val connection = openConnection(url, "PATCH", accessToken).apply {
            doOutput = true
            setRequestProperty("Content-Type", "application/octet-stream")
        }
        try {
            connection.outputStream.use { output ->
                output.write(encryptedBytes)
                output.flush()
            }
            val code = connection.responseCode
            if (code !in 200..299) {
                throw mapHttpError(code)
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun openConnection(url: URL, method: String, accessToken: String): HttpURLConnection =
        (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer $accessToken")
        }

    private fun mapHttpError(code: Int): DriveHttpException {
        val error = when (code) {
            HttpURLConnection.HTTP_UNAUTHORIZED -> AppError.Security(
                localized().getString(StringsR.string.data_drive_err_session_expired),
            )

            HttpURLConnection.HTTP_FORBIDDEN -> AppError.Security(
                localized().getString(StringsR.string.data_drive_err_forbidden),
            )

            HTTP_INSUFFICIENT_STORAGE -> AppError.Storage(
                localized().getString(StringsR.string.data_drive_err_no_space),
            )

            HttpURLConnection.HTTP_NOT_FOUND -> AppError.NotFound(
                localized().getString(StringsR.string.data_drive_err_not_found),
            )

            else -> AppError.Unknown(
                localized().getString(StringsR.string.data_drive_err_communication, code),
            )
        }
        return DriveHttpException(error)
    }

    companion object {
        const val BACKUP_FILE_NAME = "journal_backup.enc"
        private const val FILES_BASE_URL = "https://www.googleapis.com/drive/v3/files"
        private const val UPLOAD_BASE_URL = "https://www.googleapis.com/upload/drive/v3/files"
        private const val CONNECT_TIMEOUT_MS = 20_000
        private const val READ_TIMEOUT_MS = 60_000
        private const val HTTP_INSUFFICIENT_STORAGE = 507
    }
}
