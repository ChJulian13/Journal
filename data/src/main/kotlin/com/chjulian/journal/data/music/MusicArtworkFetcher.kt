package com.chjulian.journal.data.music

import android.content.Context
import com.chjulian.journal.domain.usecase.MusicUrlBuilder
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MusicArtworkFetcher @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val previewCacheDir: File
        get() = File(context.cacheDir, CACHE_DIR_NAME).apply { if (!exists()) mkdirs() }

    fun fetchBytes(artworkUrl: String): ByteArray? {
        if (!MusicUrlBuilder.isAllowedArtworkHost(artworkUrl)) return null
        return runCatching {
            val connection = (URL(artworkUrl.trim()).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                instanceFollowRedirects = false
            }
            try {
                if (connection.responseCode !in 200..299) return@runCatching null
                val contentLength = connection.contentLengthLong
                if (contentLength > MAX_IMAGE_BYTES) return@runCatching null

                val output = ByteArrayOutputStream()
                connection.inputStream.use { input ->
                    val buffer = ByteArray(8 * 1024)
                    var total = 0L
                    var read = input.read(buffer)
                    while (read != -1) {
                        total += read
                        if (total > MAX_IMAGE_BYTES) return@runCatching null
                        output.write(buffer, 0, read)
                        read = input.read(buffer)
                    }
                }
                output.toByteArray().takeIf { it.isNotEmpty() }
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }

    fun fetchCachedPreviewPath(artworkUrl: String): String? {
        if (!MusicUrlBuilder.isAllowedArtworkHost(artworkUrl)) return null
        val cacheKey = sha256Hex(artworkUrl.trim())
        val cachedFile = File(previewCacheDir, "$cacheKey.jpg")
        if (cachedFile.exists() && cachedFile.length() > 0L) {
            cachedFile.setLastModified(System.currentTimeMillis())
            return cachedFile.absolutePath
        }
        val bytes = fetchBytes(artworkUrl) ?: return null
        return runCatching {
            FileOutputStream(cachedFile).use { output ->
                output.write(bytes)
                output.flush()
            }
            trimCacheIfNeeded()
            cachedFile.absolutePath
        }.getOrNull()
    }

    private fun trimCacheIfNeeded() {
        val files = previewCacheDir.listFiles()?.filter { it.isFile } ?: return
        if (files.size <= MAX_CACHE_FILES) return
        files.sortedBy { it.lastModified() }
            .take(files.size - MAX_CACHE_FILES)
            .forEach { runCatching { it.delete() } }
    }

    private fun sha256Hex(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
        val sb = StringBuilder(digest.size * 2)
        for (byte in digest) {
            sb.append(HEX_CHARS[(byte.toInt() shr 4) and 0xF])
            sb.append(HEX_CHARS[byte.toInt() and 0xF])
        }
        return sb.toString()
    }

    companion object {
        private const val CACHE_DIR_NAME = "music_search_cache"
        private const val TIMEOUT_MS = 5_000
        private const val MAX_IMAGE_BYTES = 4L * 1024L * 1024L
        private const val MAX_CACHE_FILES = 60
        private const val HEX_CHARS = "0123456789abcdef"
    }
}
