package io.github.poudigne.twinstall.ui.browse

import io.github.poudigne.twinstall.catalog.CatalogOrigin
import io.github.poudigne.twinstall.catalog.CatalogState
import io.github.poudigne.twinstall.catalog.CatalogSync
import java.time.LocalDate
import java.time.ZoneOffset

/** What the home screen says about the catalog. Text comes from string resources (see HomeScreen). */
data class CatalogStatusLine(
    val kind: Kind,
    val appCount: Int = 0,
    /** The catalog's `updatedAt`, as a UTC date. */
    val date: LocalDate? = null,
) {
    enum class Kind { LOADING, LIVE, OFFLINE_SAVED, OFFLINE_BUNDLED, UPDATE_FAILED, NEEDS_APP_UPDATE, UNAVAILABLE }
}

fun catalogStatusLine(state: CatalogState): CatalogStatusLine {
    val catalog = state.catalog
        ?: return CatalogStatusLine(
            if (state.sync == CatalogSync.LOADING) CatalogStatusLine.Kind.LOADING else CatalogStatusLine.Kind.UNAVAILABLE,
        )
    val kind = when (state.sync) {
        CatalogSync.LOADING -> CatalogStatusLine.Kind.LOADING
        CatalogSync.LIVE -> CatalogStatusLine.Kind.LIVE
        CatalogSync.OFFLINE ->
            if (state.origin == CatalogOrigin.BUNDLED) CatalogStatusLine.Kind.OFFLINE_BUNDLED else CatalogStatusLine.Kind.OFFLINE_SAVED
        CatalogSync.UPDATE_FAILED -> CatalogStatusLine.Kind.UPDATE_FAILED
        CatalogSync.NEEDS_APP_UPDATE -> CatalogStatusLine.Kind.NEEDS_APP_UPDATE
    }
    return CatalogStatusLine(kind, catalog.apps.size, catalog.updatedAt.atZone(ZoneOffset.UTC).toLocalDate())
}
