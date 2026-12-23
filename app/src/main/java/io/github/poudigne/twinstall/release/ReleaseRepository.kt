package io.github.poudigne.twinstall.release

import io.github.poudigne.twinstall.catalog.AppSource
import io.github.poudigne.twinstall.catalog.CatalogApp
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** What the UI knows about an app's latest release. */
sealed interface ReleaseInfo {
    data object Loading : ReleaseInfo
    data class Resolved(val resolution: Resolution) : ReleaseInfo
    data class Failed(val error: ResolutionError) : ReleaseInfo
}

/**
 * Resolves apps on demand and remembers the results (release-resolution spec, "Limit requests to
 * sources"): a success is reused for [successTtl], a failure for [failureTtl] (or until GitHub's
 * rate limit resets), so moving back and forth between apps doesn't hit the network again.
 * Requests for the same app never run twice at once.
 */
class ReleaseRepository(
    private val resolveSource: suspend (AppSource) -> ResolveResult,
    private val now: () -> Instant = Instant::now,
    private val successTtl: Duration = Duration.ofMinutes(30),
    private val failureTtl: Duration = Duration.ofMinutes(1),
) {
    private data class Entry(val result: ResolveResult, val expiresAt: Instant, val source: AppSource)

    private val entries = ConcurrentHashMap<String, Entry>()
    private val locks = ConcurrentHashMap<String, Mutex>()
    private val _releases = MutableStateFlow<Map<String, ReleaseInfo>>(emptyMap())

    /** The latest known release info per app id. */
    val releases: StateFlow<Map<String, ReleaseInfo>> = _releases.asStateFlow()

    /**
     * The app's latest release, from the cache when still fresh, otherwise from its source. A
     * download page app is never resolved (release-resolution spec): no request, nothing published.
     */
    suspend fun resolve(app: CatalogApp, force: Boolean = false): ResolveResult =
        if (app.source is AppSource.Page) {
            ResolveResult.Failure(ResolutionError.ManualDownload)
        } else {
            resolveFromSource(app, force)
        }

    private suspend fun resolveFromSource(app: CatalogApp, force: Boolean): ResolveResult =
        locks.getOrPut(app.id) { Mutex() }.withLock {
            val cached = entries[app.id]
            // A result for another source (Twinstall's other update channel) is never reused.
            if (!force && cached != null && cached.source == app.source && now().isBefore(cached.expiresAt)) return@withLock cached.result

            if (cached == null) publish(app.id, ReleaseInfo.Loading)
            val result = resolveSource(app.source)
            entries[app.id] = Entry(result, expiryFor(result), app.source)
            publish(
                app.id,
                when (result) {
                    is ResolveResult.Success -> ReleaseInfo.Resolved(result.resolution)
                    is ResolveResult.Failure -> ReleaseInfo.Failed(result.error)
                },
            )
            result
        }

    /**
     * Forgets every remembered failure, rate limited included, and keeps successes (release-resolution
     * spec, "Token change rechecks failed lookups"). The next [resolve] of a forgotten app asks its
     * source again and publishes [ReleaseInfo.Loading] meanwhile.
     */
    fun forgetFailures() {
        entries.entries.removeIf { it.value.result is ResolveResult.Failure }
    }

    private fun expiryFor(result: ResolveResult): Instant {
        val at = now()
        return when (result) {
            is ResolveResult.Success -> at + successTtl
            is ResolveResult.Failure -> {
                val reset = (result.error as? ResolutionError.RateLimited)?.resetAt
                if (reset != null && reset.isAfter(at)) reset else at + failureTtl
            }
        }
    }

    private fun publish(appId: String, info: ReleaseInfo) = _releases.update { it + (appId to info) }

    companion object {
        /** Routes each source type to its resolver. */
        fun router(github: GitHubResolver, html: HtmlResolver): suspend (AppSource) -> ResolveResult = { source ->
            when (source) {
                is AppSource.GitHub -> github.resolve(source)
                is AppSource.Html -> html.resolve(source)
                is AppSource.Page -> ResolveResult.Failure(ResolutionError.ManualDownload)
            }
        }
    }
}
