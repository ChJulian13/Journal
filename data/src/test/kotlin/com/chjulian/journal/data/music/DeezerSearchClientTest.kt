package com.chjulian.journal.data.music

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class DeezerSearchClientTest {

    private val client = DeezerSearchClient(
        json = Json { ignoreUnknownKeys = true },
    )

    @Test
    fun `parseSearchResponse extracts track metadata and drops blank titles`() {
        val raw = """
            {
              "data": [
                {
                  "id": 72800368,
                  "title": "Instant Crush (feat. Julian Casablancas)",
                  "title_short": "Instant Crush",
                  "duration": 337,
                  "link": "https://www.deezer.com/track/72800368",
                  "artist": { "name": "Daft Punk" },
                  "album": {
                    "title": "Random Access Memories",
                    "cover_medium": "https://e-cdns-images.dzcdn.net/images/cover/med.jpg",
                    "cover_big": "https://e-cdns-images.dzcdn.net/images/cover/big.jpg"
                  }
                },
                {
                  "id": 999,
                  "title": "  ",
                  "title_short": "",
                  "artist": { "name": "Nobody" }
                }
              ]
            }
        """.trimIndent()

        val results = client.parseSearchResponse(raw)

        assertEquals(1, results.size)
        val first = results.first()
        assertEquals(72800368L, first.deezerId)
        assertEquals("Instant Crush (feat. Julian Casablancas)", first.title)
        assertEquals("Daft Punk", first.artist)
        assertEquals("Random Access Memories", first.album)
        assertEquals(337, first.durationSeconds)
        assertEquals("https://www.deezer.com/track/72800368", first.deezerLink)
        assertEquals("https://e-cdns-images.dzcdn.net/images/cover/med.jpg", first.thumbnailUrl)
        assertEquals("https://e-cdns-images.dzcdn.net/images/cover/big.jpg", first.coverBigUrl)
    }
}
