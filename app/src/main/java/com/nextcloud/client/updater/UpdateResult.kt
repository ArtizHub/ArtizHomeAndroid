package com.nextcloud.client.updater

import java.io.File

/**
 * Outcome of an update check against the GitHub releases API.
 */
sealed class UpdateResult {
    data object UpToDate : UpdateResult()

    data class UpdateAvailable(val version: String) : UpdateResult()

    data object NoApkFound : UpdateResult()

    data class Downloaded(val version: String, val apkFile: File) : UpdateResult()

    data class Error(val message: String) : UpdateResult()
}
