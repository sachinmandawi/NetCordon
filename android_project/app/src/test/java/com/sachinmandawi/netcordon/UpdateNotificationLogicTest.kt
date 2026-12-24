package com.sachinmandawi.netcordon

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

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
}
