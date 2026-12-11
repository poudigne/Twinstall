package io.github.poudigne.twinstall.ui.browse

import io.github.poudigne.twinstall.catalog.AppSource
import io.github.poudigne.twinstall.catalog.Catalog
import io.github.poudigne.twinstall.catalog.CatalogApp
import io.github.poudigne.twinstall.catalog.Category
import io.github.poudigne.twinstall.catalog.DualScreen
import java.time.Instant

/** Small catalog shared by the browser UI tests. No icons, so no network is involved. */
internal object TestApps {
    fun app(
        id: String,
        category: Category,
        name: String = id.replaceFirstChar { it.uppercase() },
        dualScreen: DualScreen = DualScreen.NONE,
        tags: List<String> = emptyList(),
        source: AppSource = AppSource.GitHub("owner/$id", "\\.apk$", false),
    ) = CatalogApp(
        id = id, name = name, packageName = "com.example.${id.replace("-", "")}", category = category,
        description = "Description of $name", dualScreen = dualScreen,
        setup = "Supply **your own** ROM of $name.", minSdk = 29, homepage = "https://example.com/$id",
        source = source, tags = tags,
    )

    val apps = listOf(
        app("pokedaisy", Category.GAME, "PokeDaisy", DualScreen.NATIVE, listOf("pokemon"),
            AppSource.Html("https://www.pokedaisy.com/releases/latest", "a", "(a)"))
            .copy(screenshots = listOf("https://example.com/p1.png", "https://example.com/p2.png", "https://example.com/p3.png")),
        app("melonds", Category.EMULATOR, "melonDS", DualScreen.OPTIONAL, listOf("nds")),
        app("azahar", Category.EMULATOR, "Azahar", DualScreen.OPTIONAL, listOf("3ds")),
        app("launcher", Category.APP, "Duo Launcher", DualScreen.NATIVE),
    )

    val catalog = Catalog(schemaVersion = 1, updatedAt = Instant.parse("2026-12-11T00:00:00Z"), apps = apps)
}
