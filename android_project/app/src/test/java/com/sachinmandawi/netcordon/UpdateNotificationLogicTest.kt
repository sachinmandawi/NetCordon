package com.sachinmandawi.netcordon

import kotlinx.coroutines.Job
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class UpdateNotificationLogicTest {

    @Test
    fun `interval is exactly 12 hours`() {
        assertEquals(12L * 60L * 60L * 1000L, UpdateNotifier.UPDATE_CHECK_INTERVAL_MS)
    }

    @Test
    fun `shouldCheckForUpdate respects enabled flag and 12h window`() {
        val twelveHours = UpdateNotifier.UPDATE_CHECK_INTERVAL_MS
        val base = 1_700_000_000_000L

        assertFalse(UpdateNotifier.shouldCheckForUpdate(nowMs = base, lastCheckMs = 0L, enabled = false))
        assertFalse(UpdateNotifier.shouldCheckForUpdate(nowMs = base + twelveHours * 2, lastCheckMs = base, enabled = false))

        assertTrue(UpdateNotifier.shouldCheckForUpdate(nowMs = base, lastCheckMs = 0L, enabled = true))
        assertFalse(UpdateNotifier.shouldCheckForUpdate(nowMs = base + twelveHours - 1L, lastCheckMs = base, enabled = true))
        assertTrue(UpdateNotifier.shouldCheckForUpdate(nowMs = base + twelveHours, lastCheckMs = base, enabled = true))
        assertTrue(UpdateNotifier.shouldCheckForUpdate(nowMs = base + twelveHours + 5_000L, lastCheckMs = base, enabled = true))
        // Clock skew safeguard: if device clock moved backwards, re-check
        assertTrue(UpdateNotifier.shouldCheckForUpdate(nowMs = base - 10_000L, lastCheckMs = base, enabled = true))
    }

    @Test
    fun `shouldNotifyForVersion deduplicates same version and handles v prefix`() {
        assertFalse(UpdateNotifier.shouldNotifyForVersion("v1.6.0", "1.5.9", "", enabled = false))
        assertFalse(UpdateNotifier.shouldNotifyForVersion("", "1.5.9", "", enabled = true))
        assertFalse(UpdateNotifier.shouldNotifyForVersion("v1.5.9", "1.5.9", "", enabled = true))
        assertFalse(UpdateNotifier.shouldNotifyForVersion("v1.5.8", "1.5.9", "", enabled = true))

        assertTrue(UpdateNotifier.shouldNotifyForVersion("v1.6.0", "1.5.9", "", enabled = true))
        assertTrue(UpdateNotifier.shouldNotifyForVersion("1.6.0", "1.5.9", "", enabled = true))
        assertFalse(UpdateNotifier.shouldNotifyForVersion("v1.6.0", "1.5.9", "v1.6.0", enabled = true))
        assertFalse(UpdateNotifier.shouldNotifyForVersion("1.6.0", "1.5.9", "V1.6.0", enabled = true))
        assertFalse(UpdateNotifier.shouldNotifyForVersion("v1.6.0", "1.5.9", "1.6.0", enabled = true))
        assertTrue(UpdateNotifier.shouldNotifyForVersion("v1.6.1", "1.5.9", "v1.6.0", enabled = true))
    }

    @Test
    fun `normalizeVersionTag trims whitespace and leading v`() {
        assertEquals("1.6.0", UpdateNotifier.normalizeVersionTag("v1.6.0"))
        assertEquals("1.6.0", UpdateNotifier.normalizeVersionTag(" V1.6.0 "))
        assertEquals("2.0.1", UpdateNotifier.normalizeVersionTag("2.0.1"))
    }

    @Test
    fun `isHttpsUrl and isValidApkDownloadUrl reject insecure or non-apk links`() {
        assertTrue(AppUpdateManager.isHttpsUrl("https://github.com/sachinmandawi/NetCordon/releases/latest"))
        assertFalse(AppUpdateManager.isHttpsUrl("http://github.com/sachinmandawi/NetCordon/releases/latest"))
        assertFalse(AppUpdateManager.isHttpsUrl("file:///sdcard/evil.apk"))
        assertFalse(AppUpdateManager.isHttpsUrl("https://"))
        assertFalse(AppUpdateManager.isHttpsUrl(""))

        assertTrue(AppUpdateManager.isValidApkDownloadUrl("https://github.com/sachinmandawi/NetCordon/releases/download/v1.6.2/NetCordon.apk"))
        assertTrue(AppUpdateManager.isValidApkDownloadUrl("https://objects.githubusercontent.com/pkg/NetCordon.apk?sig=abc123"))
        assertFalse(AppUpdateManager.isValidApkDownloadUrl("http://github.com/sachinmandawi/NetCordon/releases/download/v1.6.2/NetCordon.apk"))
        assertFalse(AppUpdateManager.isValidApkDownloadUrl("https://github.com/sachinmandawi/NetCordon/releases/tag/v1.6.2"))
        assertFalse(AppUpdateManager.isValidApkDownloadUrl("https://example.com/file?name=evil.apk"))
    }

    @Test
    fun `isValidApkFile checks non-empty ZIP header`() {
        val tempDir = File(System.getProperty("java.io.tmpdir"), "netcordon_apk_test_${System.nanoTime()}").apply { mkdirs() }
        try {
            val validApk = File(tempDir, "valid.apk").apply {
                writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00))
            }
            val htmlErr = File(tempDir, "error.apk").apply {
                writeText("<html>502 Bad Gateway</html>")
            }
            val emptyFile = File(tempDir, "empty.apk").apply { writeBytes(byteArrayOf()) }

            assertTrue(AppUpdateManager.isValidApkFile(validApk))
            assertFalse(AppUpdateManager.isValidApkFile(htmlErr))
            assertFalse(AppUpdateManager.isValidApkFile(emptyFile))
            assertFalse(AppUpdateManager.isValidApkFile(tempDir))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `isSafeUpdateApkPath enforces canonical cacheDir confinement`() {
        val baseDir = File(System.getProperty("java.io.tmpdir"), "netcordon_safe_test_${System.nanoTime()}").apply { mkdirs() }
        val cacheDir = File(baseDir, "cache").apply { mkdirs() }
        try {
            val insideApk = File(cacheDir, "NetCordon_latest_update.apk").apply {
                writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x00))
            }
            val insideTxt = File(cacheDir, "note.txt").apply { writeText("hello") }
            val insideEmpty = File(cacheDir, "empty.apk").apply { writeBytes(byteArrayOf()) }
            val outsideApk = File(baseDir, "outside.apk").apply {
                writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x00))
            }
            val traversal = File(cacheDir, "../outside.apk").path

            assertTrue(UpdateNotifier.isSafeUpdateApkPath(insideApk.absolutePath, cacheDir))
            assertFalse(UpdateNotifier.isSafeUpdateApkPath(insideTxt.absolutePath, cacheDir))
            assertFalse(UpdateNotifier.isSafeUpdateApkPath(insideEmpty.absolutePath, cacheDir))
            assertFalse(UpdateNotifier.isSafeUpdateApkPath(outsideApk.absolutePath, cacheDir))
            assertFalse(UpdateNotifier.isSafeUpdateApkPath(traversal, cacheDir))
            assertFalse(UpdateNotifier.isSafeUpdateApkPath(cacheDir.absolutePath, cacheDir))
            assertFalse(UpdateNotifier.isSafeUpdateApkPath("", cacheDir))
        } finally {
            baseDir.deleteRecursively()
        }
    }

    @Test
    fun `download token lifecycle supersedes old job cleanly`() {
        val t1 = UpdateNotifier.nextDownloadToken()
        val j1 = Job()
        UpdateNotifier.registerActiveDownloadJob(t1, j1)
        assertTrue(UpdateNotifier.isDownloadTokenActive(t1))

        val t2 = UpdateNotifier.nextDownloadToken()
        val j2 = Job()
        UpdateNotifier.registerActiveDownloadJob(t2, j2)
        assertTrue(j1.isCancelled)
        assertFalse(UpdateNotifier.isDownloadTokenActive(t1))
        assertTrue(UpdateNotifier.isDownloadTokenActive(t2))

        // Clearing stale token t1 must not clear active token t2
        UpdateNotifier.clearActiveDownloadJob(t1)
        assertTrue(UpdateNotifier.isDownloadTokenActive(t2))

        UpdateNotifier.clearActiveDownloadJob(t2)
        assertFalse(UpdateNotifier.isDownloadTokenActive(t2))
        j2.cancel()
    }
}
