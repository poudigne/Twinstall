package io.github.poudigne.twinstall

import android.app.Application
import io.github.poudigne.twinstall.catalog.CatalogRepository
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient

/** Holds the app-wide singletons. Plain construction: no DI framework yet. */
class TwinstallApplication : Application() {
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
}
