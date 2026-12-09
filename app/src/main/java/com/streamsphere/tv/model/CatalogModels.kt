package com.streamsphere.tv.model

import kotlinx.serialization.Serializable

@Serializable
data class Catalog(
    val meta: CatalogMeta = CatalogMeta(),
    val collections: List<CollectionDef> = emptyList(),
    val languages: List<FacetItem> = emptyList(),
    val countries: List<CountryFacet> = emptyList(),
    val regions: List<FacetItem> = emptyList(),
    val categories: List<FacetItem> = emptyList(),
    val channels: List<Channel> = emptyList(),
)

@Serializable
data class CatalogMeta(
    val totalChannels: Int = 0,
    val sourceUrl: String = "https://iptv-org.github.io/iptv/index.m3u",
    val checkedAt: String? = null,
    val activeChannels: Int? = null,
    val offlineChannels: Int? = null,
)

@Serializable
data class CollectionDef(
    val id: String,
    val name: String,
    val icon: String = "",
    val group: String = "global",
    val count: Int = 0,
)

@Serializable
data class FacetItem(
    val name: String,
    val count: Int = 0,
)

@Serializable
data class CountryFacet(
    val name: String,
    val code: String = "",
    val flag: String = "",
    val count: Int = 0,
)

@Serializable
data class Channel(
    val id: Int,
    val tvgId: String = "",
    val name: String,
    val logo: String = "",
    val url: String,
    val streamType: String = "stream",
    val country: String = "",
    val countryName: String = "International",
    val flag: String = "",
    val regions: List<String> = emptyList(),
    val categories: List<String> = emptyList(),
    val categoryNames: List<String> = emptyList(),
    val langCodes: List<String> = emptyList(),
    val languages: List<String> = emptyList(),
    val network: String = "",
    val resolution: String = "",
    val resNum: Int = 0,
    val geoBlocked: Boolean = false,
    val not247: Boolean = false,
    val referrer: String = "",
    val userAgent: String = "",
    val collections: List<String> = emptyList(),
    val status: String = "unknown",
    val statusReason: String = "",
) {
    val searchBlob: String by lazy(LazyThreadSafetyMode.PUBLICATION) {
        buildString {
            append(name)
            append(' ')
            append(countryName)
            append(' ')
            append(network)
            append(' ')
            languages.forEach { append(it).append(' ') }
            categoryNames.forEach { append(it).append(' ') }
            regions.forEach { append(it).append(' ') }
        }.lowercase()
    }

    val isOffline: Boolean
        get() = status == "offline"

    val isActive: Boolean
        get() = status == "active"

    fun matchesSearch(terms: List<String>): Boolean {
        if (terms.isEmpty()) return true
        val blob = searchBlob
        for (term in terms) {
            if (!blob.contains(term)) return false
        }
        return true
    }
}

enum class DataSourceMode(val label: String) {
    DIRECT_IPTV_ORG("Direct (iptv-org GitHub)"),
    STREAMSPHERE_SERVER("StreamSphere Server"),
}

enum class SortOrder(val label: String) {
    FEATURED("Featured & India"),
    HD("Highest Quality"),
    AZ("Name (A–Z)"),
}

enum class NavTab(val label: String) {
    HOME("Home"),
    BROWSE("Channels"),
    FAVORITES("Favorites"),
    RECENTS("Recents"),
    SEARCH("Search"),
    SETTINGS("Settings"),
}

data class FilterState(
    val collectionId: String = "",
    val language: String = "",
    val country: String = "",
    val region: String = "",
    val category: String = "",
    val searchQuery: String = "",
    val activeOnly: Boolean = false,
    val hdOnly: Boolean = false,
    val hideGeoBlocked: Boolean = true,
    val sortOrder: SortOrder = SortOrder.FEATURED,
)

@Serializable
data class AppSettings(
    val dataSourceMode: DataSourceMode = DataSourceMode.DIRECT_IPTV_ORG,
    val serverUrl: String = "",
    val useProxyOnError: Boolean = true,
    val alwaysUseProxy: Boolean = false,
    val defaultHideGeo: Boolean = true,
    val defaultActiveOnly: Boolean = false,
    val defaultHdOnly: Boolean = false,
)
