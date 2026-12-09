package com.streamsphere.tv

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import com.streamsphere.tv.model.Catalog
import com.streamsphere.tv.model.CatalogMeta
import com.streamsphere.tv.model.Channel
import com.streamsphere.tv.model.CollectionDef
import com.streamsphere.tv.model.CountryFacet
import com.streamsphere.tv.model.FacetItem
import com.streamsphere.tv.model.FilterState
import com.streamsphere.tv.model.NavTab
import com.streamsphere.tv.ui.screens.BrowseScreen
import com.streamsphere.tv.ui.screens.HomeScreen
import com.streamsphere.tv.ui.theme.StreamSphereTvTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class TouchAndDpadUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleCatalog(): Catalog {
        val ch1 = Channel(
            id = 1,
            name = "4TV News",
            url = "https://cdn.example.com/4tv.m3u8",
            streamType = "hls",
            country = "IN",
            countryName = "India",
            flag = "🇮🇳",
            regions = listOf("South Asia"),
            categoryNames = listOf("News"),
            languages = listOf("Hindi"),
            resolution = "1080p",
            resNum = 1080,
            collections = listOf("indian-news", "hindi"),
            status = "active",
            statusReason = "Live",
        )
        val ch2 = Channel(
            id = 2,
            name = "Global Sports",
            url = "https://cdn.example.com/sports.m3u8",
            streamType = "hls",
            country = "US",
            countryName = "United States",
            flag = "🇺🇸",
            regions = listOf("North America"),
            categoryNames = listOf("Sports"),
            languages = listOf("English"),
            resolution = "720p",
            resNum = 720,
            collections = listOf("sports", "english"),
            status = "offline",
            statusReason = "Timeout",
        )
        return Catalog(
            meta = CatalogMeta(totalChannels = 2, activeChannels = 1, offlineChannels = 1),
            collections = listOf(
                CollectionDef("indian-news", "Indian News", "📰", "indian", 1),
                CollectionDef("sports", "Live Sports", "⚽", "global", 1),
            ),
            languages = listOf(FacetItem("Hindi", 1), FacetItem("English", 1)),
            countries = listOf(CountryFacet("India", "IN", "🇮🇳", 1), CountryFacet("United States", "US", "🇺🇸", 1)),
            regions = listOf(FacetItem("South Asia", 1), FacetItem("North America", 1)),
            categories = listOf(FacetItem("News", 1), FacetItem("Sports", 1)),
            channels = listOf(ch1, ch2),
        )
    }

    @Test
    fun homeScreen_touchClicksNavigateAndPlayChannel() {
        val catalog = sampleCatalog()
        var navigatedTab: NavTab? = null
        var openedCollection: String? = null
        var playedChannel: Channel? = null

        val uiState = MainUiState(
            isLoading = false,
            catalog = catalog,
            homeRows = listOf(
                HomeRow("indian-news", "Indian News", "📰", listOf(catalog.channels[0])),
            ),
        )

        composeRule.setContent {
            StreamSphereTvTheme {
                HomeScreen(
                    uiState = uiState,
                    onPlayChannel = { ch, _ -> playedChannel = ch },
                    onOpenCollection = { openedCollection = it },
                    onNavigateTab = { navigatedTab = it },
                    onSyncClick = {},
                )
            }
        }

        composeRule.onNodeWithText("Browse All").performClick()
        assertEquals(NavTab.BROWSE, navigatedTab)

        composeRule.onNodeWithText("📰 Indian News (1)").performClick()
        assertEquals("indian-news", openedCollection)

        composeRule.onNodeWithText("4TV News").performClick()
        assertEquals(1, playedChannel?.id)
    }

    @Test
    fun browseScreen_filterButtonsOpenPickerAndToggleChipsFilterChannels() {
        val catalog = sampleCatalog()
        var currentFilter by mutableStateOf(FilterState())
        var playedChannel: Channel? = null

        composeRule.setContent {
            StreamSphereTvTheme {
                val filtered = catalog.channels.filter { ch ->
                    (!currentFilter.activeOnly || !ch.isOffline) &&
                        (currentFilter.language.isEmpty() || currentFilter.language in ch.languages)
                }
                BrowseScreen(
                    uiState = MainUiState(
                        isLoading = false,
                        catalog = catalog,
                        currentTab = NavTab.BROWSE,
                        filter = currentFilter,
                        filteredChannels = filtered,
                    ),
                    onPlayChannel = { ch, _ -> playedChannel = ch },
                    onUpdateFilter = { transform -> currentFilter = transform(currentFilter) },
                    onResetFilters = { currentFilter = FilterState() },
                    onCheckVisible = {},
                )
            }
        }

        // Open Language picker by tapping it and select Hindi
        composeRule.onNodeWithText("Language: All ▾").performClick()
        composeRule.onNodeWithText("Select Language").assertIsDisplayed()
        composeRule.onNodeWithText("Hindi").performClick()
        assertEquals("Hindi", currentFilter.language)

        // Toggle Active Only chip
        composeRule.onNodeWithText("Active Only").performClick()
        assertTrue(currentFilter.activeOnly)

        // Tap channel card to start playback
        composeRule.onNodeWithText("4TV News").performClick()
        assertEquals(1, playedChannel?.id)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun appControls_alsoRespondToTvDpadEnter() {
        var clicked = false
        composeRule.setContent {
            StreamSphereTvTheme {
                com.streamsphere.tv.ui.components.AppButton(
                    onClick = { clicked = true },
                ) {
                    androidx.compose.material3.Text("TV Remote Action")
                }
            }
        }

        val node = composeRule.onNodeWithText("TV Remote Action")
        node.requestFocus()
        node.performKeyInput { pressKey(Key.Enter) }
        assertTrue(clicked)
    }
}
