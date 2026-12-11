package io.github.poudigne.twinstall.updates

import io.github.poudigne.twinstall.apps.InstalledApp
import io.github.poudigne.twinstall.catalog.Catalog
import io.github.poudigne.twinstall.catalog.CatalogApp
import io.github.poudigne.twinstall.release.ResolveResult
import io.github.poudigne.twinstall.tracking.TrackedInstall
import io.github.poudigne.twinstall.tracking.updateAvailable

/** An installed app with a newer release (update-checks spec). */
data class FoundUpdate(val appId: String, val name: String, val version: String)

/**
 * One background update check (update-checks spec): the catalog (saved copy when offline), the
 * installed catalog apps, their tracking records, and each one's latest release, with the same
 * update rules as the browser.
 */
class UpdateChecker(
    private val loadCatalog: suspend () -> Catalog?,
    private val readInstalled: suspend (packages: Collection<String>) -> Map<String, InstalledApp>,
    private val readTracked: suspend (installed: Map<String, InstalledApp>) -> Map<String, TrackedInstall>,
    private val resolve: suspend (CatalogApp) -> ResolveResult,
) {
    suspend fun check(): List<FoundUpdate> {
        val apps = loadCatalog()?.apps.orEmpty()
        if (apps.isEmpty()) return emptyList()
        val installed = readInstalled(apps.map { it.packageName })
        val tracked = readTracked(installed)
        return apps.mapNotNull { app ->
            val installedApp = installed[app.packageName] ?: return@mapNotNull null
            val latest = (resolve(app) as? ResolveResult.Success)?.resolution ?: return@mapNotNull null
            if (updateAvailable(installedApp, tracked[app.packageName], latest, app.versionNamePattern) == true) {
                FoundUpdate(app.id, app.name, latest.version)
            } else {
                null
            }
        }
    }
}
