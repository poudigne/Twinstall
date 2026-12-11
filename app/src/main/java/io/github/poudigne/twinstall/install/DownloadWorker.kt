package io.github.poudigne.twinstall.install

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.poudigne.twinstall.TwinstallApplication

/**
 * Runs the download queue in the background (app-install spec, "Queued background downloads"),
 * in the foreground with a progress notification so it continues when the user leaves Twinstall.
 * Each worker drains the queue; new requests append another worker, which finds the queue empty
 * if this one already took them.
 */
class DownloadWorker internal constructor(
    context: Context,
    params: WorkerParameters,
    private val manager: InstallManager,
    private val notifications: InstallNotifications,
) : CoroutineWorker(context, params) {
    @Suppress("unused") // WorkManager's default factory uses this one.
    constructor(context: Context, params: WorkerParameters) : this(
        context,
        params,
        (context.applicationContext as TwinstallApplication).installManager,
        InstallNotifications(context.applicationContext),
    )

    override suspend fun doWork(): Result {
        manager.processQueue { item, percent ->
            try {
                setForeground(foregroundInfo(item, percent))
            } catch (e: IllegalStateException) {
                // Not allowed to go to the foreground right now (background start limits): the
                // download still runs, without the notification.
            }
        }
        return Result.success()
    }

    override suspend fun getForegroundInfo(): ForegroundInfo {
        val item = manager.currentItem() ?: QueueItem("", "Twinstall", "", "", "")
        return foregroundInfo(item, null)
    }

    private fun foregroundInfo(item: QueueItem, percent: Int?): ForegroundInfo {
        val notification = notifications.progress(item, percent)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(InstallNotifications.PROGRESS_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(InstallNotifications.PROGRESS_ID, notification)
        }
    }

    companion object {
        private const val UNIQUE_NAME = "downloads"

        /** Makes sure a worker will process the queue. */
        fun schedule(context: Context) {
            val request = OneTimeWorkRequestBuilder<DownloadWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(UNIQUE_NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
        }
    }
}
