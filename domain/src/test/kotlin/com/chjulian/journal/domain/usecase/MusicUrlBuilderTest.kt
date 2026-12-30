package com.chjulian.journal.domain.usecase

import com.chjulian.journal.domain.model.MusicProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicUrlBuilderTest {

    @Test
    fun `buildSearchUrl formats spotify and youtube music urls`() {
        assertEquals(
            "https://open.spotify.com/search/Daft%20Punk%20Instant%20Crush",
            MusicUrlBuilder.buildSearchUrl(
                provider = MusicProvider.SPOTIFY,
                title = "Instant Crush",
                artist = "Daft Punk",
            ),
        )
        assertEquals(
            "https://music.youtube.com/search?q=Daft%20Punk%20Instant%20Crush",
            MusicUrlBuilder.buildSearchUrl(
                provider = MusicProvider.YOUTUBE_MUSIC,
                title = "Instant Crush",
                artist = "Daft Punk",
            ),
        )
    }

    @Test
    fun `detectProviderFromUrl recognizes spotify and youtube hosts and rejects others`() {
        assertEquals(
            MusicProvider.SPOTIFY,
            MusicUrlBuilder.detectProviderFromUrl("https://open.spotify.com/track/4cOdK2wGLETKBW3PvgPWqT"),
        )
        assertEquals(
            MusicProvider.YOUTUBE_MUSIC,
            MusicUrlBuilder.detectProviderFromUrl("https://music.youtube.com/watch?v=dQw4w9WgXcQ"),
        )
        assertEquals(
            MusicProvider.YOUTUBE_MUSIC,
            MusicUrlBuilder.detectProviderFromUrl("https://youtu.be/dQw4w9WgXcQ"),
        )
        assertNull(MusicUrlBuilder.detectProviderFromUrl("http://open.spotify.com/track/abc"))
        assertNull(MusicUrlBuilder.detectProviderFromUrl("https://evil.example.com/track/abc"))
    }

    @Test
    fun `normalizeYouTubeWatchUrl extracts video id from watch, short, and embed urls`() {
        assertEquals(
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            MusicUrlBuilder.normalizeYouTubeWatchUrl("https://music.youtube.com/watch?v=dQw4w9WgXcQ&si=123"),
        )
        assertEquals(
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            MusicUrlBuilder.normalizeYouTubeWatchUrl("https://youtu.be/dQw4w9WgXcQ?t=10"),
        )
        assertEquals(
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            MusicUrlBuilder.normalizeYouTubeWatchUrl("https://www.youtube.com/embed/dQw4w9WgXcQ"),
        )
        assertNull(MusicUrlBuilder.normalizeYouTubeWatchUrl("https://open.spotify.com/track/123"))
    }

    @Test
    fun `isAllowedArtworkHost only allows curated https hosts`() {
        assertTrue(MusicUrlBuilder.isAllowedArtworkHost("https://e-cdns-images.dzcdn.net/images/cover/abc.jpg"))
        assertTrue(MusicUrlBuilder.isAllowedArtworkHost("https://cdn-images.dzcdn.net/images/cover/abc.jpg"))
        assertTrue(MusicUrlBuilder.isAllowedArtworkHost("https://i.scdn.co/image/ab67616d0000b273"))
        assertTrue(MusicUrlBuilder.isAllowedArtworkHost("https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg"))
        assertTrue(MusicUrlBuilder.isAllowedArtworkHost("https://lh3.googleusercontent.com/abc"))
        assertFalse(MusicUrlBuilder.isAllowedArtworkHost("http://i.scdn.co/image/abc"))
        assertFalse(MusicUrlBuilder.isAllowedArtworkHost("https://169.254.169.254/latest/meta-data"))
    }
}
