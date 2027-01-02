package com.chjulian.journal.data.music

import com.chjulian.journal.domain.model.MusicProvider
import com.chjulian.journal.domain.model.ResolvedSongDraft
import com.chjulian.journal.domain.usecase.MusicUrlBuilder
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class OEmbedResponse(
    val title: String = "",
    @SerialName("author_name") val authorName: String = "",
    @SerialName("thumbnail_url") val thumbnailUrl: String? = null,
)

@Singleton
class OEmbedSongLinkResolver @Inject constructor(
    private val json: Json,
) {
    fun resolve(rawUrl: String): ResolvedSongDraft {
        val trimmed = rawUrl.trim()
        val provider = MusicUrlBuilder.detectProviderFromUrl(trimmed)
            ?: throw SongLinkException(
                reason = SongLinkError.UNSUPPORTED_LINK,
                message = "Only Spotify or YouTube Music links are supported.",
            )

        return when (provider) {
            MusicProvider.SPOTIFY -> resolveSpotify(trimmed)
            MusicProvider.YOUTUBE_MUSIC -> resolveYouTube(trimmed)
        }
    }

    private fun resolveSpotify(trackUrl: String): ResolvedSongDraft {
        val encoded = URLEncoder.encode(trackUrl, StandardCharsets.UTF_8.name())
        val oEmbedBody = httpGetText("$SPOTIFY_OEMBED_URL?url=$encoded")
        val parsed = parseSpotifyOEmbed(oEmbedBody, trackUrl)
        if (parsed.artist.isNotBlank()) return parsed

        // Best-effort parse of Spotify og:description for artist name.
        val artistHint = runCatching {
            val html = httpGetText(trackUrl, readTimeoutMs = 2_500, accept = "text/html")
            parseSpotifyArtistFromHtml(html)
        }.getOrNull().orEmpty()

        return parsed.copy(artist = artistHint)
    }

    private fun resolveYouTube(rawUrl: String): ResolvedSongDraft {
        val watchUrl = MusicUrlBuilder.normalizeYouTubeWatchUrl(rawUrl)
            ?: throw SongLinkException(
                reason = SongLinkError.YOUTUBE_VIDEO_NOT_FOUND,
                message = "Could not find the video in the YouTube Music link.",
            )
        val encoded = URLEncoder.encode(watchUrl, StandardCharsets.UTF_8.name())
        val oEmbedBody = httpGetText("$YOUTUBE_OEMBED_URL?url=$encoded&format=json")
        return parseYouTubeOEmbed(oEmbedBody, rawUrl)
    }

    internal fun parseSpotifyOEmbed(
        rawJson: String,
        originalUrl: String,
    ): ResolvedSongDraft {
        val dto = json.decodeFromString<OEmbedResponse>(rawJson)
        val safeArtwork = dto.thumbnailUrl
            ?.trim()
            ?.takeIf { it.isNotBlank() && MusicUrlBuilder.isAllowedArtworkHost(it) }
        return ResolvedSongDraft(
            title = dto.title.trim(),
            artist = dto.authorName.trim(),
            provider = MusicProvider.SPOTIFY,
            externalUrl = originalUrl,
            artworkUrl = safeArtwork,
        )
    }

    internal fun parseYouTubeOEmbed(
        rawJson: String,
        originalUrl: String,
    ): ResolvedSongDraft {
        val dto = json.decodeFromString<OEmbedResponse>(rawJson)
        val cleanAuthor = dto.authorName
            .trim()
            .removeSuffix(" - Topic")
            .trim()
        val safeArtwork = dto.thumbnailUrl
            ?.trim()
            ?.takeIf { it.isNotBlank() && MusicUrlBuilder.isAllowedArtworkHost(it) }
        return ResolvedSongDraft(
            title = dto.title.trim(),
            artist = cleanAuthor,
            provider = MusicProvider.YOUTUBE_MUSIC,
            externalUrl = originalUrl,
            artworkUrl = safeArtwork,
        )
    }

    internal fun parseSpotifyArtistFromHtml(html: String): String {
        val match = OG_DESCRIPTION_REGEX.find(html) ?: return ""
        val raw = decodeBasicEntities(match.groupValues[1]).trim()
        if (raw.isBlank()) return ""
        // Format is typically "Artist · Song · Year" or "Listen to X on Spotify. Artist · Song · Year".
        val normalized = if (raw.contains("·")) {
            val parts = raw.split("·").map { it.trim() }.filter { it.isNotBlank() }
            if (parts.isNotEmpty()) {
                parts.first()
                    .substringAfterLast(". ")
                    .trim()
            } else {
                ""
            }
        } else {
            ""
        }
        return normalized.take(100)
    }

    private fun decodeBasicEntities(text: String): String = text
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&#x27;", "'")
        .replace("&#xb7;", "·")
        .replace("&middot;", "·")

    private fun httpGetText(
        urlString: String,
        readTimeoutMs: Int = DEFAULT_TIMEOUT_MS,
        accept: String = "application/json",
    ): String {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = DEFAULT_TIMEOUT_MS
            readTimeout = readTimeoutMs
            instanceFollowRedirects = true
            setRequestProperty("Accept", accept)
            setRequestProperty("User-Agent", "JournalAndroid/1.0")
        }
        return try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw SongLinkException(
                    reason = SongLinkError.REQUEST_FAILED,
                    message = "Could not load link information (code $code).",
                    statusCode = code,
                )
            }
            connection.inputStream.bufferedReader(StandardCharsets.UTF_8).use { reader ->
                val buffer = CharArray(4096)
                val sb = StringBuilder()
                var read = reader.read(buffer)
                while (read != -1 && sb.length < MAX_RESPONSE_CHARS) {
                    val allowed = minOf(read, MAX_RESPONSE_CHARS - sb.length)
                    sb.append(buffer, 0, allowed)
                    read = reader.read(buffer)
                }
                sb.toString()
            }
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        private const val SPOTIFY_OEMBED_URL = "https://open.spotify.com/oembed"
        private const val YOUTUBE_OEMBED_URL = "https://www.youtube.com/oembed"
        private const val DEFAULT_TIMEOUT_MS = 5_000
        private const val MAX_RESPONSE_CHARS = 128 * 1024
        private val OG_DESCRIPTION_REGEX = Regex(
            """<meta[^>]+property=["']og:description["'][^>]+content=["']([^"']+)["']""",
            setOf(RegexOption.IGNORE_CASE),
        )
    }
}

enum class SongLinkError {
    UNSUPPORTED_LINK,
    YOUTUBE_VIDEO_NOT_FOUND,
    REQUEST_FAILED,
}

class SongLinkException(
    val reason: SongLinkError,
    message: String,
    val statusCode: Int? = null,
) : IllegalStateException(message)
