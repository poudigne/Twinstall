package io.github.poudigne.twinstall.selfupdate

import io.github.poudigne.twinstall.BuildConfig
import io.github.poudigne.twinstall.apps.InstalledApp
import io.github.poudigne.twinstall.apps.PrimaryAction
import io.github.poudigne.twinstall.apps.primaryAction
import io.github.poudigne.twinstall.catalog.AppSource
import io.github.poudigne.twinstall.catalog.Catalog
import io.github.poudigne.twinstall.catalog.CatalogApp
import io.github.poudigne.twinstall.catalog.CatalogState
import io.github.poudigne.twinstall.catalog.Category
import io.github.poudigne.twinstall.catalog.DualScreen
import io.github.poudigne.twinstall.install.DownloadState
import io.github.poudigne.twinstall.release.ReleaseInfo

/**
 * Twinstall's own release source (self-update spec). Hard-coded rather than read from the catalog,
 * so a broken catalog can never stop Twinstall from updating itself, and Twinstall isn't listed
 * among the apps it manages. It goes through the same resolver, download queue and installer as
 * catalog apps.
 */
object SelfUpdate {
    /** The release build's package. Dev builds (`.dev`) update the release app, never themselves. */
    const val RELEASE_PACKAGE = "io.github.poudigne.twinstall"
    const val REPO = "poudigne/Twinstall"
    const val ASSET_PATTERN = "^twinstall-v[0-9.]+\\.apk$"

    val app = CatalogApp(
        id = "twinstall-self",
        name = "Twinstall",
        packageName = RELEASE_PACKAGE,
        category = Category.TOOL,
        description = "",
        dualScreen = DualScreen.NATIVE,
        setup = "",
        minSdk = 29,
        homepage = "https://github.com/$REPO",
        source = AppSource.GitHub(repo = REPO, assetPattern = ASSET_PATTERN, includePrerelease = false),
    )

    /** The running copy. */
    val installed = InstalledApp(BuildConfig.APPLICATION_ID, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE.toLong())

    /** Whether [app] is Twinstall, release or dev build (an old saved catalog may still list it). */
    fun isSelf(app: CatalogApp): Boolean = app.packageName == RELEASE_PACKAGE || app.packageName == BuildConfig.APPLICATION_ID
}

/** [this] catalog state without Twinstall's own entry. */
fun CatalogState.withoutSelf(): CatalogState {
    val catalog = catalog ?: return this
    if (catalog.apps.none(SelfUpdate::isSelf)) return this
    return copy(catalog = catalog.copy(apps = catalog.apps.filterNot(SelfUpdate::isSelf)))
}

/** [this] catalog plus Twinstall's own source, for the background check. */
fun Catalog.withSelf(): Catalog = copy(apps = apps.filterNot(SelfUpdate::isSelf) + SelfUpdate.app)

/** What About shows (self-update spec, "About"). */
data class SelfUpdateState(
    val versionName: String = BuildConfig.VERSION_NAME,
    val release: ReleaseInfo? = null,
    val download: DownloadState? = null,
    /** A check started from About is running. */
    val checking: Boolean = false,
    /** When the last check started from About finished. */
    val checkedAt: java.time.Instant? = null,
) {
    /** UPDATE, CANCEL, BUSY or OPEN (up to date, or not known yet). */
    val action: PrimaryAction get() = primaryAction(SelfUpdate.installed, release, download)

    val latestVersion: String? get() = (release as? ReleaseInfo.Resolved)?.resolution?.version

    val updateAvailable: Boolean get() = action == PrimaryAction.UPDATE
}
