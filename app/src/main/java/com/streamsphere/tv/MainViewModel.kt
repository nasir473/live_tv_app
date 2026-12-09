package com.streamsphere.tv

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.streamsphere.tv.data.CatalogRepository
import com.streamsphere.tv.data.PreferencesStore
import com.streamsphere.tv.model.AppSettings
import com.streamsphere.tv.model.Catalog
import com.streamsphere.tv.model.Channel
import com.streamsphere.tv.model.DataSourceMode
import com.streamsphere.tv.model.FilterState
import com.streamsphere.tv.model.NavTab
import com.streamsphere.tv.model.SortOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class HomeRow(
    val id: String,
    val title: String,
    val icon: String,
    val channels: List<Channel>,
)

data class PlayerContext(
    val channel: Channel,
    val playlist: List<Channel>,
    val currentIndex: Int,
)

data class MainUiState(
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val catalog: Catalog? = null,
    val currentTab: NavTab = NavTab.HOME,
    val filter: FilterState = FilterState(),
    val filteredChannels: List<Channel> = emptyList(),
    val homeRows: List<HomeRow> = emptyList(),
    val favorites: Set<Int> = emptySet(),
    val recentIds: List<Int> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val playerContext: PlayerContext? = null,
    val isSyncing: Boolean = false,
    val syncStatus: String? = null,
    val isProbing: Boolean = false,
    val probeStatus: String? = null,
    val toastMessage: String? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = CatalogRepository(application)
    private val prefs = PreferencesStore(application)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var channelsById: Map<Int, Channel> = emptyMap()

    init {
        val savedSettings = prefs.getSettings()
        val savedFavs = prefs.getFavorites()
        val savedRecent = prefs.getRecentIds()

        _uiState.update {
            it.copy(
                favorites = savedFavs,
                recentIds = savedRecent,
                settings = savedSettings,
                filter = it.filter.copy(
                    hideGeoBlocked = savedSettings.defaultHideGeo,
                    activeOnly = savedSettings.defaultActiveOnly,
                    hdOnly = savedSettings.defaultHdOnly,
                ),
            )
        }
        loadInitialCatalog()
    }

    private fun loadInitialCatalog() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loadError = null) }
            try {
                val catalog = repo.loadCatalog()
                applyLoadedCatalog(catalog)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loadError = e.message ?: "Failed to load channel catalog",
                    )
                }
            }
        }
    }

    private suspend fun applyLoadedCatalog(catalog: Catalog) = withContext(Dispatchers.Default) {
        channelsById = catalog.channels.associateBy { it.id }
        val state = _uiState.value
        val filtered = computeFiltered(catalog, state.currentTab, state.filter, state.favorites, state.recentIds)
        val rows = computeHomeRows(catalog, state.filter, state.favorites, state.recentIds)
        _uiState.update {
            it.copy(
                isLoading = false,
                loadError = null,
                catalog = catalog,
                filteredChannels = filtered,
                homeRows = rows,
            )
        }
    }

    fun selectTab(tab: NavTab) {
        _uiState.update { it.copy(currentTab = tab) }
        viewModelScope.launch(Dispatchers.Default) {
            val state = _uiState.value
            val filtered = state.catalog?.let {
                computeFiltered(it, tab, state.filter, state.favorites, state.recentIds)
            } ?: emptyList()
            _uiState.update {
                if (it.currentTab == tab) it.copy(filteredChannels = filtered) else it
            }
        }
    }

    fun openCollection(collectionId: String) {
        val nextFilter = _uiState.value.filter.copy(collectionId = collectionId)
        _uiState.update {
            it.copy(currentTab = NavTab.BROWSE, filter = nextFilter)
        }
        viewModelScope.launch(Dispatchers.Default) {
            val state = _uiState.value
            val filtered = state.catalog?.let {
                computeFiltered(it, NavTab.BROWSE, nextFilter, state.favorites, state.recentIds)
            } ?: emptyList()
            _uiState.update { it.copy(filteredChannels = filtered) }
        }
    }

    fun updateFilter(transform: (FilterState) -> FilterState) {
        val nextFilter = transform(_uiState.value.filter)
        _uiState.update { it.copy(filter = nextFilter) }
        viewModelScope.launch(Dispatchers.Default) {
            val state = _uiState.value
            val catalog = state.catalog
            val filtered = if (catalog != null) {
                computeFiltered(catalog, state.currentTab, nextFilter, state.favorites, state.recentIds)
            } else emptyList()
            val rows = if (catalog != null) {
                computeHomeRows(catalog, nextFilter, state.favorites, state.recentIds)
            } else emptyList()
            _uiState.update {
                if (it.filter == nextFilter) {
                    it.copy(filteredChannels = filtered, homeRows = rows)
                } else it
            }
        }
    }

    fun resetFilters() {
        val settings = _uiState.value.settings
        updateFilter {
            FilterState(
                hideGeoBlocked = settings.defaultHideGeo,
                activeOnly = settings.defaultActiveOnly,
                hdOnly = settings.defaultHdOnly,
                sortOrder = SortOrder.FEATURED,
            )
        }
    }

    fun playChannel(channel: Channel, playlistOverride: List<Channel>? = null) {
        val state = _uiState.value
        val newRecents = (listOf(channel.id) + state.recentIds.filter { it != channel.id }).take(40)
        prefs.saveRecentIds(newRecents)

        val playlist = (playlistOverride ?: state.filteredChannels).ifEmpty { listOf(channel) }
        val idx = playlist.indexOfFirst { it.id == channel.id }.let { if (it >= 0) it else 0 }

        _uiState.update {
            it.copy(
                recentIds = newRecents,
                playerContext = PlayerContext(
                    channel = channel,
                    playlist = playlist,
                    currentIndex = idx,
                ),
            )
        }

        viewModelScope.launch(Dispatchers.Default) {
            val current = _uiState.value
            val updatedRows = current.catalog?.let {
                computeHomeRows(it, current.filter, current.favorites, newRecents)
            } ?: current.homeRows
            _uiState.update { it.copy(homeRows = updatedRows) }
        }
    }

    fun zapChannel(delta: Int) {
        val ctx = _uiState.value.playerContext ?: return
        if (ctx.playlist.isEmpty()) return
        val size = ctx.playlist.size
        val nextIdx = ((ctx.currentIndex + delta) % size + size) % size
        val nextCh = ctx.playlist[nextIdx]
        val newRecents = (listOf(nextCh.id) + _uiState.value.recentIds.filter { it != nextCh.id }).take(40)
        prefs.saveRecentIds(newRecents)
        _uiState.update {
            it.copy(
                recentIds = newRecents,
                playerContext = ctx.copy(channel = nextCh, currentIndex = nextIdx),
            )
        }
    }

    fun zapToNextWorkingChannel() {
        val ctx = _uiState.value.playerContext ?: return
        if (ctx.playlist.size <= 1) return
        val size = ctx.playlist.size
        for (offset in 1 until size) {
            val idx = (ctx.currentIndex + offset) % size
            val candidate = ctx.playlist[idx]
            if (!candidate.isOffline) {
                val newRecents = (listOf(candidate.id) + _uiState.value.recentIds.filter { it != candidate.id }).take(40)
                prefs.saveRecentIds(newRecents)
                _uiState.update {
                    it.copy(
                        recentIds = newRecents,
                        playerContext = ctx.copy(channel = candidate, currentIndex = idx),
                    )
                }
                return
            }
        }
        zapChannel(1)
    }

    fun closePlayer() {
        _uiState.update { it.copy(playerContext = null) }
        viewModelScope.launch(Dispatchers.Default) {
            val state = _uiState.value
            val refreshedFiltered = state.catalog?.let {
                computeFiltered(it, state.currentTab, state.filter, state.favorites, state.recentIds)
            } ?: state.filteredChannels
            val refreshedRows = state.catalog?.let {
                computeHomeRows(it, state.filter, state.favorites, state.recentIds)
            } ?: state.homeRows
            _uiState.update {
                it.copy(filteredChannels = refreshedFiltered, homeRows = refreshedRows)
            }
        }
    }

    fun toggleFavorite(channelId: Int) {
        val current = _uiState.value.favorites.toMutableSet()
        val added = if (channelId in current) {
            current.remove(channelId)
            false
        } else {
            current.add(channelId)
            true
        }
        prefs.saveFavorites(current)

        _uiState.update {
            it.copy(
                favorites = current,
                toastMessage = if (added) "Added to Favorites" else "Removed from Favorites",
            )
        }

        viewModelScope.launch(Dispatchers.Default) {
            val state = _uiState.value
            val filtered = state.catalog?.let {
                computeFiltered(it, state.currentTab, state.filter, current, state.recentIds)
            } ?: state.filteredChannels
            val rows = state.catalog?.let {
                computeHomeRows(it, state.filter, current, state.recentIds)
            } ?: state.homeRows
            _uiState.update {
                it.copy(filteredChannels = filtered, homeRows = rows)
            }
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_uiState.value.settings)
        prefs.saveSettings(updated)
        _uiState.update { it.copy(settings = updated) }
    }

    fun syncFromIptvOrg() {
        if (_uiState.value.isSyncing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, syncStatus = "Starting iptv-org sync…") }
            try {
                val catalog = repo.syncFromIptvOrg(_uiState.value.catalog) { msg ->
                    _uiState.update { it.copy(syncStatus = msg) }
                }
                applyLoadedCatalog(catalog)
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatus = null,
                        toastMessage = "Synced ${catalog.meta.totalChannels} channels from iptv-org",
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatus = null,
                        toastMessage = "Sync failed: ${e.message ?: "Unknown error"}",
                    )
                }
            }
        }
    }

    fun syncFromServer(serverUrlOverride: String? = null) {
        if (_uiState.value.isSyncing) return
        val url = (serverUrlOverride ?: _uiState.value.settings.serverUrl).trim()
        if (url.isBlank()) {
            _uiState.update { it.copy(toastMessage = "Enter your StreamSphere Server URL first") }
            return
        }
        updateSettings { it.copy(serverUrl = url, dataSourceMode = DataSourceMode.STREAMSPHERE_SERVER) }
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, syncStatus = "Connecting to server…") }
            try {
                val catalog = repo.syncFromServer(url) { msg ->
                    _uiState.update { it.copy(syncStatus = msg) }
                }
                applyLoadedCatalog(catalog)
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatus = null,
                        toastMessage = "Loaded ${catalog.meta.totalChannels} channels from server",
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatus = null,
                        toastMessage = "Server sync failed: ${e.message ?: "Check URL & network"}",
                    )
                }
            }
        }
    }

    fun resetToBundledCatalog() {
        if (_uiState.value.isSyncing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, syncStatus = "Restoring bundled catalog…") }
            try {
                val catalog = repo.resetToBundled()
                applyLoadedCatalog(catalog)
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatus = null,
                        toastMessage = "Restored ${catalog.meta.totalChannels} bundled channels",
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatus = null,
                        toastMessage = "Restore failed: ${e.message}",
                    )
                }
            }
        }
    }

    fun checkVisibleStreams(maxCount: Int = 60) {
        if (_uiState.value.isProbing) return
        val catalog = _uiState.value.catalog ?: return
        val targets = _uiState.value.filteredChannels.take(maxCount)
        if (targets.isEmpty()) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(isProbing = true, probeStatus = "Checking 0/${targets.size}…")
            }
            try {
                val results = repo.probeChannels(targets) { done, total ->
                    _uiState.update { it.copy(probeStatus = "Checking $done/$total…") }
                }
                val updatedChannels = catalog.channels.map { ch ->
                    val r = results[ch.id]
                    if (r != null) {
                        ch.copy(
                            status = r.status,
                            statusReason = r.reason,
                            streamType = r.detectedType?.takeIf { ch.streamType == "stream" } ?: ch.streamType,
                        )
                    } else ch
                }
                val activeTotal = updatedChannels.count { it.status == "active" }
                val offlineTotal = updatedChannels.count { it.status == "offline" }
                val updatedCatalog = catalog.copy(
                    meta = catalog.meta.copy(
                        activeChannels = activeTotal,
                        offlineChannels = offlineTotal,
                    ),
                    channels = updatedChannels,
                )
                repo.saveCatalog(updatedCatalog)
                applyLoadedCatalog(updatedCatalog)
                val checkedActive = results.values.count { it.status == "active" }
                _uiState.update {
                    it.copy(
                        isProbing = false,
                        probeStatus = null,
                        toastMessage = "Checked ${results.size} channels: $checkedActive live",
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isProbing = false,
                        probeStatus = null,
                        toastMessage = "Check failed: ${e.message}",
                    )
                }
            }
        }
    }

    fun clearRecents() {
        prefs.saveRecentIds(emptyList())
        _uiState.update {
            it.copy(
                recentIds = emptyList(),
                toastMessage = "Watch history cleared",
            )
        }
        viewModelScope.launch(Dispatchers.Default) {
            val state = _uiState.value
            val rows = state.catalog?.let { computeHomeRows(it, state.filter, state.favorites, emptyList()) } ?: emptyList()
            val filtered = state.catalog?.let {
                computeFiltered(it, state.currentTab, state.filter, state.favorites, emptyList())
            } ?: emptyList()
            _uiState.update { it.copy(homeRows = rows, filteredChannels = filtered) }
        }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    private fun computeHomeRows(
        catalog: Catalog,
        filter: FilterState,
        favorites: Set<Int>,
        recentIds: List<Int>,
    ): List<HomeRow> {
        val rows = ArrayList<HomeRow>()
        val recentChannels = recentIds.mapNotNull { channelsById[it] }
        if (recentChannels.isNotEmpty()) {
            rows.add(HomeRow("recent", "Recently Watched", "🕒", recentChannels.take(20)))
        }
        if (favorites.isNotEmpty()) {
            val favList = catalog.channels.filter { it.id in favorites }
            if (favList.isNotEmpty()) {
                rows.add(HomeRow("favorites", "Favorite Channels", "❤️", favList.take(25)))
            }
        }

        for (col in catalog.collections) {
            val list = catalog.channels
                .asSequence()
                .filter { col.id in it.collections }
                .filter { !filter.hideGeoBlocked || !it.geoBlocked }
                .filter { !filter.activeOnly || !it.isOffline }
                .sortedWith(featuredComparator)
                .take(24)
                .toList()
            if (list.isNotEmpty()) {
                rows.add(HomeRow(col.id, col.name, col.icon, list))
            }
        }
        return rows
    }

    private fun computeFiltered(
        catalog: Catalog,
        tab: NavTab,
        filter: FilterState,
        favorites: Set<Int>,
        recentIds: List<Int>,
    ): List<Channel> {
        if (tab == NavTab.RECENTS) {
            return recentIds.mapNotNull { channelsById[it] }
        }

        val terms = filter.searchQuery.trim().lowercase()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }

        val base = catalog.channels.asSequence()
            .filter { ch ->
                if (tab == NavTab.FAVORITES && ch.id !in favorites) return@filter false
                if (filter.activeOnly && ch.isOffline) return@filter false
                if (filter.hideGeoBlocked && ch.geoBlocked) return@filter false
                if (filter.hdOnly && ch.resNum < 720) return@filter false
                if (filter.collectionId.isNotEmpty() && filter.collectionId !in ch.collections) return@filter false
                if (filter.language.isNotEmpty() && filter.language !in ch.languages) return@filter false
                if (filter.country.isNotEmpty() && ch.countryName != filter.country) return@filter false
                if (filter.region.isNotEmpty() && filter.region !in ch.regions) return@filter false
                if (filter.category.isNotEmpty() && filter.category !in ch.categoryNames) return@filter false
                if (terms.isNotEmpty() && !ch.matchesSearch(terms)) return@filter false
                true
            }

        val comparator = when (filter.sortOrder) {
            SortOrder.FEATURED -> featuredComparator
            SortOrder.HD -> hdComparator
            SortOrder.AZ -> azComparator
        }
        return base.sortedWith(comparator).toList()
    }

    companion object {
        private val featuredComparator = Comparator<Channel> { a, b ->
            val aOff = if (a.isOffline) 1 else 0
            val bOff = if (b.isOffline) 1 else 0
            if (aOff != bOff) return@Comparator aOff - bOff
            val aIn = if (a.country == "IN") 1 else 0
            val bIn = if (b.country == "IN") 1 else 0
            if (aIn != bIn) return@Comparator bIn - aIn
            if (a.resNum != b.resNum) return@Comparator b.resNum - a.resNum
            a.name.compareTo(b.name, ignoreCase = true)
        }

        private val hdComparator = Comparator<Channel> { a, b ->
            val aOff = if (a.isOffline) 1 else 0
            val bOff = if (b.isOffline) 1 else 0
            if (aOff != bOff) return@Comparator aOff - bOff
            if (a.resNum != b.resNum) return@Comparator b.resNum - a.resNum
            a.name.compareTo(b.name, ignoreCase = true)
        }

        private val azComparator = Comparator<Channel> { a, b ->
            a.name.compareTo(b.name, ignoreCase = true)
        }
    }
}
