package io.github.poudigne.twinstall.release

import io.github.poudigne.twinstall.catalog.AppSource
import java.io.File
import java.time.Instant
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class GitHubResolverTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val server = MockWebServer()
    private lateinit var resolver: GitHubResolver

    private fun fixture(name: String) = javaClass.getResource("/release/$name")!!.readText()

    private val gbaduo = AppSource.GitHub("khumam/gba-duo", "^gbaduo-v[0-9.]+\\.apk$", includePrerelease = false)
    private val khdays = AppSource.GitHub("sonofskywalker3/khdays-358-android", "^khdays-358-android-.*\\.apk$", includePrerelease = true)

    @Before
    fun setUp() {
        server.start()
        resolver = GitHubResolver(OkHttpClient(), File(tmp.root, "releases"), apiBase = server.url("/").toString())
    }

    @After
    fun tearDown() = server.close()

    private fun ok(body: String, etag: String? = null) = MockResponse.Builder().code(200).body(body)
        .apply { if (etag != null) addHeader("ETag", etag) }.build()

    @Test
    fun newestMatchingReleaseWithSizeDigestAndDate() = runTest {
        server.enqueue(ok(fixture("gbaduo-releases.json")))
        val result = resolver.resolve(gbaduo) as ResolveResult.Success
        val r = result.resolution
        assertEquals("v1.0.6", r.version)
        assertEquals("https://github.com/khumam/gba-duo/releases/download/v1.0.6/gbaduo-v1.0.6.apk", r.apkUrl)
        assertEquals(11770954L, r.sizeBytes)
        assertEquals(64, r.sha256!!.length)
        assertEquals(Instant.parse(r.publishedAt.toString()), r.publishedAt)
        assertEquals("/repos/khumam/gba-duo/releases?per_page=30", server.takeRequest().target)
    }

    @Test
    fun prereleasesOnlyWhenAllowed() = runTest {
        server.enqueue(ok(fixture("khdays-releases.json")))
        assertEquals("android-0.1.5-beta14", (resolver.resolve(khdays) as ResolveResult.Success).resolution.version)

        server.enqueue(ok(fixture("khdays-releases.json")))
        val strict = khdays.copy(includePrerelease = false)
        assertEquals(ResolveResult.Failure(ResolutionError.NoMatchingApk), resolver.resolve(strict))
    }

    @Test
    fun notModifiedReusesTheStoredListAndSendsTheEtag() = runTest {
        server.enqueue(ok(fixture("gbaduo-releases.json"), etag = "\"abc\""))
        resolver.resolve(gbaduo)
        server.takeRequest()
        server.enqueue(MockResponse.Builder().code(304).build())

        val again = resolver.resolve(gbaduo) as ResolveResult.Success
        assertEquals("v1.0.6", again.resolution.version)
        assertEquals("\"abc\"", server.takeRequest().headers["If-None-Match"])
    }

    @Test
    fun rateLimitReportsTheResetTime() = runTest {
        server.enqueue(
            MockResponse.Builder().code(403).body("{}")
                .addHeader("X-RateLimit-Remaining", "0").addHeader("X-RateLimit-Reset", "1797000000").build(),
        )
        assertEquals(
            ResolveResult.Failure(ResolutionError.RateLimited(Instant.ofEpochSecond(1797000000))),
            resolver.resolve(gbaduo),
        )
    }

    @Test
    fun noMatchingAssetAndServerErrors() = runTest {
        server.enqueue(ok(fixture("gbaduo-releases.json")))
        assertEquals(ResolveResult.Failure(ResolutionError.NoMatchingApk), resolver.resolve(gbaduo.copy(assetPattern = "\\.xapk$")))

        server.enqueue(MockResponse.Builder().code(502).build())
        assertEquals(ResolveResult.Failure(ResolutionError.Unreachable(502)), resolver.resolve(gbaduo))
    }

    @Test
    fun draftsAreSkipped() {
        val releases = kotlinx.serialization.json.Json.parseToJsonElement(
            """[{"tag_name":"v2","draft":true,"prerelease":false,"assets":[{"name":"gbaduo-v2.apk","browser_download_url":"https://x/2"}]},
               {"tag_name":"v1","draft":false,"prerelease":false,"assets":[{"name":"gbaduo-v1.apk","browser_download_url":"https://x/1"}]}]""",
        ) as kotlinx.serialization.json.JsonArray
        val picked = GitHubResolver.pickRelease(releases, gbaduo.copy(assetPattern = "^gbaduo-v[0-9]+\\.apk$"))!!
        assertEquals("v1", picked.version)
        assertNull(picked.sha256)
    }

    @Test
    fun tokenIsSentAndARejectedOneFallsBackToAnonymous() = runTest {
        var rejected = 0
        val withToken = GitHubResolver(
            OkHttpClient(), File(tmp.root, "tok"), apiBase = server.url("/").toString(),
            token = { "ghp_secret" }, onTokenRejected = { rejected++ },
        )
        server.enqueue(ok(fixture("gbaduo-releases.json")))
        assertEquals("v1.0.6", (withToken.resolve(gbaduo) as ResolveResult.Success).resolution.version)
        assertEquals("Bearer ghp_secret", server.takeRequest().headers["Authorization"])
        assertEquals(0, rejected)

        server.enqueue(MockResponse.Builder().code(401).body("{}").build())
        server.enqueue(ok(fixture("gbaduo-releases.json")))
        assertEquals("v1.0.6", (withToken.resolve(gbaduo) as ResolveResult.Success).resolution.version)
        assertEquals("Bearer ghp_secret", server.takeRequest().headers["Authorization"])
        assertNull(server.takeRequest().headers["Authorization"])
        assertEquals(1, rejected)
    }

    @Test
    fun noTokenNoHeader() = runTest {
        server.enqueue(ok(fixture("gbaduo-releases.json")))
        resolver.resolve(gbaduo)
        assertNull(server.takeRequest().headers["Authorization"])
    }
}
