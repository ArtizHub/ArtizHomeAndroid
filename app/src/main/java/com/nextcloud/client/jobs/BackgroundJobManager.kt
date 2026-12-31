/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2020 Chris Narkiewicz <hello@ezaquarii.com>
 * SPDX-FileCopyrightText: 2026 TSI-mc <surinder.kumar@t-systems.com>
 * SPDX-License-Identifier: AGPL-3.0-or-later OR GPL-2.0-only
 */
package com.nextcloud.client.jobs

import androidx.lifecycle.LiveData
import androidx.work.ListenableWorker
import com.nextcloud.client.account.User
import com.owncloud.android.datamodel.OCFile
import com.owncloud.android.datamodel.AutoUploadFolder
import com.owncloud.android.operations.DownloadType

/**
 * This interface allows to control, schedule and monitor all application
 * long-running background tasks, such as periodic checks or synchronization.
 */
interface BackgroundJobManager {

    /**
     * Information about all application background jobs.
     */
    val jobs: LiveData<List<JobInfo>>

    fun logStartOfWorker(workerName: String?)

    fun logEndOfWorker(workerName: String?, result: ListenableWorker.Result)

    /**
     * Start content observer job that monitors changes in media folders
     * and launches synchronization when needed.
     *
     * This call is idempotent - there will be only one scheduled job
     * regardless of number of calls.
     */
    fun scheduleContentObserverJob()

    fun startImmediateFilesExportJob(files: Collection<OCFile>): LiveData<JobInfo?>

    /**
     * @param overridePowerSaving uploads even while the device is in power saving mode. Such a run replaces an
     * already scheduled run of the same folder, because that one would otherwise stop on the power saving check.
     */
    fun startAutoUpload(syncedFolder: AutoUploadFolder, overridePowerSaving: Boolean = false)

    fun cancelTwoWaySyncJob()

    fun scheduleOfflineSync()

    fun scheduleMediaFoldersDetectionJob()
    fun startMediaFoldersDetectionJob()

    fun startNotificationJob(subject: String, signature: String)
    fun startAccountRemovalJob(accountName: String, remoteWipe: Boolean)
    fun startFilesUploadJob(
        user: User,
        uploadIds: LongArray,
        showSameFileAlreadyExistsNotification: Boolean,
        skipAutoUploadCheck: Boolean = false
    )
    fun startAlbumFilesUploadJob(user: User, uploadIds: LongArray, albumName: String)
    fun getFileUploads(user: User): LiveData<List<JobInfo>>
    fun cancelFilesUploadJob(user: User)
    fun isAutoUploadScheduled(syncedFolderID: Long): Boolean
    fun isStartFileUploadJobScheduled(accountName: String): Boolean
    fun isAutoUploadIgnoringPowerSavingScheduled(syncedFolderID: Long): Boolean
    fun schedulePeriodicAutoUpload()
    fun cancelEnqueuedAutoUploads()
    fun cancelFilesDownloadJob(accountName: String, fileId: Long)

    fun startFileDownloadJob(
        user: User,
        file: OCFile,
        behaviour: String,
        downloadType: DownloadType?,
        activityName: String,
        packageName: String,
        conflictUploadId: Long?
    )

    fun startPdfGenerateAndUploadWork(user: User, uploadFolder: String, imagePaths: List<String>, pdfPath: String)

    fun scheduleTestJob()
    fun startImmediateTestJob()
    fun cancelTestJob()

    fun pruneJobs()
    fun cancelAllJobs()
    fun schedulePeriodicHealthStatus()
    fun startHealthStatus()
    fun startOfflineOperations()
    fun startPeriodicallyOfflineOperation()
    fun scheduleInternal2WaySync(intervalMinutes: Long)
    fun runNowInternal2WaySync()
    fun cancelAllFilesDownloadJobs()
    fun startMetadataSyncJob(currentDirPath: String, folderAlreadySynced: Boolean = false)
    fun downloadFolder(folder: OCFile, accountName: String)
    fun cancelFolderDownload()
    fun locallyDeleteAutoUploadedFiles(syncedFolders: List<AutoUploadFolder>)
}
