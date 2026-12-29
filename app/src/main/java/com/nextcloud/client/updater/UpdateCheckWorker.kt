package com.nextcloud.client.updater

import android.Manifest
import android.content.Context
import androidx.annotation.RequiresPermission
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.owncloud.android.R
import com.owncloud.android.lib.common.utils.Log_OC
import java.util.concurrent.TimeUnit

/**
 * Checks for a newer app release in the background and notifies about it.
 */
class UpdateCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    private val updateManager = UpdateManager(applicationContext)

    override suspend fun doWork(): Result = when (val update = updateManager.checkForUpdate()) {
        is UpdateResult.UpdateAvailable -> {
            Log_OC.d(TAG, "version ${update.version} is available")
            showUpdateAvailableNotification(update.version)
            Result.success()
        }

        UpdateResult.UpToDate -> {
            Log_OC.d(TAG, "the installed version is the newest one")
            Result.success()
        }

        UpdateResult.NoApkFound -> {
            Log_OC.d(TAG, "the newest release does not provide an APK")
            Result.success()
        }

        is UpdateResult.Downloaded -> {
            Log_OC.d(TAG, "version ${update.version} is already downloaded")
            Result.success()
        }

        is UpdateResult.Error -> {
            Log_OC.e(TAG, "update check failed: ${update.message}")
            Result.retry()
        }
    }

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    private fun showUpdateAvailableNotification(version: String) {
        UpdateNotificationHelper.createNotificationChannel(applicationContext)

        val notification = NotificationCompat.Builder(
            applicationContext,
            UpdateNotificationHelper.UPDATE_NOTIFICATION_CHANNEL
        )
            .setSmallIcon(R.drawable.notification_icon)
            .setContentTitle(applicationContext.getString(R.string.update_notification_available_title))
            .setContentText(applicationContext.getString(R.string.update_notification_available_content, version))
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        val notificationManager = NotificationManagerCompat.from(applicationContext)
        if (!notificationManager.areNotificationsEnabled()) {
            Log_OC.w(TAG, "notifications are disabled, the update notification is not posted")
            return
        }

        notificationManager.notify(UPDATE_NOTIFICATION_ID, notification)
    }

    companion object {
        const val UNIQUE_WORK_NAME = "UpdateCheckWork"

        private const val TAG = "UpdateCheckWorker"
        private const val UPDATE_NOTIFICATION_ID = 4713
        private const val CHECK_INTERVAL_HOURS = 24L

        fun schedulePeriodicCheck(context: Context) {
            val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(CHECK_INTERVAL_HOURS, TimeUnit.HOURS)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
            Log_OC.d(TAG, "the periodic update check is scheduled")
        }
    }
}
