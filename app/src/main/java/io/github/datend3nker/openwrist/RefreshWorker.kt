package io.github.datend3nker.openwrist

import android.content.Context
import android.content.pm.ServiceInfo
import android.util.Log
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.datend3nker.openwrist.repo.RefreshState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val CHANNEL_ID = "refresh"

/** Different from the update notification, which must not replace this one. */
private const val NOTIFICATION_ID = 2

/**
 * Refreshes the repositories when the user asks for it, or when the app
 * starts and the index is old. It runs as a foreground service with a
 * notification: some watches (seen on a Galaxy Watch 7) freeze an app soon
 * after it leaves the screen, and the first download of the f-droid.org
 * index takes about a minute. See ADR 0008.
 */
class RefreshWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as OpenWristApplication).container
        val refresher = container.repoRefresher
        try {
            setForeground(foregroundInfo())
        } catch (e: IllegalStateException) {
            // Android does not allow starting a foreground service while the
            // app is in the background, for example when the user left the
            // screen before this worker started. As plain work, WorkManager
            // would stop the refresh after 10 minutes. In the app scope it
            // has no time limit, but the watch can freeze it again.
            Log.w(TAG, "No foreground service allowed, refreshing in the app scope", e)
            container.appScope.launch { refresher.refresh() }
            return Result.success()
        }
        // RepoRefresher shows failures in the app, so they are not retried here.
        refresher.refresh()
        // refresh() returns at once while another refresh runs, for example
        // the one of the daily UpdateCheckWorker. Waiting for it keeps the
        // foreground service up, so that refresh is not frozen either.
        refresher.state.first { it !is RefreshState.Running }
        return Result.success()
    }

    /** Needed for expedited work on Android 11, where it runs as a foreground service. */
    override suspend fun getForegroundInfo(): ForegroundInfo = foregroundInfo()

    private fun foregroundInfo(): ForegroundInfo {
        NotificationManagerCompat.from(applicationContext).createNotificationChannel(
            NotificationChannelCompat
                .Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName(applicationContext.getString(R.string.notification_channel_refresh))
                .build(),
        )
        val notification =
            NotificationCompat
                .Builder(applicationContext, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(applicationContext.getString(R.string.notification_refresh))
                .setOngoing(true)
                .build()
        return ForegroundInfo(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
    }

    companion object {
        private const val TAG = "RefreshWorker"
        private const val WORK_NAME = "repo-refresh"

        /**
         * Starts a refresh. Keeps one that is already queued or running.
         * Expedited, so it starts while the app is still in front and may
         * start the foreground service.
         */
        fun start(context: Context) {
            val request =
                OneTimeWorkRequestBuilder<RefreshWorker>()
                    .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                    .build()
            WorkManager
                .getInstance(context)
                .enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.KEEP, request)
        }
    }
}
