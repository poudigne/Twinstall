package io.github.poudigne.twinstall.updates

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import io.github.poudigne.twinstall.MainActivity
import io.github.poudigne.twinstall.selfupdate.SelfUpdate
import io.github.poudigne.twinstall.R
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** The found updates that weren't notified yet: new apps, or a different (newer) release. */
fun newUpdates(previous: Map<String, String>, found: List<FoundUpdate>): List<FoundUpdate> =
    found.filter { previous[it.appId] != it.version }

/**
 * What to remember after a check: the releases [found], plus what was remembered for the apps the
 * check couldn't look up ([unresolved]), so a failed lookup doesn't announce them again later
 * (update-checks spec, "Notify each release once"). Apps found updated, uninstalled or up to date
 * are forgotten.
 */
fun rememberedAfter(previous: Map<String, String>, found: List<FoundUpdate>, unresolved: Set<String>): Map<String, String> =
    previous.filterKeys { it in unresolved } + found.associate { it.appId to it.version }

/**
 * Posts the "updates available" notification (update-checks spec), once per release. The title
 * counts every app with an update; the text names only the releases not notified before.
 */
class UpdateNotifier(private val context: Context) {
    private val prefs = context.getSharedPreferences("update_notifier", Context.MODE_PRIVATE)

    fun notifyNew(found: List<FoundUpdate>, unresolved: Set<String> = emptySet()) {
        val previous = loadNotified()
        val fresh = newUpdates(previous, found)
        // Remember the current set even without permission, so allowing notifications later
        // doesn't replay old updates.
        saveNotified(rememberedAfter(previous, found, unresolved))
        if (fresh.isEmpty()) return
        if (!canNotify()) return
        createChannel()
        // Only the new releases: the ones already announced stay in the Installed tab.
        val lines = fresh.joinToString(", ") { "${it.name} ${it.version}" }
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPEN_TAB, openTarget(found))
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(context.resources.getQuantityString(R.plurals.updates_available, found.size, found.size))
            .setContentText(lines)
            .setStyle(NotificationCompat.BigTextStyle().bigText(lines))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            // Permission revoked in between: the Installed tab still shows the updates.
        }
    }

    private fun canNotify(): Boolean =
        (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()

    private fun createChannel() {
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.notification_channel_updates), NotificationManager.IMPORTANCE_DEFAULT),
        )
    }

    private fun loadNotified(): Map<String, String> = try {
        prefs.getString(KEY, null)?.let { Json.decodeFromString<Map<String, String>>(it) } ?: emptyMap()
    } catch (e: SerializationException) {
        emptyMap()
    } catch (e: IllegalArgumentException) {
        emptyMap()
    }

    private fun saveNotified(map: Map<String, String>) = prefs.edit { putString(KEY, Json.encodeToString(map)) }

    companion object {
        const val CHANNEL = "updates"
        const val NOTIFICATION_ID = 3
        private const val KEY = "notified"
    }
}

/**
 * Where tapping the notification leads: About when Twinstall itself is the only update (it isn't
 * listed among the apps), otherwise the Installed tab.
 */
fun openTarget(found: List<FoundUpdate>): String =
    if (found.isNotEmpty() && found.all { it.appId == SelfUpdate.ID }) MainActivity.TAB_ABOUT else MainActivity.TAB_INSTALLED
