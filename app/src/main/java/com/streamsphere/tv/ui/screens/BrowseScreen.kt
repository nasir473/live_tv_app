package com.streamsphere.tv.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamsphere.tv.MainUiState
import com.streamsphere.tv.model.Channel
import com.streamsphere.tv.model.FilterState
import com.streamsphere.tv.model.NavTab
import com.streamsphere.tv.model.SortOrder
import com.streamsphere.tv.ui.components.AppButton
import com.streamsphere.tv.ui.components.AppFilterChip
import com.streamsphere.tv.ui.components.ChannelCard
import com.streamsphere.tv.ui.components.FilterPickerDialog
import com.streamsphere.tv.ui.components.PickerOption
import com.streamsphere.tv.ui.theme.TvColors

private enum class ActivePicker {
    COLLECTION,
    LANGUAGE,
    COUNTRY,
    REGION,
    CATEGORY,
    SORT,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BrowseScreen(
    uiState: MainUiState,
    onPlayChannel: (Channel, List<Channel>) -> Unit,
    onUpdateFilter: ((FilterState) -> FilterState) -> Unit,
    onResetFilters: () -> Unit,
    onCheckVisible: () -> Unit,
) {
    val catalog = uiState.catalog
    val filter = uiState.filter
    var activePicker by remember { mutableStateOf<ActivePicker?>(null) }

    val screenTitle = when (uiState.currentTab) {
        NavTab.FAVORITES -> "Favorite Channels"
        NavTab.RECENTS -> "Recently Watched"
        else -> {
            val col = catalog?.collections?.find { it.id == filter.collectionId }
            if (col != null) "${col.icon} ${col.name}" else "All Live Channels"
        }
    }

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
                .padding(horizontal = horizPad, vertical = 16.dp),
        ) {
            // Header row
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column {
                    Text(
                        text = screenTitle,
                        color = TvColors.TextPrimary,
                        fontSize = if (compact) 21.sp else 24.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${uiState.filteredChannels.size} channels",
                        color = TvColors.TextSecondary,
                        fontSize = 13.sp,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppButton(
                        onClick = onCheckVisible,
                        enabled = !uiState.isProbing && uiState.filteredChannels.isNotEmpty(),
                        containerColor = TvColors.SurfaceElevated,
                        focusedContainerColor = TvColors.Accent,
                        contentColor = TvColors.TextPrimary,
                        focusedContentColor = Color.White,
                    ) {
                        Text(
                            text = uiState.probeStatus ?: "Check Live (Top 60)",
                            fontSize = 13.sp,
                        )
                    }

                    if (uiState.currentTab != NavTab.RECENTS) {
                        AppButton(
                            onClick = onResetFilters,
                            containerColor = TvColors.Surface,
                            focusedContainerColor = TvColors.Accent,
                            contentColor = TvColors.TextSecondary,
                            focusedContentColor = Color.White,
                        ) {
                            Text("Reset Filters", fontSize = 13.sp)
                        }
                    }
                }
            }

            // Filter Bar (hidden in Recents tab where order is chronological)
            if (uiState.currentTab != NavTab.RECENTS) {
                Spacer(Modifier.height(12.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    item {
                        val colLabel = catalog?.collections?.find { it.id == filter.collectionId }?.name
                        PickerButton(
                            label = colLabel ?: "Collection: All",
                            active = filter.collectionId.isNotEmpty(),
                            onClick = { activePicker = ActivePicker.COLLECTION },
                        )
                    }
                    item {
                        PickerButton(
                            label = filter.language.ifEmpty { "Language: All" },
                            active = filter.language.isNotEmpty(),
                            onClick = { activePicker = ActivePicker.LANGUAGE },
                        )
                    }
                    item {
                        PickerButton(
                            label = filter.country.ifEmpty { "Country: All" },
                            active = filter.country.isNotEmpty(),
                            onClick = { activePicker = ActivePicker.COUNTRY },
                        )
                    }
                    item {
                        PickerButton(
                            label = filter.region.ifEmpty { "Region: All" },
                            active = filter.region.isNotEmpty(),
                            onClick = { activePicker = ActivePicker.REGION },
                        )
                    }
                    item {
                        PickerButton(
                            label = filter.category.ifEmpty { "Category: All" },
                            active = filter.category.isNotEmpty(),
                            onClick = { activePicker = ActivePicker.CATEGORY },
                        )
                    }
                    item {
                        PickerButton(
                            label = "Sort: ${filter.sortOrder.label}",
                            active = filter.sortOrder != SortOrder.FEATURED,
                            onClick = { activePicker = ActivePicker.SORT },
                        )
                    }
                    item {
                        ToggleChip(
                            label = "Active Only",
                            selected = filter.activeOnly,
                            onClick = { onUpdateFilter { it.copy(activeOnly = !it.activeOnly) } },
                        )
                    }
                    item {
                        ToggleChip(
                            label = "HD+ (720p+)",
                            selected = filter.hdOnly,
                            onClick = { onUpdateFilter { it.copy(hdOnly = !it.hdOnly) } },
                        )
                    }
                    item {
                        ToggleChip(
                            label = "Clean Only",
                            selected = filter.hideGeoBlocked,
                            onClick = { onUpdateFilter { it.copy(hideGeoBlocked = !it.hideGeoBlocked) } },
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            if (uiState.filteredChannels.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (uiState.currentTab == NavTab.FAVORITES) {
                                "No favorite channels yet"
                            } else if (uiState.currentTab == NavTab.RECENTS) {
                                "No recently watched channels"
                            } else {
                                "No channels match your filters"
                            },
                            color = TvColors.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (uiState.currentTab == NavTab.BROWSE) {
                                "Try clearing filters or switching off Active Only / HD+"
                            } else {
                                "Start watching any channel and star your favorites from the player"
                            },
                            color = TvColors.TextSecondary,
                            fontSize = 14.sp,
                        )
                    }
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

    if (activePicker != null && catalog != null) {
        when (activePicker!!) {
            ActivePicker.COLLECTION -> {
                val opts = listOf(PickerOption("", "All Collections")) +
                    catalog.collections.map { PickerOption(it.id, "${it.icon} ${it.name}", it.count) }
                FilterPickerDialog(
                    title = "Select Collection",
                    options = opts,
                    selectedValue = filter.collectionId,
                    searchable = false,
                    onSelect = { v -> onUpdateFilter { it.copy(collectionId = v) } },
                    onDismiss = { activePicker = null },
                )
            }

            ActivePicker.LANGUAGE -> {
                val opts = listOf(PickerOption("", "All Languages")) +
                    catalog.languages.map { PickerOption(it.name, it.name, it.count) }
                FilterPickerDialog(
                    title = "Select Language",
                    options = opts,
                    selectedValue = filter.language,
                    onSelect = { v -> onUpdateFilter { it.copy(language = v) } },
                    onDismiss = { activePicker = null },
                )
            }

            ActivePicker.COUNTRY -> {
                val opts = listOf(PickerOption("", "All Countries")) +
                    catalog.countries.map { PickerOption(it.name, "${it.flag} ${it.name}", it.count) }
                FilterPickerDialog(
                    title = "Select Country",
                    options = opts,
                    selectedValue = filter.country,
                    onSelect = { v -> onUpdateFilter { it.copy(country = v) } },
                    onDismiss = { activePicker = null },
                )
            }

            ActivePicker.REGION -> {
                val opts = listOf(PickerOption("", "All Regions")) +
                    catalog.regions.map { PickerOption(it.name, it.name, it.count) }
                FilterPickerDialog(
                    title = "Select Region",
                    options = opts,
                    selectedValue = filter.region,
                    searchable = false,
                    onSelect = { v -> onUpdateFilter { it.copy(region = v) } },
                    onDismiss = { activePicker = null },
                )
            }

            ActivePicker.CATEGORY -> {
                val opts = listOf(PickerOption("", "All Categories")) +
                    catalog.categories.map { PickerOption(it.name, it.name, it.count) }
                FilterPickerDialog(
                    title = "Select Category",
                    options = opts,
                    selectedValue = filter.category,
                    onSelect = { v -> onUpdateFilter { it.copy(category = v) } },
                    onDismiss = { activePicker = null },
                )
            }

            ActivePicker.SORT -> {
                val opts = SortOrder.entries.map { PickerOption(it.name, it.label) }
                FilterPickerDialog(
                    title = "Sort Channels",
                    options = opts,
                    selectedValue = filter.sortOrder.name,
                    searchable = false,
                    onSelect = { v ->
                        val sort = SortOrder.entries.find { it.name == v } ?: SortOrder.FEATURED
                        onUpdateFilter { it.copy(sortOrder = sort) }
                    },
                    onDismiss = { activePicker = null },
                )
            }
        }
    }
}

@Composable
private fun PickerButton(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    AppButton(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        containerColor = if (active) TvColors.AccentSoft else TvColors.Surface,
        focusedContainerColor = TvColors.Accent,
        contentColor = if (active) TvColors.AccentSoftText else TvColors.TextPrimary,
        focusedContentColor = Color.White,
        borderColor = if (active) TvColors.Accent else TvColors.BorderStrong,
        focusedBorderColor = TvColors.AccentBright,
    ) {
        Text("$label ▾", fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ToggleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    AppFilterChip(
        selected = selected,
        onClick = onClick,
    ) {
        Text(
            text = if (selected) "✓ $label" else label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}
