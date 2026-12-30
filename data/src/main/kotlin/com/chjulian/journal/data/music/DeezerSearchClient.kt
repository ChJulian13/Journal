package com.chjulian.journal.data.music

import com.chjulian.journal.domain.model.SongSearchCandidate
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
private data class DeezerSearchResponse(
    val data: List<DeezerTrackDto> = emptyList(),
)

@Serializable
private data class DeezerTrackDto(
    val id: Long = 0L,
    val title: String = "",
    @SerialName("title_short") val titleShort: String = "",
    val duration: Int = 0,
    val link: String = "",
    val artist: DeezerArtistDto = DeezerArtistDto(),
    val album: DeezerAlbumDto = DeezerAlbumDto(),
)

@Serializable
private data class DeezerArtistDto(
    val name: String = "",
)

@Serializable
private data class DeezerAlbumDto(
    val title: String = "",
    @SerialName("cover_medium") val coverMedium: String? = null,
    @SerialName("cover_big") val coverBig: String? = null,
)

@Singleton
class DeezerSearchClient @Inject constructor(
    private val json: Json,
) {
    fun searchTracks(query: String, limit: Int = DEFAULT_LIMIT): List<SongSearchCandidate> {
        val encoded = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8.name())
        val safeLimit = limit.coerceIn(1, 25)
        val url = URL("$BASE_URL?q=$encoded&limit=$safeLimit")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = connection.responseCode
            if (code !in 200..299) {
                error("Deezer Search respondió con código HTTP $code.")
            }
            val body = connection.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
            parseSearchResponse(body)
        } finally {
            connection.disconnect()
        }
    }

    internal fun parseSearchResponse(rawJson: String): List<SongSearchCandidate> {
        val parsed = json.decodeFromString<DeezerSearchResponse>(rawJson)
        return parsed.data.mapNotNull { dto ->
            val resolvedTitle = dto.title.ifBlank { dto.titleShort }.trim()
            if (resolvedTitle.isBlank()) return@mapNotNull null
            SongSearchCandidate(
                deezerId = dto.id,
                title = resolvedTitle,
                artist = dto.artist.name.trim(),
                album = dto.album.title.trim(),
                durationSeconds = dto.duration.coerceAtLeast(0),
                deezerLink = dto.link.trim(),
                thumbnailUrl = dto.album.coverMedium?.trim()?.takeIf { it.isNotBlank() },
                coverBigUrl = (dto.album.coverBig ?: dto.album.coverMedium)
                    ?.trim()
                    ?.takeIf { it.isNotBlank() },
            )
        }
    }

    companion object {
        private const val BASE_URL = "https://api.deezer.com/search/track"
        private const val DEFAULT_LIMIT = 12
        private const val CONNECT_TIMEOUT_MS = 5_000
        private const val READ_TIMEOUT_MS = 5_000
    }
}
