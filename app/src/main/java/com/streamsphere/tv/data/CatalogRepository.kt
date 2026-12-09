package com.streamsphere.tv.data

import android.content.Context
import com.streamsphere.tv.model.Catalog
import com.streamsphere.tv.model.Channel
import com.streamsphere.tv.player.PlayerNetwork
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

data class ProbeResult(
    val channelId: Int,
    val status: String,
    val reason: String,
    val detectedType: String? = null,
)

class CatalogRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val cachedFile: File
        get() = File(context.filesDir, "catalog.json.gz")

    private val httpClient = PlayerNetwork.baseOkHttpClient.newBuilder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private val probeClient = PlayerNetwork.baseOkHttpClient.newBuilder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    @OptIn(ExperimentalSerializationApi::class)
    suspend fun loadCatalog(): Catalog = withContext(Dispatchers.IO) {
        val file = cachedFile
        if (file.exists() && file.length() > 0L) {
            runCatching {
                GZIPInputStream(FileInputStream(file).buffered()).use { gz ->
                    json.decodeFromStream<Catalog>(gz)
                }
            }.getOrNull()?.let { return@withContext it }
        }

        context.assets.open("catalog.json").buffered().use { input ->
            json.decodeFromStream<Catalog>(input)
        }
    }

    suspend fun saveCatalog(catalog: Catalog) = withContext(Dispatchers.IO) {
        val tmp = File(context.filesDir, "catalog.json.gz.tmp")
        GZIPOutputStream(FileOutputStream(tmp).buffered()).bufferedWriter().use { writer ->
            writer.write(json.encodeToString(catalog))
        }
        if (cachedFile.exists()) cachedFile.delete()
        tmp.renameTo(cachedFile)
    }

    suspend fun resetToBundled(): Catalog = withContext(Dispatchers.IO) {
        if (cachedFile.exists()) cachedFile.delete()
        loadCatalog()
    }

    suspend fun syncFromIptvOrg(
        existingCatalog: Catalog?,
        onProgress: (String) -> Unit,
    ): Catalog = withContext(Dispatchers.IO) {
        val sources = IptvOrgParser.SOURCES
        val downloaded = HashMap<String, String>(sources.size)
        var step = 0
        for ((filename, url) in sources) {
            step++
            onProgress("Downloading $filename ($step/${sources.size})…")
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "StreamSphere-IPTV-AndroidTV/1.0")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("Failed downloading $filename (HTTP ${resp.code})")
                }
                downloaded[filename] = resp.body?.string() ?: error("Empty response for $filename")
            }
        }

        onProgress("Parsing playlist & enriching metadata…")
        val prevStatusByUrl = existingCatalog?.channels
            ?.filter { it.status == "active" || it.status == "offline" }
            ?.associate { it.url to (it.status to it.statusReason) }
            .orEmpty()

        val catalog = IptvOrgParser.buildCatalog(
            indexM3u = downloaded["index.m3u"]!!,
            channelsJson = downloaded["channels.json"]!!,
            feedsJson = downloaded["feeds.json"]!!,
            countriesJson = downloaded["countries.json"]!!,
            languagesJson = downloaded["languages.json"]!!,
            categoriesJson = downloaded["categories.json"]!!,
            regionsJson = downloaded["regions.json"]!!,
            previousStatusByUrl = prevStatusByUrl,
        )

        onProgress("Saving ${catalog.meta.totalChannels} channels locally…")
        saveCatalog(catalog)
        catalog
    }

    suspend fun syncFromServer(
        serverUrl: String,
        onProgress: (String) -> Unit,
    ): Catalog = withContext(Dispatchers.IO) {
        val base = serverUrl.trim().trimEnd('/')
        require(base.startsWith("http://") || base.startsWith("https://")) {
            "Server URL must start with http:// or https://"
        }

        onProgress("Fetching catalog from $base…")
        val req = Request.Builder()
            .url("$base/api/catalog")
            .header("User-Agent", "StreamSphere-IPTV-AndroidTV/1.0")
            .build()

        val bodyText = httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                error("Server returned HTTP ${resp.code}")
            }
            resp.body?.string() ?: error("Empty catalog response")
        }

        onProgress("Parsing server catalog…")
        val catalog = json.decodeFromString<Catalog>(bodyText)
        saveCatalog(catalog)
        catalog
    }

    suspend fun probeChannels(
        channels: List<Channel>,
        maxConcurrency: Int = 16,
        onProgress: (done: Int, total: Int) -> Unit,
    ): Map<Int, ProbeResult> = withContext(Dispatchers.IO) {
        val semaphore = Semaphore(maxConcurrency)
        val doneCount = AtomicInteger(0)
        val total = channels.size

        coroutineScope {
            channels.map { ch ->
                async {
                    semaphore.withPermit {
                        val res = probeOne(ch)
                        val done = doneCount.incrementAndGet()
                        if (done % 5 == 0 || done == total) {
                            onProgress(done, total)
                        }
                        res
                    }
                }
            }.awaitAll().associateBy { it.channelId }
        }
    }

    private fun probeOne(ch: Channel): ProbeResult {
        val url = ch.url
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            return ProbeResult(ch.id, "offline", "Unsupported protocol")
        }

        val reqBuilder = Request.Builder()
            .url(url)
            .header("User-Agent", ch.userAgent.ifBlank { PlayerNetwork.DEFAULT_UA })
            .header("Accept", "*/*")
            .header("Range", "bytes=0-2047")

        if (ch.referrer.isNotBlank()) {
            reqBuilder.header("Referer", ch.referrer)
        }

        return try {
            probeClient.newCall(reqBuilder.build()).execute().use { resp ->
                val code = resp.code
                val ctype = (resp.header("Content-Type") ?: "").lowercase()
                val source = resp.body?.source()
                val buf = ByteArray(2048)
                val read = source?.read(buf, 0, buf.size) ?: 0
                val sample = if (read > 0) String(buf, 0, read, Charsets.UTF_8).trimStart() else ""

                when {
                    "#EXTM3U" in sample || "#EXT-X-" in sample ->
                        ProbeResult(ch.id, "active", "Live", "hls")
                    "<MPD" in sample || "dash+xml" in ctype ->
                        ProbeResult(ch.id, "active", "Live", "dash")
                    "text/html" in ctype || sample.lowercase().startsWith("<!doctype") || sample.lowercase().startsWith("<html") ->
                        ProbeResult(ch.id, "offline", "Invalid stream (HTML)")
                    listOf("mpegurl", "video/", "audio/", "octet-stream", "mp2t", "mp4").any { it in ctype } ->
                        ProbeResult(ch.id, "active", "Live")
                    code in 200..299 && read > 0 ->
                        ProbeResult(ch.id, "active", "Live")
                    else ->
                        ProbeResult(ch.id, "offline", "HTTP $code")
                }
            }
        } catch (e: Exception) {
            val reason = if (ch.geoBlocked) "Geo-blocked" else (e.javaClass.simpleName.ifBlank { "Error" })
            ProbeResult(ch.id, "offline", reason)
        }
    }
}
