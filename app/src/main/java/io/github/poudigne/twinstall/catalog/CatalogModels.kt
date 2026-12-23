package io.github.poudigne.twinstall.catalog

import java.time.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A parsed catalog. See `catalog/schema.json` for the published format. */
data class Catalog(
    val schemaVersion: Int,
    val updatedAt: Instant,
    val apps: List<CatalogApp>,
    /** Entries that were present in the document but could not be used by this app version. */
    val skippedEntries: Int = 0,
)

@Serializable
data class CatalogApp(
    val id: String,
    val name: String,
    /**
     * Android application ID. Only a [AppSource.Page] entry may omit it (empty here): the entry is
     * then link-only and never matches an installed package (catalog-format spec).
     */
    val packageName: String = "",
    val category: Category,
    val description: String,
    val dualScreen: DualScreen,
    /** Markdown: what the user must supply (e.g. their own ROM dump) and how to set it up. */
    val setup: String,
    val minSdk: Int,
    val homepage: String,
    val source: AppSource,
    val icon: String? = null,
    val screenshots: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    /** Group 1 is the part of the installed version name to compare with release tags (catalog-format spec). */
    val versionNamePattern: String? = null,
    /** Games: where the playable version comes from. Emulators: the systems they play (catalog-format spec). */
    @Serializable(with = PlatformListSerializer::class)
    val platforms: List<Platform> = emptyList(),
    /** Status on the Retroid Pocket Duo; untested when missing (catalog-format spec). */
    val compatibility: Compatibility = Compatibility(),
)

/** Downloaded by the user from a page: never resolved, downloaded or updated by Twinstall. */
val CatalogApp.isDownloadPage: Boolean get() = source is AppSource.Page

/** A download page entry without a package name (e.g. a mod): never installed (app-install spec). */
val CatalogApp.isLinkOnly: Boolean get() = isDownloadPage && packageName.isEmpty()

@Serializable
enum class Category {
    @SerialName("game") GAME,
    @SerialName("emulator") EMULATOR,
    @SerialName("app") APP,
    @SerialName("tool") TOOL,
    @SerialName("mod") MOD,
}

@Serializable
enum class DualScreen {
    /** Built for two screens. */
    @SerialName("native") NATIVE,

    /** Can use a second screen as an option. */
    @SerialName("optional") OPTIONAL,

    /** Single screen only. */
    @SerialName("none") NONE,
}

/**
 * Where the latest APK and version of an app are found. The catalog never stores versions:
 * they are resolved from the source, so new releases need no catalog edit.
 */
@Serializable
sealed interface AppSource {
    /** Newest GitHub release (prereleases only if [includePrerelease]) with an asset matching [assetPattern]. */
    @Serializable
    @SerialName("github")
    data class GitHub(
        val repo: String,
        val assetPattern: String,
        val includePrerelease: Boolean,
        /**
         * Read the version from the asset name (group 1 of [assetPattern]) instead of the tag, and
         * take the highest version among matching releases. Only Twinstall's own source sets it
         * (its rolling `nightly` tag says nothing about the version); never read from a catalog.
         */
        @kotlinx.serialization.Transient
        val versionFromAsset: Boolean = false,
    ) : AppSource

    /**
     * The first link on the page at [url] whose target matches [apkPattern]. Group 1 of
     * [versionPattern] applied to that link is the version.
     */
    @Serializable
    @SerialName("html")
    data class Html(
        val url: String,
        val apkPattern: String,
        val versionPattern: String,
    ) : AppSource

    /**
     * A page where the user downloads the app themselves (e.g. behind a sign-in). Never fetched:
     * A opens it in the browser.
     */
    @Serializable
    @SerialName("page")
    data class Page(val url: String) : AppSource {
        /** The page's host without a leading `www.`, as shown in "Get it on <host>". */
        val host: String
            get() = (runCatching { java.net.URI(url).host }.getOrNull() ?: url).removePrefix("www.")
    }
}
