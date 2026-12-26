package io.github.poudigne.twinstall.updates

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.poudigne.twinstall.TwinstallApplication
import io.github.poudigne.twinstall.settings.UpdateInterval
import java.io.IOException
import java.util.concurrent.TimeUnit

/** The periodic background update check (update-checks spec). */
class UpdateCheckWorker internal constructor(
    context: Context,
    params: WorkerParameters,
    private val check: suspend () -> CheckResult,
    private val notify: (CheckResult) -> Unit,
) : CoroutineWorker(context, params) {
    @Suppress("unused") // WorkManager's default factory uses this one.
    constructor(context: Context, params: WorkerParameters) : this(
        context,
        params,
        (context.applicationContext as TwinstallApplication).updateChecker::check,
        UpdateNotifier(context.applicationContext).let { notifier -> { result: CheckResult -> notifier.notifyNew(result.found, result.unresolved) } },
    )

    override suspend fun doWork(): Result = try {
        notify(check())
        Result.success()
    } catch (e: IOException) {
        Result.retry()
    }
}

/** Keeps the periodic check in line with the Settings interval. */
object UpdateSchedule {
    const val UNIQUE_NAME = "update-check"

    /** The work request for [interval], or null for Off. The first run waits one interval. */
    fun request(interval: UpdateInterval): PeriodicWorkRequest? {
        if (interval == UpdateInterval.OFF) return null
        return PeriodicWorkRequestBuilder<UpdateCheckWorker>(interval.hours, TimeUnit.HOURS)
            .setInitialDelay(interval.hours, TimeUnit.HOURS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .setRequiresBatteryNotLow(true)
                    .build(),
            )
            .build()
    }

    fun apply(context: Context, interval: UpdateInterval) {
        val workManager = WorkManager.getInstance(context)
        val request = request(interval)
        if (request == null) {
            workManager.cancelUniqueWork(UNIQUE_NAME)
        } else {
            workManager.enqueueUniquePeriodicWork(UNIQUE_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
        }
    }
}
