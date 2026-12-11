package io.github.poudigne.twinstall.release

import io.github.poudigne.twinstall.catalog.AppSource
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class HtmlResolverTest {
    private val server = MockWebServer()
    private val resolver = HtmlResolver(OkHttpClient())

    // A page shaped like pokedaisy.com/releases/latest: relative links, the APK one among others.
    private val page = """
        <html><body>
          <a href="/">Home</a>
          <a class="btn" href='/dl/v1.7.0/PokeDaisy-1.7.0.apk'>Download</a>
          <a href="/dl/v1.6.0/PokeDaisy-1.6.0.apk">Previous</a>
        </body></html>
    """.trimIndent()

    private fun source(url: String) = AppSource.Html(
        url = url,
        apkPattern = "PokeDaisy-[0-9.]+\\.apk$",
        versionPattern = "PokeDaisy-([0-9.]+)\\.apk$",
    )

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.close()

    @Test
    fun relativeLinkAfterRedirectResolvesWithVersionAndSize() = runTest {
        server.enqueue(MockResponse.Builder().code(302).addHeader("Location", "/releases/v1.7.0").build())
        server.enqueue(MockResponse.Builder().code(200).body(page).build())
        server.enqueue(MockResponse.Builder().code(200).addHeader("Content-Length", "45000000").build())

        val r = (resolver.resolve(source(server.url("/releases/latest").toString())) as ResolveResult.Success).resolution
        assertEquals("1.7.0", r.version)
        assertEquals(server.url("/dl/v1.7.0/PokeDaisy-1.7.0.apk").toString(), r.apkUrl)
        assertEquals(45_000_000L, r.sizeBytes)
        server.takeRequest(); server.takeRequest()
        val head = server.takeRequest()
        assertEquals("HEAD", head.method)
    }

    @Test
    fun pageWithoutMatchingLinkIsPageChanged() = runTest {
        server.enqueue(MockResponse.Builder().code(200).body("<a href=\"/dl/PokeDaisy.zip\">zip</a>").build())
        assertEquals(ResolveResult.Failure(ResolutionError.PageChanged), resolver.resolve(source(server.url("/").toString())))
    }

    @Test
    fun serverErrorIsUnreachable() = runTest {
        server.enqueue(MockResponse.Builder().code(503).build())
        assertEquals(ResolveResult.Failure(ResolutionError.Unreachable(503)), resolver.resolve(source(server.url("/").toString())))
    }
}
