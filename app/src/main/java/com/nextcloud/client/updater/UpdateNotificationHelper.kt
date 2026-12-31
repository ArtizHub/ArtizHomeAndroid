package com.nextcloud.client.updater

import android.Manifest
import android.app.Notification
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
import androidx.core.content.FileProvider
import com.owncloud.android.R
import com.owncloud.android.lib.common.utils.Log_OC
import java.io.File

/**
 * Posts a notification that lets the user install an already downloaded update APK.
 */
object UpdateNotificationHelper {

    private const val TAG = "UpdateNotificationHelper"

    const val UPDATE_NOTIFICATION_CHANNEL = "UPDATE_NOTIFICATION_CHANNEL"
    private const val UPDATE_NOTIFICATION_ID = 4711
    private const val INSTALL_REQUEST_CODE = 4712

    private const val APK_MIME_TYPE = "application/vnd.android.package-archive"

    fun createNotificationChannel(context: Context) {
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        if (notificationManager == null) {
            Log_OC.w(TAG, "The notification manager is unavailable, the update channel is not registered")
            return
        }

        val channel = NotificationChannel(
            UPDATE_NOTIFICATION_CHANNEL,
            context.getString(R.string.update_notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.update_notification_channel_description)
        }
        notificationManager.createNotificationChannel(channel)
    }

    fun showUpdateNotification(context: Context, version: String, apkFile: File) {
        if (!apkFile.isFile) {
            Log_OC.w(TAG, "The update APK ${apkFile.absolutePath} does not exist")
            return
        }

        val installIntent = getInstallIntent(context, apkFile)
        if (installIntent == null) {
            Log_OC.w(TAG, "The update notification for ${apkFile.name} is skipped, no install intent available")
            return
        }

        val content = context.getString(R.string.update_notification_content)
        val notification = NotificationCompat.Builder(context, UPDATE_NOTIFICATION_CHANNEL)
            .setSmallIcon(R.drawable.notification_icon)
            .setContentTitle(context.getString(R.string.update_notification_title, version))
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setContentIntent(installIntent)
            .addAction(
                R.drawable.ic_cloud_download,
                context.getString(R.string.update_notification_action_install),
                installIntent
            )
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        notify(context, UPDATE_NOTIFICATION_ID, notification)
    }

    /**
     * Starts the system installer for a downloaded APK. Returns false when the intent
     * cannot be created, so the caller can inform the user instead of failing silently.
     */
    fun installApk(context: Context, apkFile: File): Boolean {
        if (!apkFile.isFile) {
            Log_OC.w(TAG, "The update APK ${apkFile.absolutePath} does not exist")
            return false
        }

        val installIntent = createInstallIntent(context, apkFile) ?: return false

        return try {
            context.startActivity(installIntent)
            true
        } catch (e: Exception) {
            Log_OC.e(TAG, "The update installer for ${apkFile.name} could not be started", e)
            false
        }
    }

    private fun getInstallIntent(context: Context, apkFile: File): PendingIntent? =
        createInstallIntent(context, apkFile)?.let {
            PendingIntent.getActivity(
                context,
                INSTALL_REQUEST_CODE,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

    private fun createInstallIntent(context: Context, apkFile: File): Intent? = try {
        val apkUri = FileProvider.getUriForFile(
            context,
            context.getString(R.string.file_provider_authority),
            apkFile
        )

        Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, APK_MIME_TYPE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    } catch (e: Exception) {
        Log_OC.e(TAG, "The install intent for ${apkFile.name} could not be created", e)
        null
    }

    private fun notify(context: Context, id: Int, notification: Notification) {
        val notificationManager = NotificationManagerCompat.from(context)

        if (!notificationManager.areNotificationsEnabled()) {
            Log_OC.w(TAG, "Notifications are disabled, update notification $id is not posted")
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            Log_OC.w(TAG, "The post notifications permission is missing, update notification $id is not posted")
            return
        }

        notificationManager.notify(id, notification)
    }
}
