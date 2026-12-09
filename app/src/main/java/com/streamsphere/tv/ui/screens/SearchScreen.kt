package com.streamsphere.tv.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamsphere.tv.MainUiState
import com.streamsphere.tv.model.Channel
import com.streamsphere.tv.model.FilterState
import com.streamsphere.tv.ui.components.AppButton
import com.streamsphere.tv.ui.components.ChannelCard
import com.streamsphere.tv.ui.theme.TvColors

private val QUICK_TERMS = listOf(
    "India", "Hindi", "Telugu", "Tamil", "Bollywood",
    "Sports", "News", "Music", "Movies", "Kids", "Documentary", "1080p", "BBC",
)

@Composable
fun SearchScreen(
    uiState: MainUiState,
    onUpdateFilter: ((FilterState) -> FilterState) -> Unit,
    onPlayChannel: (Channel, List<Channel>) -> Unit,
) {
    val query = uiState.filter.searchQuery

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(TvColors.Background),
    ) {
        val compact = maxWidth < 680.dp
        val horizPad = if (compact) 16.dp else 28.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizPad, vertical = 18.dp),
        ) {
            Text(
                text = "Search Channels",
                color = TvColors.TextPrimary,
                fontSize = if (compact) 21.sp else 24.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { next -> onUpdateFilter { it.copy(searchQuery = next) } },
                    placeholder = {
                        Text(
                            "Search by channel, country, language, or genre…",
                            color = TvColors.TextMuted,
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TvColors.TextPrimary,
                        unfocusedTextColor = TvColors.TextPrimary,
                        focusedBorderColor = TvColors.Accent,
                        unfocusedBorderColor = TvColors.BorderStrong,
                        focusedContainerColor = TvColors.Surface,
                        unfocusedContainerColor = TvColors.Surface,
                    ),
                    modifier = Modifier.weight(1f),
                )

                if (query.isNotEmpty()) {
                    AppButton(
                        onClick = { onUpdateFilter { it.copy(searchQuery = "") } },
                        containerColor = TvColors.SurfaceElevated,
                        focusedContainerColor = TvColors.Accent,
                        contentColor = TvColors.TextPrimary,
                        focusedContentColor = Color.White,
                    ) {
                        Text("Clear")
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(QUICK_TERMS) { term ->
                    val selected = query.equals(term, ignoreCase = true)
                    AppButton(
                        onClick = {
                            onUpdateFilter {
                                it.copy(searchQuery = if (selected) "" else term)
                            }
                        },
                        containerColor = if (selected) TvColors.AccentSoft else TvColors.Surface,
                        focusedContainerColor = TvColors.Accent,
                        contentColor = if (selected) TvColors.AccentSoftText else TvColors.TextPrimary,
                        focusedContentColor = Color.White,
                        borderColor = if (selected) TvColors.Accent else TvColors.BorderStrong,
                        focusedBorderColor = TvColors.AccentBright,
                    ) {
                        Text(term, fontSize = 13.sp)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = "${uiState.filteredChannels.size} matching channels",
                color = TvColors.TextSecondary,
                fontSize = 13.sp,
            )

            Spacer(Modifier.height(10.dp))

            if (uiState.filteredChannels.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No channels found for \"$query\"",
                        color = TvColors.TextSecondary,
                        fontSize = 16.sp,
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = if (compact) 156.dp else 210.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(uiState.filteredChannels, key = { it.id }) { ch ->
                        ChannelCard(
                            channel = ch,
                            isFavorite = ch.id in uiState.favorites,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onPlayChannel(ch, uiState.filteredChannels) },
                        )
                    }
                }
            }
        }
    }
}
