package com.chjulian.journal.domain.usecase

import com.chjulian.journal.core.result.Try
import com.chjulian.journal.domain.model.MusicProvider
import com.chjulian.journal.domain.model.ResolvedSongDraft
import com.chjulian.journal.domain.model.SongReference
import com.chjulian.journal.domain.model.SongSearchCandidate
import com.chjulian.journal.domain.repository.MusicRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicUseCasesTest {

    private val repository: MusicRepository = mockk()

    @Test
    fun `searchSongs skips repository when query is shorter than 2 characters`() = runTest {
        val useCase = SearchSongsUseCase(repository)

        val result = useCase("a ")

        assertTrue(result is Try.Success)
        assertEquals(emptyList<SongSearchCandidate>(), (result as Try.Success).value)
        coVerify(exactly = 0) { repository.searchTracks(any()) }
    }

    @Test
    fun `resolveSongLink rejects non-https and unsupported hosts`() = runTest {
        val useCase = ResolveSongLinkUseCase(repository)

        assertTrue(useCase("http://open.spotify.com/track/123") is Try.Failure)
        assertTrue(useCase("https://example.com/song/123") is Try.Failure)
        coVerify(exactly = 0) { repository.resolvePastedLink(any()) }
    }

    @Test
    fun `attachSong enforces max per entry limit of 5`() = runTest {
        val useCase = AttachSongToEntryUseCase(repository)
        val candidate = SongSearchCandidate(
            deezerId = 42L,
            title = "Instant Crush",
            artist = "Daft Punk",
            album = "RAM",
            durationSeconds = 337,
            deezerLink = "https://www.deezer.com/track/42",
            thumbnailUrl = null,
            coverBigUrl = null,
        )

        val result = useCase.fromSearchCandidate(
            entryId = "entry-1",
            candidate = candidate,
            provider = MusicProvider.SPOTIFY,
            currentCount = SongReference.MAX_PER_ENTRY,
        )

        assertTrue(result is Try.Failure)
        coVerify(exactly = 0) { repository.attachFromSearchCandidate(any(), any(), any(), any()) }
    }

    @Test
    fun `attachSong fromDraft trims values and strips unsafe url`() = runTest {
        val useCase = AttachSongToEntryUseCase(repository)
        val expected = SongReference(
            id = "s1",
            entryId = "e1",
            title = "Track",
            artist = "Artist",
            provider = MusicProvider.YOUTUBE_MUSIC,
        )
        coEvery { repository.attachFromDraft(any(), any(), any()) } returns Try.Success(expected)

        val result = useCase.fromDraft(
            entryId = "e1",
            draft = ResolvedSongDraft(
                title = "  Track  ",
                artist = "  Artist ",
                album = "  Album ",
                provider = MusicProvider.YOUTUBE_MUSIC,
                externalUrl = "http://insecure.example.com/x",
            ),
            currentCount = 0,
        )

        assertTrue(result is Try.Success)
        coVerify(exactly = 1) {
            repository.attachFromDraft(
                entryId = "e1",
                draft = ResolvedSongDraft(
                    title = "Track",
                    artist = "Artist",
                    album = "Album",
                    provider = MusicProvider.YOUTUBE_MUSIC,
                    externalUrl = "",
                ),
                displayOrder = 0,
            )
        }
    }
}
