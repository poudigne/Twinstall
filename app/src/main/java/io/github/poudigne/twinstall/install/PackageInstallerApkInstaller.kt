package io.github.poudigne.twinstall.install

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Installs an APK through a [PackageInstaller] session (app-install spec, "Install through
 * Android's installer"). The APK must be the catalog's app: its package name is checked first.
 * Android shows its confirmation, except for updates of apps Twinstall installed itself on
 * Android 12+, which may go through without it. The outcome arrives at [InstallResultReceiver].
 */
class PackageInstallerApkInstaller(private val context: Context) : ApkInstaller {
    override suspend fun install(file: File, item: QueueItem): InstallFailure? = withContext(Dispatchers.IO) {
        val packageManager = context.packageManager
        if (!isExpectedPackage(packageManager.getPackageArchiveInfo(file.path, 0)?.packageName, item.packageName)) {
            return@withContext InstallFailure.VERIFICATION
        }

        val installer = packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(item.packageName)
            setInstallReason(PackageManager.INSTALL_REASON_USER)
            setSize(file.length())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && installedByUs(packageManager, item.packageName)) {
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
        }
        var sessionId = -1
        try {
            sessionId = installer.createSession(params)
            installer.openSession(sessionId).use { session ->
                session.openWrite("base.apk", 0, file.length()).use { out ->
                    file.inputStream().use { it.copyTo(out) }
                    session.fsync(out)
                }
                val result = Intent(context, InstallResultReceiver::class.java)
                    .setPackage(context.packageName)
                    .putExtra(InstallResultReceiver.EXTRA_APP_ID, item.appId)
                    .putExtra(InstallResultReceiver.EXTRA_APP_NAME, item.appName)
                // Mutable: the installer adds the status (and the confirmation intent) to it.
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                    (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0)
                session.commit(PendingIntent.getBroadcast(context, sessionId, result, flags).intentSender)
            }
            null
        } catch (e: IOException) {
            abandon(installer, sessionId)
            InstallFailure.STORAGE
        } catch (e: SecurityException) {
            abandon(installer, sessionId)
            InstallFailure.OTHER
        }
    }

    private fun abandon(installer: PackageInstaller, sessionId: Int) {
        if (sessionId < 0) return
        try {
            installer.abandonSession(sessionId)
        } catch (e: SecurityException) {
            // Already gone.
        }
    }

    private fun installedByUs(packageManager: PackageManager, packageName: String): Boolean = try {
        val installerName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            packageManager.getInstallSourceInfo(packageName).installingPackageName
        } else {
            @Suppress("DEPRECATION")
            packageManager.getInstallerPackageName(packageName)
        }
        installerName == context.packageName
    } catch (e: PackageManager.NameNotFoundException) {
        false
    } catch (e: IllegalArgumentException) {
        false
    }

    companion object {
        /** The download must be the catalog's app (app-install spec, "Verify before installing"). */
        fun isExpectedPackage(archivePackage: String?, expected: String): Boolean = archivePackage != null && archivePackage == expected
    }
}
