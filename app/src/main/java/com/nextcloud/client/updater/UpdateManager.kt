package com.nextcloud.client.updater

import android.content.Context
import android.content.pm.PackageManager
import com.google.gson.Gson
import com.owncloud.android.MainApp
import com.owncloud.android.lib.common.utils.Log_OC
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.ResponseBody
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.TimeUnit

/**
 * Looks up the newest GitHub release of this app and downloads its APK.
 */
class UpdateManager(private val context: Context) {

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()
    private val gson: Gson = Gson()

    /**
     * Compares the installed version against the newest GitHub release.
     *
     * @return [UpdateResult.UpdateAvailable] when a newer release ships an APK, [UpdateResult.UpToDate] when the
     * installed build is the newest one, [UpdateResult.NoApkFound] when that release carries no APK and
     * [UpdateResult.Error] when the check could not be completed.
     */
    suspend fun checkForUpdate(): UpdateResult = resolveUpdate().result

    /**
     * Checks for a newer release and downloads its APK into the app cache directory.
     *
     * @param onProgress receives the transfer progress as a value between 0 and 1, invoked on the IO dispatcher
     * @return [UpdateResult.Downloaded] once the APK is on disk, [UpdateResult.UpToDate] when the installed build is
     * the newest one and [UpdateResult.Error] when the check or the download failed.
     */
    suspend fun checkAndUpdate(onProgress: (Float) -> Unit = {}): UpdateResult {
        val update = resolveUpdate()
        val version = (update.result as? UpdateResult.UpdateAvailable)?.version
        val apk = update.apk
        if (version == null || apk == null) {
            return update.result
        }

        return try {
            UpdateResult.Downloaded(version, downloadApk(apk, onProgress))
        } catch (e: Exception) {
            Log_OC.e(TAG, "Downloading the update APK failed: ${e.javaClass.simpleName}: ${e.message}", e)
            UpdateResult.Error(e.message?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName)
        }
    }

