package io.github.poudigne.twinstall.catalog

import java.io.File
import java.util.regex.Pattern
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Parses the real `catalog/catalog.json` with the app's own parser. CI's "Catalog valid" job
 * checks the schema with Python; this catches drift between the schema and the app model, and
 * regexes that Python accepts but java.util.regex (which the app uses) does not.
 */
class CatalogFileTest {
    private val file = File(checkNotNull(System.getProperty("twinstall.catalogFile")) { "twinstall.catalogFile not set" })

    @Test
    fun appParsesEveryEntryOfTheRealCatalog() {
        val result = CatalogParser.parse(file.readText())
        assertTrue("parse result: $result", result is CatalogParser.Result.Success)
        val catalog = (result as CatalogParser.Result.Success).catalog

        assertEquals("entries skipped by the app parser", 0, catalog.skippedEntries)
        assertTrue("catalog is empty", catalog.apps.isNotEmpty())
    }

    @Test
    fun everyPatternCompilesWithJavaRegex() {
        val catalog = (CatalogParser.parse(file.readText()) as CatalogParser.Result.Success).catalog
        for (app in catalog.apps) {
            when (val source = app.source) {
                is AppSource.GitHub -> Pattern.compile(source.assetPattern)
                is AppSource.Html -> {
                    Pattern.compile(source.apkPattern)
                    val groups = Pattern.compile(source.versionPattern).matcher("").groupCount()
                    assertTrue("${app.id}: versionPattern needs a capture group", groups >= 1)
                }
                is AppSource.Page -> Unit // no patterns: never resolved
            }
        }
    }
}
