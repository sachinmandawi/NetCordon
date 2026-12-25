package com.sachinmandawi.netcordon

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat

class AppShieldService : Service() {

    private lateinit var workerThread: HandlerThread
    private lateinit var handler: Handler
    @Volatile private var isRunning = false
    @Volatile private var lastForegroundPackage = ""
    private val shieldedPackages: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()
    private val packageUidMap = java.util.concurrent.ConcurrentHashMap<String, Int>()
    private val serviceGeneration = java.util.concurrent.atomic.AtomicInteger(0)
    private val reapplyRunnable = Runnable { reapplyAllGranularRules() }

    private val checkForegroundRunnable = object : Runnable {
        override fun run() {
            if (!isRunning) return
            try {
                val currentApp = getForegroundPackageName()
                if (currentApp.isNotEmpty() && currentApp != lastForegroundPackage) {
                    Log.d(TAG, "Foreground App Changed: $lastForegroundPackage -> $currentApp")
                    val prevApp = lastForegroundPackage
                    lastForegroundPackage = currentApp
                    onForegroundAppChanged(prevApp, currentApp)
                }

                checkBackgroundLeaks()
                checkDailyQuotas()
                checkChain3Watchdog()
            } catch (e: Exception) {
                Log.e(TAG, "Error in foreground poll tick", e)
            } finally {
                if (isRunning && ::handler.isInitialized) {
                    handler.postDelayed(this, 500) // Poll on worker thread
                }
            }
        }
    }

    private var leakCheckTicks = 0
    private var chain3WatchdogTicks = 0

    private fun checkChain3Watchdog() {
        chain3WatchdogTicks++
        // Check every 60 seconds (120 ticks of 500ms)
        if (chain3WatchdogTicks < 120) return
        chain3WatchdogTicks = 0

        if (!isRunning || shieldedPackages.isEmpty()) return
        if (!ShizukuManager.isShizukuAvailable() || !ShizukuManager.hasShizukuPermission()) return

        val enabled = ShizukuManager.isChain3Enabled()
        if (enabled == false) {
            val restored = ShizukuManager.ensureChain3Enabled()
            PersistentLogManager.append(
                this,
                if (restored) "W" else "E",
                "Watchdog: Chain-3 was disabled — ${if (restored) "re-enabled automatically" else "failed to re-enable"}"
            )
            if (restored) {
                reapplyAllGranularRules()
            }
        }
    }

