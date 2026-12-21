package io.github.poudigne.twinstall.catalog

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogParserTest {
    private fun entry(id: String, source: String = GITHUB_SOURCE, extra: String = "", category: String = "game") = """
        {
          "id": "$id", "name": "App $id", "packageName": "com.example.$id",
          "category": "$category", "description": "d", "dualScreen": "native",
          "setup": "Your own ROM.", "minSdk": 29, "homepage": "https://example.com",
          "source": $source $extra
        }
    """

    private fun document(vararg entries: String, schemaVersion: Int = 1) = """
        { "schemaVersion": $schemaVersion, "updatedAt": "2026-12-11T00:00:00Z", "apps": [${entries.joinToString(",")}] }
    """

    private fun success(text: String) = CatalogParser.parse(text) as CatalogParser.Result.Success

    @Test
    fun parsesValidDocumentWithBothSourceTypes() {
        val catalog = success(document(entry("one"), entry("two", HTML_SOURCE))).catalog

        assertEquals(1, catalog.schemaVersion)
        assertEquals(Instant.parse("2026-12-11T00:00:00Z"), catalog.updatedAt)
        assertEquals(listOf("one", "two"), catalog.apps.map { it.id })
        assertEquals(0, catalog.skippedEntries)
        assertEquals(AppSource.GitHub("example/app", "^app-.*\\.apk$", false), catalog.apps[0].source)
        assertEquals(
            AppSource.Html("https://example.com/latest", "App-[0-9.]+\\.apk", "App-([0-9.]+)\\.apk"),
            catalog.apps[1].source,
        )
        assertEquals(Category.GAME, catalog.apps[0].category)
        assertEquals(DualScreen.NATIVE, catalog.apps[0].dualScreen)
    }

    @Test
    fun ignoresUnknownFields() {
        val catalog = success(document(entry("one", extra = """, "futureField": {"x": 1}"""))).catalog
        assertEquals(listOf("one"), catalog.apps.map { it.id })
    }

    @Test
    fun skipsEntryWithUnknownSourceType() {
        val gitlab = """{ "type": "gitlab", "project": "a/b" }"""
        val catalog = success(document(entry("one"), entry("two", gitlab), entry("three"))).catalog

        assertEquals(listOf("one", "three"), catalog.apps.map { it.id })
        assertEquals(1, catalog.skippedEntries)
    }

    @Test
    fun parsesPageModWithoutPackageName() {
        val mod = """
            {
              "id": "stardual", "name": "Stardual Valley", "category": "mod", "description": "d",
              "dualScreen": "native", "setup": "s", "minSdk": 29, "homepage": "https://example.com",
              "source": { "type": "page", "url": "https://www.nexusmods.com/stardewvalley/mods/55498" }
            }
        """
        val app = success(document(mod)).catalog.apps.single()

        assertEquals(AppSource.Page("https://www.nexusmods.com/stardewvalley/mods/55498"), app.source)
        assertEquals("nexusmods.com", (app.source as AppSource.Page).host)
        assertEquals(Category.MOD, app.category)
        assertEquals("", app.packageName)
        assertTrue(app.isDownloadPage)
        assertTrue(app.isLinkOnly)
    }

    @Test
    fun pageAppWithPackageNameIsNotLinkOnly() {
        val app = success(document(entry("one", """{ "type": "page", "url": "https://example.com/dl" }"""))).catalog.apps.single()

        assertTrue(app.isDownloadPage)
        assertEquals(false, app.isLinkOnly)
        assertEquals("example.com", (app.source as AppSource.Page).host)
    }

    @Test
    fun skipsGitHubEntryWithoutPackageName() {
        val noPackage = entry("two").replace(""""packageName": "com.example.two",""", "")
        val catalog = success(document(entry("one"), noPackage)).catalog

        assertEquals(listOf("one"), catalog.apps.map { it.id })
        assertEquals(1, catalog.skippedEntries)
    }

    @Test
    fun skipsBadEntriesAmongGoodOnes() {
        val missingFields = """{ "id": "broken" }"""
        val badRegex = """{ "type": "github", "repo": "a/b", "assetPattern": "(", "includePrerelease": false }"""
        val noVersionGroup = """{ "type": "html", "url": "https://x.com", "apkPattern": "a", "versionPattern": "a" }"""
        val catalog = success(
            document(
                entry("good"),
                missingFields,
                entry("unknown-category", category = "demo"),
                entry("bad-regex", badRegex),
                entry("no-group", noVersionGroup),
                "42",
            ),
        ).catalog

        assertEquals(listOf("good"), catalog.apps.map { it.id })
        assertEquals(5, catalog.skippedEntries)
    }

    @Test
    fun rejectsNonJson() {
        assertTrue(CatalogParser.parse("<html>502 Bad Gateway</html>") is CatalogParser.Result.Invalid)
        assertTrue(CatalogParser.parse("[1, 2]") is CatalogParser.Result.Invalid)
        assertTrue(CatalogParser.parse("""{ "schemaVersion": 1 }""") is CatalogParser.Result.Invalid)
    }

    @Test
    fun reportsNewerSchemaVersion() {
        val result = CatalogParser.parse(document(entry("one"), schemaVersion = 2))
        assertEquals(CatalogParser.Result.UnsupportedSchema(2), result)
    }

    private companion object {
        const val GITHUB_SOURCE =
            """{ "type": "github", "repo": "example/app", "assetPattern": "^app-.*\\.apk$", "includePrerelease": false }"""
        const val HTML_SOURCE =
            """{ "type": "html", "url": "https://example.com/latest", "apkPattern": "App-[0-9.]+\\.apk", "versionPattern": "App-([0-9.]+)\\.apk" }"""
    }
}
