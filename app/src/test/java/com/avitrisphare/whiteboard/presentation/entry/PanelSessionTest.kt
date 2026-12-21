package com.avitrisphare.whiteboard.presentation.entry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PanelSessionTest {
    @Test
    fun licenseKeyMustMatchTheServerFormat() {
        assertTrue(LicenseKey.isWellFormed("GYSH-AB34-CD78-EF92"))
        assertTrue(LicenseKey.isWellFormed("gysh-ab34-cd78-ef92"))
        assertFalse(LicenseKey.isWellFormed("GYSH-0000-0000-0000"))
        assertFalse(LicenseKey.isWellFormed("GYSH-8F2A-4C91-B7E"))
        assertFalse(LicenseKey.isWellFormed("GYSH"))
    }

    @Test
    fun boardAgeIsRelativeToNow() {
        val now = 1_700_000_000_000L
        assertEquals("Just now", boardAge(now - 20_000L, now))
        assertEquals("5m ago", boardAge(now - 5L * 60_000L, now))
        assertEquals("2h ago", boardAge(now - 2L * 60L * 60_000L, now))
        assertEquals("3d ago", boardAge(now - 3L * 24L * 60L * 60_000L, now))
    }

    @Test
    fun emailLocalPartBecomesADisplayName() {
        assertEquals("Priya Sharma", displayNameFromEmail("priya.sharma@dps.edu"))
        assertEquals("Teacher", displayNameFromEmail("@dps.edu"))
    }

    @Test
    fun licenseTimestampExpiryHandlesPastBoundaryAndFuture() {
        val now = java.time.Instant.parse("2026-12-01T10:00:00Z")
        assertTrue(isLicenseTimestampExpired("2026-12-01T09:59:59Z", now))
        assertTrue(isLicenseTimestampExpired("2026-12-01T10:00:00Z", now))
        assertFalse(isLicenseTimestampExpired("2026-12-01T10:00:01Z", now))
        assertFalse(isLicenseTimestampExpired(null, now))
        assertFalse(isLicenseTimestampExpired("not-a-timestamp", now))
    }

    @Test
    fun licenseExpiryReminderCountsDownInsideSevenDays() {
        val zone = java.time.ZoneOffset.UTC
        val now = java.time.Instant.parse("2026-12-21T09:00:00Z")
        assertEquals(7, licenseExpiryReminder("2026-12-28T09:00:00Z", now, zone)?.daysRemaining)
        assertEquals(6, licenseExpiryReminder("2026-12-27T09:00:00Z", now, zone)?.daysRemaining)
        assertEquals(1, licenseExpiryReminder("2026-12-22T09:00:00Z", now, zone)?.daysRemaining)
        assertEquals(0, licenseExpiryReminder("2026-12-21T18:00:00Z", now, zone)?.daysRemaining)
        assertEquals(null, licenseExpiryReminder("2026-12-29T09:00:00Z", now, zone))
        assertEquals(null, licenseExpiryReminder("2026-12-21T08:00:00Z", now, zone))
        assertEquals(null, licenseExpiryReminder(null, now, zone))
    }
}
