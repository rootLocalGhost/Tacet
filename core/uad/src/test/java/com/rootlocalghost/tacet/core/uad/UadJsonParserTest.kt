package com.rootlocalghost.tacet.core.uad

import com.rootlocalghost.tacet.core.uad.model.RemovalTier
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UadJsonParserTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val parser = UadJsonParser(json)

    @Test
    fun `parseToEntities parses UAD-ng map format accurately`() {
        val raw = """
            {
              "com.facebook.system": {
                "list": "Misc",
                "description": "Meta App Installer background service.",
                "dependencies": ["com.facebook.core"],
                "neededBy": ["com.facebook.appmanager"],
                "labels": ["Telemetry", "Installer"],
                "removal": "Recommended"
              },
              "com.google.android.webview": {
                "list": "google",
                "description": "Android System WebView provider.",
                "dependencies": [],
                "neededBy": ["com.android.settings"],
                "labels": ["Critical"],
                "removal": "Unsafe"
              }
            }
        """.trimIndent()

        val entities = parser.parseToEntities(raw, sourceId = "uad_ng", timestampMs = 12345L)
        assertEquals(2, entities.size)

        val fb = entities.first { it.packageName == "com.facebook.system" }
        assertEquals("uad_ng", fb.sourceId)
        assertEquals("Misc", fb.listCategory)
        assertEquals("Recommended", fb.removalTier)
        assertEquals(listOf("com.facebook.core"), parser.decodeStringList(fb.dependenciesJson))
        assertEquals(listOf("com.facebook.appmanager"), parser.decodeStringList(fb.neededByJson))
        assertEquals(listOf("Telemetry", "Installer"), parser.decodeStringList(fb.labelsJson))
        assertEquals(12345L, fb.updatedAtEpochMs)

        val webview = entities.first { it.packageName == "com.google.android.webview" }
        assertEquals("Google", webview.listCategory)
        assertEquals("Unsafe", webview.removalTier)
        assertEquals(listOf("com.android.settings"), parser.decodeStringList(webview.neededByJson))
    }

    @Test
    fun `parseToEntities parses unified community schema array and wrapped rules format`() {
        val raw = """
            [
              {
                "id": "com.samsung.android.bixby.agent",
                "listCategory": "oem",
                "description": "Samsung Bixby Voice assistant",
                "removalTier": "Recommended",
                "dependencies": ["com.samsung.android.bixby.wakeup"],
                "neededBy": [],
                "sourceName": "Samsung Community"
              },
              {
                "id": "",
                "list": "Misc",
                "description": "Invalid blank entry",
                "removal": "Recommended"
              }
            ]
        """.trimIndent()

        val entities = parser.parseToEntities(raw, sourceId = "community_samsung", timestampMs = 99L)
        assertEquals(1, entities.size)
        val bixby = entities.first()
        assertEquals("community_samsung", bixby.sourceId)
        assertEquals("com.samsung.android.bixby.agent", bixby.packageName)
        assertEquals("Oem", bixby.listCategory)
        assertEquals("Recommended", bixby.removalTier)
        assertEquals(listOf("com.samsung.android.bixby.wakeup"), parser.decodeStringList(bixby.dependenciesJson))
    }

    @Test
    fun `parseToEntities supports wrapped rules object`() {
        val raw = """
            {
              "rules": [
                {
                  "id": "com.miui.analytics",
                  "listCategory": "Oem",
                  "description": "Telemetry",
                  "removalTier": "Recommended"
                }
              ]
            }
        """.trimIndent()

        val entities = parser.parseToEntities(raw, sourceId = "custom_1", timestampMs = 50L)
        assertEquals(1, entities.size)
        assertEquals("com.miui.analytics", entities.first().packageName)
        assertEquals("custom_1", entities.first().sourceId)
    }

    @Test
    fun `decodeStringList handles blank or invalid JSON gracefully`() {
        assertTrue(parser.decodeStringList("").isEmpty())
        assertTrue(parser.decodeStringList("   ").isEmpty())
        assertTrue(parser.decodeStringList("{not-an-array}").isEmpty())
    }

    @Test
    fun `RemovalTier fromRaw maps case insensitively and handles unknown`() {
        assertEquals(RemovalTier.RECOMMENDED, RemovalTier.fromRaw("recommended"))
        assertEquals(RemovalTier.ADVANCED, RemovalTier.fromRaw(" Advanced "))
        assertEquals(RemovalTier.EXPERT, RemovalTier.fromRaw("EXPERT"))
        assertEquals(RemovalTier.UNSAFE, RemovalTier.fromRaw("Unsafe"))
        assertEquals(RemovalTier.UNKNOWN, RemovalTier.fromRaw(null))
        assertEquals(RemovalTier.UNKNOWN, RemovalTier.fromRaw("something_else"))
    }

    @Test
    fun `all bundled UAD and community asset JSON files parse cleanly`() {
        val assetRoot = java.io.File("src/main/assets")
        val assetFiles = listOf(
            "uad_lists.json" to "uad_ng",
            "lists/samsung_community.json" to "community_samsung",
            "lists/xiaomi_hyperos_community.json" to "community_xiaomi",
            "lists/pixel_community.json" to "community_pixel",
            "lists/transsion_infinix_tecno_community.json" to "community_transsion",
            "lists/bbk_coloros_oneplus_vivo_community.json" to "community_bbk",
            "lists/motorola_huawei_community.json" to "community_motorola_huawei",
        )

        var totalRules = 0
        for ((relativePath, sourceId) in assetFiles) {
            val file = java.io.File(assetRoot, relativePath)
            assertTrue("Missing asset $relativePath", file.exists())
            val entities = parser.parseToEntities(file.readText(), sourceId = sourceId, timestampMs = 1L)
            assertTrue("Expected rules in $relativePath", entities.isNotEmpty())
            totalRules += entities.size
        }
        assertTrue("Expected >130 offline rules across bundled lists, got $totalRules", totalRules > 130)
    }
}
