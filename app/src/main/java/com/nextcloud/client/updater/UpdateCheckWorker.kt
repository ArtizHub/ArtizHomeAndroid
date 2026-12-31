package com.nextcloud.client.updater

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.owncloud.android.R
import com.owncloud.android.lib.common.utils.Log_OC
import com.owncloud.android.ui.activity.SettingsActivity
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

    private fun showUpdateAvailableNotification(version: String) {
        UpdateNotificationHelper.createNotificationChannel(applicationContext)

        val notification = NotificationCompat.Builder(
            applicationContext,
            UpdateNotificationHelper.UPDATE_NOTIFICATION_CHANNEL
        )
            .setSmallIcon(R.drawable.notification_icon)
            .setContentTitle(applicationContext.getString(R.string.update_notification_available_title))
            .setContentText(applicationContext.getString(R.string.update_notification_available_content, version))
            .setContentIntent(settingsIntent())
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        val notificationManager = NotificationManagerCompat.from(applicationContext)
        if (!notificationManager.areNotificationsEnabled()) {
            Log_OC.w(TAG, "notifications are disabled, the update notification is not posted")
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            Log_OC.w(TAG, "the post notifications permission is missing, the update notification is not posted")
            return
        }

        notificationManager.notify(UPDATE_NOTIFICATION_ID, notification)
    }

    private fun settingsIntent(): PendingIntent = PendingIntent.getActivity(
        applicationContext,
        SETTINGS_REQUEST_CODE,
        Intent(applicationContext, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    companion object {
        const val UNIQUE_WORK_NAME = "UpdateCheckWork"

        private const val TAG = "UpdateCheckWorker"
        private const val UPDATE_NOTIFICATION_ID = 4713
        private const val SETTINGS_REQUEST_CODE = 4714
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
