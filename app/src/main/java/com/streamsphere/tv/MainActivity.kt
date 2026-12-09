package com.streamsphere.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.streamsphere.tv.model.NavTab
import com.streamsphere.tv.ui.components.AppListItem
import com.streamsphere.tv.ui.screens.BrowseScreen
import com.streamsphere.tv.ui.screens.HomeScreen
import com.streamsphere.tv.ui.screens.PlayerScreen
import com.streamsphere.tv.ui.screens.SearchScreen
import com.streamsphere.tv.ui.screens.SettingsScreen
import com.streamsphere.tv.ui.theme.StreamSphereTvTheme
import com.streamsphere.tv.ui.theme.TvColors
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
        )
        super.onCreate(savedInstanceState)
        setContent {
            StreamSphereTvTheme {
                val vm: MainViewModel = viewModel()
                StreamSphereApp(vm)
            }
        }
    }
}

@Composable
fun StreamSphereApp(vm: MainViewModel) {
    val uiState by vm.uiState.collectAsState()

    // Auto-clear toast
    LaunchedEffect(uiState.toastMessage) {
        if (uiState.toastMessage != null) {
            delay(3_000)
            vm.clearToast()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TvColors.Background),
    ) {
        when {
            uiState.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "StreamSphere TV",
                            color = TvColors.TextPrimary,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Loading worldwide channel catalog…",
                            color = TvColors.TextSecondary,
                            fontSize = 15.sp,
                        )
                    }
                }
            }

            uiState.loadError != null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Error: ${uiState.loadError}",
                        color = TvColors.OfflineRed,
                        fontSize = 16.sp,
                    )
                }
            }

            else -> {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding(),
                ) {
                    val useBottomNav = maxWidth < 700.dp

                    if (useBottomNav) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                            ) {
                                MainTabContent(uiState = uiState, vm = vm)
                            }
                            PhoneBottomNav(
                                currentTab = uiState.currentTab,
                                onSelectTab = vm::selectTab,
                            )
                        }
                    } else {
                        Row(modifier = Modifier.fillMaxSize()) {
                            // Persistent TV Navigation Sidebar
                            TvSidebar(
                                currentTab = uiState.currentTab,
                                totalChannels = uiState.catalog?.meta?.totalChannels ?: 0,
                                favCount = uiState.favorites.size,
                                recentCount = uiState.recentIds.size,
                                onSelectTab = vm::selectTab,
                            )

                            // Main Content Pane
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            ) {
                                MainTabContent(uiState = uiState, vm = vm)
                            }
                        }
                    }
                }
            }
        }

        // Fullscreen Player Overlay
        val activePlayer = uiState.playerContext
        if (activePlayer != null) {
            PlayerScreen(
                playerContext = activePlayer,
                favorites = uiState.favorites,
                settings = uiState.settings,
                onZap = vm::zapChannel,
                onZapNextWorking = vm::zapToNextWorkingChannel,
                onSelectChannel = { ch -> vm.playChannel(ch, activePlayer.playlist) },
                onToggleFavorite = vm::toggleFavorite,
                onClose = vm::closePlayer,
            )
        }

        // Toast Banner
        val toast = uiState.toastMessage
        if (toast != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .safeDrawingPadding()
                    .padding(20.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xEE0F172A))
                    .padding(horizontal = 18.dp, vertical = 12.dp),
            ) {
                Text(
                    text = toast,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun MainTabContent(uiState: MainUiState, vm: MainViewModel) {
    when (uiState.currentTab) {
        NavTab.HOME -> HomeScreen(
            uiState = uiState,
            onPlayChannel = { ch, list -> vm.playChannel(ch, list) },
            onOpenCollection = vm::openCollection,
            onNavigateTab = vm::selectTab,
            onSyncClick = vm::syncFromIptvOrg,
        )

        NavTab.BROWSE,
        NavTab.FAVORITES,
        NavTab.RECENTS -> BrowseScreen(
            uiState = uiState,
            onPlayChannel = { ch, list -> vm.playChannel(ch, list) },
            onUpdateFilter = vm::updateFilter,
            onResetFilters = vm::resetFilters,
            onCheckVisible = { vm.checkVisibleStreams(60) },
        )

        NavTab.SEARCH -> SearchScreen(
            uiState = uiState,
            onUpdateFilter = vm::updateFilter,
            onPlayChannel = { ch, list -> vm.playChannel(ch, list) },
        )

        NavTab.SETTINGS -> SettingsScreen(
            uiState = uiState,
            onUpdateSettings = vm::updateSettings,
            onSyncIptvOrg = vm::syncFromIptvOrg,
            onSyncServer = vm::syncFromServer,
            onResetBundled = vm::resetToBundledCatalog,
            onClearRecents = vm::clearRecents,
        )
    }
}

@Composable
private fun PhoneBottomNav(
    currentTab: NavTab,
    onSelectTab: (NavTab) -> Unit,
) {
    val items = listOf(
        Triple(NavTab.HOME, "Home", Icons.Rounded.Home),
        Triple(NavTab.BROWSE, "Channels", Icons.Rounded.LiveTv),
        Triple(NavTab.FAVORITES, "Favorites", Icons.Rounded.Favorite),
        Triple(NavTab.RECENTS, "Recents", Icons.Rounded.History),
        Triple(NavTab.SEARCH, "Search", Icons.Rounded.Search),
        Triple(NavTab.SETTINGS, "Settings", Icons.Rounded.Settings),
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(TvColors.Surface),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(TvColors.BorderSubtle),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for ((tab, label, icon) in items) {
                val selected = currentTab == tab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) TvColors.AccentSoft else Color.Transparent)
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 6.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (selected) TvColors.Accent else TvColors.TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = label,
                        color = if (selected) TvColors.AccentSoftText else TvColors.TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun TvSidebar(
    currentTab: NavTab,
    totalChannels: Int,
    favCount: Int,
    recentCount: Int,
    onSelectTab: (NavTab) -> Unit,
) {
    Row(modifier = Modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .width(204.dp)
                .fillMaxHeight()
                .background(TvColors.Surface)
                .padding(horizontal = 12.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(TvColors.Accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("▶", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "StreamSphere",
                        color = TvColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "TV & MOBILE",
                        color = TvColors.Accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            SidebarNavItem(
                label = "Home",
                icon = Icons.Rounded.Home,
                selected = currentTab == NavTab.HOME,
                onClick = { onSelectTab(NavTab.HOME) },
            )
            SidebarNavItem(
                label = "Channels",
                badge = if (totalChannels > 0) totalChannels.toString() else null,
                icon = Icons.Rounded.LiveTv,
                selected = currentTab == NavTab.BROWSE,
                onClick = { onSelectTab(NavTab.BROWSE) },
            )
            SidebarNavItem(
                label = "Favorites",
                badge = if (favCount > 0) favCount.toString() else null,
                icon = Icons.Rounded.Favorite,
                selected = currentTab == NavTab.FAVORITES,
                onClick = { onSelectTab(NavTab.FAVORITES) },
            )
            SidebarNavItem(
                label = "Recents",
                badge = if (recentCount > 0) recentCount.toString() else null,
                icon = Icons.Rounded.History,
                selected = currentTab == NavTab.RECENTS,
                onClick = { onSelectTab(NavTab.RECENTS) },
            )
            SidebarNavItem(
                label = "Search",
                icon = Icons.Rounded.Search,
                selected = currentTab == NavTab.SEARCH,
                onClick = { onSelectTab(NavTab.SEARCH) },
            )

            Spacer(Modifier.weight(1f))

            SidebarNavItem(
                label = "Settings",
                icon = Icons.Rounded.Settings,
                selected = currentTab == NavTab.SETTINGS,
                onClick = { onSelectTab(NavTab.SETTINGS) },
            )
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(TvColors.BorderSubtle),
        )
    }
}

@Composable
private fun SidebarNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    badge: String? = null,
    onClick: () -> Unit,
) {
    AppListItem(
        selected = selected,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        containerColor = Color.Transparent,
        selectedContainerColor = TvColors.AccentSoft,
        focusedContainerColor = TvColors.Accent,
        contentColor = TvColors.TextSecondary,
        selectedContentColor = TvColors.AccentSoftText,
        focusedContentColor = Color.White,
        borderColor = Color.Transparent,
        focusedBorderColor = TvColors.AccentBright,
        leadingContent = {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(20.dp),
            )
        },
        headlineContent = {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
        },
        trailingContent = badge?.let {
            {
                Text(
                    text = it,
                    fontSize = 11.sp,
                )
            }
        },
    )
}
