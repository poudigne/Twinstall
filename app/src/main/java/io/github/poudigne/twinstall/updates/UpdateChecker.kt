package io.github.poudigne.twinstall.updates

import io.github.poudigne.twinstall.apps.InstalledApp
import io.github.poudigne.twinstall.catalog.Catalog
import io.github.poudigne.twinstall.catalog.CatalogApp
import io.github.poudigne.twinstall.catalog.isDownloadPage
import io.github.poudigne.twinstall.release.Resolution
import io.github.poudigne.twinstall.release.ResolveResult
import io.github.poudigne.twinstall.selfupdate.SelfUpdate
import io.github.poudigne.twinstall.tracking.TrackedInstall
import io.github.poudigne.twinstall.tracking.updateAvailable

/** An installed app with a newer release (update-checks spec). */
data class FoundUpdate(val appId: String, val name: String, val version: String)

/**
 * One check's outcome: the updates found, and the apps whose latest release couldn't be looked up
 * (they keep what was notified for them, update-checks spec "Notify each release once").
 */
data class CheckResult(val found: List<FoundUpdate>, val unresolved: Set<String> = emptySet())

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
    /**
     * Records the latest release when the installed APK is that release (app-tracking spec, "Latest
     * release recognized by its hash"); returns the new record, or null.
     */
    private val recognize: suspend (CatalogApp, InstalledApp, TrackedInstall?, Resolution) -> TrackedInstall? = { _, _, _, _ -> null },
) {
    suspend fun check(): CheckResult {
        // Download page apps never have updates (app-tracking spec): not looked up at all.
        val apps = loadCatalog()?.apps.orEmpty().filterNot { it.isDownloadPage }
        if (apps.isEmpty()) return CheckResult(emptyList())
        val packages = apps.map { it.packageName }
        val installed = readInstalled(packages)
        val tracked = readTracked(packages.toSet(), installed)
        val skipped = readSkipped()
        val unresolved = mutableSetOf<String>()
        val found = apps.mapNotNull { app ->
            val installedApp = installed[app.packageName] ?: return@mapNotNull null
            val latest = (resolve(app) as? ResolveResult.Success)?.resolution
            if (latest == null) {
                unresolved += app.id
                return@mapNotNull null
            }
            val record = tracked[app.packageName]
            val recognized = if (SelfUpdate.isSelf(app)) null else recognize(app, installedApp, record, latest)
            val newer = updateAvailable(installedApp, recognized ?: record, latest, app.versionNamePattern) == true
            if (newer && skipped[app.packageName] != latest.version) {
                FoundUpdate(app.id, app.name, latest.version)
            } else {
                null
            }
        }
        return CheckResult(found, unresolved)
    }
}
