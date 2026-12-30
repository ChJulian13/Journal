package com.chjulian.journal.domain.model

import com.chjulian.journal.domain.usecase.MusicUrlBuilder

enum class MusicProvider(
    val label: String,
    val shortLabel: String,
) {
    SPOTIFY("Spotify", "Spotify"),
    YOUTUBE_MUSIC("YouTube Music", "YT Music"),
}

data class SongReference(
    val id: String,
    val entryId: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val provider: MusicProvider = MusicProvider.SPOTIFY,
    val externalUrl: String = "",
    val artworkRelativePath: String? = null,
    val durationSeconds: Int = 0,
    val displayOrder: Int = 0,
    val createdAtEpochMs: Long = 0L,
) {
    fun resolveLaunchUrl(): String {
        val candidate = externalUrl.trim()
        return if (candidate.isNotBlank() && MusicUrlBuilder.isSafeHttpsUrl(candidate)) {
            candidate
        } else {
            MusicUrlBuilder.buildSearchUrl(provider = provider, title = title, artist = artist)
        }
    }

    companion object {
        const val MAX_PER_ENTRY = 5
    }
}

data class SongSearchCandidate(
    val deezerId: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationSeconds: Int,
    val deezerLink: String,
    val thumbnailUrl: String?,
    val coverBigUrl: String?,
)

data class ResolvedSongDraft(
    val title: String,
    val artist: String = "",
    val album: String = "",
    val provider: MusicProvider = MusicProvider.SPOTIFY,
    val externalUrl: String = "",
    val artworkUrl: String? = null,
    val durationSeconds: Int = 0,
)
