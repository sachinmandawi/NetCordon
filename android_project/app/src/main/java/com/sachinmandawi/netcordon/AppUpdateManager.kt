package com.sachinmandawi.netcordon

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class UpdateCheckResult(
    val isUpdateAvailable: Boolean,
    val latestVersion: String,
    val currentVersion: String,
    val releaseNotes: String = "",
    val downloadUrl: String = "",
    val htmlUrl: String = "",
    val errorMessage: String? = null,
    val noReleasePublished: Boolean = false
)

object AppUpdateManager {
    private const val GITHUB_LATEST_RELEASE_API =
        "https://api.github.com/repos/sachinmandawi/NetCordon/releases/latest"

    fun getCurrentVersion(context: Context): String {
        return try {
            val pInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(context.packageName, android.content.pm.PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            pInfo.versionName ?: "1.0.0"
        } catch (_: Exception) {
            "1.0.0"
        }
    }

    suspend fun checkForUpdate(context: Context): UpdateCheckResult = withContext(Dispatchers.IO) {
        val currentVersion = getCurrentVersion(context)
        var conn: HttpURLConnection? = null
        try {
            val url = URL(GITHUB_LATEST_RELEASE_API)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github.v3+json")
                setRequestProperty("User-Agent", "NetCordon-Android")
                connectTimeout = 10000
                readTimeout = 10000
            }

            val responseCode = conn.responseCode
            if (responseCode == HttpURLConnection.HTTP_NOT_FOUND) {
                return@withContext UpdateCheckResult(
                    isUpdateAvailable = false,
                    latestVersion = "v$currentVersion",
                    currentVersion = "v$currentVersion",
                    htmlUrl = "https://github.com/sachinmandawi/NetCordon/releases",
                    noReleasePublished = true
                )
            }
            if (responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext UpdateCheckResult(
                    isUpdateAvailable = false,
                    latestVersion = "v$currentVersion",
                    currentVersion = "v$currentVersion",
                    errorMessage = "GitHub API response: $responseCode"
                )
            }

            val responseText = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(responseText)

            val rawTagName = json.optString("tag_name", "").trim()
            val latestVersion = rawTagName.removePrefix("v").removePrefix("V").trim()
            val releaseNotes = json.optString("body", "")
            val htmlUrl = json.optString("html_url", "")

            var downloadUrl = ""
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        downloadUrl = asset.optString("browser_download_url", "")
                        break
                    }
                }
            }

            if (downloadUrl.isEmpty()) {
                downloadUrl = htmlUrl
            }

            val isNewer = isVersionNewer(latestVersion, currentVersion)

            UpdateCheckResult(
                isUpdateAvailable = isNewer,
                latestVersion = if (latestVersion.isNotEmpty()) "v$latestVersion" else "v$currentVersion",
                currentVersion = "v$currentVersion",
                releaseNotes = releaseNotes,
                downloadUrl = downloadUrl,
                htmlUrl = htmlUrl
            )
        } catch (e: Exception) {
            UpdateCheckResult(
                isUpdateAvailable = false,
                latestVersion = "v$currentVersion",
                currentVersion = "v$currentVersion",
                errorMessage = e.localizedMessage ?: "Failed to connect to update server"
            )
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun getReleaseNotesForVersion(version: String): Result<String> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val tag = version.removePrefix("v").removePrefix("V").trim()
            val url = URL("https://api.github.com/repos/sachinmandawi/NetCordon/releases/tags/v$tag")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github.v3+json")
                setRequestProperty("User-Agent", "NetCordon-Android")
                connectTimeout = 10000
                readTimeout = 10000
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext Result.failure(Exception("HTTP ${conn.responseCode}"))
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            Result.success(JSONObject(body).optString("body", "").trim())
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    fun formatReleaseNotes(raw: String): String {
        if (raw.isBlank()) return ""
        fun clean(s: String): String = s
            .replace(Regex("\\*\\*(.+?)\\*\\*"), "$1")
            .replace(Regex("__(.+?)__"), "$1")
            .replace(Regex("`(.+?)`"), "$1")
            .replace(Regex("\\[(.+?)\\]\\((.+?)\\)"), "$1")
            .trim()
        val lines = raw.replace("\r\n", "\n").trim().lines()
        val out = mutableListOf<String>()
        var firstHeadingDone = false
        for (line in lines) {
            val t = line.trim()
            when {
                t.isEmpty() -> { if (out.isNotEmpty() && out.last().isNotEmpty()) out.add("") }
                t.startsWith("### ") -> out.add("🔹 " + clean(t.removePrefix("### ")))
                t.startsWith("## ") -> {
                    val title = clean(t.removePrefix("## "))
                    out.add((if (!firstHeadingDone) "✨ " else "🛠 ") + title)
                    firstHeadingDone = true
                }
                t.startsWith("# ") -> out.add("🎉 " + clean(t.removePrefix("# ")))
                t.startsWith("- ") || t.startsWith("* ") -> out.add("• " + clean(t.drop(2).trimStart()))
                Regex("^\\d+\\.\\s+").containsMatchIn(t) -> out.add("• " + clean(t.replaceFirst(Regex("^\\d+\\.\\s+"), "")))
                else -> out.add(clean(t))
            }
        }
        return out.joinToString("\n").trim()
    }

    internal fun isVersionNewer(latest: String, current: String): Boolean {
        if (latest.isBlank()) return false
        val cleanLatest = latest.removePrefix("v").removePrefix("V").trim()
        val cleanCurrent = current.removePrefix("v").removePrefix("V").trim()

        val latestParts = cleanLatest.split(".").mapNotNull { it.toIntOrNull() }
        val currentParts = cleanCurrent.split(".").mapNotNull { it.toIntOrNull() }

        val maxLen = maxOf(latestParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val l = latestParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (l > c) return true
            if (l < c) return false
        }
        return false
    }

    suspend fun downloadApkWithProgress(
        context: Context,
        downloadUrl: String,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val outputFile = File(context.cacheDir, "NetCordon_latest_update.apk")
        var realConn: HttpURLConnection? = null
        try {
            var currentUrl = downloadUrl
            var redirectCount = 0
            while (redirectCount < 5) {
                val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15000
                    readTimeout = 30000
                    setRequestProperty("User-Agent", "NetCordon-Android")
                    instanceFollowRedirects = false
                }
                val code = conn.responseCode
                if (code == HttpURLConnection.HTTP_MOVED_PERM ||
                    code == HttpURLConnection.HTTP_MOVED_TEMP ||
                    code == HttpURLConnection.HTTP_SEE_OTHER ||
                    code == 307 || code == 308
                ) {
                    val nextUrl = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (nextUrl.isNullOrBlank()) {
                        return@withContext Result.failure(Exception("Invalid redirect URL"))
                    }
                    currentUrl = URL(URL(currentUrl), nextUrl).toString()
                    redirectCount++
                } else {
                    realConn = conn
                    break
                }
            }

            val finalConn = realConn ?: return@withContext Result.failure(Exception("Too many redirects while downloading update"))
            val finalCode = finalConn.responseCode
            if (finalCode != HttpURLConnection.HTTP_OK) {
                return@withContext Result.failure(Exception("Download failed (HTTP $finalCode)"))
            }

            val totalBytes = finalConn.contentLengthLong
            if (outputFile.exists()) outputFile.delete()
            var lastReportAt = 0L
            finalConn.inputStream.use { input ->
                FileOutputStream(outputFile).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var bytesRead: Int
                    var totalRead = 0L
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        if (!isActive) throw CancellationException("Download cancelled")
                        output.write(buffer, 0, bytesRead)
                        totalRead += bytesRead
                        val now = System.currentTimeMillis()
                        if (now - lastReportAt >= 80L) {
                            lastReportAt = now
                            val bytesSoFar = totalRead
                            withContext(Dispatchers.Main) {
                                onProgress(bytesSoFar, totalBytes)
                            }
                        }
                    }
                    output.flush()
                }
            }
            val finalTotal = if (totalBytes > 0L) totalBytes else outputFile.length()
            withContext(Dispatchers.Main) {
                onProgress(outputFile.length(), finalTotal)
            }
            Result.success(outputFile)
        } catch (ce: CancellationException) {
            if (outputFile.exists()) outputFile.delete()
            throw ce
        } catch (e: Exception) {
            if (outputFile.exists()) outputFile.delete()
            Result.failure(e)
        } finally {
            realConn?.disconnect()
        }
    }

    suspend fun downloadAndInstallApk(
        context: Context,
        downloadUrl: String,
        onProgress: (Float) -> Unit,
        onComplete: () -> Unit,
        onError: (String) -> Unit
    ) = withContext(Dispatchers.IO) {
        val outputFile = File(context.cacheDir, "NetCordon_latest_update.apk")
        var realConn: HttpURLConnection? = null
        try {
            var currentUrl = downloadUrl
            var redirectCount = 0
            while (redirectCount < 5) {
                val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15000
                    readTimeout = 30000
                    setRequestProperty("User-Agent", "NetCordon-Android")
                    instanceFollowRedirects = false
                }
                val code = conn.responseCode
                if (code == HttpURLConnection.HTTP_MOVED_PERM ||
                    code == HttpURLConnection.HTTP_MOVED_TEMP ||
                    code == HttpURLConnection.HTTP_SEE_OTHER ||
                    code == 307 || code == 308
                ) {
                    val nextUrl = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (nextUrl.isNullOrBlank()) {
                        withContext(Dispatchers.Main) {
                            onError("Invalid redirect URL")
                        }
                        return@withContext
                    }
                    currentUrl = URL(URL(currentUrl), nextUrl).toString()
                    redirectCount++
                } else {
                    realConn = conn
                    break
                }
            }

            val finalConn = realConn ?: run {
                withContext(Dispatchers.Main) {
                    onError("Too many redirects while downloading update")
                }
                return@withContext
            }

            val finalCode = finalConn.responseCode
            if (finalCode != HttpURLConnection.HTTP_OK) {
                withContext(Dispatchers.Main) {
                    onError("Download failed (HTTP $finalCode)")
                }
                return@withContext
            }

            val totalBytes = finalConn.contentLengthLong
            if (outputFile.exists()) {
                outputFile.delete()
            }

            finalConn.inputStream.use { input ->
                FileOutputStream(outputFile).use { output ->
                    val buffer = ByteArray(8192)
                    var bytesRead: Int
                    var totalRead = 0L

                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        totalRead += bytesRead
                        if (totalBytes > 0) {
                            val progress = totalRead.toFloat() / totalBytes.toFloat()
                            withContext(Dispatchers.Main) {
                                onProgress(progress.coerceIn(0f, 1f))
                            }
                        }
                    }
                    output.flush()
                }
            }

            val installError = withContext(Dispatchers.Main) {
                installApk(context, outputFile)
            }
            withContext(Dispatchers.Main) {
                if (installError == null) {
                    onComplete()
                } else {
                    onError(installError)
                }
            }
        } catch (e: Exception) {
            if (outputFile.exists()) outputFile.delete()
            withContext(Dispatchers.Main) {
                onError(e.localizedMessage ?: "Download failed")
            }
        } finally {
            realConn?.disconnect()
        }
    }

    fun installApk(context: Context, apkFile: File): String? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (!context.packageManager.canRequestPackageInstalls()) {
                    val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                        data = Uri.parse("package:${context.packageName}")
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(intent)
                    return "Allow 'Install unknown apps' for NetCordon and retry"
                }
            }

            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )

            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
            }
            context.startActivity(installIntent)
            null
        } catch (e: Exception) {
            android.util.Log.e("AppUpdateManager", "Failed to install APK via FileProvider", e)
            e.localizedMessage ?: "Failed to launch APK installer"
        }
    }
}