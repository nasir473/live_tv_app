package com.streamsphere.tv

import androidx.media3.common.MimeTypes
import com.streamsphere.tv.model.Channel
import com.streamsphere.tv.player.PlayerNetwork
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PlayerNetworkTest {

    private fun sampleChannel(
        url: String = "https://cdn.example.com/live/master.m3u8",
        streamType: String = "hls",
        referrer: String = "",
        userAgent: String = "",
    ) = Channel(
        id = 1,
        name = "Test Channel",
        url = url,
        streamType = streamType,
        referrer = referrer,
        userAgent = userAgent,
    )

    @Test
    fun buildStreamUrl_usesDirectWhenProxyDisabled() {
        val ch = sampleChannel()
        assertEquals(
            "https://cdn.example.com/live/master.m3u8",
            PlayerNetwork.buildStreamUrl(ch, useProxy = false, serverUrl = "http://192.168.1.50:8080"),
        )
    }

    @Test
    fun buildStreamUrl_encodesProxyParameters() {
        val ch = sampleChannel(
            url = "https://cdn.example.com/live.m3u8",
            referrer = "https://site.example.com/",
            userAgent = "CustomUA/1.0",
        )
        val proxied = PlayerNetwork.buildStreamUrl(ch, useProxy = true, serverUrl = "http://192.168.1.50:8080/")
        assertTrue(proxied.startsWith("http://192.168.1.50:8080/api/proxy?"))
        assertTrue("url=" in proxied)
        assertTrue("ref=" in proxied)
        assertTrue("ua=" in proxied)
    }

    @Test
    fun buildMediaItem_assignsExpectedMimeTypes() {
        val hlsItem = PlayerNetwork.buildMediaItem(sampleChannel(streamType = "hls"), false, "")
        assertEquals(MimeTypes.APPLICATION_M3U8, hlsItem.localConfiguration?.mimeType)

        val dashItem = PlayerNetwork.buildMediaItem(
            sampleChannel(url = "https://cdn.example.com/manifest.mpd", streamType = "dash"),
            false,
            "",
        )
        assertEquals(MimeTypes.APPLICATION_MPD, dashItem.localConfiguration?.mimeType)

        val extensionlessItem = PlayerNetwork.buildMediaItem(
            sampleChannel(url = "https://jmp2.uk/stvp-123", streamType = "stream"),
            false,
            "",
        )
        assertEquals(MimeTypes.APPLICATION_M3U8, extensionlessItem.localConfiguration?.mimeType)

        val rawTsProgressive = PlayerNetwork.buildMediaItem(
            sampleChannel(url = "http://1.2.3.4:8080/live.ts", streamType = "stream"),
            false,
            "",
        )
        assertNull(rawTsProgressive.localConfiguration?.mimeType)

        val forcedProgressive = PlayerNetwork.buildMediaItem(
            sampleChannel(url = "https://cdn.example.com/live", streamType = "stream"),
            false,
            "",
            forceProgressive = true,
        )
        assertNull(forcedProgressive.localConfiguration?.mimeType)
    }
}
