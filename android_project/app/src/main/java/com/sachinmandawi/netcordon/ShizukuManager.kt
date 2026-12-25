package com.sachinmandawi.netcordon

import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader

object ShizukuManager {
    private const val TAG = "ShizukuManager"
    private val PACKAGE_NAME_REGEX = Regex("^[a-zA-Z0-9_]+(\\.[a-zA-Z0-9_]+)*$")

    internal fun isValidPackageName(packageName: String): Boolean =
        packageName.isNotEmpty() && packageName.length <= 255 && PACKAGE_NAME_REGEX.matches(packageName)

    fun isShizukuAvailable(): Boolean {
        return try {
            Shizuku.pingBinder()
        } catch (e: Exception) {
            false
        }
    }

    fun hasShizukuPermission(): Boolean {
        return if (isShizukuAvailable()) {
            try {
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
            } catch (e: Exception) {
                false
            }
        } else {
            false
        }
    }

    fun requestShizukuPermission(requestCode: Int = 1001) {
        if (isShizukuAvailable() && !hasShizukuPermission()) {
            try {
                Shizuku.requestPermission(requestCode)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to request Shizuku permission", e)
            }
        }
    }

    private val newProcessMethod by lazy {
        Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java
        ).apply { isAccessible = true }
    }

    /**
     * Executes ADB shell command via Shizuku binder or local shell fallback.
     * Uses blocking process.waitFor() on a daemon thread because ShizukuRemoteProcess
     * throws IllegalArgumentException from exitValue() inside Process.waitFor(long, TimeUnit).
     */
    fun executeCommand(
        command: String,
        callback: ((Boolean, String) -> Unit)? = null,
        timeoutMs: Long = 6_000L
    ): Boolean {
        return try {
            val process: Process = if (hasShizukuPermission()) {
                newProcessMethod.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
            } else {
                Runtime.getRuntime().exec(arrayOf("sh", "-c", command))
            }

            val outBuf = StringBuffer()
            val errBuf = StringBuffer()
            val outThread = Thread {
                try {
                    outBuf.append(process.inputStream.bufferedReader().use { it.readText() })
                } catch (_: Exception) {
                }
            }.apply {
                isDaemon = true
                start()
            }
            val errThread = Thread {
                try {
                    errBuf.append(process.errorStream.bufferedReader().use { it.readText() })
                } catch (_: Exception) {
                }
            }.apply {
                isDaemon = true
                start()
            }

            val exitHolder = java.util.concurrent.atomic.AtomicInteger(Int.MIN_VALUE)
            val waitError = java.util.concurrent.atomic.AtomicReference<Throwable?>(null)
            val waitThread = Thread {
                try {
                    exitHolder.set(process.waitFor())
                } catch (t: Throwable) {
                    waitError.set(t)
                }
            }.apply {
                isDaemon = true
                start()
            }

            waitThread.join(timeoutMs)
            val timedOut = waitThread.isAlive
            if (timedOut) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    process.destroyForcibly()
                } else {
                    process.destroy()
                }
                waitThread.join(500)
            }

            outThread.join(500)
            errThread.join(500)

            val thrown = waitError.get()
            if (thrown != null) {
                throw thrown
            }

            val exitCode = if (timedOut || exitHolder.get() == Int.MIN_VALUE) -1 else exitHolder.get()
            val success = exitCode == 0
            val outText = outBuf.toString().trim()
            val errText = errBuf.toString().trim()
            val combinedOutput = when {
                timedOut -> if (errText.isNotEmpty()) "Timed out after ${timeoutMs}ms: $errText" else "Timed out after ${timeoutMs}ms"
                outText.isNotEmpty() && !success && errText.isNotEmpty() -> "$outText\n$errText"
                outText.isNotEmpty() -> outText
                else -> errText
            }
            Log.d(TAG, "Command: '$command' | Exit: $exitCode | Output: $combinedOutput")
            callback?.invoke(success, combinedOutput)
            success
        } catch (t: Throwable) {
            Log.e(TAG, "Failed executing command: $command", t)
            callback?.invoke(false, t.localizedMessage ?: "Execution Error")
            false
        }
    }

    /**
     * Initializes Android 11+ Native Connectivity Chain-3 Firewall framework
     * and grants required system privileges (Usage Stats, AppOps).
     */
    fun initFirewallFramework(packageName: String? = null): Boolean {
        val cmds = mutableListOf<String>()
        if (!packageName.isNullOrBlank() && isValidPackageName(packageName)) {
            cmds.add("cmd appops set $packageName GET_USAGE_STATS allow")
            cmds.add("pm grant $packageName android.permission.PACKAGE_USAGE_STATS")
        }
        cmds.add("cmd connectivity set-chain3-enabled true")
        return executeCommand(cmds.joinToString("; "))
    }

    fun isChain3Enabled(): Boolean? {
        if (!hasShizukuPermission()) return null
        var result: Boolean? = null
        executeCommand(
            "cmd connectivity get-chain3-enabled",
            callback = { ok, output ->
                if (ok) {
                    val norm = output.trim().lowercase()
                    result = when {
                        norm.contains("enabled") -> true
                        norm.contains("disabled") -> false
                        else -> null
                    }
                }
            },
            timeoutMs = 3_000L
        )
        return result
    }

    fun ensureChain3Enabled(): Boolean {
        val current = isChain3Enabled()
        if (current == true) return true
        return executeCommand("cmd connectivity set-chain3-enabled true", timeoutMs = 4_000L)
    }

    data class BatchAppRule(
        val packageName: String,
        val uid: Int,
        val mode: AppIsolationMode,
        val isForeground: Boolean = false,
        val strictBackground: Boolean = false
    )

    fun buildAppIsolationCommands(
        packageName: String,
        uid: Int,
        mode: AppIsolationMode,
        isForeground: Boolean = false,
        blockNotifications: Boolean = true,
        includeChain3Enable: Boolean = true,
        strictBackgroundChain3: Boolean = false
    ): List<String> {
        if (!isValidPackageName(packageName) || uid < 0) return emptyList()
        val commands = mutableListOf<String>()

        when (mode) {
            AppIsolationMode.TOTAL_BLACKOUT -> {
                if (includeChain3Enable) {
                    commands.add("cmd connectivity set-chain3-enabled true")
                }
                commands.add("cmd connectivity set-package-networking-enabled false $packageName")
                commands.add("cmd netpolicy add restrict-background-blacklist $uid")
                commands.add("cmd appops set $packageName RUN_IN_BACKGROUND ignore")
                commands.add("cmd appops set $packageName RUN_ANY_IN_BACKGROUND ignore")
                commands.add("cmd appops set $packageName WAKE_LOCK ignore")
                commands.add("am set-standby-bucket $packageName restricted")
                commands.add("cmd deviceidle whitelist -$packageName")

                if (blockNotifications) {
                    commands.add("cmd appops set $packageName POST_NOTIFICATION ignore")
                    commands.add("cmd appops set $packageName ACCESS_NOTIFICATIONS ignore")
                } else {
                    commands.add("cmd appops set $packageName POST_NOTIFICATION allow")
                    commands.add("cmd appops set $packageName ACCESS_NOTIFICATIONS allow")
                }

                commands.add("if [ \"$(id -u)\" = \"0\" ]; then iptables -D OUTPUT -m owner --uid-owner $uid -j DROP 2>/dev/null; iptables -I OUTPUT -m owner --uid-owner $uid -j DROP 2>/dev/null; ip6tables -D OUTPUT -m owner --uid-owner $uid -j DROP 2>/dev/null; ip6tables -I OUTPUT -m owner --uid-owner $uid -j DROP 2>/dev/null; fi")
            }
            AppIsolationMode.SMART_SHIELD -> {
                if (isForeground) {
                    commands.add("cmd connectivity set-package-networking-enabled true $packageName")
                    commands.add("cmd netpolicy remove restrict-background-blacklist $uid")
                    commands.add("cmd appops set $packageName RUN_IN_BACKGROUND allow")
                    commands.add("cmd appops set $packageName RUN_ANY_IN_BACKGROUND allow")
                    commands.add("cmd appops set $packageName WAKE_LOCK allow")
                    commands.add("am set-standby-bucket $packageName active")
                    commands.add("cmd appops set $packageName POST_NOTIFICATION allow")
                    commands.add("cmd appops set $packageName ACCESS_NOTIFICATIONS allow")
                    commands.add("if [ \"$(id -u)\" = \"0\" ]; then iptables -D OUTPUT -m owner --uid-owner $uid -j DROP 2>/dev/null; ip6tables -D OUTPUT -m owner --uid-owner $uid -j DROP 2>/dev/null; fi")
                } else {
                    if (strictBackgroundChain3 && includeChain3Enable) {
                        commands.add("cmd connectivity set-chain3-enabled true")
                    }
                    commands.add("cmd connectivity set-package-networking-enabled ${if (strictBackgroundChain3) "false" else "true"} $packageName")
                    commands.add("if [ \"$(id -u)\" = \"0\" ]; then iptables -D OUTPUT -m owner --uid-owner $uid -j DROP 2>/dev/null; ip6tables -D OUTPUT -m owner --uid-owner $uid -j DROP 2>/dev/null; fi")
                    commands.add("cmd netpolicy add restrict-background-blacklist $uid")
                    commands.add("cmd appops set $packageName RUN_IN_BACKGROUND ignore")
                    commands.add("cmd appops set $packageName RUN_ANY_IN_BACKGROUND ignore")
                    commands.add("cmd appops set $packageName WAKE_LOCK ignore")
                    commands.add("am set-standby-bucket $packageName restricted")
                    commands.add("cmd deviceidle whitelist -$packageName")
                    if (blockNotifications) {
                        commands.add("cmd appops set $packageName POST_NOTIFICATION ignore")
                        commands.add("cmd appops set $packageName ACCESS_NOTIFICATIONS ignore")
                    } else {
                        commands.add("cmd appops set $packageName POST_NOTIFICATION allow")
                        commands.add("cmd appops set $packageName ACCESS_NOTIFICATIONS allow")
                    }
                }
            }
            AppIsolationMode.ALLOWED -> {
                commands.add("cmd connectivity set-package-networking-enabled true $packageName")
                commands.add("cmd netpolicy remove restrict-background-blacklist $uid")
                commands.add("cmd appops set $packageName RUN_IN_BACKGROUND allow")
                commands.add("cmd appops set $packageName RUN_ANY_IN_BACKGROUND allow")
                commands.add("cmd appops set $packageName WAKE_LOCK allow")
                commands.add("cmd appops set $packageName POST_NOTIFICATION allow")
                commands.add("cmd appops set $packageName ACCESS_NOTIFICATIONS allow")
                commands.add("am set-standby-bucket $packageName active")
                commands.add("if [ \"$(id -u)\" = \"0\" ]; then iptables -D OUTPUT -m owner --uid-owner $uid -j DROP 2>/dev/null; ip6tables -D OUTPUT -m owner --uid-owner $uid -j DROP 2>/dev/null; fi")
            }
        }
        return commands
    }

    fun applyBatchIsolationRules(
        rules: List<BatchAppRule>,
        blockNotifications: Boolean = true,
        enableChain3: Boolean = true
    ): Boolean {
        if (rules.isEmpty()) return true
        val allCommands = mutableListOf<String>()
        if (enableChain3) {
            allCommands.add("cmd connectivity set-chain3-enabled true")
        }
        for (rule in rules) {
            allCommands.addAll(
                buildAppIsolationCommands(
                    packageName = rule.packageName,
                    uid = rule.uid,
                    mode = rule.mode,
                    isForeground = rule.isForeground,
                    blockNotifications = blockNotifications,
                    includeChain3Enable = false,
                    strictBackgroundChain3 = rule.strictBackground
                )
            )
        }
        val timeoutMs = (6_000L + rules.size * 1_500L).coerceAtMost(30_000L)
        return executeCommand(allCommands.joinToString("; "), timeoutMs = timeoutMs)
    }

    /**
     * Complete multi-layer network isolation engine:
     * 1. Android 11+ Native Connectivity Chain-3 Firewall (set-package-networking-enabled)
     * 2. Android NetPolicy Background & Metered Blacklist (cmd netpolicy)
     * 3. AppOps Background Execution, Wakelock & Notification Freeze (cmd appops)
     * 4. Standby Bucket Restriction (am set-standby-bucket)
     * 5. Root IPTables & IP6Tables HARD DROP fallback for rooted environments
     */
    fun setAppIsolation(
        packageName: String,
        uid: Int,
        mode: AppIsolationMode,
        isForeground: Boolean = false,
        blockNotifications: Boolean = true,
        strictBackgroundChain3: Boolean = false
    ): Boolean {
        val commands = buildAppIsolationCommands(
            packageName = packageName,
            uid = uid,
            mode = mode,
            isForeground = isForeground,
            blockNotifications = blockNotifications,
            includeChain3Enable = true,
            strictBackgroundChain3 = strictBackgroundChain3
        )
        return executeCommand(commands.joinToString("; "))
    }

    /**
     * Backward compatibility helper for legacy calls.
     */
    fun setAppNetworkAccess(
        packageName: String,
        uid: Int,
        blockWifi: Boolean = false,
        blockData: Boolean = false,
        blockNotifications: Boolean = true
    ): Boolean {
        val mode = when {
            blockWifi && blockData -> AppIsolationMode.SMART_SHIELD
            blockWifi || blockData -> AppIsolationMode.SMART_SHIELD
            else -> AppIsolationMode.ALLOWED
        }
        return setAppIsolation(
            packageName = packageName,
            uid = uid,
            mode = mode,
            isForeground = false,
            blockNotifications = blockNotifications
        )
    }
}
