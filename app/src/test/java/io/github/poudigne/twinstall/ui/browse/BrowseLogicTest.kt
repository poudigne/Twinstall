package io.github.poudigne.twinstall.ui.browse

import io.github.poudigne.twinstall.catalog.AppSource
import io.github.poudigne.twinstall.catalog.CatalogApp
import io.github.poudigne.twinstall.catalog.Category
import io.github.poudigne.twinstall.catalog.DualScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BrowseLogicTest {
    private fun app(id: String, category: Category, name: String = id, description: String = "", tags: List<String> = emptyList()) =
        CatalogApp(
            id = id, name = name, packageName = "com.example.${id.replace("-", "")}", category = category,
            description = description, dualScreen = DualScreen.NONE, setup = "s", minSdk = 29,
            homepage = "https://example.com", source = AppSource.GitHub("a/b", "x", false), tags = tags,
        )

    private val apps = listOf(
        app("pokedaisy", Category.GAME, "PokeDaisy", "Companion for Pokémon games", listOf("pokemon", "gba")),
        app("melonds", Category.EMULATOR, "melonDS", "Nintendo DS emulator", listOf("nds")),
        app("azahar", Category.EMULATOR, "Azahar", "3DS emulator based on Citra", listOf("3ds")),
        app("soh", Category.GAME, "Ship of Harkinian", "Ocarina of Time port", listOf("port", "zelda")),
        app("launcher", Category.APP, "Duo Launcher", "Dual-screen launcher", listOf("launcher")),
    )

    private fun ids(category: BrowseCategory, query: String = "") = filterApps(apps, category, query).map { it.id }

    @Test
    fun allKeepsCatalogOrder() = assertEquals(listOf("pokedaisy", "melonds", "azahar", "soh", "launcher"), ids(BrowseCategory.ALL))

    @Test
    fun filtersEachCategory() {
        assertEquals(listOf("pokedaisy", "soh"), ids(BrowseCategory.GAMES))
        assertEquals(listOf("melonds", "azahar"), ids(BrowseCategory.EMULATORS))
        assertEquals(listOf("launcher"), ids(BrowseCategory.APPS))
        assertEquals(emptyList<String>(), ids(BrowseCategory.TOOLS))
        assertEquals(emptyList<String>(), ids(BrowseCategory.MODS))
    }

    @Test
    fun modsTabListsModsAndLinkOnlyModsAreNeverInstalled() {
        val mod = app("stardual", Category.MOD, "Stardual Valley").copy(packageName = "", source = AppSource.Page("https://www.nexusmods.com/m/1"))
        assertEquals(listOf("stardual"), filterApps(apps + mod, BrowseCategory.MODS, "").map { it.id })
        // Even with an empty package "installed" (it never is), a link-only entry isn't in Installed.
        assertEquals(emptyList<String>(), filterApps(listOf(mod), BrowseCategory.INSTALLED, "", installedPackages = setOf("com.example.melonds")).map { it.id })
    }

    @Test
    fun everyWordMustMatch() {
        assertEquals(listOf("melonds", "azahar"), ids(BrowseCategory.ALL, "emulator"))
        assertEquals(listOf("azahar"), ids(BrowseCategory.ALL, "emulator   3ds"))
        assertEquals(emptyList<String>(), ids(BrowseCategory.ALL, "emulator zelda"))
    }

    @Test
    fun ignoresCaseAndAccents() {
        assertEquals(listOf("pokedaisy"), ids(BrowseCategory.ALL, "POKEMON"))
        assertEquals(listOf("pokedaisy"), ids(BrowseCategory.ALL, "pokémon"))
        assertEquals(listOf("melonds"), ids(BrowseCategory.ALL, "MelonDS"))
    }

    @Test
    fun matchesTags() = assertEquals(listOf("soh"), ids(BrowseCategory.ALL, "zelda"))

    @Test
    fun searchWithinCategory() {
        assertEquals(listOf("melonds", "azahar"), ids(BrowseCategory.EMULATORS, "ds"))
        assertEquals(emptyList<String>(), ids(BrowseCategory.GAMES, "ds"))
    }

    @Test
    fun blankQueryMatchesEverything() = assertEquals(ids(BrowseCategory.GAMES), ids(BrowseCategory.GAMES, "   "))

    @Test
    fun categoriesWrapAround() {
        assertEquals(BrowseCategory.INSTALLED, BrowseCategory.ALL.next())
        assertEquals(BrowseCategory.GAMES, BrowseCategory.INSTALLED.next())
        assertEquals(BrowseCategory.MODS, BrowseCategory.GAMES.next())
        assertEquals(BrowseCategory.EMULATORS, BrowseCategory.MODS.next())
        assertEquals(BrowseCategory.ALL, BrowseCategory.TOOLS.next())
        assertEquals(BrowseCategory.TOOLS, BrowseCategory.ALL.previous())
        assertEquals(BrowseCategory.EMULATORS, BrowseCategory.APPS.previous())
    }

    @Test
    fun selectionKeptMovedOrCleared() {
        val emulators = filterApps(apps, BrowseCategory.EMULATORS, "")
        assertEquals("azahar", resolveSelection("azahar", emulators))
        assertEquals("melonds", resolveSelection("soh", emulators))
        assertEquals("melonds", resolveSelection(null, emulators))
        assertNull(resolveSelection("azahar", emptyList()))
    }

    @Test
    fun installedTabListsInstalledAppsWithUpdatesFirst() {
        val apps = listOf(
            app("pokedaisy", Category.GAME),
            app("melonds", Category.EMULATOR),
            app("azahar", Category.EMULATOR),
            app("soh", Category.GAME),
        )
        val installed = setOf("com.example.pokedaisy", "com.example.azahar", "com.example.soh")
        val ids = filterApps(apps, BrowseCategory.INSTALLED, "", installed) { it.id == "soh" }.map { it.id }
        // soh has an update, so it comes first; the others keep catalog order; melonDS isn't installed.
        assertEquals(listOf("soh", "pokedaisy", "azahar"), ids)
        assertEquals(listOf("azahar"), filterApps(apps, BrowseCategory.INSTALLED, "azah", installed).map { it.id })
        assertEquals(emptyList<String>(), filterApps(apps, BrowseCategory.INSTALLED, "", emptySet()).map { it.id })
    }
}
