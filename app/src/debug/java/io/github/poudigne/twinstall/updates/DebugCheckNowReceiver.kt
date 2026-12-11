package io.github.poudigne.twinstall.updates

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

/**
 * Debug builds only: runs the background update check once, now. WorkManager won't run periodic
 * work before its time, even when JobScheduler is told to, so this is how it's tested on a device.
 */
class DebugCheckNowReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        WorkManager.getInstance(context).enqueue(OneTimeWorkRequestBuilder<UpdateCheckWorker>().build())
    }
}
