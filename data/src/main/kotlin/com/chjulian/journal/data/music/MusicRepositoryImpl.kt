package com.chjulian.journal.data.music

import com.chjulian.journal.core.coroutines.DispatcherProvider
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.result.tryCatching
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.core.time.IdGenerator
import com.chjulian.journal.data.media.LocalMediaStore
import com.chjulian.journal.domain.model.MusicProvider
import com.chjulian.journal.domain.model.ResolvedSongDraft
import com.chjulian.journal.domain.model.SongReference
import com.chjulian.journal.domain.model.SongSearchCandidate
import com.chjulian.journal.domain.repository.MusicRepository
import com.chjulian.journal.domain.usecase.MusicUrlBuilder
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MusicRepositoryImpl @Inject constructor(
    private val deezerSearchClient: DeezerSearchClient,
    private val odesliLinkResolver: OdesliLinkResolver,
    private val oEmbedSongLinkResolver: OEmbedSongLinkResolver,
    private val artworkFetcher: MusicArtworkFetcher,
    private val localMediaStore: LocalMediaStore,
    private val clock: Clock,
    private val idGenerator: IdGenerator,
    private val dispatcherProvider: DispatcherProvider,
) : MusicRepository {

    override suspend fun searchTracks(query: String): Try<List<SongSearchCandidate>> =
        withContext(dispatcherProvider.io) {
            tryCatching(
                errorMapper = {
                    AppError.Storage("No se pudo buscar en Deezer. Revisa tu conexión o usa el modo Manual.")
                },
            ) {
                deezerSearchClient.searchTracks(query)
            }
        }

    override suspend fun resolvePastedLink(rawUrl: String): Try<ResolvedSongDraft> =
        withContext(dispatcherProvider.io) {
            tryCatching(
                errorMapper = { throwable ->
                    AppError.Validation(
                        throwable.message ?: "No se pudieron obtener los datos del enlace.",
                    )
                },
            ) {
                oEmbedSongLinkResolver.resolve(rawUrl)
            }
        }

    override suspend fun attachFromSearchCandidate(
        entryId: String,
        candidate: SongSearchCandidate,
        provider: MusicProvider,
        displayOrder: Int,
    ): Try<SongReference> = withContext(dispatcherProvider.io) {
        tryCatching(
            errorMapper = { AppError.Storage("No se pudo adjuntar la canción.") },
        ) {
            val songId = idGenerator.newId()
            val (resolvedUrl, artworkBytes) = coroutineScope {
                val linkDeferred = async {
                    if (candidate.deezerLink.isNotBlank()) {
                        odesliLinkResolver.resolvePlatformUrl(
                            deezerTrackUrl = candidate.deezerLink,
                            targetProvider = provider,
                        )
                    } else {
                        null
                    }
                }
                val artworkDeferred = async {
                    val coverUrl = candidate.coverBigUrl ?: candidate.thumbnailUrl
                    coverUrl?.let { artworkFetcher.fetchBytes(it) }
                }
                linkDeferred.await() to artworkDeferred.await()
            }

            val finalUrl = resolvedUrl ?: MusicUrlBuilder.buildSearchUrl(
                provider = provider,
                title = candidate.title,
                artist = candidate.artist,
            )
            val artworkPath = artworkBytes?.let { bytes ->
                runCatching { localMediaStore.importSongArtwork(songId, bytes) }.getOrNull()
            }

            SongReference(
                id = songId,
                entryId = entryId,
                title = candidate.title,
                artist = candidate.artist,
                album = candidate.album,
                provider = provider,
                externalUrl = finalUrl,
                artworkRelativePath = artworkPath,
                durationSeconds = candidate.durationSeconds,
                displayOrder = displayOrder,
                createdAtEpochMs = clock.nowEpochMillis(),
            )
        }
    }

    override suspend fun attachFromDraft(
        entryId: String,
        draft: ResolvedSongDraft,
        displayOrder: Int,
    ): Try<SongReference> = withContext(dispatcherProvider.io) {
        tryCatching(
            errorMapper = { AppError.Storage("No se pudo adjuntar la canción.") },
        ) {
            val songId = idGenerator.newId()
            val artworkPath = draft.artworkUrl
                ?.takeIf { it.isNotBlank() }
                ?.let { url -> artworkFetcher.fetchBytes(url) }
                ?.let { bytes ->
                    runCatching { localMediaStore.importSongArtwork(songId, bytes) }.getOrNull()
                }
            val finalUrl = draft.externalUrl.trim().takeIf {
                it.isNotBlank() && MusicUrlBuilder.isSafeHttpsUrl(it)
            } ?: MusicUrlBuilder.buildSearchUrl(
                provider = draft.provider,
                title = draft.title,
                artist = draft.artist,
            )

            SongReference(
                id = songId,
                entryId = entryId,
                title = draft.title,
                artist = draft.artist,
                album = draft.album,
                provider = draft.provider,
                externalUrl = finalUrl,
                artworkRelativePath = artworkPath,
                durationSeconds = draft.durationSeconds,
                displayOrder = displayOrder,
                createdAtEpochMs = clock.nowEpochMillis(),
            )
        }
    }

    override suspend fun fetchPreviewThumbnailPath(artworkUrl: String): String? =
        withContext(dispatcherProvider.io) {
            artworkFetcher.fetchCachedPreviewPath(artworkUrl)
        }
}
