package com.nextcloud.client.updater

import com.google.gson.annotations.SerializedName

/**
 * A single asset attached to a GitHub release.
 */
data class GitHubAsset(
    @SerializedName("name") val name: String?,
    @SerializedName("browser_download_url") val browserDownloadUrl: String?,
    @SerializedName("size") val size: Long?,
    @SerializedName("content_type") val contentType: String?
) {
    val isApk: Boolean
        get() = name?.endsWith(APK_FILE_SUFFIX, ignoreCase = true) == true && !browserDownloadUrl.isNullOrEmpty()
}

private const val APK_FILE_SUFFIX = ".apk"
