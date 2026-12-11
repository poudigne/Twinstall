package io.github.poudigne.twinstall.catalog

import java.io.File
import java.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogRepositoryTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val server = MockWebServer()
    private val client = OkHttpClient()
    private lateinit var storeDir: File

    @Before
    fun setUp() {
        server.start()
        storeDir = tmp.newFolder("catalog")
    }

    @After
    fun tearDown() {
        server.close()
    }

    private fun doc(date: String, vararg ids: String, schemaVersion: Int = 1) = """
        { "schemaVersion": $schemaVersion, "updatedAt": "${date}T00:00:00Z", "apps": [${ids.joinToString(",") { app(it) }}] }
    """.trimIndent()

    private fun app(id: String) = """
        { "id": "$id", "name": "$id", "packageName": "com.example.${id.replace("-", "")}", "category": "game",
          "description": "d", "dualScreen": "none", "setup": "s", "minSdk": 29, "homepage": "https://example.com",
          "source": { "type": "github", "repo": "a/b", "assetPattern": "\\.apk$", "includePrerelease": false } }
    """

    private fun repository(bundled: String? = doc("2026-12-01", "bundled"), dispatcher: TestDispatcher) =
        CatalogRepository(
            url = server.url("/catalog/catalog.json").toString(),
            client = client,
            storeDir = storeDir,
            readBundled = { bundled },
            ioDispatcher = dispatcher,
        )

    private fun response(code: Int, body: String = "", etag: String? = null) = MockResponse.Builder()
        .code(code)
        .body(body)
        .apply { if (etag != null) addHeader("ETag", etag) }
        .build()

    private fun savedText() = File(storeDir, CatalogRepository.CATALOG_FILE).takeIf { it.isFile }?.readText()
    private fun savedEtag() = File(storeDir, CatalogRepository.ETAG_FILE).takeIf { it.isFile }?.readText()
    private fun ids(state: CatalogState) = state.catalog?.apps?.map { it.id }

    @Test
    fun downloadsAndSavesNewCatalog() = runTest {
        val body = doc("2026-12-11", "one", "two")
        server.enqueue(response(200, body, etag = "\"v2\""))
        val repo = repository(dispatcher = UnconfinedTestDispatcher(testScheduler))

        repo.refresh()

        val state = repo.state.value
        assertEquals(CatalogSync.LIVE, state.sync)
        assertEquals(CatalogOrigin.SAVED, state.origin)
        assertEquals(listOf("one", "two"), ids(state))
        assertEquals(Instant.parse("2026-12-11T00:00:00Z"), state.catalog?.updatedAt)
        assertEquals(body, savedText())
        assertEquals("\"v2\"", savedEtag())
        assertNull("first request has no saved copy to validate", server.takeRequest().headers["If-None-Match"])
    }

    @Test
    fun notModifiedKeepsSavedCopyAndSendsEtag() = runTest {
        File(storeDir, CatalogRepository.CATALOG_FILE).writeText(doc("2026-12-10", "saved"))
        File(storeDir, CatalogRepository.ETAG_FILE).writeText("\"v1\"")
        server.enqueue(response(304))
        val repo = repository(dispatcher = UnconfinedTestDispatcher(testScheduler))

        repo.refresh()

        val state = repo.state.value
        assertEquals(CatalogSync.LIVE, state.sync)
        assertEquals(CatalogOrigin.SAVED, state.origin)
        assertEquals(listOf("saved"), ids(state))
        assertEquals("\"v1\"", server.takeRequest().headers["If-None-Match"])
    }

    @Test
    fun networkErrorUsesSavedCopy() = runTest {
        val saved = doc("2026-12-10", "saved")
        File(storeDir, CatalogRepository.CATALOG_FILE).writeText(saved)
        server.close() // connection refused
        val repo = repository(dispatcher = UnconfinedTestDispatcher(testScheduler))

        repo.refresh()

        val state = repo.state.value
        assertEquals(CatalogSync.OFFLINE, state.sync)
        assertEquals(CatalogOrigin.SAVED, state.origin)
        assertEquals(listOf("saved"), ids(state))
        assertEquals(saved, savedText())
    }

    @Test
    fun networkErrorOnFirstLaunchUsesBundledCopy() = runTest {
        server.close()
        val repo = repository(dispatcher = UnconfinedTestDispatcher(testScheduler))

        repo.refresh()

        val state = repo.state.value
        assertEquals(CatalogSync.OFFLINE, state.sync)
        assertEquals(CatalogOrigin.BUNDLED, state.origin)
        assertEquals(listOf("bundled"), ids(state))
        assertNull(savedText())
    }

    @Test
    fun newerBundledCopyWinsOverOlderSavedCopy() = runTest {
        File(storeDir, CatalogRepository.CATALOG_FILE).writeText(doc("2026-11-01", "old-saved"))
        File(storeDir, CatalogRepository.ETAG_FILE).writeText("\"old\"")
        server.enqueue(response(304))
        val repo = repository(dispatcher = UnconfinedTestDispatcher(testScheduler))

        repo.refresh()

        assertEquals(listOf("bundled"), ids(repo.state.value))
        assertNull("the saved ETag doesn't describe the bundled copy", server.takeRequest().headers["If-None-Match"])
    }

    @Test
    fun corruptBodyKeepsPreviousCopy() = runTest {
        val saved = doc("2026-12-10", "saved")
        File(storeDir, CatalogRepository.CATALOG_FILE).writeText(saved)
        File(storeDir, CatalogRepository.ETAG_FILE).writeText("\"v1\"")
        server.enqueue(response(200, "<html>oops</html>", etag = "\"broken\""))
        val repo = repository(dispatcher = UnconfinedTestDispatcher(testScheduler))

        repo.refresh()

        val state = repo.state.value
        assertEquals(CatalogSync.UPDATE_FAILED, state.sync)
        assertEquals(listOf("saved"), ids(state))
        assertEquals(saved, savedText())
        assertEquals("\"v1\"", savedEtag())
    }

    @Test
    fun serverErrorKeepsPreviousCopy() = runTest {
        server.enqueue(response(503))
        val repo = repository(dispatcher = UnconfinedTestDispatcher(testScheduler))

        repo.refresh()

        val state = repo.state.value
        assertEquals(CatalogSync.UPDATE_FAILED, state.sync)
        assertEquals(CatalogOrigin.BUNDLED, state.origin)
        assertNull(savedText())
    }

    @Test
    fun newerSchemaKeepsCurrentCopyAndAsksForAppUpdate() = runTest {
        val saved = doc("2026-12-10", "saved")
        File(storeDir, CatalogRepository.CATALOG_FILE).writeText(saved)
        server.enqueue(response(200, doc("2026-12-11", "future", schemaVersion = 2)))
        val repo = repository(dispatcher = UnconfinedTestDispatcher(testScheduler))

        repo.refresh()

        val state = repo.state.value
        assertEquals(CatalogSync.NEEDS_APP_UPDATE, state.sync)
        assertEquals(listOf("saved"), ids(state))
        assertEquals(saved, savedText())
    }

    @Test
    fun unreadableBundleAndNoSavedCopyLeavesNoCatalog() = runTest {
        server.close()
        val repo = repository(bundled = null, dispatcher = UnconfinedTestDispatcher(testScheduler))

        repo.refresh()

        val state = repo.state.value
        assertEquals(CatalogSync.OFFLINE, state.sync)
        assertEquals(CatalogOrigin.NONE, state.origin)
        assertNull(state.catalog)
        assertFalse(File(storeDir, "${CatalogRepository.CATALOG_FILE}.tmp").exists())
    }
}
