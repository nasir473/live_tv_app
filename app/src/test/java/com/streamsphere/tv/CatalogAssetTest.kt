package com.streamsphere.tv

import com.streamsphere.tv.model.Catalog
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CatalogAssetTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Test
    fun bundledCatalogAsset_parsesAllChannelsCleanly() {
        val assetFile = listOf(
            File("src/main/assets/catalog.json"),
            File("app/src/main/assets/catalog.json"),
        ).first { it.exists() }

        val catalog = json.decodeFromString<Catalog>(assetFile.readText())
        assertTrue(catalog.meta.totalChannels > 10_000)
        assertEquals(catalog.meta.totalChannels, catalog.channels.size)
        assertEquals(16, catalog.collections.size)
        assertTrue(catalog.channels.any { it.status == "active" })
        assertTrue(catalog.channels.any { it.country == "IN" })
    }
}
