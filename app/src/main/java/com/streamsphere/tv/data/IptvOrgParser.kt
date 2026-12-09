package com.streamsphere.tv.data

import com.streamsphere.tv.model.Catalog
import com.streamsphere.tv.model.CatalogMeta
import com.streamsphere.tv.model.Channel
import com.streamsphere.tv.model.CollectionDef
import com.streamsphere.tv.model.CountryFacet
import com.streamsphere.tv.model.FacetItem
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

object IptvOrgParser {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val PRIMARY_REGIONS = listOf(
        "SAS" to "South Asia",
        "EAS" to "East Asia",
        "SEA" to "Southeast Asia",
        "MENA" to "Middle East & North Africa",
        "EUR" to "Europe",
        "NORAM" to "North America",
        "LAC" to "Latin America & Caribbean",
        "AFR" to "Africa",
        "OCE" to "Oceania",
    )

    private val INDIAN_REGIONAL_LANGS = setOf(
        "tam", "tel", "mal", "kan", "ben", "pan", "mar", "guj",
        "asm", "bho", "ori", "ory", "urd", "nep", "kok", "kas",
        "snd", "san", "mni", "lus", "sat", "hne", "aho", "mai",
    )

    private val INDIAN_MUSIC_LANGS = setOf(
        "hin", "tam", "tel", "mal", "kan", "pan", "ben", "mar",
        "guj", "bho", "asm", "ori", "ory", "urd",
    )

    private val LANG_ALIASES = mapOf(
        "Oriya (macrolanguage)" to "Odia",
        "Konkani (macrolanguage)" to "Konkani",
        "Panjabi" to "Punjabi",
        "Nepali (macrolanguage)" to "Nepali",
        "Swahili (macrolanguage)" to "Swahili",
        "Malay (macrolanguage)" to "Malay",
        "Persian" to "Persian (Farsi)",
    )

