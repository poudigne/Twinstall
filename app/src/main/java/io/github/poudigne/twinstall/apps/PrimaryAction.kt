package io.github.poudigne.twinstall.apps

import io.github.poudigne.twinstall.install.DownloadState
import io.github.poudigne.twinstall.release.ReleaseInfo
import io.github.poudigne.twinstall.tracking.TrackedInstall
import io.github.poudigne.twinstall.tracking.updateAvailable

/**
 * An installed package, as Android reports it. [apkPath] is the installed APK, or null when it is
 * installed as split APKs (app-tracking spec, "Latest release recognized by its hash").
 */
data class InstalledApp(
    val packageName: String,
    val versionName: String?,
    val versionCode: Long,
    val apkPath: String? = null,
    val lastUpdateTime: Long = 0,
)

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

    /** A download page app that isn't installed: A opens the page in the browser (app-install spec). */
    GET_FROM_PAGE,
}

/**
 * Install when not installed, Update when app-tracking finds an update (the recorded release for
 * Twinstall's own installs, lenient version comparison otherwise), Open when installed without one,
 * Cancel while queued or downloading.
 */
fun primaryAction(
    installed: InstalledApp?,
    release: ReleaseInfo?,
    download: DownloadState?,
    record: TrackedInstall? = null,
    versionNamePattern: String? = null,
    downloadPage: Boolean = false,
): PrimaryAction {
    // Never downloaded, resolved or updated by Twinstall: the page, or Open once installed.
    if (downloadPage) return if (installed == null) PrimaryAction.GET_FROM_PAGE else PrimaryAction.OPEN
    when (download) {
        DownloadState.Queued, is DownloadState.Downloading -> return PrimaryAction.CANCEL
        DownloadState.Installing -> return PrimaryAction.BUSY
        is DownloadState.Failed, null -> Unit
    }
    val latest = (release as? ReleaseInfo.Resolved)?.resolution
    return when {
        installed == null -> if (latest != null) PrimaryAction.INSTALL else PrimaryAction.UNAVAILABLE
        updateAvailable(installed, record, latest, versionNamePattern) == true -> PrimaryAction.UPDATE
        else -> PrimaryAction.OPEN
    }
}
