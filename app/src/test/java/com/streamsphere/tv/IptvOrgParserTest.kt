package com.streamsphere.tv

import com.streamsphere.tv.data.IptvOrgParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IptvOrgParserTest {

    @Test
    fun parseExtinf_handlesCommasInsideQuotedUserAgent() {
        val line = """#EXTINF:-1 tvg-id="Demo.in@HD" tvg-logo="https://example.com/logo.png" http-user-agent="Mozilla/5.0 (KHTML, like Gecko) Chrome/131.0" group-title="Music",9XM (1080p) [Not 24/7]"""
        val (attrs, title) = IptvOrgParser.parseExtinf(line)

        assertEquals("Demo.in@HD", attrs["tvg-id"])
        assertEquals("https://example.com/logo.png", attrs["tvg-logo"])
        assertEquals("Mozilla/5.0 (KHTML, like Gecko) Chrome/131.0", attrs["http-user-agent"])
        assertEquals("9XM (1080p) [Not 24/7]", title)
    }

    @Test
    fun buildCatalog_enrichesMetadataAndCollections() {
        val m3u = """
            #EXTM3U
            #EXTINF:-1 tvg-id="DemoMusic.in@HD" tvg-logo="https://img/9xm.png",9XM (1080p)
            #EXTVLCOPT:http-referrer=https://9xm.in/
            https://stream.example.com/9xm/master.m3u8
            #EXTINF:-1 tvg-id="DemoSports.us@SD",ESPN Live (720p) [Geo-blocked]
            https://stream.example.com/espn/live
        """.trimIndent()

        val channelsJson = """
            [
              {"id":"DemoMusic.in","name":"9XM","country":"IN","categories":["music"],"network":"9X Media"},
              {"id":"DemoSports.us","name":"ESPN","country":"US","categories":["sports"],"network":"Disney"}
            ]
        """.trimIndent()

        val feedsJson = """
            [
              {"channel":"DemoMusic.in","id":"HD","languages":["hin"]},
              {"channel":"DemoSports.us","id":"SD","languages":["eng"]}
            ]
        """.trimIndent()

        val countriesJson = """
            [
              {"code":"IN","name":"India","flag":"🇮🇳"},
              {"code":"US","name":"United States","flag":"🇺🇸"}
            ]
        """.trimIndent()

        val languagesJson = """
            [
              {"code":"hin","name":"Hindi"},
              {"code":"eng","name":"English"}
            ]
        """.trimIndent()

        val categoriesJson = """
            [
              {"id":"music","name":"Music"},
              {"id":"sports","name":"Sports"}
            ]
        """.trimIndent()

        val regionsJson = """
            [
              {"code":"SAS","countries":["IN"]},
              {"code":"NORAM","countries":["US"]}
            ]
        """.trimIndent()

        val catalog = IptvOrgParser.buildCatalog(
            indexM3u = m3u,
            channelsJson = channelsJson,
            feedsJson = feedsJson,
            countriesJson = countriesJson,
            languagesJson = languagesJson,
            categoriesJson = categoriesJson,
            regionsJson = regionsJson,
        )

        assertEquals(2, catalog.meta.totalChannels)

        val ch1 = catalog.channels[0]
        assertEquals("9XM (1080p)", ch1.name)
        assertEquals(1080, ch1.resNum)
        assertEquals("hls", ch1.streamType)
        assertEquals("https://9xm.in/", ch1.referrer)
        assertFalse(ch1.geoBlocked)
        assertTrue("indian-music" in ch1.collections)
        assertTrue("hindi" in ch1.collections)
        assertEquals(listOf("South Asia"), ch1.regions)

        val ch2 = catalog.channels[1]
        assertEquals("ESPN Live (720p)", ch2.name)
        assertEquals(720, ch2.resNum)
        assertTrue(ch2.geoBlocked)
        assertTrue("sports" in ch2.collections)
        assertTrue("english" in ch2.collections)
    }
}
