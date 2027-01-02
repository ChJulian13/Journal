package com.chjulian.journal.data.music

import android.content.Context
import com.chjulian.journal.core.coroutines.DispatcherProvider
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.result.tryCatching
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.core.time.IdGenerator
import com.chjulian.journal.data.i18n.LocalizedContextHelper
import com.chjulian.journal.data.media.LocalMediaStore
import com.chjulian.journal.domain.model.MusicProvider
import com.chjulian.journal.domain.model.ResolvedSongDraft
import com.chjulian.journal.domain.model.SongReference
import com.chjulian.journal.domain.model.SongSearchCandidate
import com.chjulian.journal.domain.repository.MusicRepository
import com.chjulian.journal.domain.usecase.MusicUrlBuilder
import com.chjulian.journal.resources.R as StringsR
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MusicRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val deezerSearchClient: DeezerSearchClient,
    private val odesliLinkResolver: OdesliLinkResolver,
    private val oEmbedSongLinkResolver: OEmbedSongLinkResolver,
    private val artworkFetcher: MusicArtworkFetcher,
    private val localMediaStore: LocalMediaStore,
    private val clock: Clock,
    private val idGenerator: IdGenerator,
    private val dispatcherProvider: DispatcherProvider,
) : MusicRepository {

    private fun localized(): Context = LocalizedContextHelper.wrap(context)

    override suspend fun searchTracks(query: String): Try<List<SongSearchCandidate>> =
        withContext(dispatcherProvider.io) {
            tryCatching(
                errorMapper = {
                    AppError.Storage(localized().getString(StringsR.string.data_music_err_search))
                },
            ) {
                deezerSearchClient.searchTracks(query)
            }
        }

    override suspend fun resolvePastedLink(rawUrl: String): Try<ResolvedSongDraft> =
        withContext(dispatcherProvider.io) {
            tryCatching(
                errorMapper = { throwable ->
                    val message = when (throwable) {
                        is SongLinkException -> when (throwable.reason) {
                            SongLinkError.UNSUPPORTED_LINK ->
                                localized().getString(StringsR.string.data_music_err_unsupported_link)
                            SongLinkError.YOUTUBE_VIDEO_NOT_FOUND ->
                                localized().getString(StringsR.string.data_music_err_youtube_id)
                            SongLinkError.REQUEST_FAILED ->
                                localized().getString(
                                    StringsR.string.data_music_err_link_status,
                                    throwable.statusCode ?: 0,
                                )
                        }
                        else -> throwable.message
                            ?: localized().getString(StringsR.string.data_music_err_link_data)
                    }
                    AppError.Validation(message)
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
            errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_music_err_attach)) },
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
            errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_music_err_attach)) },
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
