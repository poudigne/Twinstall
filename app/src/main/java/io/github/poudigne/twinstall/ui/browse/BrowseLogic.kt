package io.github.poudigne.twinstall.ui.browse

import io.github.poudigne.twinstall.catalog.CatalogApp
import io.github.poudigne.twinstall.catalog.Category
import java.text.Normalizer
import java.util.Locale

/** The category tabs, in display order. [category] is null for "All". */
enum class BrowseCategory(val category: Category?) {
    ALL(null),
    GAMES(Category.GAME),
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
 */
fun filterApps(apps: List<CatalogApp>, category: BrowseCategory, query: String): List<CatalogApp> {
    val words = fold(query).split(Regex("\\s+")).filter { it.isNotEmpty() }
    return apps.filter { app ->
        (category.category == null || app.category == category.category) &&
            (words.isEmpty() || searchableText(app).let { text -> words.all { it in text } })
    }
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
