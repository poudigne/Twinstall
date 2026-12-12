package io.github.poudigne.twinstall.catalog

import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlatformTest {
    private fun entry(extra: String) = """
        {"schemaVersion": 1, "updatedAt": "2026-12-11T00:00:00Z", "apps": [{
          "id": "x", "name": "X", "packageName": "com.example.x", "category": "game", "description": "d",
          "dualScreen": "none", "setup": "s", "minSdk": 29, "homepage": "https://example.com",
          "source": {"type": "github", "repo": "a/b", "assetPattern": "x", "includePrerelease": false}
          $extra
        }]}
    """.trimIndent()

    private fun parse(extra: String): CatalogApp {
        val result = CatalogParser.parse(entry(extra)) as CatalogParser.Result.Success
        assertEquals(0, result.catalog.skippedEntries)
        return result.catalog.apps.single()
    }

    @Test
    fun appPlatformsMatchTheSchema() {
        val schema = Json.parseToJsonElement(File(checkNotNull(System.getProperty("twinstall.schemaFile"))).readText()).jsonObject
        val ids = schema["\$defs"]!!.jsonObject["platform"]!!.jsonObject["enum"]!!.jsonArray.map { it.jsonPrimitive.content }
        assertEquals(ids, Platform.entries.map { it.id })
    }

    @Test
    fun unknownPlatformsAreDropped() {
        assertEquals(listOf(Platform.N64), parse(""", "platforms": ["n64", "virtualboy"]""").platforms)
        assertTrue(parse("").platforms.isEmpty())
    }

    @Test
    fun missingOrUnknownStatusIsUntested() {
        assertEquals(Compatibility(), parse("").compatibility)
        assertEquals(CompatibilityStatus.UNTESTED, parse(""", "compatibility": {"status": "works"}""").compatibility.status)
        val broken = parse(""", "compatibility": {"status": "broken", "testedVersion": "v1", "note": "Crashes."}""").compatibility
        assertEquals(Compatibility(CompatibilityStatus.BROKEN, "v1", "Crashes."), broken)
    }
}