    private fun getAppLabel(packageName: String): String {
        return try {
            val pm = packageManager
            val ai = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(packageName, android.content.pm.PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, 0)
            }
            pm.getApplicationLabel(ai).toString()
        } catch (_: Exception) {
            packageName.substringAfterLast('.')
        }
    }

    private fun checkBackgroundLeaks() {
        leakCheckTicks++
        // Check every 30 seconds (60 ticks of 500ms)
        if (leakCheckTicks < 60) return
        leakCheckTicks = 0

        if (!PrefsManager.isLeakAlertsEnabled(this)) return

        val threshold = PrefsManager.getLeakAlertThreshold(this)
        val fg = lastForegroundPackage

        // Detect packages that actually attempted background wake/service activity in the last 30s
        val activeBgPackages = mutableSetOf<String>()
        try {
            val usm = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            if (usm != null) {
                val now = System.currentTimeMillis()
                val events = usm.queryEvents(now - 30_000L, now)
                if (events != null) {
                    val event = UsageEvents.Event()
                    while (events.hasNextEvent()) {
                        events.getNextEvent(event)
                        val evPkg = event.packageName ?: continue
                        if (evPkg != fg && shieldedPackages.contains(evPkg)) {
                            activeBgPackages.add(evPkg)
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }

        for (pkg in activeBgPackages) {
            if (pkg == fg) continue
            PrefsManager.recordBlockedAttempt(this, pkg, 1)

            val count = PrefsManager.getTodayBlockedAttempts(this)[pkg] ?: 0
            if (count >= threshold && count % threshold == 0) {
                dispatchLeakNotification(pkg, count)
            }
        }
    }

    private fun dispatchLeakNotification(packageName: String, attempts: Int) {
        val appName = getAppLabel(packageName)

        val blackoutIntent = Intent(this, AppShieldService::class.java).apply {
            action = ACTION_QUICK_BLACKOUT
            putExtra(EXTRA_PACKAGE, packageName)
        }
        val blackoutPI = PendingIntent.getService(
            this,
            packageName.hashCode(),
            blackoutIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(this, AppShieldService::class.java).apply {
            action = ACTION_DISMISS
            putExtra(EXTRA_PACKAGE, packageName)
        }
        val dismissPI = PendingIntent.getService(
            this,
            (packageName + "_dismiss").hashCode(),
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openAppPI = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP },
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, LEAK_CHANNEL_ID)
            .setContentTitle("🚨 Background Data Leak: $appName")
            .setContentText("Attempted $attempts background connections while closed. Tap to isolate.")
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFFFF5252.toInt())
            .setContentIntent(openAppPI)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(0, "🔴 Total Blackout", blackoutPI)
            .addAction(0, "✕ Dismiss", dismissPI)
            .build()

        notifySafely(packageName.hashCode(), notification)
    }

    private fun notifySafely(id: Int, notification: Notification) {
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            nm.notify(id, notification)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to post notification $id", e)
        }
    }

    private var quotaCheckTicks = 0

    private fun checkDailyQuotas() {
        quotaCheckTicks++
        // Check every 10 seconds (20 ticks of 500ms)
        if (quotaCheckTicks < 20) return
        quotaCheckTicks = 0

        // 1. Midnight Auto-Reset: Unblock apps whose daily quota expired yesterday
        val unblocked = PrefsManager.checkAndResetQuotaDaily(this)
        if (unblocked.isNotEmpty()) {
            Log.d(TAG, "Midnight reset: Unblocking ${unblocked.size} apps that hit quota yesterday")
            val blockNotifs = PrefsManager.isBlockNotifications(this)
            val isWifi = isWifiActive()
            val savedSmart = PrefsManager.getSmartShieldPackages(this)
            val savedWifi = PrefsManager.getWifiBlockedPackages(this)
            val savedData = PrefsManager.getDataBlockedPackages(this)
            val savedBlackout = PrefsManager.getBlackoutPackages(this)
            val strictBg = PrefsManager.getStrictBackgroundPackages(this)
            val allowedRules = mutableListOf<ShizukuManager.BatchAppRule>()
            val restrictedRules = mutableListOf<ShizukuManager.BatchAppRule>()
            for (pkg in unblocked) {
                val uid = packageUidMap[pkg] ?: PrefsManager.getPackageUidMap(this)[pkg] ?: continue
                val isFg = (pkg == lastForegroundPackage)
                val mode = PrefsManager.computeEffectiveIsolationMode(
                    isBlackout = savedBlackout.contains(pkg),
                    isSmartShield = savedSmart.contains(pkg),
                    isWifiBlocked = savedWifi.contains(pkg),
                    isDataBlocked = savedData.contains(pkg),
                    isWifiActive = isWifi,
                    isForeground = isFg
                )
                val rule = ShizukuManager.BatchAppRule(
                    packageName = pkg,
                    uid = uid,
                    mode = mode,
                    isForeground = isFg,
                    strictBackground = strictBg.contains(pkg)
                )
                if (mode == AppIsolationMode.ALLOWED) allowedRules.add(rule) else restrictedRules.add(rule)
            }
            if (allowedRules.isNotEmpty()) {
                ShizukuManager.applyBatchIsolationRules(allowedRules, blockNotifications = false)
            }
            if (restrictedRules.isNotEmpty()) {
                ShizukuManager.applyBatchIsolationRules(restrictedRules, blockNotifications = blockNotifs)
            }
        }

        // 2. Evaluate active daily quotas
        val quotas = PrefsManager.getAllDailyQuotas(this)
        if (quotas.isEmpty()) return

        val (startTime, endTime) = DataUsageManager.getTimeRange("today")
        val quotaBlocked = PrefsManager.getQuotaBlockedPackages(this)
        val quotaWarned = PrefsManager.getQuotaWarnedPackages(this)

        for ((pkg, quotaBytes) in quotas) {
            if (quotaBytes <= 0L || quotaBlocked.contains(pkg)) continue
            val uid = packageUidMap[pkg] ?: PrefsManager.getPackageUidMap(this)[pkg] ?: continue

            val stats = DataUsageManager.getUidStats(this, uid, startTime, endTime)
            val totalBytesToday = stats.first + stats.second + stats.third + stats.fourth

            if (totalBytesToday >= quotaBytes) {
                Log.d(TAG, "🚨 Daily Quota Reached for $pkg: $totalBytesToday >= $quotaBytes -> Enforcing TOTAL_BLACKOUT")
                PrefsManager.setAppQuotaBlocked(this, pkg, true)
                shieldedPackages.add(pkg)
                PrefsManager.saveShieldedPackages(this, shieldedPackages)
                ShizukuManager.setAppIsolation(pkg, uid, AppIsolationMode.TOTAL_BLACKOUT, isForeground = false, blockNotifications = PrefsManager.isBlockNotifications(this))
                PersistentLogManager.append(this, "W", "Quota: ${getAppLabel(pkg)} hit ${DataUsageManager.formatBytes(quotaBytes)} — Blackout applied")
                dispatchQuotaNotification(pkg, totalBytesToday, quotaBytes)
            } else if (!quotaWarned.contains(pkg) && PrefsManager.isQuotaWarningReached(totalBytesToday, quotaBytes)) {
                PrefsManager.markQuotaWarned(this, pkg)
                PersistentLogManager.append(this, "W", "Quota: ${getAppLabel(pkg)} reached 80% (${DataUsageManager.formatBytes(totalBytesToday)} / ${DataUsageManager.formatBytes(quotaBytes)})")
                dispatchQuotaWarningNotification(pkg, totalBytesToday, quotaBytes)
            }
        }
    }

    private fun dispatchQuotaWarningNotification(packageName: String, usedBytes: Long, quotaBytes: Long) {
        val appName = getAppLabel(packageName)
        val openAppPI = PendingIntent.getActivity(
            this,
            (packageName + "_qw_open").hashCode(),
            Intent(this, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP },
            PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, LEAK_CHANNEL_ID)
            .setContentTitle("80% Daily Data Used: $appName")
            .setContentText("Used ${DataUsageManager.formatBytes(usedBytes)} of ${DataUsageManager.formatBytes(quotaBytes)} limit today.")
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFFFFB300.toInt())
            .setContentIntent(openAppPI)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        notifySafely((packageName + "_quota_warn").hashCode(), notification)
    }

    private fun dispatchQuotaNotification(packageName: String, usedBytes: Long, quotaBytes: Long) {
        val appName = getAppLabel(packageName)

        val extendIntent = Intent(this, AppShieldService::class.java).apply {
            action = ACTION_EXTEND_QUOTA
            putExtra(EXTRA_PACKAGE, packageName)
        }
        val extendPI = PendingIntent.getService(
            this,
            (packageName + "_extend").hashCode(),
            extendIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(this, AppShieldService::class.java).apply {
            action = ACTION_DISMISS
            putExtra(EXTRA_PACKAGE, packageName)
        }
        val dismissPI = PendingIntent.getService(
            this,
            (packageName + "_dismiss_q").hashCode(),
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openAppPI = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP },
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, LEAK_CHANNEL_ID)
            .setContentTitle("🚨 Daily Data Limit Hit: $appName")
            .setContentText("Used ${DataUsageManager.formatBytes(usedBytes)} of ${DataUsageManager.formatBytes(quotaBytes)} limit. Auto-blocked until midnight.")
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFFFF5252.toInt())
            .setContentIntent(openAppPI)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(0, "➕ Extend +500MB", extendPI)
            .addAction(0, "✕ Dismiss", dismissPI)
            .build()

        notifySafely((packageName + "_quota").hashCode(), notification)
    }

    private val screenReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent == null || !::handler.isInitialized) return
            handler.post {
                when (intent.action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        if (PrefsManager.isScreenOffShield(this@AppShieldService)) {
                            Log.d(TAG, "Screen OFF detected: Enforcing strict lockdown on all shielded apps")
                            val blockNotifs = PrefsManager.isBlockNotifications(this@AppShieldService)
                            val isWifi = isWifiActive()
                            val savedSmart = PrefsManager.getSmartShieldPackages(this@AppShieldService)
                            val savedWifi = PrefsManager.getWifiBlockedPackages(this@AppShieldService)
                            val savedData = PrefsManager.getDataBlockedPackages(this@AppShieldService)
                            val savedBlackout = PrefsManager.getBlackoutPackages(this@AppShieldService)
                            val quotaBlocked = PrefsManager.getQuotaBlockedPackages(this@AppShieldService)
                            val strictBg = PrefsManager.getStrictBackgroundPackages(this@AppShieldService)
                            val batch = mutableListOf<ShizukuManager.BatchAppRule>()
                            for (pkg in shieldedPackages) {
                                val uid = packageUidMap[pkg] ?: PrefsManager.getPackageUidMap(this@AppShieldService)[pkg] ?: continue
                                val effectiveMode = PrefsManager.computeEffectiveIsolationMode(
                                    isBlackout = savedBlackout.contains(pkg) || quotaBlocked.contains(pkg),
                                    isSmartShield = savedSmart.contains(pkg),
                                    isWifiBlocked = savedWifi.contains(pkg),
                                    isDataBlocked = savedData.contains(pkg),
                                    isWifiActive = isWifi,
                                    isForeground = false
                                )
                                val screenOffMode = if (effectiveMode == AppIsolationMode.TOTAL_BLACKOUT) {
                                    AppIsolationMode.TOTAL_BLACKOUT
                                } else {
                                    AppIsolationMode.SMART_SHIELD
                                }
                                batch.add(
                                    ShizukuManager.BatchAppRule(
                                        packageName = pkg,
                                        uid = uid,
                                        mode = screenOffMode,
                                        isForeground = false,
                                        strictBackground = strictBg.contains(pkg)
                                    )
                                )
                            }
                            if (batch.isNotEmpty()) {
                                ShizukuManager.applyBatchIsolationRules(batch, blockNotifications = blockNotifs)
                            }
                        }
                    }
                    Intent.ACTION_USER_PRESENT, Intent.ACTION_SCREEN_ON -> {
                        if (isRunning && shieldedPackages.isNotEmpty() && ShizukuManager.hasShizukuPermission()) {
                            if (ShizukuManager.isChain3Enabled() == false) {
                                val ok = ShizukuManager.ensureChain3Enabled()
                                if (ok) {
                                    PersistentLogManager.append(this@AppShieldService, "W", "Watchdog: Chain-3 restored on wake")
                                    reapplyAllGranularRules()
                                }
                            }
                        }
                        val currentForeground = getForegroundPackageName()
                        if (currentForeground.isNotEmpty()) {
                            val prevApp = lastForegroundPackage
                            lastForegroundPackage = currentForeground
                            onForegroundAppChanged(prevApp, currentForeground)
                        }
                    }
                }
            }
        }
    }

    @Volatile private var lastObservedWifiState: Boolean? = null

    private val networkCallback = object : android.net.ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: android.net.Network, capabilities: android.net.NetworkCapabilities) {
            try {
                val isWifi = capabilities.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI)
                // Filter out RSSI / link-speed jitter — only reapply if connection type actually flipped!
                if (lastObservedWifiState == isWifi) return
                lastObservedWifiState = isWifi
                if (::handler.isInitialized) {
                    handler.post { reapplyAllGranularRules() }
                }
            } catch (e: Exception) {
                Log.e(TAG, "NetworkCallback capabilities error", e)
            }
        }

        override fun onLost(network: android.net.Network) {
            try {
                val isWifi = isWifiActive()
                if (lastObservedWifiState == isWifi) return
                lastObservedWifiState = isWifi
                if (::handler.isInitialized) {
                    handler.post { reapplyAllGranularRules() }
                }
            } catch (e: Exception) {
                Log.e(TAG, "NetworkCallback onLost error", e)
            }
        }
    }

    private fun isWifiActive(): Boolean {
        return try {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager ?: return false
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI)
        } catch (e: Exception) {
            false
        }
    }

    private val packageAddedReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != Intent.ACTION_PACKAGE_ADDED) return
            if (intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)) return
            if (!PrefsManager.isNewAppAlertsEnabled(this@AppShieldService)) return
            val pkg = intent.data?.schemeSpecificPart ?: return
            if (pkg == packageName || !::handler.isInitialized) return
            handler.post {
                try {
                    val uid = packageManager.getApplicationInfo(pkg, 0).uid
                    packageUidMap[pkg] = uid
                    PrefsManager.savePackageUidMap(this@AppShieldService, packageUidMap)
                    PersistentLogManager.append(this@AppShieldService, "I", "New app installed: ${getAppLabel(pkg)} ($pkg)")
                    dispatchNewAppNotification(pkg, uid)
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun dispatchNewAppNotification(pkg: String, uid: Int) {
        val appName = getAppLabel(pkg)
        fun actionPI(actionName: String, suffix: String): PendingIntent {
            val i = Intent(this, AppShieldService::class.java).apply {
                action = actionName
                putExtra(EXTRA_PACKAGE, pkg)
                putExtra(EXTRA_UID, uid)
            }
            return PendingIntent.getService(
                this,
                (pkg + suffix).hashCode(),
                i,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
        val openPI = PendingIntent.getActivity(
            this,
            (pkg + "_new_open").hashCode(),
            Intent(this, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP },
            PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, LEAK_CHANNEL_ID)
            .setContentTitle("New App Installed: $appName")
            .setContentText("Choose network access rule for $appName")
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFF00C853.toInt())
            .setContentIntent(openPI)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(0, "Allow", actionPI(ACTION_NEW_APP_ALLOW, "_na_allow"))
            .addAction(0, "Shield", actionPI(ACTION_NEW_APP_SHIELD, "_na_shield"))
            .addAction(0, "Blackout", actionPI(ACTION_NEW_APP_BLACKOUT, "_na_block"))
            .build()
        notifySafely((pkg + "_newapp").hashCode(), notification)
    }

    override fun onCreate() {
        super.onCreate()
        workerThread = HandlerThread("AppShieldWorker").apply { start() }
        handler = Handler(workerThread.looper)
        startForegroundServiceNotification()
        loadPersistedState()
        val filter = android.content.IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        androidx.core.content.ContextCompat.registerReceiver(
            this,
            screenReceiver,
            filter,
            androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
        )
        try {
            val pkgFilter = android.content.IntentFilter(Intent.ACTION_PACKAGE_ADDED).apply {
                addDataScheme("package")
            }
            androidx.core.content.ContextCompat.registerReceiver(
                this,
                packageAddedReceiver,
                pkgFilter,
                androidx.core.content.ContextCompat.RECEIVER_EXPORTED
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error registering packageAddedReceiver", e)
        }
        try {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
            val request = android.net.NetworkRequest.Builder()
                .addCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm?.registerNetworkCallback(request, networkCallback)
        } catch (e: Exception) {
            Log.e(TAG, "Error registering network callback", e)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        try {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
            cm?.unregisterNetworkCallback(networkCallback)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        try {
            unregisterReceiver(screenReceiver)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        try {
            unregisterReceiver(packageAddedReceiver)
        } catch (_: Exception) {
        }
        if (::workerThread.isInitialized) {
            handler.removeCallbacksAndMessages(null)
            workerThread.quitSafely()
        }
    }

    private fun loadPersistedState() {
        val savedPkgs = PrefsManager.getShieldedPackages(this)
        val savedUids = PrefsManager.getPackageUidMap(this)
        packageUidMap.clear()
        packageUidMap.putAll(savedUids)
        if (savedPkgs.isNotEmpty()) {
            shieldedPackages.clear()
            shieldedPackages.addAll(savedPkgs)
            Log.d(TAG, "Restored ${shieldedPackages.size} shielded packages from persistent storage")
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Always satisfy Android 12-15 startForegroundService() contract within 5s
        updateForegroundNotification()

        val action = intent?.action
        if (action == ACTION_PAUSE_FIREWALL || action == ACTION_RESUME_FIREWALL) {
            val resume = action == ACTION_RESUME_FIREWALL
            handler.post {
                if (resume) resumeMonitoring() else pauseMonitoring()
            }
            return START_STICKY
        }
        if (action == ACTION_NEW_APP_ALLOW || action == ACTION_NEW_APP_SHIELD || action == ACTION_NEW_APP_BLACKOUT) {
            val pkg = intent.getStringExtra(EXTRA_PACKAGE)
            val passedUid = intent.getIntExtra(EXTRA_UID, -1)
            if (pkg != null) {
                val chosenMode = when (action) {
                    ACTION_NEW_APP_BLACKOUT -> AppIsolationMode.TOTAL_BLACKOUT
                    ACTION_NEW_APP_SHIELD -> AppIsolationMode.SMART_SHIELD
                    else -> AppIsolationMode.ALLOWED
                }
                handler.post {
                    PrefsManager.setAppIsolationMode(this@AppShieldService, pkg, chosenMode)
                    if (chosenMode == AppIsolationMode.ALLOWED) {
                        shieldedPackages.remove(pkg)
                    } else {
                        shieldedPackages.add(pkg)
                    }
                    PrefsManager.saveShieldedPackages(this@AppShieldService, shieldedPackages)
                    val uid = if (passedUid > 0) passedUid else packageUidMap[pkg] ?: PrefsManager.getPackageUidMap(this@AppShieldService)[pkg]
                    if (uid != null) {
                        packageUidMap[pkg] = uid
                        val blockNotifs = if (chosenMode == AppIsolationMode.ALLOWED) false else PrefsManager.isBlockNotifications(this@AppShieldService)
                        ShizukuManager.setAppIsolation(
                            pkg,
                            uid,
                            chosenMode,
                            isForeground = (chosenMode == AppIsolationMode.ALLOWED),
                            blockNotifications = blockNotifs,
                            strictBackgroundChain3 = PrefsManager.isAppStrictBackground(this@AppShieldService, pkg)
                        )
                    }
                    PrefsManager.saveAutoBackup(this@AppShieldService)
                    PersistentLogManager.append(this@AppShieldService, "I", "New app rule: ${getAppLabel(pkg)} -> $chosenMode")
                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    nm?.cancel((pkg + "_newapp").hashCode())
                }
            }
            return START_STICKY
        }

        if (action == ACTION_QUICK_BLACKOUT) {
            val pkg = intent.getStringExtra(EXTRA_PACKAGE)
            if (pkg != null) {
                handler.post {
                    Log.d(TAG, "Quick Blackout triggered for $pkg")
                    PrefsManager.setAppIsolationMode(this@AppShieldService, pkg, AppIsolationMode.TOTAL_BLACKOUT)
                    shieldedPackages.add(pkg)
                    val uid = packageUidMap[pkg] ?: PrefsManager.getPackageUidMap(this@AppShieldService)[pkg]
                    if (uid != null) {
                        packageUidMap[pkg] = uid
                        ShizukuManager.setAppIsolation(pkg, uid, AppIsolationMode.TOTAL_BLACKOUT, isForeground = false, blockNotifications = true)
                    }
                    PrefsManager.saveAutoBackup(this@AppShieldService)
                    PersistentLogManager.append(this@AppShieldService, "W", "Quick Blackout: ${getAppLabel(pkg)}")
                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    nm?.cancel(pkg.hashCode())
                }
            }
            return START_STICKY
        }

        if (action == ACTION_DISMISS) {
            val pkg = intent.getStringExtra(EXTRA_PACKAGE)
            if (pkg != null) {
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.cancel(pkg.hashCode())
                nm?.cancel((pkg + "_quota").hashCode())
            }
            return START_STICKY
        }

        if (action == ACTION_EXTEND_QUOTA) {
            val pkg = intent.getStringExtra(EXTRA_PACKAGE)
            if (pkg != null) {
                handler.post {
                    Log.d(TAG, "Extend quota (+500MB) triggered for $pkg")
                    val currentQuota = PrefsManager.getAppDailyQuota(this@AppShieldService, pkg)
                    val newQuota = if (currentQuota > 0L) currentQuota + 500L * 1024L * 1024L else 500L * 1024L * 1024L
                    PrefsManager.setAppDailyQuota(this@AppShieldService, pkg, newQuota)
                    PrefsManager.setAppQuotaBlocked(this@AppShieldService, pkg, false)

                    val uid = packageUidMap[pkg] ?: PrefsManager.getPackageUidMap(this@AppShieldService)[pkg]
                    if (uid != null) {
                        val isFg = (pkg == lastForegroundPackage)
                        val mode = PrefsManager.computeEffectiveIsolationMode(
                            isBlackout = PrefsManager.getBlackoutPackages(this@AppShieldService).contains(pkg),
                            isSmartShield = PrefsManager.getSmartShieldPackages(this@AppShieldService).contains(pkg),
                            isWifiBlocked = PrefsManager.getWifiBlockedPackages(this@AppShieldService).contains(pkg),
                            isDataBlocked = PrefsManager.getDataBlockedPackages(this@AppShieldService).contains(pkg),
                            isWifiActive = isWifiActive(),
                            isForeground = isFg
                        )
                        val blockNotifs = PrefsManager.isBlockNotifications(this@AppShieldService)
                        ShizukuManager.setAppIsolation(
                            pkg,
                            uid,
                            mode,
                            isForeground = isFg,
                            blockNotifications = if (mode == AppIsolationMode.ALLOWED) false else blockNotifs,
                            strictBackgroundChain3 = PrefsManager.isAppStrictBackground(this@AppShieldService, pkg)
                        )
                        PrefsManager.saveAutoBackup(this@AppShieldService)
                    }
                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    nm?.cancel((pkg + "_quota").hashCode())
                }
            }
            return START_STICKY
        }

        if (action == ACTION_START || action == ACTION_UPDATE || action == null) {
            serviceGeneration.incrementAndGet()
            val packages = intent?.getStringArrayListExtra(EXTRA_PACKAGES)
            val uids = intent?.getIntegerArrayListExtra(EXTRA_UIDS)

            if (packages != null && uids != null) {
                shieldedPackages.clear()
                shieldedPackages.addAll(packages)
                packageUidMap.putAll(PrefsManager.getPackageUidMap(this))
                val minSize = minOf(packages.size, uids.size)
                for (i in 0 until minSize) {
                    packageUidMap[packages[i]] = uids[i]
                }
                PrefsManager.saveShieldedPackages(this, shieldedPackages)
                PrefsManager.savePackageUidMap(this, packageUidMap)
            } else {
                loadPersistedState()
            }

            // Debounce rapid START/UPDATE bursts (e.g. cold launch + BootReceiver) to avoid duplicate Shizuku calls
            handler.removeCallbacks(reapplyRunnable)
            handler.postDelayed(reapplyRunnable, 250L)

            if (!isRunning) {
                isRunning = true
                handler.post(checkForegroundRunnable)
                Log.d(TAG, "AppShieldService started monitoring ${shieldedPackages.size} apps.")
                PersistentLogManager.append(this, "I", "Service: Monitoring ${shieldedPackages.size} restricted app(s)")
            }
            NetCordonTileService.requestTileRefresh(this)
        } else if (action == ACTION_STOP) {
            stopMonitoring()
        }

        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        Log.d(TAG, "NetCordon swiped from Recents — Foreground service continues running")
        // Service remains alive in background as ongoing foreground service
    }

    private fun reapplyAllGranularRules() {
        try {
            val currentForeground = getForegroundPackageName()
            val blockNotifs = PrefsManager.isBlockNotifications(this)
            val isWifi = isWifiActive()
            val savedSmart = PrefsManager.getSmartShieldPackages(this)
            val savedWifi = PrefsManager.getWifiBlockedPackages(this)
            val savedData = PrefsManager.getDataBlockedPackages(this)
            val savedBlackout = PrefsManager.getBlackoutPackages(this)
            val quotaBlocked = PrefsManager.getQuotaBlockedPackages(this)
            val strictBg = PrefsManager.getStrictBackgroundPackages(this)

            val allowedRules = mutableListOf<ShizukuManager.BatchAppRule>()
            val restrictedRules = mutableListOf<ShizukuManager.BatchAppRule>()

            for (pkg in shieldedPackages) {
                val uid = packageUidMap[pkg] ?: PrefsManager.getPackageUidMap(this)[pkg] ?: continue
                val isForeground = (pkg == currentForeground)
                val isBlackout = savedBlackout.contains(pkg) || quotaBlocked.contains(pkg)
                val isSmartShield = savedSmart.contains(pkg)
                val isWifiBlocked = savedWifi.contains(pkg)
                val isDataBlocked = savedData.contains(pkg)

                val mode = PrefsManager.computeEffectiveIsolationMode(
                    isBlackout = isBlackout,
                    isSmartShield = isSmartShield,
                    isWifiBlocked = isWifiBlocked,
                    isDataBlocked = isDataBlocked,
                    isWifiActive = isWifi,
                    isForeground = isForeground
                )

                val rule = ShizukuManager.BatchAppRule(
                    packageName = pkg,
                    uid = uid,
                    mode = mode,
                    isForeground = isForeground,
                    strictBackground = strictBg.contains(pkg)
                )
                if (mode == AppIsolationMode.ALLOWED) {
                    allowedRules.add(rule)
                } else {
                    restrictedRules.add(rule)
                }
            }

            if (allowedRules.isNotEmpty()) {
                ShizukuManager.applyBatchIsolationRules(allowedRules, blockNotifications = false, enableChain3 = true)
            }
            if (restrictedRules.isNotEmpty()) {
                ShizukuManager.applyBatchIsolationRules(restrictedRules, blockNotifications = blockNotifs, enableChain3 = true)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in reapplyAllGranularRules", e)
        }
    }

    private fun onForegroundAppChanged(previousPackage: String, foregroundPackage: String) {
        val blockNotifs = PrefsManager.isBlockNotifications(this)
        val isWifi = isWifiActive()
        val savedSmart = PrefsManager.getSmartShieldPackages(this)
        val savedWifi = PrefsManager.getWifiBlockedPackages(this)
        val savedData = PrefsManager.getDataBlockedPackages(this)
        val savedBlackout = PrefsManager.getBlackoutPackages(this)
        val quotaBlocked = PrefsManager.getQuotaBlockedPackages(this)

        // Only update apps whose state actually changed
        val affected = mutableSetOf<String>()
        if (foregroundPackage.isNotEmpty() && shieldedPackages.contains(foregroundPackage)) {
            affected.add(foregroundPackage)
        }
        if (previousPackage.isNotEmpty() && shieldedPackages.contains(previousPackage)) {
            affected.add(previousPackage)
        }

        for (pkg in affected) {
            val uid = packageUidMap[pkg] ?: continue
            val isForeground = (pkg == foregroundPackage)
            val isBlackout = savedBlackout.contains(pkg) || quotaBlocked.contains(pkg)
            val isSmartShield = savedSmart.contains(pkg)
            val isWifiBlocked = savedWifi.contains(pkg)
            val isDataBlocked = savedData.contains(pkg)

            val mode = PrefsManager.computeEffectiveIsolationMode(
                isBlackout = isBlackout,
                isSmartShield = isSmartShield,
                isWifiBlocked = isWifiBlocked,
                isDataBlocked = isDataBlocked,
                isWifiActive = isWifi,
                isForeground = isForeground
            )

            ShizukuManager.setAppIsolation(
                packageName = pkg,
                uid = uid,
                mode = mode,
                isForeground = isForeground,
                blockNotifications = if (mode == AppIsolationMode.ALLOWED) false else blockNotifs,
                strictBackgroundChain3 = PrefsManager.isAppStrictBackground(this, pkg)
            )
            Log.d(TAG, "SmartShield Event: $pkg [Foreground: $isForeground] -> $mode")
        }
    }

    private fun getForegroundPackageName(): String {
        return try {
            val usm = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return lastForegroundPackage
            val time = System.currentTimeMillis()
            // Look back 15s on subsequent polls, or 5 minutes on cold start when lastForegroundPackage is empty
            val lookbackMs = if (lastForegroundPackage.isEmpty()) 300_000L else 15_000L
            val events = usm.queryEvents(time - lookbackMs, time)
            var lastEventPackage = ""
            if (events != null) {
                val event = UsageEvents.Event()
                while (events.hasNextEvent()) {
                    events.getNextEvent(event)
                    @Suppress("DEPRECATION")
                    if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                        event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                        val pkg = event.packageName
                        if (!pkg.isNullOrEmpty()) {
                            lastEventPackage = pkg
                        }
                    }
                }
            }

            if (lastEventPackage.isNotEmpty()) {
                lastEventPackage
            } else if (lastForegroundPackage.isNotEmpty()) {
                // Keep current foreground package when user stays in the same activity for >15s
                lastForegroundPackage
            } else {
                val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_BEST, time - 60_000L, time)
                stats?.maxByOrNull { it.lastTimeUsed }?.packageName ?: ""
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error detecting foreground app", e)
            lastForegroundPackage
        }
    }

    // Pause from the persistent notification: restore rules but keep the
    // foreground service (and its notification) alive so Resume stays tappable.
    private fun pauseMonitoring() {
        if (!PrefsManager.isServiceEnabled(this) && !isRunning) {
            updateForegroundNotification()
            return
        }
        PrefsManager.setServiceEnabled(this, false)
        val pauseGen = serviceGeneration.incrementAndGet()
        isRunning = false
        if (::handler.isInitialized) {
            handler.removeCallbacks(reapplyRunnable)
            handler.removeCallbacks(checkForegroundRunnable)
        }
        val allShielded = HashSet(
            shieldedPackages +
            PrefsManager.getShieldedPackages(this) +
            PrefsManager.getSmartShieldPackages(this) +
            PrefsManager.getBlackoutPackages(this) +
            PrefsManager.getWifiBlockedPackages(this) +
            PrefsManager.getDataBlockedPackages(this) +
            PrefsManager.getQuotaBlockedPackages(this)
        )
        val uidMapSnapshot = HashMap(packageUidMap).apply {
            putAll(PrefsManager.getPackageUidMap(this@AppShieldService))
        }
        Thread {
            try {
                if (serviceGeneration.get() != pauseGen) return@Thread
                val restoreRules = allShielded.mapNotNull { pkg ->
                    val uid = uidMapSnapshot[pkg] ?: return@mapNotNull null
                    ShizukuManager.BatchAppRule(pkg, uid, AppIsolationMode.ALLOWED, isForeground = true)
                }
                if (restoreRules.isNotEmpty() && serviceGeneration.get() == pauseGen) {
                    ShizukuManager.applyBatchIsolationRules(restoreRules, blockNotifications = false, enableChain3 = false)
                }
                if (serviceGeneration.get() == pauseGen) {
                    ShizukuManager.executeCommand("cmd connectivity set-chain3-enabled false")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed restoring rules on pauseMonitoring", e)
            }
        }.start()
        PersistentLogManager.append(this, "W", "Notification: Firewall paused")
        NetCordonTileService.requestTileRefresh(this)
        updateForegroundNotification()
    }

    private fun resumeMonitoring() {
        val wasEnabled = PrefsManager.isServiceEnabled(this)
        PrefsManager.setServiceEnabled(this, true)
        loadPersistedState()
        serviceGeneration.incrementAndGet()
        handler.removeCallbacks(reapplyRunnable)
        handler.postDelayed(reapplyRunnable, 250L)
        if (!isRunning) {
            isRunning = true
            handler.post(checkForegroundRunnable)
            Log.d(TAG, "AppShieldService resumed monitoring ${shieldedPackages.size} apps.")
        }
        if (!wasEnabled) {
            PersistentLogManager.append(this, "I", "Notification: Firewall resumed")
        }
        NetCordonTileService.requestTileRefresh(this)
        updateForegroundNotification()
    }

    private fun stopMonitoring() {
        val stopGen = serviceGeneration.incrementAndGet()
        isRunning = false
        if (::handler.isInitialized) {
            handler.removeCallbacks(reapplyRunnable)
            handler.removeCallbacks(checkForegroundRunnable)
        }
        val allShielded = HashSet(
            shieldedPackages +
            PrefsManager.getShieldedPackages(this) +
            PrefsManager.getSmartShieldPackages(this) +
            PrefsManager.getBlackoutPackages(this) +
            PrefsManager.getWifiBlockedPackages(this) +
            PrefsManager.getDataBlockedPackages(this) +
            PrefsManager.getQuotaBlockedPackages(this)
        )
        val uidMapSnapshot = HashMap(packageUidMap).apply {
            putAll(PrefsManager.getPackageUidMap(this@AppShieldService))
        }

        // Run rule restoration on a dedicated non-cancelled thread before service teardown,
        // aborting if the user quickly toggled the service back ON.
        Thread {
            try {
                if (serviceGeneration.get() != stopGen) return@Thread
                val restoreRules = allShielded.mapNotNull { pkg ->
                    val uid = uidMapSnapshot[pkg] ?: return@mapNotNull null
                    ShizukuManager.BatchAppRule(pkg, uid, AppIsolationMode.ALLOWED, isForeground = true)
                }
                if (restoreRules.isNotEmpty() && serviceGeneration.get() == stopGen) {
                    ShizukuManager.applyBatchIsolationRules(restoreRules, blockNotifications = false, enableChain3 = false)
                }
                if (serviceGeneration.get() == stopGen) {
                    ShizukuManager.executeCommand("cmd connectivity set-chain3-enabled false")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed restoring rules on stopMonitoring", e)
            }
        }.start()

        stopForeground(STOP_FOREGROUND_REMOVE)
        NetCordonTileService.requestTileRefresh(this)
        stopSelf()
    }

    private fun buildForegroundNotification(): Notification {
        val channelId = "netcordon_shield_channel"
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val isMin = PrefsManager.isMinNotif(this)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager != null) {
            val channel = NotificationChannel(
                channelId,
                "NetCordon Background Monitor",
                if (isMin) NotificationManager.IMPORTANCE_MIN else NotificationManager.IMPORTANCE_LOW
            )
            manager.createNotificationChannel(channel)

            val leakChannel = NotificationChannel(
                LEAK_CHANNEL_ID,
                "Background Data Leak Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when background apps attempt excessive network connections"
            }
            manager.createNotificationChannel(leakChannel)
        }

        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_IMMUTABLE
        )

        val serviceEnabled = PrefsManager.isServiceEnabled(this)
        val toggleIntent = Intent(this, AppShieldService::class.java).apply {
            action = if (serviceEnabled) ACTION_PAUSE_FIREWALL else ACTION_RESUME_FIREWALL
        }
        val togglePI = PendingIntent.getService(
            this,
            1011,
            toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, channelId)
            .setContentTitle(when {
                isMin -> "NetCordon"
                serviceEnabled -> "NetCordon Active"
                else -> "NetCordon Paused"
            })
            .setContentText(when {
                isMin -> if (serviceEnabled) "Protected" else "Paused"
                serviceEnabled -> "Background firewall and notification shield active"
                else -> "Firewall paused - tap Resume to re-apply rules"
            })
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFFFF5252.toInt())
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setPriority(if (isMin) NotificationCompat.PRIORITY_MIN else NotificationCompat.PRIORITY_LOW)
            .addAction(
                if (serviceEnabled) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (serviceEnabled) "Pause Firewall" else "Resume Firewall",
                togglePI
            )
            .build()
    }

    private fun startForegroundServiceNotification() {
        try {
            val notification = buildForegroundNotification()
            val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            }
            androidx.core.app.ServiceCompat.startForeground(this, 101, notification, fgsType)
        } catch (e: Exception) {
            Log.e(TAG, "Error starting foreground notification", e)
        }
    }

    private fun updateForegroundNotification() {
        startForegroundServiceNotification()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "AppShieldService"
        const val ACTION_START  = "com.sachinmandawi.netcordon.START"
        const val ACTION_UPDATE = "com.sachinmandawi.netcordon.UPDATE"
        const val ACTION_UPDATE_RULES = "com.sachinmandawi.netcordon.UPDATE"
        const val ACTION_STOP   = "com.sachinmandawi.netcordon.STOP"
        const val ACTION_PAUSE_FIREWALL  = "com.sachinmandawi.netcordon.PAUSE_FIREWALL"
        const val ACTION_RESUME_FIREWALL = "com.sachinmandawi.netcordon.RESUME_FIREWALL"
        const val ACTION_QUICK_BLACKOUT = "com.sachinmandawi.netcordon.QUICK_BLACKOUT"
        const val ACTION_DISMISS        = "com.sachinmandawi.netcordon.DISMISS_ALERT"
        const val ACTION_EXTEND_QUOTA   = "com.sachinmandawi.netcordon.EXTEND_QUOTA"
        const val ACTION_NEW_APP_ALLOW    = "com.sachinmandawi.netcordon.NEW_APP_ALLOW"
        const val ACTION_NEW_APP_SHIELD   = "com.sachinmandawi.netcordon.NEW_APP_SHIELD"
        const val ACTION_NEW_APP_BLACKOUT = "com.sachinmandawi.netcordon.NEW_APP_BLACKOUT"
        const val EXTRA_PACKAGES = "extra_packages"
        const val EXTRA_UIDS     = "extra_uids"
        const val EXTRA_PACKAGE  = "extra_package"
        const val EXTRA_UID      = "extra_uid"
        private const val LEAK_CHANNEL_ID = "netcordon_leak_channel"
    }
}
