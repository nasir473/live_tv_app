package com.streamsphere.tv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamsphere.tv.HomeRow
import com.streamsphere.tv.MainUiState
import com.streamsphere.tv.model.Channel
import com.streamsphere.tv.model.NavTab
import com.streamsphere.tv.ui.components.AppButton
import com.streamsphere.tv.ui.components.AppCard
import com.streamsphere.tv.ui.components.ChannelCard
import com.streamsphere.tv.ui.theme.TvColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    uiState: MainUiState,
    onPlayChannel: (Channel, List<Channel>) -> Unit,
    onOpenCollection: (String) -> Unit,
    onNavigateTab: (NavTab) -> Unit,
    onSyncClick: () -> Unit,
) {
    val catalog = uiState.catalog

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(TvColors.Background),
    ) {
        val compact = maxWidth < 680.dp
        val horizPad = if (compact) 16.dp else 28.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = horizPad, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            // Hero Header
            item(key = "hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFFE0E7FF), Color(0xFFEEF2FF), Color(0xFFFFFFFF))
                            )
                        )
                        .border(BorderStroke(1.dp, Color(0xFFC7D2FE)), RoundedCornerShape(18.dp))
                        .padding(if (compact) 18.dp else 24.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column {
                            Text(
                                text = "StreamSphere TV",
                                color = TvColors.TextPrimary,
                                fontSize = if (compact) 23.sp else 28.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(6.dp))
                            val meta = catalog?.meta
                            val subtitle = if (meta?.activeChannels != null) {
                                "${meta.activeChannels} live channels · ${meta.totalChannels} total worldwide"
                            } else {
                                "${meta?.totalChannels ?: 0} live TV channels worldwide"
                            }
                            Text(
                                text = subtitle,
                                color = TvColors.Accent,
                                fontSize = if (compact) 14.sp else 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (compact) {
                                    "Tap any channel to play · Tap video for controls"
                                } else {
                                    "D-pad to browse · OK to play · ▲/▼ to zap channels fullscreen"
                                },
                                color = TvColors.TextSecondary,
                                fontSize = 13.sp,
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AppButton(
                                onClick = { onNavigateTab(NavTab.BROWSE) },
                                containerColor = TvColors.Accent,
                                focusedContainerColor = TvColors.AccentBright,
                                contentColor = Color.White,
                                focusedContentColor = Color.White,
                                borderColor = TvColors.Accent,
                            ) {
                                Text("Browse All", fontWeight = FontWeight.SemiBold)
                            }
                            AppButton(
                                onClick = { onNavigateTab(NavTab.SEARCH) },
                                containerColor = TvColors.Surface,
                                focusedContainerColor = TvColors.Accent,
                                contentColor = TvColors.TextPrimary,
                                focusedContentColor = Color.White,
                            ) {
                                Text("Search", fontWeight = FontWeight.SemiBold)
                            }
                            AppButton(
                                onClick = onSyncClick,
                                enabled = !uiState.isSyncing,
                                containerColor = TvColors.Surface,
                                focusedContainerColor = TvColors.Accent,
                                contentColor = TvColors.TextPrimary,
                                focusedContentColor = Color.White,
                            ) {
                                Text(
                                    text = if (uiState.isSyncing) "Syncing…" else "Sync M3U",
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }

            // Quick Collection Pills Row
            if (catalog != null && catalog.collections.isNotEmpty()) {
                item(key = "collections_strip") {
                    Column {
                        Text(
                            text = "Collections",
                            color = TvColors.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(10.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(end = 24.dp),
                        ) {
                            items(catalog.collections, key = { it.id }) { col ->
                                AppButton(
                                    onClick = { onOpenCollection(col.id) },
                                    containerColor = TvColors.Surface,
                                    focusedContainerColor = TvColors.Accent,
                                    contentColor = TvColors.TextPrimary,
                                    focusedContentColor = Color.White,
                                    borderColor = TvColors.BorderSubtle,
                                    focusedBorderColor = TvColors.AccentBright,
                                ) {
                                    Text(
                                        text = "${col.icon} ${col.name} (${col.count})",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Swimlanes
            items(uiState.homeRows, key = { it.id }) { row ->
                SwimlaneRow(
                    row = row,
                    favorites = uiState.favorites,
                    cardWidth = if (compact) 186.dp else 214.dp,
                    onPlayChannel = onPlayChannel,
                    onSeeAll = {
                        when (row.id) {
                            "recent" -> onNavigateTab(NavTab.RECENTS)
                            "favorites" -> onNavigateTab(NavTab.FAVORITES)
                            else -> onOpenCollection(row.id)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun SwimlaneRow(
    row: HomeRow,
    favorites: Set<Int>,
    cardWidth: Dp,
    onPlayChannel: (Channel, List<Channel>) -> Unit,
    onSeeAll: () -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${row.icon}  ${row.title}",
                color = TvColors.TextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "${row.channels.size} featured",
                color = TvColors.TextMuted,
                fontSize = 12.sp,
            )
        }
        Spacer(Modifier.height(10.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(vertical = 4.dp, horizontal = 2.dp),
        ) {
            items(row.channels, key = { "${row.id}_${it.id}" }) { ch ->
                ChannelCard(
                    channel = ch,
                    isFavorite = ch.id in favorites,
                    modifier = Modifier.width(cardWidth),
                    onClick = { onPlayChannel(ch, row.channels) },
                )
            }

            item(key = "${row.id}_see_all") {
                AppCard(
                    onClick = onSeeAll,
                    modifier = Modifier
                        .width(150.dp)
                        .height(166.dp),
                    containerColor = TvColors.Surface,
                    focusedContainerColor = TvColors.AccentSoft,
                    borderColor = TvColors.BorderSubtle,
                    focusedBorderColor = TvColors.Accent,
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "→",
                                color = TvColors.TextPrimary,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "See All",
                                color = TvColors.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}
