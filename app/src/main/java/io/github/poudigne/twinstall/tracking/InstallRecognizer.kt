package io.github.poudigne.twinstall.tracking

import io.github.poudigne.twinstall.apps.InstalledApp
import io.github.poudigne.twinstall.catalog.CatalogApp
import io.github.poudigne.twinstall.release.Resolution

/**
 * Recognizes the latest release installed outside Twinstall (app-tracking spec, "Latest release
 * recognized by its hash"): when an installed app has no valid record and its APK's SHA-256 equals
 * the one the latest release publishes, that release is recorded as if Twinstall had installed it.
 * Apps installed elsewhere then follow the record rules instead of comparing version names, which
 * some apps don't keep in line with their release tags (Balatro Dual Screen reports `0.1` for `v1.0`).
 */
class InstallRecognizer(
    private val hashes: ApkHashes,
    private val store: suspend (TrackedInstall) -> Unit,
    private val now: () -> Long = System::currentTimeMillis,
) {
    /** The record written for [installed], or null when nothing was recognized. */
    suspend fun recognize(app: CatalogApp, installed: InstalledApp, record: TrackedInstall?, latest: Resolution): TrackedInstall? {
        if (record != null && TrackedInstalls.isValid(record, installed)) return null
        val expected = latest.sha256 ?: return null
        val actual = hashes.sha256(installed) ?: return null
        if (!actual.equals(expected, ignoreCase = true)) return null
        val recognized = TrackedInstall(
            packageName = installed.packageName,
            appId = app.id,
            tag = latest.version,
            assetUrl = latest.apkUrl,
            sha256 = expected.lowercase(),
            publishedAt = latest.publishedAt?.toEpochMilli(),
            versionCode = installed.versionCode,
            installedAt = now(),
        )
        store(recognized)
        return recognized
    }
}
