package com.edureminder.skytube.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IptvPlaylistTest {
    @Test
    fun parsesMetadataAndSkipsDuplicateUrls() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1 tvg-id="news.bd" tvg-logo="https://example.com/news.png" group-title="Bangla",News BD
            https://stream.example.com/news.m3u8
            #EXTINF:-1 group-title="Sports",Sports HD
            https://stream.example.com/sports.m3u8
            #EXTINF:-1 group-title="Sports",Sports duplicate
            https://stream.example.com/sports.m3u8
        """.trimIndent()

        val channels = IptvPlaylistParser.parse(playlist)

        assertEquals(2, channels.size)
        assertEquals("News BD", channels[0].name)
        assertEquals("Bangla", channels[0].group)
        assertEquals("news.bd", channels[0].tvgId)
        assertEquals("https://example.com/news.png", channels[0].logo)
        assertEquals("Sports", channels[1].group)
    }

    @Test
    fun parsesBareStreamUrlWithFallbackName() {
        val channels = IptvPlaylistParser.parse("https://stream.example.com/channel.m3u8")
        assertEquals(1, channels.size)
        assertEquals("Live channel", channels.single().name)
        assertEquals("Other", channels.single().group)
        assertNull(channels.single().logo)
    }
}
