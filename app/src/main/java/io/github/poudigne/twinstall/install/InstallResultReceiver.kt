package io.github.poudigne.twinstall.install

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import io.github.poudigne.twinstall.TwinstallApplication

/** Receives PackageInstaller session results and hands them to the [InstallManager]. Not exported. */
class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appId = intent.getStringExtra(EXTRA_APP_ID) ?: return
        val appName = intent.getStringExtra(EXTRA_APP_NAME) ?: appId
        val status = installStatus(intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE))
        val confirmation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_INTENT)
        }
        (context.applicationContext as TwinstallApplication).installManager.onInstallResult(appId, appName, status, confirmation)
    }

    companion object {
        const val EXTRA_APP_ID = "io.github.poudigne.twinstall.APP_ID"
        const val EXTRA_APP_NAME = "io.github.poudigne.twinstall.APP_NAME"

        /** PackageInstaller's status codes, in the app-install spec's terms. */
        fun installStatus(status: Int): InstallStatus = when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> InstallStatus.PendingUserAction
            PackageInstaller.STATUS_SUCCESS -> InstallStatus.Success
            else -> InstallStatus.Failure(installFailure(status))
        }

        fun installFailure(status: Int): InstallFailure = when (status) {
            // Also what an update signed with another key gets (INSTALL_FAILED_UPDATE_INCOMPATIBLE).
            PackageInstaller.STATUS_FAILURE_CONFLICT -> InstallFailure.CONFLICT
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> InstallFailure.INCOMPATIBLE
            PackageInstaller.STATUS_FAILURE_STORAGE -> InstallFailure.STORAGE
            PackageInstaller.STATUS_FAILURE_ABORTED -> InstallFailure.ABORTED
            PackageInstaller.STATUS_FAILURE_INVALID -> InstallFailure.VERIFICATION
            else -> InstallFailure.OTHER
        }
    }
}
