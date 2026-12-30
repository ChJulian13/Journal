package com.chjulian.journal.domain.repository

import com.chjulian.journal.core.result.Try
import com.chjulian.journal.domain.model.MusicProvider
import com.chjulian.journal.domain.model.ResolvedSongDraft
import com.chjulian.journal.domain.model.SongReference
import com.chjulian.journal.domain.model.SongSearchCandidate

interface MusicRepository {
    suspend fun searchTracks(query: String): Try<List<SongSearchCandidate>>
    suspend fun resolvePastedLink(rawUrl: String): Try<ResolvedSongDraft>
    suspend fun attachFromSearchCandidate(
        entryId: String,
        candidate: SongSearchCandidate,
        provider: MusicProvider,
        displayOrder: Int,
    ): Try<SongReference>
    suspend fun attachFromDraft(
        entryId: String,
        draft: ResolvedSongDraft,
        displayOrder: Int,
    ): Try<SongReference>
    suspend fun fetchPreviewThumbnailPath(artworkUrl: String): String?
}
