package io.github.poudigne.twinstall

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import coil3.svg.SvgDecoder
import io.github.poudigne.twinstall.apps.InstalledApps
import io.github.poudigne.twinstall.catalog.CatalogRepository
import io.github.poudigne.twinstall.release.GitHubResolver
import io.github.poudigne.twinstall.release.HtmlResolver
import io.github.poudigne.twinstall.release.ReleaseRepository
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient

/** Holds the app-wide singletons. Plain construction: no DI framework yet. */
class TwinstallApplication : Application(), SingletonImageLoader.Factory {
    val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    val catalogRepository: CatalogRepository by lazy {
        CatalogRepository(
            url = BuildConfig.CATALOG_URL,
            client = httpClient,
            storeDir = File(filesDir, "catalog"),
            readBundled = {
                try {
                    assets.open(CatalogRepository.BUNDLED_ASSET).bufferedReader().use { it.readText() }
                } catch (e: IOException) {
                    null
                }
            },
        )
    }

    /** Latest releases of catalog apps; GitHub ETags and bodies are kept in filesDir/releases. */
    val releaseRepository: ReleaseRepository by lazy {
        ReleaseRepository(
            ReleaseRepository.router(
                GitHubResolver(httpClient, File(filesDir, "releases")),
                HtmlResolver(httpClient),
            ),
        )
    }

    val installedApps: InstalledApps by lazy { InstalledApps(packageManager) }

    /** Icons: Coil shares our OkHttp client, decodes SVG icons, and caches on disk (works offline once loaded). */
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory(callFactory = { httpClient }))
                add(SvgDecoder.Factory())
            }
            .crossfade(true)
            .build()
}
