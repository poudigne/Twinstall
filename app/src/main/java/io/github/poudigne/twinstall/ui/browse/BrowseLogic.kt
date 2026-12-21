package io.github.poudigne.twinstall.ui.browse

import io.github.poudigne.twinstall.catalog.CatalogApp
import io.github.poudigne.twinstall.catalog.CatalogState
import io.github.poudigne.twinstall.catalog.Category
import io.github.poudigne.twinstall.catalog.CompatibilityStatus
import java.text.Normalizer
import java.util.Locale

/** The category tabs, in display order. [category] is null for "All". */
enum class BrowseCategory(val category: Category?) {
    ALL(null),

    /** Installed catalog apps, whatever their category (catalog-browsing spec: the Installed tab). */
    INSTALLED(null),
    GAMES(Category.GAME),

    /** Mods for another game, often link-only (catalog-browsing spec). */
    MODS(Category.MOD),
    EMULATORS(Category.EMULATOR),
    APPS(Category.APP),
    TOOLS(Category.TOOL),
}

fun BrowseCategory.next(): BrowseCategory = BrowseCategory.entries[(ordinal + 1) % BrowseCategory.entries.size]

fun BrowseCategory.previous(): BrowseCategory =
    BrowseCategory.entries[(ordinal - 1 + BrowseCategory.entries.size) % BrowseCategory.entries.size]

/**
 * Apps of [category] matching [query], in catalog order. Every word of the query must appear
 * in the name, description or tags, ignoring case and accents ("pokemon" finds "Pokémon").
 * Installed keeps the apps in [installedPackages], those with an update ([hasUpdate]) first.
 */
fun filterApps(
    apps: List<CatalogApp>,
    category: BrowseCategory,
    query: String,
    installedPackages: Set<String> = emptySet(),
    hasUpdate: (CatalogApp) -> Boolean = { false },
): List<CatalogApp> {
    val words = fold(query).split(Regex("\\s+")).filter { it.isNotEmpty() }
    val matching = apps.filter { app ->
        (category.category == null || app.category == category.category) &&
            (category != BrowseCategory.INSTALLED || app.packageName in installedPackages) &&
            (words.isEmpty() || searchableText(app).let { text -> words.all { it in text } })
    }
    // sortedBy is stable: catalog order is kept within each group.
    return if (category == BrowseCategory.INSTALLED) matching.sortedBy { if (hasUpdate(it)) 0 else 1 } else matching
}

/** Keeps [previousId] selected while it is visible; otherwise selects the first visible app. */
fun resolveSelection(previousId: String?, visible: List<CatalogApp>): String? =
    previousId?.takeIf { id -> visible.any { it.id == id } } ?: visible.firstOrNull()?.id

private fun searchableText(app: CatalogApp): String =
    fold(listOf(app.name, app.description, app.tags.joinToString(" ")).joinToString("\n"))

/** Lowercase and strip accents: NFD, then drop combining marks. */
internal fun fold(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase(Locale.ROOT)

/** Whether [app] is shown: everything except broken entries that aren't installed. */
fun isShown(app: CatalogApp, installedPackages: Set<String>): Boolean =
    app.compatibility.status != CompatibilityStatus.BROKEN || app.packageName in installedPackages

/** [this] catalog state without broken entries that aren't installed. */
fun CatalogState.withoutHiddenBroken(installedPackages: Set<String>): CatalogState {
    val catalog = catalog ?: return this
    if (catalog.apps.all { isShown(it, installedPackages) }) return this
    return copy(catalog = catalog.copy(apps = catalog.apps.filter { isShown(it, installedPackages) }))
}
