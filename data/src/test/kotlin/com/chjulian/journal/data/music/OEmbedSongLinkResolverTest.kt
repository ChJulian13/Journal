package com.chjulian.journal.data.music

import com.chjulian.journal.domain.model.MusicProvider
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OEmbedSongLinkResolverTest {

    private val resolver = OEmbedSongLinkResolver(
        json = Json { ignoreUnknownKeys = true },
    )

    @Test
    fun `parseSpotifyOEmbed extracts title and allowlisted artwork`() {
        val raw = """
            {
              "title": "Instant Crush",
              "thumbnail_url": "https://i.scdn.co/image/ab67616d0000b273abc"
            }
        """.trimIndent()

        val draft = resolver.parseSpotifyOEmbed(raw, "https://open.spotify.com/track/abc")

        assertEquals("Instant Crush", draft.title)
        assertEquals(MusicProvider.SPOTIFY, draft.provider)
        assertEquals("https://open.spotify.com/track/abc", draft.externalUrl)
        assertEquals("https://i.scdn.co/image/ab67616d0000b273abc", draft.artworkUrl)
    }

    @Test
    fun `parseYouTubeOEmbed strips Topic suffix and rejects disallowed artwork host`() {
        val raw = """
            {
              "title": "Instant Crush",
              "author_name": "Daft Punk - Topic",
              "thumbnail_url": "https://evil.example.com/thumb.jpg"
            }
        """.trimIndent()

        val draft = resolver.parseYouTubeOEmbed(raw, "https://music.youtube.com/watch?v=a5uQMwRMHcs")

        assertEquals("Instant Crush", draft.title)
        assertEquals("Daft Punk", draft.artist)
        assertEquals(MusicProvider.YOUTUBE_MUSIC, draft.provider)
        assertNull(draft.artworkUrl)
    }

    @Test
    fun `parseSpotifyArtistFromHtml extracts artist from og description`() {
        val html = """
            <html><head>
              <meta property="og:description" content="Listen to Instant Crush on Spotify. Daft Punk · Song · 2013" />
            </head></html>
        """.trimIndent()

        assertEquals("Daft Punk", resolver.parseSpotifyArtistFromHtml(html))
    }
}
