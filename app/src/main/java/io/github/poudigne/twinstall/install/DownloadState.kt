package io.github.poudigne.twinstall.install

/** Where an app's install job stands, as shown on its card and in its details (app-install spec). */
sealed interface DownloadState {
    /** Waiting behind other downloads. */
    data object Queued : DownloadState

    /** Downloading; [percent] is null when the source didn't report a size. */
    data class Downloading(val percent: Int?) : DownloadState

    /** Downloaded and verified, handed to Android's installer. */
    data object Installing : DownloadState

    /** The last attempt failed; the app keeps its previous state. */
    data class Failed(val reason: InstallFailure) : DownloadState
}

/** Why an install or download failed, in terms the UI can explain (app-install spec). */
enum class InstallFailure {
    /** An installed copy from another source has a different signature: uninstall it first. */
    CONFLICT,
    INCOMPATIBLE,
    STORAGE,
    DOWNLOAD,

    /** The download isn't the expected app (package name), or its size or checksum is wrong. */
    VERIFICATION,

    /** The user cancelled Android's install confirmation. */
    ABORTED,
    OTHER,
}
