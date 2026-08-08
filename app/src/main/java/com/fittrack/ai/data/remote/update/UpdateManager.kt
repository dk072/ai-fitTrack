package com.fittrack.ai.data.remote.update

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
import com.fittrack.ai.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

sealed class UpdateDownloadStatus {
    object Idle : UpdateDownloadStatus()
    data class Downloading(val progressPercent: Int) : UpdateDownloadStatus()
    data class Completed(val apkFile: File, val apkUri: Uri) : UpdateDownloadStatus()
    data class Error(val message: String) : UpdateDownloadStatus()
}

data class ReleaseInfo(
    val versionName: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val publishedDate: String,
    val apkDownloadUrl: String,
    val isUpdateAvailable: Boolean
)

class UpdateManager(private val context: Context) {

    /**
     * Checks if the device has an active internet connection.
     */
    fun isNetworkAvailable(): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /**
     * Fetches the latest published release from GitHub.
     */
    suspend fun checkLatestRelease(): Result<ReleaseInfo> = withContext(Dispatchers.IO) {
        if (!isNetworkAvailable()) {
            return@withContext Result.failure(Exception("No internet connection."))
        }
        try {
            val response = GitHubReleaseClient.service.getLatestRelease()
            if (response.isSuccessful) {
                val release = response.body()
                    ?: return@withContext Result.failure(Exception("GitHub release payload is empty."))

                val tag = release.tagName.removePrefix("v").trim()
                val notes = release.body?.ifBlank { "Bug fixes and performance improvements." }
                    ?: "Bug fixes and performance improvements."

                val apkAsset = release.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                    ?: return@withContext Result.failure(Exception("No downloadable APK asset found in latest GitHub Release."))

                val installedVersion = BuildConfig.VERSION_NAME
                val isNewer = isVersionNewer(installedVersion, tag)

                val releaseInfo = ReleaseInfo(
                    versionName = tag,
                    releaseTitle = release.name ?: "Version $tag",
                    releaseNotes = notes,
                    publishedDate = release.publishedAt ?: "",
                    apkDownloadUrl = apkAsset.browserDownloadUrl,
                    isUpdateAvailable = isNewer
                )

                Result.success(releaseInfo)
            } else {
                val code = response.code()
                val msg = when (code) {
                    404 -> "GitHub repository or release not found."
                    403 -> "GitHub API rate limit exceeded. Please try again later."
                    else -> "GitHub API HTTP $code ${response.message()}"
                }
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Failed to query GitHub Releases: ${e.localizedMessage}"))
        }
    }

    /**
     * Downloads the APK file with real-time percentage progress callback.
     */
    fun downloadApk(downloadUrl: String, fileName: String): Flow<UpdateDownloadStatus> = flow {
        emit(UpdateDownloadStatus.Downloading(0))
        try {
            val client = OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .build()

            val request = Request.Builder().url(downloadUrl).build()
            val response = client.newCall(request).execute()

            if (!response.isSuccessful) {
                emit(UpdateDownloadStatus.Error("Failed to download APK: HTTP ${response.code}"))
                return@flow
            }

            val body = response.body ?: run {
                emit(UpdateDownloadStatus.Error("Downloaded APK payload is empty."))
                return@flow
            }

            val downloadDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.cacheDir
            val destinationFile = File(downloadDir, fileName)

            val contentLength = body.contentLength()
            val inputStream = body.byteStream()
            val outputStream = FileOutputStream(destinationFile)

            val buffer = ByteArray(8192)
            var bytesRead: Int
            var totalBytesRead = 0L

            while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                outputStream.write(buffer, 0, bytesRead)
                totalBytesRead += bytesRead
                if (contentLength > 0) {
                    val pct = ((totalBytesRead * 100) / contentLength).toInt()
                    emit(UpdateDownloadStatus.Downloading(pct))
                }
            }

            outputStream.flush()
            outputStream.close()
            inputStream.close()

            // Verify file integrity
            val verificationResult = verifyApkIntegrity(destinationFile)
            if (verificationResult.isFailure) {
                emit(UpdateDownloadStatus.Error(verificationResult.exceptionOrNull()?.message ?: "APK integrity verification failed."))
                return@flow
            }

            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                destinationFile
            )

            emit(UpdateDownloadStatus.Completed(destinationFile, contentUri))

        } catch (e: Exception) {
            emit(UpdateDownloadStatus.Error("Download interrupted: ${e.localizedMessage}"))
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Verifies that the downloaded file is a valid APK matching package name.
     */
    fun verifyApkIntegrity(file: File): Result<Unit> {
        if (!file.exists() || file.length() == 0L) {
            return Result.failure(Exception("Downloaded APK file does not exist or is 0 bytes."))
        }
        try {
            val pm = context.packageManager
            val info = pm.getPackageArchiveInfo(file.absolutePath, PackageManager.GET_ACTIVITIES)
                ?: return Result.failure(Exception("File is not a valid Android package archive."))

            if (info.packageName != BuildConfig.APPLICATION_ID) {
                return Result.failure(Exception("Downloaded APK package name (${info.packageName}) does not match current app (${BuildConfig.APPLICATION_ID})."))
            }

            return Result.success(Unit)
        } catch (e: Exception) {
            return Result.failure(Exception("APK verification error: ${e.localizedMessage}"))
        }
    }

    /**
     * Checks if install unknown apps permission is allowed (Android 8.0+ / API 26+).
     */
    fun canInstallUnknownApps(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    /**
     * Navigates user to Android Settings screen for install unknown app permissions.
     */
    fun openUnknownAppSourcesSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        }
    }

    /**
     * Launches the native Android Package Installer Intent.
     */
    fun launchPackageInstaller(apkUri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
        }
        context.startActivity(intent)
    }

    /**
     * Reliable version comparison (e.g. 1.10.0 > 1.9.0).
     */
    fun isVersionNewer(installed: String, target: String): Boolean {
        val installedParts = installed.split(".").mapNotNull { it.takeWhile { char -> char.isDigit() }.toIntOrNull() }
        val targetParts = target.split(".").mapNotNull { it.takeWhile { char -> char.isDigit() }.toIntOrNull() }

        val maxLen = maxOf(installedParts.size, targetParts.size)
        for (i in 0 until maxLen) {
            val inst = installedParts.getOrElse(i) { 0 }
            val targ = targetParts.getOrElse(i) { 0 }
            if (targ > inst) return true
            if (targ < inst) return false
        }
        return false
    }
}