    private val EXTINF_RE = Regex("""^#EXTINF:([^\s,]+)\s*(.*)$""")
    private val ATTR_RE = Regex("""([a-zA-Z0-9_-]+)="([^"]*)"""")
    private val RES_RE = Regex("""\((\d{3,4}[pi])\)""")
    private val TAG_RE = Regex("""\s*\[(Geo-blocked|Not 24/7)]""")
    private val NON_DIGIT_RE = Regex("""\D""")

    @Serializable
    private data class ApiChannel(
        val id: String,
        val name: String = "",
        val country: String = "",
        val categories: List<String> = emptyList(),
        val network: String? = null,
    )

    @Serializable
    private data class ApiFeed(
        val channel: String,
        val id: String,
        val languages: List<String> = emptyList(),
    )

    @Serializable
    private data class ApiCountry(
        val code: String,
        val name: String = "",
        val flag: String = "",
    )

    @Serializable
    private data class ApiLanguage(
        val code: String,
        val name: String = "",
    )

    @Serializable
    private data class ApiCategory(
        val id: String,
        val name: String = "",
    )

    @Serializable
    private data class ApiRegion(
        val code: String,
        val countries: List<String> = emptyList(),
    )

    fun parseExtinf(line: String): Pair<Map<String, String>, String> {
        val m = EXTINF_RE.matchEntire(line) ?: return emptyMap<String, String>() to line.trim()
        val rest = m.groupValues[2]
        var inQuotes = false
        var splitIdx = -1
        for (idx in rest.indices) {
            val ch = rest[idx]
            if (ch == '"') {
                inQuotes = !inQuotes
            } else if (ch == ',' && !inQuotes) {
                splitIdx = idx
                break
            }
        }
        val attrsStr: String
        val title: String
        if (splitIdx == -1) {
            attrsStr = ""
            title = rest.trim()
        } else {
            attrsStr = rest.substring(0, splitIdx)
            title = rest.substring(splitIdx + 1).trim()
        }
        val attrs = HashMap<String, String>()
        for (match in ATTR_RE.findAll(attrsStr)) {
            attrs[match.groupValues[1]] = match.groupValues[2]
        }
        return attrs to title
    }

    private data class CleanDisplay(
        val name: String,
        val resolution: String,
        val resNum: Int,
        val geoBlocked: Boolean,
        val not247: Boolean,
    )

    private fun cleanChannelDisplay(rawTitle: String): CleanDisplay {
        val geoBlocked = rawTitle.contains("[Geo-blocked]")
        val not247 = rawTitle.contains("[Not 24/7]")
        val resMatch = RES_RE.find(rawTitle)
        val resolution = resMatch?.groupValues?.get(1) ?: ""
        val resNum = if (resolution.isNotEmpty()) {
            NON_DIGIT_RE.replace(resolution, "").toIntOrNull() ?: 0
        } else {
            0
        }
        val clean = TAG_RE.replace(rawTitle, "").trim()
        return CleanDisplay(clean, resolution, resNum, geoBlocked, not247)
    }

    private fun computeCollections(
        name: String,
        network: String,
        country: String,
        cats: Set<String>,
        langs: Set<String>,
    ): List<String> {
        val cols = ArrayList<String>(4)
        val nameL = name.lowercase()
        val netL = network.lowercase()

        val isIndianMusic = (country == "IN" && "music" in cats) ||
            ("music" in cats && langs.any { it in INDIAN_MUSIC_LANGS }) ||
            (country == "IN" && INDIAN_MUSIC_KEYWORDS.any { it in nameL })
        if (isIndianMusic) cols.add("indian-music")

        val isBollywood = "bollywood" in nameL ||
            "bollywood" in netL ||
            ("movies" in cats && "hin" in langs) ||
            (country == "IN" &&
                ("movies" in cats || BOLLYWOOD_KEYWORDS.any { it in nameL }) &&
                (langs.any { it in BOLLYWOOD_LANGS } || langs.isEmpty()))
        if (isBollywood) cols.add("bollywood")

        val isHollywood = "hollywood" in nameL ||
            ("movies" in cats && "eng" in langs && country != "IN") ||
            ("movies" in cats && country in HOLLYWOOD_COUNTRIES)
        if (isHollywood) cols.add("hollywood")

        if ("hin" in langs || (country == "IN" && "hindi" in nameL)) cols.add("hindi")
        if ("tel" in langs || (country == "IN" && "telugu" in nameL)) cols.add("telugu")
        if ("tam" in langs || (country == "IN" && "tamil" in nameL)) cols.add("tamil")

        if ((country == "IN" && langs.any { it in INDIAN_REGIONAL_LANGS }) ||
            langs.any { it in INDIAN_REGIONAL_LANGS && it != "urd" && it != "nep" }
        ) {
            cols.add("indian-regional")
        }

        if ("eng" in langs) cols.add("english")
        if (country == "IN" && ("news" in cats || "business" in cats)) cols.add("indian-news")
        if (country == "IN" && INDIAN_ENTERTAINMENT_CATS.any { it in cats }) cols.add("indian-entertainment")

        if ("sports" in cats) cols.add("sports")
        if ("news" in cats) cols.add("global-news")
        if ("music" in cats) cols.add("global-music")
        if (MOVIES_SERIES_CATS.any { it in cats }) cols.add("movies-series")
        if (KIDS_CATS.any { it in cats }) cols.add("kids")
        if (DOC_CATS.any { it in cats }) cols.add("documentary")

        return cols
    }

    fun buildCatalog(
        indexM3u: String,
        channelsJson: String,
        feedsJson: String,
        countriesJson: String,
        languagesJson: String,
        categoriesJson: String,
        regionsJson: String,
        previousStatusByUrl: Map<String, Pair<String, String>> = emptyMap(),
    ): Catalog {
        val channelsMap = json.decodeFromString<List<ApiChannel>>(channelsJson).associateBy { it.id }
        val feedsMap = json.decodeFromString<List<ApiFeed>>(feedsJson).associateBy { it.channel to it.id }
        val countriesMap = json.decodeFromString<List<ApiCountry>>(countriesJson).associateBy { it.code }
        val languagesMap = json.decodeFromString<List<ApiLanguage>>(languagesJson).associate { l ->
            l.code to (LANG_ALIASES[l.name] ?: l.name)
        }
        val categoriesMap = json.decodeFromString<List<ApiCategory>>(categoriesJson).associate { it.id to it.name }
        val regionsByCode = json.decodeFromString<List<ApiRegion>>(regionsJson).associateBy { it.code }

        val countryToRegions = HashMap<String, MutableList<String>>()
        for ((regCode, regLabel) in PRIMARY_REGIONS) {
            val reg = regionsByCode[regCode] ?: continue
            for (cCode in reg.countries) {
                countryToRegions.getOrPut(cCode) { ArrayList() }.add(regLabel)
            }
        }

        val lines = indexM3u.lineSequence().toList()
        val items = ArrayList<Channel>(12000)
        var i = 0
        var idxCounter = 1

        while (i < lines.size) {
            val line = lines[i]
            if (line.startsWith("#EXTINF:")) {
                val (attrs, rawTitle) = parseExtinf(line)
                var referrer = attrs["http-referrer"].orEmpty()
                var userAgent = attrs["http-user-agent"].orEmpty()
                var streamUrl = ""
                var j = i + 1
                while (j < lines.size) {
                    val nxt = lines[j].trim()
                    when {
                        nxt.startsWith("#EXTVLCOPT:http-referrer=") -> {
                            if (referrer.isEmpty()) referrer = nxt.substringAfter("=").trim()
                        }
                        nxt.startsWith("#EXTVLCOPT:http-user-agent=") -> {
                            if (userAgent.isEmpty()) userAgent = nxt.substringAfter("=").trim()
                        }
                        nxt.startsWith("#EXTINF:") -> break
                        nxt.isNotEmpty() && !nxt.startsWith("#") -> {
                            streamUrl = nxt
                            break
                        }
                    }
                    j++
                }

                if (streamUrl.isNotEmpty()) {
                    val tvgId = attrs["tvg-id"].orEmpty()
                    val (cid, fid) = if ("@" in tvgId) {
                        tvgId.substringBefore("@") to tvgId.substringAfter("@")
                    } else {
                        tvgId to ""
                    }
                    val ch = channelsMap[cid]
                    val fd = feedsMap[cid to fid]

                    val countryCode = ch?.country.orEmpty()
                    val countryInfo = countriesMap[countryCode]
                    var rawCats = ch?.categories.orEmpty()
                    if (rawCats.isEmpty()) {
                        val grp = attrs["group-title"].orEmpty()
                        if (grp.isNotEmpty()) {
                            rawCats = grp.split(";").mapNotNull {
                                val t = it.trim().lowercase()
                                t.ifEmpty { null }
                            }
                        }
                    }
                    val catNames = rawCats.map { categoriesMap[it] ?: it.replaceFirstChar { c -> c.uppercase() } }
                        .ifEmpty { listOf("General") }

                    val langCodes = fd?.languages.orEmpty()
                    val langNames = langCodes
                        .filter { it != "und" }
                        .map { languagesMap[it] ?: it.uppercase() }
                        .ifEmpty { listOf("Other") }

                    val clean = cleanChannelDisplay(rawTitle)
                    val pathPart = streamUrl.substringBefore("?").substringAfterLast("/")
                    val ext = if ("." in pathPart) pathPart.substringAfterLast(".").lowercase() else ""
                    val streamType = when (ext) {
                        "mpd" -> "dash"
                        "m3u8", "m3u8s" -> "hls"
                        else -> "stream"
                    }

                    val channelName = clean.name.ifEmpty { ch?.name?.ifEmpty { "Unknown Channel" } ?: "Unknown Channel" }
                    val networkName = ch?.network.orEmpty()
                    val collections = computeCollections(
                        name = channelName,
                        network = networkName,
                        country = countryCode,
                        cats = rawCats.toSet(),
                        langs = langCodes.toSet(),
                    )

                    val prevStatus = previousStatusByUrl[streamUrl]
                    val item = Channel(
                        id = idxCounter++,
                        tvgId = tvgId,
                        name = channelName,
                        logo = attrs["tvg-logo"].orEmpty(),
                        url = streamUrl,
                        streamType = streamType,
                        country = countryCode,
                        countryName = countryInfo?.name?.ifEmpty { countryCode } ?: countryCode.ifEmpty { "International" },
                        flag = countryInfo?.flag?.ifEmpty { "🌐" } ?: "🌐",
                        regions = countryToRegions[countryCode] ?: listOf("Other"),
                        categories = rawCats,
                        categoryNames = catNames,
                        langCodes = langCodes,
                        languages = langNames,
                        network = networkName,
                        resolution = clean.resolution,
                        resNum = clean.resNum,
                        geoBlocked = clean.geoBlocked,
                        not247 = clean.not247,
                        referrer = referrer,
                        userAgent = userAgent,
                        collections = collections,
                        status = prevStatus?.first ?: "unknown",
                        statusReason = prevStatus?.second ?: "",
                    )
                    items.add(item)
                }
                i = if (streamUrl.isNotEmpty()) j + 1 else i + 1
            } else {
                i++
            }
        }

        val colDefs = listOf(
            CollectionDef("indian-music", "Indian Music", "🎵", "featured"),
            CollectionDef("bollywood", "Bollywood", "🎬", "featured"),
            CollectionDef("hollywood", "Hollywood", "🎥", "featured"),
            CollectionDef("hindi", "Hindi", "🇮🇳", "indian"),
            CollectionDef("telugu", "Telugu", "🗣️", "indian"),
            CollectionDef("tamil", "Tamil", "🗣️", "indian"),
            CollectionDef("indian-regional", "Indian Regional", "🌏", "indian"),
            CollectionDef("indian-news", "Indian News", "📰", "indian"),
            CollectionDef("indian-entertainment", "Indian Entertainment", "📺", "indian"),
            CollectionDef("english", "English", "🇬🇧", "global"),
            CollectionDef("movies-series", "Movies & Series", "🍿", "global"),
            CollectionDef("sports", "Live Sports", "⚽", "global"),
            CollectionDef("global-news", "Global News", "🌍", "global"),
            CollectionDef("global-music", "Global Music", "🎧", "global"),
            CollectionDef("kids", "Kids & Family", "🧸", "global"),
            CollectionDef("documentary", "Docs & Science", "🔭", "global"),
        )

        val colCounts = HashMap<String, Int>()
        val langCounts = HashMap<String, Int>()
        val countryCounts = HashMap<String, CountryFacet>()
        val regionCounts = HashMap<String, Int>()
        val catCounts = HashMap<String, Int>()

        for (it in items) {
            for (c in it.collections) colCounts[c] = (colCounts[c] ?: 0) + 1
            for (l in it.languages) langCounts[l] = (langCounts[l] ?: 0) + 1
            val existingCountry = countryCounts[it.countryName]
            if (existingCountry == null) {
                countryCounts[it.countryName] = CountryFacet(
                    name = it.countryName,
                    code = it.country,
                    flag = it.flag,
                    count = 1,
                )
            } else {
                countryCounts[it.countryName] = existingCountry.copy(count = existingCountry.count + 1)
            }
            for (r in it.regions) regionCounts[r] = (regionCounts[r] ?: 0) + 1
            for (cat in it.categoryNames) catCounts[cat] = (catCounts[cat] ?: 0) + 1
        }

        val finalCols = colDefs.map { it.copy(count = colCounts[it.id] ?: 0) }
        val activeCount = items.count { it.status == "active" }.takeIf { it > 0 }
        val offlineCount = items.count { it.status == "offline" }.takeIf { activeCount != null }

        return Catalog(
            meta = CatalogMeta(
                totalChannels = items.size,
                sourceUrl = SOURCES["index.m3u"]!!,
                activeChannels = activeCount,
                offlineChannels = offlineCount,
            ),
            collections = finalCols,
            languages = langCounts.entries
                .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                .map { FacetItem(it.key, it.value) },
            countries = countryCounts.values
                .sortedWith(compareByDescending<CountryFacet> { it.count }.thenBy { it.name }),
            regions = regionCounts.entries
                .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                .map { FacetItem(it.key, it.value) },
            categories = catCounts.entries
                .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                .map { FacetItem(it.key, it.value) },
            channels = items,
        )
    }

    val SOURCES = mapOf(
        "index.m3u" to "https://iptv-org.github.io/iptv/index.m3u",
        "channels.json" to "https://iptv-org.github.io/api/channels.json",
        "feeds.json" to "https://iptv-org.github.io/api/feeds.json",
        "countries.json" to "https://iptv-org.github.io/api/countries.json",
        "languages.json" to "https://iptv-org.github.io/api/languages.json",
        "categories.json" to "https://iptv-org.github.io/api/categories.json",
        "regions.json" to "https://iptv-org.github.io/api/regions.json",
    )

    private val INDIAN_MUSIC_KEYWORDS = listOf(
        "music", "9xm", "9x ", "jalwa", "mastiii", "zing", "mtv beats", "b4u music", "isai", "sangeet"
    )
    private val BOLLYWOOD_KEYWORDS = listOf("cinema", "filmy", "talkies", "pictures", "cineplex")
    private val BOLLYWOOD_LANGS = setOf("hin", "pan", "bho", "mar", "urd")
    private val HOLLYWOOD_COUNTRIES = setOf("US", "GB", "CA", "AU", "NZ", "IE")
    private val INDIAN_ENTERTAINMENT_CATS = setOf("entertainment", "general", "comedy", "lifestyle")
    private val MOVIES_SERIES_CATS = setOf("movies", "series", "classic")
    private val KIDS_CATS = setOf("kids", "animation", "family")
    private val DOC_CATS = setOf("documentary", "science", "education")
}
