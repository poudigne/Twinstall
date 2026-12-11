package io.github.poudigne.twinstall.apps

import io.github.poudigne.twinstall.install.DownloadState
import io.github.poudigne.twinstall.release.ReleaseInfo

/** An installed package, as Android reports it. */
data class InstalledApp(val packageName: String, val versionName: String?, val versionCode: Long)

/** What A does for an app (app-install spec, "Installed state and primary action"). */
enum class PrimaryAction {
    INSTALL,
    UPDATE,
    OPEN,
    CANCEL,

    /** Handed to Android's installer: nothing to do until it finishes. */
    BUSY,

    /** Not installed and its latest release isn't known (yet, or it failed). */
    UNAVAILABLE,
}

/**
 * A version string reduced for comparison: everything before the first digit dropped (`v1.0.6`,
 * `android-0.1.5-beta14`) and lowercased. Null when it has no digit at all.
 */
fun normalizeVersion(version: String?): String? {
    if (version == null) return null
    val start = version.indexOfFirst { it.isDigit() }
    return if (start < 0) null else version.substring(start).trim().lowercase()
}

/**
 * Install when not installed, Update when the installed version differs from the latest, Open when
 * they match, Cancel while queued or downloading. Until Milestone 6 compares versions properly,
 * "differs" is plain inequality after [normalizeVersion].
 */
fun primaryAction(installed: InstalledApp?, release: ReleaseInfo?, download: DownloadState?): PrimaryAction {
    when (download) {
        DownloadState.Queued, is DownloadState.Downloading -> return PrimaryAction.CANCEL
        DownloadState.Installing -> return PrimaryAction.BUSY
        is DownloadState.Failed, null -> Unit
    }
    val latest = (release as? ReleaseInfo.Resolved)?.resolution?.version
    return when {
        installed == null -> if (latest != null) PrimaryAction.INSTALL else PrimaryAction.UNAVAILABLE
        latest == null -> PrimaryAction.OPEN
        normalizeVersion(installed.versionName) == normalizeVersion(latest) -> PrimaryAction.OPEN
        else -> PrimaryAction.UPDATE
    }
}
