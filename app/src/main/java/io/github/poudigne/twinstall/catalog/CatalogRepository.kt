package io.github.poudigne.twinstall.catalog

import java.io.File
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/** Where the catalog currently in use came from. */
enum class CatalogOrigin {
    /** Nothing usable yet. */
    NONE,

    /** The copy saved after the last successful download. */
    SAVED,

    /** The copy bundled in the APK at build time. */
    BUNDLED,
}

/** Outcome of the latest attempt to refresh the catalog from the network. */
enum class CatalogSync {
    LOADING,

    /** The published catalog was downloaded, or the server confirmed our copy is current. */
    LIVE,

    /** The network could not be reached. */
    OFFLINE,

    /** The server answered, but with an error or a document that isn't a valid catalog. */
    UPDATE_FAILED,

    /** The published catalog uses a newer format than this app understands. */
    NEEDS_APP_UPDATE,
}

data class CatalogState(
    val catalog: Catalog? = null,
    val origin: CatalogOrigin = CatalogOrigin.NONE,
    val sync: CatalogSync = CatalogSync.LOADING,
)

/**
 * Keeps a usable catalog available (catalog-sync spec): loads the saved or bundled copy,
 * whichever is newer, then refreshes from [url] with a conditional request. A new copy only
 * replaces the saved one after it parses successfully, and the file is replaced atomically.
 */
class CatalogRepository(
    private val url: String,
    private val client: OkHttpClient,
    private val storeDir: File,
    private val readBundled: () -> String?,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val _state = MutableStateFlow(CatalogState())
    val state: StateFlow<CatalogState> = _state.asStateFlow()

    private val mutex = Mutex()
    private val catalogFile get() = File(storeDir, CATALOG_FILE)
    private val etagFile get() = File(storeDir, ETAG_FILE)

    /** Loads the local copy on first use, then fetches the published catalog. */
    suspend fun refresh() = mutex.withLock {
        withContext(ioDispatcher) {
            if (_state.value.catalog == null) loadLocal()
            fetch()
        }
    }

    private fun loadLocal() {
        val saved = readCatalog { catalogFile.takeIf { it.isFile }?.readText() }
        val bundled = readCatalog(readBundled)
        _state.value = when {
            saved != null && (bundled == null || !bundled.updatedAt.isAfter(saved.updatedAt)) ->
                CatalogState(saved, CatalogOrigin.SAVED, CatalogSync.LOADING)
            bundled != null -> CatalogState(bundled, CatalogOrigin.BUNDLED, CatalogSync.LOADING)
            else -> CatalogState(null, CatalogOrigin.NONE, CatalogSync.LOADING)
        }
    }

    private fun readCatalog(read: () -> String?): Catalog? {
        val text = try {
            read()
        } catch (e: IOException) {
            null
        } ?: return null
        return (CatalogParser.parse(text) as? CatalogParser.Result.Success)?.catalog
    }

    private fun fetch() {
        val current = _state.value
        val request = Request.Builder().url(url).apply {
            // The saved ETag only describes the saved copy, so it is only sent while that copy is in use.
            val etag = if (current.origin == CatalogOrigin.SAVED) etagFile.takeIf { it.isFile }?.readText() else null
            if (!etag.isNullOrBlank()) header("If-None-Match", etag)
        }.build()

        val sync = try {
            client.newCall(request).execute().use { response ->
                when {
                    response.code == 304 -> CatalogSync.LIVE
                    !response.isSuccessful -> CatalogSync.UPDATE_FAILED
                    else -> {
                        val body = response.body.string()
                        when (val result = CatalogParser.parse(body)) {
                            is CatalogParser.Result.Success -> {
                                save(body, response.header("ETag"))
                                _state.value = CatalogState(result.catalog, CatalogOrigin.SAVED, CatalogSync.LIVE)
                                return
                            }
                            is CatalogParser.Result.UnsupportedSchema -> CatalogSync.NEEDS_APP_UPDATE
                            is CatalogParser.Result.Invalid -> CatalogSync.UPDATE_FAILED
                        }
                    }
                }
            }
        } catch (e: IOException) {
            CatalogSync.OFFLINE
        }
        _state.value = _state.value.copy(sync = sync)
    }

    private fun save(body: String, etag: String?) {
        storeDir.mkdirs()
        val temp = File(storeDir, "$CATALOG_FILE.tmp")
        temp.writeText(body)
        try {
            Files.move(temp.toPath(), catalogFile.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } catch (e: AtomicMoveNotSupportedException) {
            Files.move(temp.toPath(), catalogFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
        if (etag.isNullOrBlank()) etagFile.delete() else etagFile.writeText(etag)
    }

    companion object {
        const val CATALOG_FILE = "catalog.json"
        const val ETAG_FILE = "catalog.etag"

        /** Path of the bundled copy inside the APK assets (see the bundleCatalog Gradle task). */
        const val BUNDLED_ASSET = "catalog/catalog.json"
    }
}
