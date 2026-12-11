package io.github.poudigne.twinstall.install

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.poudigne.twinstall.R

/** The download progress notification and the "tap to install" notification. */
class InstallNotifications(private val context: Context) {
    fun createChannels() {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_DOWNLOADS, context.getString(R.string.notification_channel_downloads), NotificationManager.IMPORTANCE_LOW),
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_INSTALLS, context.getString(R.string.notification_channel_installs), NotificationManager.IMPORTANCE_HIGH),
        )
    }

    /** "Downloading GBADuo v1.0.6 · 42 %", for the worker's foreground service. */
    fun progress(item: QueueItem, percent: Int?): Notification =
        NotificationCompat.Builder(context, CHANNEL_DOWNLOADS)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(context.getString(R.string.notification_downloading, item.appName, item.version))
            .setProgress(100, percent ?: 0, percent == null)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .build()

    /** The install prompt can't show while Twinstall is in the background: let the user open it. */
    fun confirmation(pending: PendingConfirmation) {
        if (!canNotify()) return
        val open = PendingIntent.getActivity(
            context,
            pending.appId.hashCode(),
            pending.intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_INSTALLS)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(context.getString(R.string.notification_tap_to_install, pending.appName))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(pending.appId, CONFIRMATION_ID, notification)
        } catch (e: SecurityException) {
            // The permission was revoked in between: the prompt still shows when Twinstall returns.
        }
    }

    /** Removes the "tap to install" notification once the prompt was shown. */
    fun cancelConfirmation(appId: String) = NotificationManagerCompat.from(context).cancel(appId, CONFIRMATION_ID)

    private fun canNotify(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    companion object {
        const val CHANNEL_DOWNLOADS = "downloads"
        const val CHANNEL_INSTALLS = "installs"
        const val PROGRESS_ID = 1
        private const val CONFIRMATION_ID = 2
    }
}
