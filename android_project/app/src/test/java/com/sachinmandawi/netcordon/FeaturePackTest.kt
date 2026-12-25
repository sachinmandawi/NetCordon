package com.sachinmandawi.netcordon

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeaturePackTest {

    @Test
    fun testStrictBackgroundChain3SmartShieldCommands() {
        val strictBg = ShizukuManager.buildAppIsolationCommands(
            packageName = "com.whatsapp",
            uid = 10303,
            mode = AppIsolationMode.SMART_SHIELD,
            isForeground = false,
            blockNotifications = true,
            includeChain3Enable = true,
            strictBackgroundChain3 = true
        )
        assertTrue(strictBg.contains("cmd connectivity set-chain3-enabled true"))
        assertTrue(strictBg.contains("cmd connectivity set-package-networking-enabled false com.whatsapp"))

        val defaultBg = ShizukuManager.buildAppIsolationCommands(
            packageName = "com.whatsapp",
            uid = 10303,
            mode = AppIsolationMode.SMART_SHIELD,
            isForeground = false,
            blockNotifications = true,
            includeChain3Enable = true,
            strictBackgroundChain3 = false
        )
        assertTrue(defaultBg.contains("cmd connectivity set-package-networking-enabled true com.whatsapp"))

        val fg = ShizukuManager.buildAppIsolationCommands(
            packageName = "com.whatsapp",
            uid = 10303,
            mode = AppIsolationMode.SMART_SHIELD,
            isForeground = true,
            strictBackgroundChain3 = true
        )
        assertTrue(fg.contains("cmd connectivity set-package-networking-enabled true com.whatsapp"))
    }

    @Test
    fun testPersistentLogFormattingAndRotation() {
        val formatted = PersistentLogManager.formatLogLine("w", "Line 1\nLine 2", "10:12:34.567")
        assertEquals("10:12:34.567  W  Line 1 Line 2", formatted)

        val entries = (1..600).map { "10:00:00.000  I  Entry $it" }
        val trimmed = PersistentLogManager.trimNewestFirst(entries, 500)
        assertEquals(500, trimmed.size)
        assertEquals("10:00:00.000  I  Entry 1", trimmed.first())
        assertEquals("10:00:00.000  I  Entry 500", trimmed.last())
    }

    @Test
    fun testQuotaWarningAndCustomParsing() {
        val limit = 100L * 1024L * 1024L
        assertFalse(PrefsManager.isQuotaWarningReached(50L * 1024L * 1024L, limit))
        assertTrue(PrefsManager.isQuotaWarningReached(80L * 1024L * 1024L, limit))
        assertTrue(PrefsManager.isQuotaWarningReached(95L * 1024L * 1024L, limit))
        assertFalse(PrefsManager.isQuotaWarningReached(limit, limit))
        assertFalse(PrefsManager.isQuotaWarningReached(1000L, 0L))

        assertEquals(250L * 1024L * 1024L, PrefsManager.parseCustomQuotaBytes("250", isGb = false))
        assertEquals((1.5 * 1024.0 * 1024.0 * 1024.0).toLong(), PrefsManager.parseCustomQuotaBytes("1.5", isGb = true))
        assertNull(PrefsManager.parseCustomQuotaBytes("0", isGb = false))
        assertNull(PrefsManager.parseCustomQuotaBytes("-5", isGb = false))
        assertNull(PrefsManager.parseCustomQuotaBytes("abc", isGb = true))
        assertNull(PrefsManager.parseCustomQuotaBytes("500", isGb = true))
    }

    @Test
    fun testFilterAndSortApps() {
        val a = AppInfo("Alpha", "com.alpha", 10001, isSmartShield = true, todayBytes = 10L * 1024L * 1024L)
        val b = AppInfo("Beta", "com.beta", 10002, isBlackout = true, todayBytes = 80L * 1024L * 1024L)
        val c = AppInfo("Gamma", "com.gamma", 10003, todayBytes = 60L * 1024L * 1024L)
        val all = listOf(c, a, b)

        assertFalse(c.strictBackground)
        assertEquals(listOf("Alpha", "Beta", "Gamma"), filterAndSortApps(all, "all", "name").map { it.appName })
        assertEquals(listOf("Alpha", "Beta"), filterAndSortApps(all, "blocked", "name").map { it.appName })
        assertEquals(listOf("Gamma"), filterAndSortApps(all, "active", "name").map { it.appName })
        assertEquals(listOf("Beta", "Gamma"), filterAndSortApps(all, "high_data", "data").map { it.appName })
        assertEquals(
            listOf("Alpha", "Beta", "Gamma"),
            filterAndSortApps(all, "all", "leaks", leakCounts = mapOf("com.alpha" to 9, "com.beta" to 2)).map { it.appName }
        )
    }

    @Test
    fun testSpeedometerEdgeSnapMath() {
        // Left half snaps to left margin
        assertEquals(16, FloatingSpeedometerService.computeSnappedX(currentX = 50, viewWidth = 180, screenWidth = 720, marginPx = 16))
        // Right half snaps to right edge minus view width and margin
        assertEquals(524, FloatingSpeedometerService.computeSnappedX(currentX = 400, viewWidth = 180, screenWidth = 720, marginPx = 16))
    }

    @Test
    fun testPackageValidationBlocksShellInjection() {
        assertTrue(ShizukuManager.isValidPackageName("com.whatsapp"))
        assertTrue(ShizukuManager.isValidPackageName("com.example.app_1"))
        assertTrue(ShizukuManager.isValidPackageName("android"))
        assertFalse(ShizukuManager.isValidPackageName(""))
        assertFalse(ShizukuManager.isValidPackageName("com.foo; rm -rf / #"))
        assertFalse(ShizukuManager.isValidPackageName("com.foo\$(id)"))
        assertFalse(ShizukuManager.isValidPackageName("com.foo`id`"))
        assertFalse(ShizukuManager.isValidPackageName("com.foo && echo hi"))

        assertTrue(
            ShizukuManager.buildAppIsolationCommands("com.foo; id", 10001, AppIsolationMode.TOTAL_BLACKOUT).isEmpty()
        )
        assertTrue(
            ShizukuManager.buildAppIsolationCommands("com.whatsapp", -1, AppIsolationMode.TOTAL_BLACKOUT).isEmpty()
        )
    }
}
