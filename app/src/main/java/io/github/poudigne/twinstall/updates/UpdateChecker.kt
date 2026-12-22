package io.github.poudigne.twinstall.updates

import io.github.poudigne.twinstall.apps.InstalledApp
import io.github.poudigne.twinstall.catalog.Catalog
import io.github.poudigne.twinstall.catalog.CatalogApp
import io.github.poudigne.twinstall.catalog.isDownloadPage
import io.github.poudigne.twinstall.release.ResolveResult
import io.github.poudigne.twinstall.tracking.TrackedInstall
import io.github.poudigne.twinstall.tracking.updateAvailable

/** An installed app with a newer release (update-checks spec). */
data class FoundUpdate(val appId: String, val name: String, val version: String)

/**
 * One background update check (update-checks spec): the catalog (saved copy when offline), the
 * installed catalog apps, their tracking records, and each one's latest release, with the same
 * update rules as the browser, skipped releases included.
 */
class UpdateChecker(
    private val loadCatalog: suspend () -> Catalog?,
    private val readInstalled: suspend (packages: Collection<String>) -> Map<String, InstalledApp>,
    /** Prunes records of the [checked] packages against [installed], then returns the records. */
    private val readTracked: suspend (checked: Set<String>, installed: Map<String, InstalledApp>) -> Map<String, TrackedInstall>,
    private val resolve: suspend (CatalogApp) -> ResolveResult,
    /** Skipped releases (tag by package name): never announced (app-tracking spec, "Skip this version"). */
    private val readSkipped: () -> Map<String, String> = { emptyMap() },
) {
    suspend fun check(): List<FoundUpdate> {
        // Download page apps never have updates (app-tracking spec): not looked up at all.
        val apps = loadCatalog()?.apps.orEmpty().filterNot { it.isDownloadPage }
        if (apps.isEmpty()) return emptyList()
        val packages = apps.map { it.packageName }
        val installed = readInstalled(packages)
        val tracked = readTracked(packages.toSet(), installed)
        val skipped = readSkipped()
        return apps.mapNotNull { app ->
            val installedApp = installed[app.packageName] ?: return@mapNotNull null
            val latest = (resolve(app) as? ResolveResult.Success)?.resolution ?: return@mapNotNull null
            val newer = updateAvailable(installedApp, tracked[app.packageName], latest, app.versionNamePattern) == true
            if (newer && skipped[app.packageName] != latest.version) {
                FoundUpdate(app.id, app.name, latest.version)
            } else {
                null
            }
        }
    }
}
