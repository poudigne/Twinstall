package io.github.poudigne.twinstall.ui.browse

import io.github.poudigne.twinstall.catalog.AppSource
import io.github.poudigne.twinstall.catalog.Catalog
import io.github.poudigne.twinstall.catalog.CatalogApp
import io.github.poudigne.twinstall.catalog.CatalogOrigin
import io.github.poudigne.twinstall.catalog.CatalogState
import io.github.poudigne.twinstall.catalog.CatalogSync
import io.github.poudigne.twinstall.catalog.Category
import io.github.poudigne.twinstall.catalog.DualScreen
import io.github.poudigne.twinstall.ui.browse.CatalogStatusLine.Kind
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class CatalogStatusLineTest {
    private val catalog = Catalog(
        schemaVersion = 1,
        // 23:30 UTC: the date shown must be the UTC date, not shifted by the device time zone.
        updatedAt = Instant.parse("2026-12-11T23:30:00Z"),
        apps = List(3) { i ->
            CatalogApp(
                id = "app-$i", name = "App $i", packageName = "com.example.app$i", category = Category.GAME,
                description = "d", dualScreen = DualScreen.NONE, setup = "s", minSdk = 29,
                homepage = "https://example.com", source = AppSource.GitHub("a/b", "x", false),
            )
        },
    )
    private val date = LocalDate.of(2026, 12, 11)

    private fun line(sync: CatalogSync, origin: CatalogOrigin = CatalogOrigin.SAVED, withCatalog: Boolean = true) =
        catalogStatusLine(CatalogState(if (withCatalog) catalog else null, origin, sync))

    @Test
    fun live() = assertEquals(CatalogStatusLine(Kind.LIVE, 3, date), line(CatalogSync.LIVE))

    @Test
    fun offlineSaved() = assertEquals(CatalogStatusLine(Kind.OFFLINE_SAVED, 3, date), line(CatalogSync.OFFLINE))

    @Test
    fun offlineBundled() =
        assertEquals(CatalogStatusLine(Kind.OFFLINE_BUNDLED, 3, date), line(CatalogSync.OFFLINE, CatalogOrigin.BUNDLED))

    @Test
    fun updateFailed() = assertEquals(CatalogStatusLine(Kind.UPDATE_FAILED, 3, date), line(CatalogSync.UPDATE_FAILED))

    @Test
    fun needsAppUpdate() =
        assertEquals(CatalogStatusLine(Kind.NEEDS_APP_UPDATE, 3, date), line(CatalogSync.NEEDS_APP_UPDATE))

    @Test
    fun loadingWithAndWithoutLocalCopy() {
        assertEquals(CatalogStatusLine(Kind.LOADING), line(CatalogSync.LOADING, CatalogOrigin.NONE, withCatalog = false))
        assertEquals(CatalogStatusLine(Kind.LOADING, 3, date), line(CatalogSync.LOADING))
    }

    @Test
    fun noCatalogAtAll() =
        assertEquals(CatalogStatusLine(Kind.UNAVAILABLE), line(CatalogSync.OFFLINE, CatalogOrigin.NONE, withCatalog = false))
}
