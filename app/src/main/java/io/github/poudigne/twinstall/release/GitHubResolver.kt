package io.github.poudigne.twinstall.release

import io.github.poudigne.twinstall.catalog.AppSource
import java.io.File
import java.io.IOException
import java.net.UnknownHostException
import java.time.Instant
import java.time.format.DateTimeParseException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Latest release of a `github` catalog source (release-resolution spec; same rules as
 * catalog/tools/check_sources.py): the newest non-draft release, prereleases only when allowed,
 * with an asset whose name matches `assetPattern`. The release list is fetched with an ETag kept
 * in [cacheDir], so an unchanged list costs a 304 and not a full response.
 */
class GitHubResolver(
    private val client: OkHttpClient,
    private val cacheDir: File,
    private val apiBase: String = "https://api.github.com/",
    /** The user's GitHub token, if any (app-settings spec); raises the rate limit. */
    private val token: () -> String? = { null },
    /** GitHub answered 401 to the token. */
    private val onTokenRejected: () -> Unit = {},
) {
    suspend fun resolve(source: AppSource.GitHub): ResolveResult = withContext(Dispatchers.IO) {
        val body = when (val fetched = fetchReleases(source.repo)) {
            is Fetch.Body -> fetched.json
            is Fetch.Error -> return@withContext ResolveResult.Failure(fetched.error)
        }
        val releases = try {
            Json.parseToJsonElement(body).jsonArray
        } catch (e: IllegalArgumentException) {
            return@withContext ResolveResult.Failure(ResolutionError.Unreachable())
        }
        pickRelease(releases, source)
            ?.let { ResolveResult.Success(it) }
            ?: ResolveResult.Failure(ResolutionError.NoMatchingApk)
    }

    private sealed interface Fetch {
        data class Body(val json: String) : Fetch
        data class Error(val error: ResolutionError) : Fetch
    }

    private fun fetchReleases(repo: String): Fetch {
        val withToken = token()
        if (withToken != null) {
            val fetched = fetchReleases(repo, withToken)
            if (fetched !is Fetch.Error || fetched.error != ResolutionError.Unreachable(401)) return fetched
            // Rejected (expired or revoked): report it and look up anonymously instead.
            onTokenRejected()
        }
        return fetchReleases(repo, null)
    }

    private fun fetchReleases(repo: String, bearer: String?): Fetch {
        val key = repo.replace('/', '_')
        val bodyFile = File(cacheDir, "$key.json")
        val etagFile = File(cacheDir, "$key.etag")
        val url = apiBase.toHttpUrl().newBuilder()
            .addPathSegments("repos/$repo/releases")
            .addQueryParameter("per_page", "30")
            .build()
        val request = Request.Builder().url(url)
            .header("Accept", "application/vnd.github+json")
            .apply {
                if (bearer != null) header("Authorization", "Bearer $bearer")
                if (bodyFile.isFile && etagFile.isFile) header("If-None-Match", etagFile.readText())
            }
            .build()
        return try {
            client.newCall(request).execute().use { response ->
                when {
                    response.code == 304 && bodyFile.isFile -> Fetch.Body(bodyFile.readText())
                    response.isSuccessful -> {
                        val text = response.body.string()
                        cacheDir.mkdirs()
                        bodyFile.writeText(text)
                        val etag = response.header("ETag")
                        if (etag.isNullOrBlank()) etagFile.delete() else etagFile.writeText(etag)
                        Fetch.Body(text)
                    }
                    (response.code == 403 || response.code == 429) && response.header("X-RateLimit-Remaining") == "0" -> {
                        val reset = response.header("X-RateLimit-Reset")?.toLongOrNull()?.let(Instant::ofEpochSecond)
                        Fetch.Error(ResolutionError.RateLimited(reset))
                    }
                    else -> Fetch.Error(ResolutionError.Unreachable(response.code))
                }
            }
        } catch (e: UnknownHostException) {
            Fetch.Error(ResolutionError.Offline)
        } catch (e: IOException) {
            Fetch.Error(ResolutionError.Unreachable())
        }
    }

    companion object {
        /** The rule itself, separate from the network for tests. [releases] is newest first. */
        fun pickRelease(releases: JsonArray, source: AppSource.GitHub): Resolution? {
            val pattern = Regex(source.assetPattern)
            for (element in releases) {
                val release = element as? JsonObject ?: continue
                if (release.bool("draft")) continue
                if (release.bool("prerelease") && !source.includePrerelease) continue
                val assets = release["assets"] as? JsonArray ?: continue
                val asset = assets.mapNotNull { it as? JsonObject }
                    .firstOrNull { pattern.containsMatchIn(it.string("name").orEmpty()) }
                    ?: continue
                return Resolution(
                    version = release.string("tag_name") ?: continue,
                    apkUrl = asset.string("browser_download_url") ?: continue,
                    sizeBytes = asset["size"]?.jsonPrimitive?.longOrNull,
                    sha256 = asset.string("digest")?.takeIf { it.startsWith("sha256:") }?.removePrefix("sha256:")?.lowercase(),
                    publishedAt = release.string("published_at")?.let {
                        try {
                            Instant.parse(it)
                        } catch (e: DateTimeParseException) {
                            null
                        }
                    },
                )
            }
            return null
        }

        private fun JsonObject.string(key: String): String? = (this[key] as? kotlinx.serialization.json.JsonPrimitive)?.contentOrNull
        private fun JsonObject.bool(key: String): Boolean = (this[key] as? kotlinx.serialization.json.JsonPrimitive)?.booleanOrNull == true
    }
}
