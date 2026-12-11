package io.github.poudigne.twinstall.install

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Installs need Android's "install unknown apps" permission for Twinstall (app-install spec,
 * "Install through Android's installer"). Without it, a request waits here while the explanation
 * dialog and then the system setting are shown, and continues when Twinstall resumes with the
 * permission granted. [canInstall] asks Android; [start] queues the app's download.
 */
@Stable
class InstallPermissionGate(private val canInstall: () -> Boolean, private val start: (appId: String) -> Unit) {
    /** The app waiting for the permission (saved across a restart by the activity). */
    var pendingAppId by mutableStateOf<String?>(null)
        private set

    /** Whether the explanation dialog is showing. */
    var dialogShown by mutableStateOf(false)
        private set

    fun request(appId: String) {
        if (canInstall()) {
            start(appId)
        } else {
            pendingAppId = appId
            dialogShown = true
        }
    }

    /** A in the dialog: the system setting opens next. */
    fun openingSetting() {
        dialogShown = false
    }

    /** B in the dialog, or the setting couldn't open: drop the request. */
    fun dismiss() {
        dialogShown = false
        pendingAppId = null
    }

    /** Back in Twinstall: continue the waiting install if the user allowed it. */
    fun onResume() {
        val appId = pendingAppId ?: return
        if (dialogShown || !canInstall()) return
        pendingAppId = null
        start(appId)
    }

    fun restore(appId: String?) {
        pendingAppId = appId
    }
}
