package com.chjulian.journal.domain.usecase

import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.domain.model.MusicProvider
import com.chjulian.journal.domain.model.ResolvedSongDraft
import com.chjulian.journal.domain.model.SongReference
import com.chjulian.journal.domain.model.SongSearchCandidate
import com.chjulian.journal.domain.repository.MusicRepository
import com.chjulian.journal.domain.repository.PreferencesRepository
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import javax.inject.Inject

object MusicUrlBuilder {

    private val ALLOWED_ARTWORK_HOSTS = setOf(
        "e-cdns-images.dzcdn.net",
        "cdn-images.dzcdn.net",
        "i.scdn.co",
        "i.ytimg.com",
        "lh3.googleusercontent.com",
    )

    private val SPOTIFY_HOSTS = setOf("open.spotify.com")
    private val YOUTUBE_HOSTS = setOf(
        "music.youtube.com",
        "www.youtube.com",
        "youtube.com",
        "m.youtube.com",
        "youtu.be",
    )

    private val VIDEO_ID_REGEX = Regex("^[A-Za-z0-9_-]{6,20}$")

    fun buildSearchUrl(
        provider: MusicProvider,
        title: String,
        artist: String,
    ): String {
        val rawQuery = listOf(artist.trim(), title.trim())
            .filter { it.isNotBlank() }
            .joinToString(separator = " ")
            .ifBlank { "music" }
        val encoded = URLEncoder.encode(rawQuery, StandardCharsets.UTF_8.name())
            .replace("+", "%20")
        return when (provider) {
            MusicProvider.SPOTIFY -> "https://open.spotify.com/search/$encoded"
            MusicProvider.YOUTUBE_MUSIC -> "https://music.youtube.com/search?q=$encoded"
        }
    }

    fun detectProviderFromUrl(rawUrl: String): MusicProvider? {
        val uri = parseHttpsUri(rawUrl) ?: return null
        val host = uri.host?.lowercase(Locale.ROOT) ?: return null
        return when (host) {
            in SPOTIFY_HOSTS -> MusicProvider.SPOTIFY
            in YOUTUBE_HOSTS -> MusicProvider.YOUTUBE_MUSIC
            else -> null
        }
    }

    fun normalizeYouTubeWatchUrl(rawUrl: String): String? {
        val uri = parseHttpsUri(rawUrl) ?: return null
        val host = uri.host?.lowercase(Locale.ROOT) ?: return null
        if (host !in YOUTUBE_HOSTS) return null
        val videoId = if (host == "youtu.be") {
            uri.path?.trim('/')?.substringBefore('/')?.takeIf { VIDEO_ID_REGEX.matches(it) }
        } else {
            val queryParams = parseQueryParams(uri.rawQuery.orEmpty())
            queryParams["v"]?.takeIf { VIDEO_ID_REGEX.matches(it) }
                ?: uri.path
                    ?.trim('/')
                    ?.split('/')
                    ?.let { parts ->
                        if (parts.size >= 2 && parts[0] in setOf("embed", "shorts", "live")) {
                            parts[1].takeIf { VIDEO_ID_REGEX.matches(it) }
                        } else {
                            null
                        }
                    }
        }
        return videoId?.let { "https://www.youtube.com/watch?v=$it" }
    }

    fun isSafeHttpsUrl(rawUrl: String): Boolean = parseHttpsUri(rawUrl) != null

    fun isAllowedArtworkHost(rawUrl: String): Boolean {
        val uri = parseHttpsUri(rawUrl) ?: return false
        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        return host in ALLOWED_ARTWORK_HOSTS
    }

    private fun parseHttpsUri(rawUrl: String): URI? {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return null
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        if (uri.host.isNullOrBlank()) return null
        return uri
    }

    private fun parseQueryParams(rawQuery: String): Map<String, String> {
        if (rawQuery.isBlank()) return emptyMap()
        return buildMap {
            for (pair in rawQuery.split('&')) {
                val idx = pair.indexOf('=')
                if (idx <= 0) continue
                val key = pair.substring(0, idx)
                val value = pair.substring(idx + 1)
                put(key, value)
            }
        }
    }
}

