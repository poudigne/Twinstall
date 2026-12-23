package io.github.poudigne.twinstall.tracking

import io.github.poudigne.twinstall.apps.InstalledApp
import io.github.poudigne.twinstall.release.Resolution

/**
 * Compares two version strings leniently (app-tracking spec, "Lenient comparison for other
 * installs"): the prefix before the first digit is dropped (`v`, `android-`), the numeric parts
 * are compared in order (missing parts are 0), prerelease markers rank nightly < alpha < beta <
 * rc < release, and any other suffix (`-vanilla`, `P2`, build metadata) is ignored.
 * Returns a negative number when [a] is older than [b], 0 when equal, positive when newer.
 */
fun compareVersions(a: String, b: String): Int {
    val va = ParsedVersion.parse(a)
    val vb = ParsedVersion.parse(b)
    val size = maxOf(va.numbers.size, vb.numbers.size)
    for (i in 0 until size) {
        val diff = va.numbers.getOrElse(i) { 0L }.compareTo(vb.numbers.getOrElse(i) { 0L })
        if (diff != 0) return diff
    }
    val rank = va.prereleaseRank.compareTo(vb.prereleaseRank)
    if (rank != 0) return rank
    return va.prereleaseNumber.compareTo(vb.prereleaseNumber)
}

private data class ParsedVersion(val numbers: List<Long>, val prereleaseRank: Int, val prereleaseNumber: Long) {
    companion object {
        private val CORE = Regex("""\d+(\.\d+)*""")
        private val MARKER = Regex("""(nightly|alpha|beta|rc|pre|a|b)[.\-_]?(\d*)""", RegexOption.IGNORE_CASE)
        private const val RELEASE = 3

        fun parse(version: String): ParsedVersion {
            val start = version.indexOfFirst { it.isDigit() }
            if (start < 0) return ParsedVersion(emptyList(), RELEASE, 0)
            val rest = version.substring(start)
            val core = CORE.find(rest)!!
            val numbers = core.value.split('.').map { it.toLongOrNull() ?: Long.MAX_VALUE }
            // Only a marker right after the numeric core counts ("-beta14", "rc1", "b2"); anything
            // else, like "-vanilla", is a build flavor, not a prerelease.
            val tail = rest.substring(core.range.last + 1).trimStart('-', '.', '_', '+', ' ')
            val marker = MARKER.matchAt(tail, 0)?.takeIf { m ->
                // "a"/"b" alone must not swallow words: only when followed by a digit or the end.
                val word = m.groupValues[1].lowercase()
                word.length > 1 || m.groupValues[2].isNotEmpty() || m.range.last == tail.lastIndex
            }
            val rank = when (marker?.groupValues?.get(1)?.lowercase()) {
                "nightly" -> -1
                "alpha", "a" -> 0
                "beta", "b" -> 1
                "rc", "pre" -> 2
                else -> RELEASE
            }
            val number = marker?.groupValues?.get(2)?.toLongOrNull() ?: 0L
            return ParsedVersion(numbers, rank, number)
        }
    }
}

/**
 * The comparable part of an installed version name: group 1 of the catalog's
 * `versionNamePattern` when it matches, otherwise the name itself. An invalid pattern is ignored.
 */
fun applyVersionNamePattern(versionName: String, pattern: String?): String {
    if (pattern.isNullOrBlank()) return versionName
    return try {
        Regex(pattern).find(versionName)?.groupValues?.getOrNull(1)?.takeIf { it.isNotEmpty() } ?: versionName
    } catch (e: IllegalArgumentException) {
        versionName
    }
}

/**
 * Whether [installed] has an update to [latest] (app-tracking spec). With a valid [record] (what
 * Twinstall installed), only the release identity and dates count; otherwise the version name is
 * compared leniently. Null when the latest release isn't known.
 */
fun updateAvailable(installed: InstalledApp, record: TrackedInstall?, latest: Resolution?, versionNamePattern: String? = null): Boolean? {
    if (latest == null) return null
    if (record != null && TrackedInstalls.isValid(record, installed)) {
        if (record.tag == latest.version && record.assetUrl == latest.apkUrl) return false
        val latestDate = latest.publishedAt?.toEpochMilli()
        val recordDate = record.publishedAt
        return if (latestDate != null && recordDate != null) latestDate > recordDate else record.tag != latest.version
    }
    val name = installed.versionName ?: return true
    return compareVersions(applyVersionNamePattern(name, versionNamePattern), latest.version) < 0
}
