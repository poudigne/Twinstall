package io.github.poudigne.twinstall.release

import io.github.poudigne.twinstall.catalog.AppSource
import java.io.IOException
import java.net.UnknownHostException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Latest release of an `html` catalog source (release-resolution spec; same rules as
 * catalog/tools/check_sources.py): every `href` on the page, resolved against the page's final
 * URL (after redirects), and the first one `apkPattern` matches. The version is group 1 of
 * `versionPattern` on that link. The size comes from a HEAD request, when the server reports it.
 */
class HtmlResolver(private val client: OkHttpClient) {
    suspend fun resolve(source: AppSource.Html): ResolveResult = withContext(Dispatchers.IO) {
        try {
            val (pageUrl, body) = client.newCall(Request.Builder().url(source.url).build()).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext ResolveResult.Failure(ResolutionError.Unreachable(response.code))
                }
                response.request.url to response.body.string()
            }
            val apk = findApk(pageUrl, body, source)
                ?: return@withContext ResolveResult.Failure(ResolutionError.PageChanged)
            ResolveResult.Success(apk.copy(sizeBytes = contentLength(apk.apkUrl)))
        } catch (e: UnknownHostException) {
            ResolveResult.Failure(ResolutionError.Offline)
        } catch (e: IOException) {
            ResolveResult.Failure(ResolutionError.Unreachable())
        } catch (e: IllegalArgumentException) {
            ResolveResult.Failure(ResolutionError.Unreachable())
        }
    }

    private fun contentLength(url: String): Long? = try {
        client.newCall(Request.Builder().url(url).head().build()).execute().use { response ->
            if (response.isSuccessful) response.header("Content-Length")?.toLongOrNull()?.takeIf { it > 0 } else null
        }
    } catch (e: IOException) {
        null
    }

    companion object {
        private val HREF = Regex("""href\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)

        /** The rule itself, separate from the network for tests. Size is not known here. */
        fun findApk(pageUrl: HttpUrl, html: String, source: AppSource.Html): Resolution? {
            val apkPattern = Regex(source.apkPattern)
            val versionPattern = Regex(source.versionPattern)
            for (match in HREF.findAll(html)) {
                val href = match.groupValues[1].trim().replace("&amp;", "&")
                val absolute = pageUrl.resolve(href)?.toString() ?: continue
                if (!apkPattern.containsMatchIn(absolute)) continue
                // A link that matches apkPattern but not versionPattern means the page changed shape.
                val version = versionPattern.find(absolute)?.groupValues?.getOrNull(1) ?: return null
                return Resolution(version = version, apkUrl = absolute)
            }
            return null
        }
    }
}
