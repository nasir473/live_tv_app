package com.streamsphere.tv.player

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import com.streamsphere.tv.model.Channel
import okhttp3.OkHttpClient
import java.net.URLEncoder
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

object PlayerNetwork {

    const val DEFAULT_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private val trustAllManager = object : X509TrustManager {
        override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
        override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
        override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
    }

    val baseOkHttpClient: OkHttpClient by lazy {
        val sslContext = SSLContext.getInstance("TLS").apply {
            init(null, arrayOf<TrustManager>(trustAllManager), SecureRandom())
        }
        OkHttpClient.Builder()
            .sslSocketFactory(sslContext.socketFactory, trustAllManager)
            .hostnameVerifier { _, _ -> true }
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    @OptIn(UnstableApi::class)
    fun createDataSourceFactory(channel: Channel): DataSource.Factory {
        val ua = channel.userAgent.ifBlank { DEFAULT_UA }
        val headers = HashMap<String, String>()
        headers["Accept"] = "*/*"
        if (channel.referrer.isNotBlank()) {
            headers["Referer"] = channel.referrer
            runCatching {
                val uri = Uri.parse(channel.referrer)
                if (!uri.scheme.isNullOrBlank() && !uri.authority.isNullOrBlank()) {
                    headers["Origin"] = "${uri.scheme}://${uri.authority}"
                }
            }
        }
        return OkHttpDataSource.Factory(baseOkHttpClient)
            .setUserAgent(ua)
            .setDefaultRequestProperties(headers)
    }

    fun buildStreamUrl(channel: Channel, useProxy: Boolean, serverUrl: String): String {
        val base = serverUrl.trim().trimEnd('/')
        if (!useProxy || base.isBlank()) return channel.url
        val encUrl = URLEncoder.encode(channel.url, "UTF-8")
        val sb = StringBuilder("$base/api/proxy?url=$encUrl")
        if (channel.referrer.isNotBlank()) {
            sb.append("&ref=").append(URLEncoder.encode(channel.referrer, "UTF-8"))
        }
        if (channel.userAgent.isNotBlank()) {
            sb.append("&ua=").append(URLEncoder.encode(channel.userAgent, "UTF-8"))
        }
        return sb.toString()
    }

    fun buildMediaItem(
        channel: Channel,
        useProxy: Boolean,
        serverUrl: String,
        forceHls: Boolean = false,
        forceProgressive: Boolean = false,
    ): MediaItem {
        val finalUrl = buildStreamUrl(channel, useProxy, serverUrl)
        val cleanPath = channel.url.substringBefore("?").lowercase()
        val isRawBinary = cleanPath.endsWith(".ts") ||
            cleanPath.endsWith(".mp4") ||
            cleanPath.endsWith(".flv") ||
            cleanPath.endsWith(".aac") ||
            cleanPath.endsWith(".mp3")

        val mimeType = when {
            forceProgressive -> null
            forceHls -> MimeTypes.APPLICATION_M3U8
            channel.streamType == "dash" || cleanPath.endsWith(".mpd") -> MimeTypes.APPLICATION_MPD
            channel.streamType == "hls" || cleanPath.endsWith(".m3u8") || cleanPath.endsWith(".m3u8s") ->
                MimeTypes.APPLICATION_M3U8
            !isRawBinary -> MimeTypes.APPLICATION_M3U8
            else -> null
        }

        val builder = MediaItem.Builder().setUri(finalUrl)
        if (mimeType != null) {
            builder.setMimeType(mimeType)
        }
        return builder.build()
    }
}
