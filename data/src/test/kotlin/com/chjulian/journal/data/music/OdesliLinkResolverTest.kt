package com.chjulian.journal.data.music

import com.chjulian.journal.domain.model.MusicProvider
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OdesliLinkResolverTest {

    private val resolver = OdesliLinkResolver(
        json = Json { ignoreUnknownKeys = true },
    )

    @Test
    fun `parsePlatformUrl returns exact spotify and youtube music links`() {
        val raw = """
            {
              "linksByPlatform": {
                "spotify": { "url": "https://open.spotify.com/track/2cGxRwrMyEAp8dEbuZaVv6" },
                "youtubeMusic": { "url": "https://music.youtube.com/watch?v=a5uQMwRMHcs" }
              }
            }
        """.trimIndent()

        assertEquals(
            "https://open.spotify.com/track/2cGxRwrMyEAp8dEbuZaVv6",
            resolver.parsePlatformUrl(raw, MusicProvider.SPOTIFY),
        )
        assertEquals(
            "https://music.youtube.com/watch?v=a5uQMwRMHcs",
            resolver.parsePlatformUrl(raw, MusicProvider.YOUTUBE_MUSIC),
        )
    }

    @Test
    fun `parsePlatformUrl returns null for missing platform, unsafe url, or malformed json`() {
        assertNull(
            resolver.parsePlatformUrl(
                """{"linksByPlatform":{"spotify":{"url":"http://insecure.example.com"}}}""",
                MusicProvider.SPOTIFY,
            ),
        )
        assertNull(
            resolver.parsePlatformUrl(
                """{"linksByPlatform":{}}""",
                MusicProvider.YOUTUBE_MUSIC,
            ),
        )
        assertNull(resolver.parsePlatformUrl("not-json", MusicProvider.SPOTIFY))
    }
}
