package com.sachinmandawi.netcordon

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicLong

object UpdateNotifier {
    const val UPDATE_CHECK_INTERVAL_MS = 12L * 60L * 60L * 1000L

    const val CHANNEL_ID = "app_updates"
    const val CHANNEL_NAME = "App Updates"
    const val NOTIFICATION_ID = 9001

    const val ACTION_CHECK = "com.sachinmandawi.netcordon.UPDATE_CHECK"
    const val ACTION_DOWNLOAD = "com.sachinmandawi.netcordon.UPDATE_DOWNLOAD"
    const val ACTION_LATER = "com.sachinmandawi.netcordon.UPDATE_LATER"
    const val ACTION_CANCEL = "com.sachinmandawi.netcordon.UPDATE_CANCEL"

    const val EXTRA_VERSION_TAG = "extra_update_version_tag"
    const val EXTRA_DOWNLOAD_URL = "extra_update_download_url"
    const val EXTRA_HTML_URL = "extra_update_html_url"
    const val EXTRA_INSTALL_UPDATE_PATH = "extra_install_update_path"

    private const val RC_ALARM = 9100
    private const val RC_CONTENT = 9101
    private const val RC_UPDATE_NOW = 9102
    private const val RC_LATER = 9103
    private const val RC_CANCEL = 9104
    private const val RC_INSTALL = 9105

    private const val ACCENT_COLOR = 0xFFFF6060.toInt()

    private val downloadLock = Any()
    private val downloadTokenSeq = AtomicLong(0L)
    @Volatile
    private var activeDownloadToken: Long = -1L
    @Volatile
    private var activeDownloadJob: Job? = null

    internal fun normalizeVersionTag(tag: String): String =
        tag.trim().removePrefix("v").removePrefix("V").trim()

    internal fun shouldCheckForUpdate(
        nowMs: Long,
        lastCheckMs: Long,
        enabled: Boolean
    ): Boolean {
        if (!enabled) return false
        if (lastCheckMs <= 0L) return true
        if (nowMs < lastCheckMs) return true
        return nowMs - lastCheckMs >= UPDATE_CHECK_INTERVAL_MS
    }

    internal fun shouldNotifyForVersion(
        latestTag: String,
        currentVersion: String,
        lastNotifiedTag: String,
        enabled: Boolean
    ): Boolean {
        if (!enabled) return false
        val cleanLatest = normalizeVersionTag(latestTag)
        if (cleanLatest.isEmpty()) return false
        if (!AppUpdateManager.isVersionNewer(cleanLatest, currentVersion)) return false
        val cleanLastNotified = normalizeVersionTag(lastNotifiedTag)
        if (cleanLastNotified.isNotEmpty() && cleanLastNotified.equals(cleanLatest, ignoreCase = true)) {
            return false
        }
        return true
    }

    internal fun isSafeUpdateApkPath(path: String, cacheDir: File): Boolean {
        if (path.isBlank()) return false
        val apkFile = File(path)
        if (!apkFile.isFile || apkFile.length() <= 0L) return false
        val cacheCanonical = runCatching { cacheDir.canonicalPath }.getOrNull() ?: return false
        val fileCanonical = runCatching { apkFile.canonicalPath }.getOrNull() ?: return false
        return fileCanonical.startsWith(cacheCanonical + File.separator) &&
            fileCanonical.endsWith(".apk", ignoreCase = true)
    }

    internal fun nextDownloadToken(): Long = downloadTokenSeq.incrementAndGet()

    internal fun registerActiveDownloadJob(token: Long, job: Job) {
        val previous: Job?
        synchronized(downloadLock) {
            previous = activeDownloadJob
            activeDownloadToken = token
            activeDownloadJob = job
        }
        previous?.cancel()
    }

    internal fun clearActiveDownloadJob(token: Long) {
        synchronized(downloadLock) {
            if (activeDownloadToken == token) {
                activeDownloadJob = null
                activeDownloadToken = -1L
            }
        }
    }

    internal fun isDownloadTokenActive(token: Long): Boolean = synchronized(downloadLock) {
        activeDownloadToken == token
    }

    internal fun cancelNotificationIfTokenMatches(context: Context, token: Long) {
        if (isDownloadTokenActive(token)) {
            cancelNotification(context)
        }
    }

    internal fun showErrorNotificationIfTokenMatches(context: Context, token: Long) {
        if (isDownloadTokenActive(token)) {
            showErrorNotification(context)
        }
    }

