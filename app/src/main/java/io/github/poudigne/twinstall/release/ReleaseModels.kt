package io.github.poudigne.twinstall.release

import java.time.Instant

/** An app's latest release as found at its source (release-resolution spec). */
data class Resolution(
    val version: String,
    val apkUrl: String,
    val sizeBytes: Long? = null,
    /** Lowercase hex SHA-256 of the APK, when the source publishes it (GitHub asset digests). */
    val sha256: String? = null,
    val publishedAt: Instant? = null,
)

/** Why an app's latest release couldn't be found, in terms the UI can explain. */
sealed interface ResolutionError {
    /** No network connection. */
    data object Offline : ResolutionError

    /** The source answered with an error, or couldn't be reached. */
    data class Unreachable(val httpCode: Int? = null) : ResolutionError

    /** GitHub's anonymous rate limit is used up until [resetAt]. */
    data class RateLimited(val resetAt: Instant?) : ResolutionError

    /** The source has releases, but none with an APK matching the catalog's pattern. */
    data object NoMatchingApk : ResolutionError

    /** The download page no longer links to an APK matching the catalog's pattern. */
    data object PageChanged : ResolutionError

    /** A download page source: the user downloads it themselves, so it's never resolved. */
    data object ManualDownload : ResolutionError
}

sealed interface ResolveResult {
    data class Success(val resolution: Resolution) : ResolveResult
    data class Failure(val error: ResolutionError) : ResolveResult
}
