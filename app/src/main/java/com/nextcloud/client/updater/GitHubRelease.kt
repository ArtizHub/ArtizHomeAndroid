package com.nextcloud.client.updater

import com.google.gson.annotations.SerializedName

/**
 * A GitHub release as returned by the GitHub releases API.
 */
data class GitHubRelease(
    @SerializedName("tag_name") val tagName: String?,
    @SerializedName("name") val name: String?,
    @SerializedName("body") val body: String?,
    @SerializedName("assets") val assets: List<GitHubAsset>?,
    @SerializedName("prerelease") val prerelease: Boolean?,
    @SerializedName("draft") val draft: Boolean?
) {
    val isReleasable: Boolean
        get() = !tagName.isNullOrEmpty() && prerelease != true && draft != true

    fun findApkAsset(): GitHubAsset? = assets.orEmpty().firstOrNull { it.isApk }
}