    fun cancelActiveDownload(context: Context) {
        val previous: Job?
        synchronized(downloadLock) {
            activeDownloadToken = -1L
            previous = activeDownloadJob
            activeDownloadJob = null
        }
        previous?.cancel()
        cancelNotification(context)
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Silent alerts when a new NetCordon update is available"
            setSound(null, null)
            enableVibration(false)
        }
        nm.createNotificationChannel(channel)
    }

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return false
            }
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun schedule(context: Context) {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = alarmPendingIntent(appCtx)
        val triggerAt = System.currentTimeMillis() + UPDATE_CHECK_INTERVAL_MS
        am.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            UPDATE_CHECK_INTERVAL_MS,
            pi
        )
    }

    fun cancel(context: Context) {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        am.cancel(alarmPendingIntent(appCtx))
    }

    fun syncSchedule(context: Context) {
        ensureChannel(context)
        if (PrefsManager.isUpdateNotificationsEnabled(context)) {
            schedule(context)
        } else {
            cancel(context)
        }
    }

    fun cancelNotification(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.cancel(NOTIFICATION_ID)
    }

    suspend fun checkAndNotify(
        context: Context,
        notifyIfAvailable: Boolean = true
    ): UpdateCheckResult? = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val enabled = PrefsManager.isUpdateNotificationsEnabled(appCtx)
        val now = System.currentTimeMillis()
        val lastCheck = PrefsManager.getLastUpdateCheckMs(appCtx)
        if (!shouldCheckForUpdate(now, lastCheck, enabled)) return@withContext null

        val result = AppUpdateManager.checkForUpdate(appCtx)
        if (result.errorMessage == null) {
            PrefsManager.setLastUpdateCheckMs(appCtx, System.currentTimeMillis())
        }

        if (notifyIfAvailable && result.isUpdateAvailable) {
            val currentVersion = AppUpdateManager.getCurrentVersion(appCtx)
            val lastNotified = PrefsManager.getLastNotifiedUpdateVersion(appCtx)
            if (shouldNotifyForVersion(result.latestVersion, currentVersion, lastNotified, enabled)) {
                if (showAvailableNotification(appCtx, result.latestVersion, result.downloadUrl, result.htmlUrl)) {
                    PrefsManager.setLastNotifiedUpdateVersion(appCtx, result.latestVersion)
                }
            }
        }
        result
    }

    fun showAvailableNotification(
        context: Context,
        latestTag: String,
        downloadUrl: String,
        htmlUrl: String
    ): Boolean {
        val appCtx = context.applicationContext
        ensureChannel(appCtx)
        if (!canPostNotifications(appCtx)) return false

        val cleanCurrent = normalizeVersionTag(AppUpdateManager.getCurrentVersion(appCtx))
        val formattedLatest = formatVersionTag(latestTag)
        val openAppPi = openMainActivityPendingIntent(appCtx, RC_CONTENT)

        val updateNowPi = if (AppUpdateManager.isValidApkDownloadUrl(downloadUrl)) {
            val downloadIntent = Intent(appCtx, UpdateNotificationReceiver::class.java).apply {
                action = ACTION_DOWNLOAD
                putExtra(EXTRA_VERSION_TAG, formattedLatest)
                putExtra(EXTRA_DOWNLOAD_URL, downloadUrl)
                putExtra(EXTRA_HTML_URL, htmlUrl)
            }
            PendingIntent.getBroadcast(
                appCtx,
                RC_UPDATE_NOW,
                downloadIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        } else {
            val fallbackUrl = if (AppUpdateManager.isHttpsUrl(htmlUrl)) {
                htmlUrl.trim()
            } else {
                "https://github.com/sachinmandawi/NetCordon/releases"
            }
            val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            PendingIntent.getActivity(
                appCtx,
                RC_UPDATE_NOW,
                browserIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val laterIntent = Intent(appCtx, UpdateNotificationReceiver::class.java).apply {
            action = ACTION_LATER
        }
        val laterPi = PendingIntent.getBroadcast(
            appCtx,
            RC_LATER,
            laterIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appCtx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ACCENT_COLOR)
            .setContentTitle("Update Available: $formattedLatest")
            .setContentText("New version is ready to download")
            .setSubText("v$cleanCurrent → $formattedLatest")
            .setContentIntent(openAppPi)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .addAction(0, "Update Now", updateNowPi)
            .addAction(0, "Later", laterPi)
            .build()

        return notifySafely(appCtx, notification)
    }

    fun showDownloadingNotification(
        context: Context,
        latestTag: String,
        progressPct: Int,
        indeterminate: Boolean
    ) {
        val appCtx = context.applicationContext
        ensureChannel(appCtx)
        if (!canPostNotifications(appCtx)) return

        val formattedLatest = formatVersionTag(latestTag)
        val clampedPct = progressPct.coerceIn(0, 100)
        val cancelIntent = Intent(appCtx, UpdateNotificationReceiver::class.java).apply {
            action = ACTION_CANCEL
        }
        val cancelPi = PendingIntent.getBroadcast(
            appCtx,
            RC_CANCEL,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appCtx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ACCENT_COLOR)
            .setContentTitle("Downloading $formattedLatest…")
            .setContentText(if (indeterminate) "Starting download…" else "$clampedPct%")
            .setProgress(100, clampedPct, indeterminate)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .addAction(0, "Cancel", cancelPi)
            .build()

        notifySafely(appCtx, notification)
    }

    fun showReadyNotification(
        context: Context,
        latestTag: String,
        apkFilePath: String
    ) {
        val appCtx = context.applicationContext
        ensureChannel(appCtx)
        if (!canPostNotifications(appCtx)) return

        val formattedLatest = formatVersionTag(latestTag)
        val installIntent = Intent(appCtx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_INSTALL_UPDATE_PATH, apkFilePath)
        }
        val installPi = PendingIntent.getActivity(
            appCtx,
            RC_INSTALL,
            installIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appCtx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ACCENT_COLOR)
            .setContentTitle("NetCordon $formattedLatest Ready")
            .setContentText("Tap Install to update")
            .setContentIntent(installPi)
            .setOngoing(false)
            .setAutoCancel(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .addAction(0, "Install", installPi)
            .build()

        notifySafely(appCtx, notification)
    }

    fun showErrorNotification(context: Context) {
        val appCtx = context.applicationContext
        ensureChannel(appCtx)
        if (!canPostNotifications(appCtx)) return

        val openAppPi = openMainActivityPendingIntent(appCtx, RC_CONTENT)
        val notification = NotificationCompat.Builder(appCtx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ACCENT_COLOR)
            .setContentTitle("Update Download Failed")
            .setContentText("Tap to retry in NetCordon")
            .setContentIntent(openAppPi)
            .setOngoing(false)
            .setAutoCancel(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        notifySafely(appCtx, notification)
    }

    suspend fun downloadFromNotification(
        context: Context,
        latestTag: String,
        downloadUrl: String,
        token: Long? = null
    ) {
        val appCtx = context.applicationContext
        val formattedLatest = formatVersionTag(latestTag)
        fun isStillActive(): Boolean = token == null || isDownloadTokenActive(token)
        var lastPct = -1
        var lastPostMs = 0L

        if (!isStillActive()) return
        showDownloadingNotification(appCtx, formattedLatest, 0, indeterminate = true)

        val result = try {
            AppUpdateManager.downloadApkWithProgress(appCtx, downloadUrl) { done, total ->
                if (!isStillActive()) return@downloadApkWithProgress
                val indeterminate = total <= 0L
                val pct = if (total > 0L) ((done * 100L) / total).toInt().coerceIn(0, 100) else 0
                val now = System.currentTimeMillis()
                if (pct == 100 || lastPct < 0 || pct - lastPct >= 2 || now - lastPostMs >= 400L) {
                    lastPct = pct
                    lastPostMs = now
                    showDownloadingNotification(appCtx, formattedLatest, pct, indeterminate = indeterminate)
                }
            }
        } catch (ce: CancellationException) {
            if (isStillActive()) {
                cancelNotification(appCtx)
            }
            throw ce
        }

        if (!isStillActive()) return
        result.onSuccess { apkFile ->
            showReadyNotification(appCtx, formattedLatest, apkFile.absolutePath)
        }.onFailure { err ->
            if (err is CancellationException) {
                cancelNotification(appCtx)
            } else {
                showErrorNotification(appCtx)
            }
        }
    }

    private fun formatVersionTag(tag: String): String {
        val clean = normalizeVersionTag(tag)
        return if (clean.isNotEmpty()) "v$clean" else tag.trim()
    }

    private fun alarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, UpdateNotificationReceiver::class.java).apply {
            action = ACTION_CHECK
        }
        return PendingIntent.getBroadcast(
            context,
            RC_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun openMainActivityPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun notifySafely(context: Context, notification: android.app.Notification): Boolean {
        return try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
            nm.notify(NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        } catch (_: Exception) {
            false
        }
    }
}