    /**
     * Downloads [asset] into the app cache directory.
     *
     * @param asset the release asset to download
     * @param onProgress receives the transfer progress as a value between 0 and 1 and stays at 0 while the asset does
     * not advertise its size. Invoked on the IO dispatcher.
     * @return the file the APK was written to
     * @throws IOException when the download cannot be completed
     */
    suspend fun downloadApk(asset: GitHubAsset, onProgress: (Float) -> Unit): File = withContext(Dispatchers.IO) {
        val downloadUrl = asset.browserDownloadUrl
        if (downloadUrl.isNullOrEmpty()) {
            throw IOException("The release asset does not provide a download URL")
        }

        val target = targetFile(asset)
        val request = Request.Builder().url(downloadUrl).build()

        try {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("The APK download answered with HTTP ${response.code}")
                }
                transfer(response.body, target, asset.size, onProgress)
            }
        } catch (e: Exception) {
            target.delete()
            throw e
        }
        target
    }

    private suspend fun resolveUpdate(): UpdateCheck = withContext(Dispatchers.IO) {
        val currentVersion = getCurrentVersion()
        if (currentVersion.isEmpty()) {
            return@withContext UpdateCheck(UpdateResult.Error(UNKNOWN_INSTALLED_VERSION), apk = null)
        }

        val release = try {
            fetchLatestRelease()
        } catch (e: Exception) {
            Log_OC.e(TAG, "Fetching the latest GitHub release failed", e)
            return@withContext UpdateCheck(UpdateResult.Error(e.message ?: RELEASE_CHECK_FAILED), apk = null)
        }

        if (!release.isReleasable) {
            return@withContext UpdateCheck(UpdateResult.UpToDate, apk = null)
        }

        val latestVersion = release.tagName.orEmpty()
        if (compareVersions(latestVersion, currentVersion) <= 0) {
            return@withContext UpdateCheck(UpdateResult.UpToDate, apk = null)
        }

        val apk = release.findApkAsset() ?: return@withContext UpdateCheck(UpdateResult.NoApkFound, apk = null)
        UpdateCheck(UpdateResult.UpdateAvailable(latestVersion), apk)
    }

    /**
     * Compares two version strings segment by segment, comparing numeric segments numerically.
     *
     * @return a negative value when [v1] is older than [v2], zero when they are equal and a positive value when
     * [v1] is newer than [v2]
     */
    private fun compareVersions(v1: String, v2: String): Int {
        val left = v1.versionSegments()
        val right = v2.versionSegments()

        for (index in 0 until minOf(left.size, right.size)) {
            val comparison = compareSegments(left[index], right[index])
            if (comparison != 0) {
                return comparison
            }
        }
        return left.size.compareTo(right.size)
    }

    private fun compareSegments(left: String, right: String): Int {
        val leftNumber = left.toLongOrNull()
        val rightNumber = right.toLongOrNull()
        return if (leftNumber != null && rightNumber != null) {
            leftNumber.compareTo(rightNumber)
        } else {
            left.compareTo(right)
        }
    }

    private fun String.versionSegments(): List<String> = trim()
        .removePrefix(VERSION_TAG_PREFIX)
        .substringBefore(PRERELEASE_SEPARATOR)
        .split(VERSION_SEPARATOR)
        .filter { it.isNotBlank() }

    private fun getCurrentVersion(): String = try {
        context.packageManager.getPackageInfo(context.packageName, NO_PACKAGE_INFO_FLAGS).versionName.orEmpty()
    } catch (e: PackageManager.NameNotFoundException) {
        Log_OC.e(TAG, "The installed package version could not be read", e)
        ""
    }

    private fun fetchLatestRelease(): GitHubRelease =
        httpClient.newCall(latestReleaseRequest()).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("The GitHub API answered with HTTP ${response.code}")
            }
            val payload = response.body.string()
            gson.fromJson(payload, GitHubRelease::class.java)
                ?: throw IOException("The GitHub API returned an empty release")
        }

    private fun latestReleaseRequest(): Request = Request.Builder()
        .url(LATEST_RELEASE_URL)
        .header(HEADER_ACCEPT, HEADER_ACCEPT_VALUE)
        .header(HEADER_USER_AGENT, MainApp.userAgent)
        .build()

    private fun targetFile(asset: GitHubAsset): File {
        val fileName = asset.name.orEmpty().substringAfterLast(PATH_SEPARATOR).ifEmpty { DEFAULT_APK_NAME }
        return File(downloadDirectory(), fileName)
    }

    private fun downloadDirectory(): File = File(context.cacheDir, UPDATE_DIRECTORY).apply {
        if (!exists() && !mkdirs()) {
            throw IOException("The update directory $absolutePath could not be created")
        }
    }

    private fun transfer(body: ResponseBody, target: File, expectedSize: Long?, onProgress: (Float) -> Unit) {
        body.byteStream().use { input ->
            FileOutputStream(target).use { output -> copyWithProgress(input, output, expectedSize, onProgress) }
        }
    }

    private fun copyWithProgress(
        input: InputStream,
        output: OutputStream,
        expectedSize: Long?,
        onProgress: (Float) -> Unit
    ) {
        val buffer = ByteArray(CHUNK_SIZE_BYTES)
        var transferred = 0L
        var read = input.read(buffer)
        while (read != NO_BYTES_READ) {
            output.write(buffer, 0, read)
            transferred += read
            onProgress(progressOf(transferred, expectedSize))
            read = input.read(buffer)
        }
    }

    private fun progressOf(transferred: Long, expectedSize: Long?): Float = when {
        expectedSize == null || expectedSize <= 0L -> MIN_PROGRESS
        else -> (transferred.toFloat() / expectedSize).coerceIn(MIN_PROGRESS, MAX_PROGRESS)
    }

    private data class UpdateCheck(val result: UpdateResult, val apk: GitHubAsset?)

    companion object {
        private const val TAG = "UpdateManager"
        private const val LATEST_RELEASE_URL = "https://api.github.com/repos/ArtizHub/ArtizHomeAndroid/releases/latest"
        private const val HEADER_ACCEPT = "Accept"
        private const val HEADER_ACCEPT_VALUE = "application/vnd.github+json"
        private const val HEADER_USER_AGENT = "User-Agent"
        private const val UPDATE_DIRECTORY = "updates"
        private const val DEFAULT_APK_NAME = "app-update.apk"
        private const val VERSION_TAG_PREFIX = "v"
        private const val VERSION_SEPARATOR = '.'
        private const val PRERELEASE_SEPARATOR = '-'
        private const val PATH_SEPARATOR = '/'
        private const val CHUNK_SIZE_BYTES = 8192
        private const val NO_BYTES_READ = -1
        private const val NO_PACKAGE_INFO_FLAGS = 0
        private const val MIN_PROGRESS = 0f
        private const val MAX_PROGRESS = 1f
        private const val CONNECT_TIMEOUT_SECONDS = 30L
        private const val READ_TIMEOUT_SECONDS = 60L
        private const val UNKNOWN_INSTALLED_VERSION = "The installed app version could not be determined"
        private const val RELEASE_CHECK_FAILED = "The latest release could not be loaded"
    }
}