class SearchSongsUseCase @Inject constructor(
    private val musicRepository: MusicRepository,
) {
    suspend operator fun invoke(query: String): Try<List<SongSearchCandidate>> {
        val normalized = query.trim().replace(Regex("\\s+"), " ")
        if (normalized.length < MIN_QUERY_LENGTH) {
            return Try.Success(emptyList())
        }
        return musicRepository.searchTracks(normalized)
    }

    companion object {
        const val MIN_QUERY_LENGTH = 2
    }
}

class ResolveSongLinkUseCase @Inject constructor(
    private val musicRepository: MusicRepository,
) {
    suspend operator fun invoke(rawUrl: String): Try<ResolvedSongDraft> {
        val trimmed = rawUrl.trim()
        if (!MusicUrlBuilder.isSafeHttpsUrl(trimmed)) {
            return Try.Failure(
                AppError.Validation("Ingresa un enlace HTTPS válido de Spotify o YouTube Music."),
            )
        }
        if (MusicUrlBuilder.detectProviderFromUrl(trimmed) == null) {
            return Try.Failure(
                AppError.Validation("Solo se admiten enlaces de Spotify o YouTube Music."),
            )
        }
        return musicRepository.resolvePastedLink(trimmed)
    }
}

class AttachSongToEntryUseCase @Inject constructor(
    private val musicRepository: MusicRepository,
) {
    suspend fun fromSearchCandidate(
        entryId: String,
        candidate: SongSearchCandidate,
        provider: MusicProvider,
        currentCount: Int,
    ): Try<SongReference> {
        if (currentCount >= SongReference.MAX_PER_ENTRY) {
            return Try.Failure(
                AppError.Validation("Puedes agregar hasta ${SongReference.MAX_PER_ENTRY} canciones por entrada."),
            )
        }
        val cleanCandidate = candidate.copy(
            title = candidate.title.trim().take(MAX_TITLE_LENGTH),
            artist = candidate.artist.trim().take(MAX_ARTIST_LENGTH),
            album = candidate.album.trim().take(MAX_ALBUM_LENGTH),
        )
        if (cleanCandidate.title.isBlank()) {
            return Try.Failure(AppError.Validation("La canción seleccionada no tiene título."))
        }
        return musicRepository.attachFromSearchCandidate(
            entryId = entryId,
            candidate = cleanCandidate,
            provider = provider,
            displayOrder = currentCount,
        )
    }

    suspend fun fromDraft(
        entryId: String,
        draft: ResolvedSongDraft,
        currentCount: Int,
    ): Try<SongReference> {
        if (currentCount >= SongReference.MAX_PER_ENTRY) {
            return Try.Failure(
                AppError.Validation("Puedes agregar hasta ${SongReference.MAX_PER_ENTRY} canciones por entrada."),
            )
        }
        val cleanTitle = draft.title.trim().take(MAX_TITLE_LENGTH)
        if (cleanTitle.isBlank()) {
            return Try.Failure(AppError.Validation("El título de la canción es obligatorio."))
        }
        val cleanUrl = draft.externalUrl.trim().takeIf {
            it.isNotBlank() && MusicUrlBuilder.isSafeHttpsUrl(it)
        }.orEmpty()
        val normalized = draft.copy(
            title = cleanTitle,
            artist = draft.artist.trim().take(MAX_ARTIST_LENGTH),
            album = draft.album.trim().take(MAX_ALBUM_LENGTH),
            externalUrl = cleanUrl,
        )
        return musicRepository.attachFromDraft(
            entryId = entryId,
            draft = normalized,
            displayOrder = currentCount,
        )
    }

    companion object {
        const val MAX_TITLE_LENGTH = 120
        const val MAX_ARTIST_LENGTH = 100
        const val MAX_ALBUM_LENGTH = 100
    }
}

class FetchSongPreviewThumbnailUseCase @Inject constructor(
    private val musicRepository: MusicRepository,
) {
    suspend operator fun invoke(artworkUrl: String): String? {
        if (!MusicUrlBuilder.isAllowedArtworkHost(artworkUrl)) return null
        return musicRepository.fetchPreviewThumbnailPath(artworkUrl)
    }
}

class SetPreferredMusicProviderUseCase @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
) {
    suspend operator fun invoke(provider: MusicProvider): Try<Unit> =
        preferencesRepository.setPreferredMusicProvider(provider)
}
