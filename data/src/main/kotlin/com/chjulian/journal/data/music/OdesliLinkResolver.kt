package com.chjulian.journal.data.music

import com.chjulian.journal.domain.model.MusicProvider
import com.chjulian.journal.domain.usecase.MusicUrlBuilder
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class OdesliResponse(
    val linksByPlatform: Map<String, OdesliPlatformLink> = emptyMap(),
)

@Serializable
private data class OdesliPlatformLink(
    val url: String = "",
)

@Singleton
class OdesliLinkResolver @Inject constructor(
    private val json: Json,
) {
    /**
     * Resolves an exact Spotify or YouTube Music URL from a Deezer track link.
     * Returns null silently on any timeout, error, or missing platform match so
     * callers can fall back to a provider search URL.
     */
    fun resolvePlatformUrl(
        deezerTrackUrl: String,
        targetProvider: MusicProvider,
    ): String? {
        if (!MusicUrlBuilder.isSafeHttpsUrl(deezerTrackUrl)) return null
        return runCatching {
            val encoded = URLEncoder.encode(deezerTrackUrl.trim(), StandardCharsets.UTF_8.name())
            val url = URL("$BASE_URL?url=$encoded")
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (connection.responseCode !in 200..299) return@runCatching null
                val body = connection.inputStream.bufferedReader(StandardCharsets.UTF_8).use {
                    it.readText()
                }
                parsePlatformUrl(body, targetProvider)
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }

    internal fun parsePlatformUrl(
        rawJson: String,
        targetProvider: MusicProvider,
    ): String? {
        val parsed = runCatching { json.decodeFromString<OdesliResponse>(rawJson) }.getOrNull()
            ?: return null
        val key = when (targetProvider) {
            MusicProvider.SPOTIFY -> "spotify"
            MusicProvider.YOUTUBE_MUSIC -> "youtubeMusic"
        }
        val candidate = parsed.linksByPlatform[key]?.url?.trim().orEmpty()
        return candidate.takeIf { it.isNotBlank() && MusicUrlBuilder.isSafeHttpsUrl(it) }
    }

    companion object {
        private const val BASE_URL = "https://api.song.link/v1-alpha.1/links"
        private const val CONNECT_TIMEOUT_MS = 2_000
        private const val READ_TIMEOUT_MS = 2_500
    }
}
