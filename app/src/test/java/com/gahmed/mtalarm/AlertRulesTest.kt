package com.gahmed.mtalarm

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class AlertRulesTest {

    private val start = 1_800_000_000_000L

    @Test
    fun quietHoursRunPastMidnight() {
        val from = 22 * 60
        val until = 7 * 60
        assertTrue(AlertRules.inQuietHours(from, until, LocalTime.of(23, 30)))
        assertTrue(AlertRules.inQuietHours(from, until, LocalTime.of(6, 59)))
        assertFalse(AlertRules.inQuietHours(from, until, LocalTime.of(7, 0)))
        assertFalse(AlertRules.inQuietHours(from, until, LocalTime.of(21, 59)))
    }

    @Test
    fun quietHoursWithinOneDay() {
        assertTrue(AlertRules.inQuietHours(13 * 60, 14 * 60, LocalTime.of(13, 0)))
        assertFalse(AlertRules.inQuietHours(13 * 60, 14 * 60, LocalTime.of(14, 0)))
    }

    @Test
    fun sameStartAndEndMeansNoQuietHours() {
        assertFalse(AlertRules.inQuietHours(600, 600, LocalTime.of(10, 0)))
    }

    @Test
    fun firstNotificationIsNew() {
        assertTrue(AlertRules.Deduper().isNew("a", "EURUSD\nBuy signal", start, start))
    }

    @Test
    fun updateWithSameTextAndStampIsNotNew() {
        val deduper = AlertRules.Deduper()
        deduper.isNew("a", "EURUSD\nBuy signal", start, start)
        assertFalse(deduper.isNew("a", "EURUSD\nBuy signal", start, start + 10 * 60_000L))
    }

    @Test
    fun quickRepostWithNewStampIsNotNew() {
        val deduper = AlertRules.Deduper()
        deduper.isNew("a", "EURUSD\nBuy signal", start, start)
        assertFalse(deduper.isNew("a", "EURUSD\nBuy signal", start + 10_000L, start + 10_000L))
    }

    @Test
    fun sameAlertOnALaterCandleIsNew() {
        val deduper = AlertRules.Deduper()
        deduper.isNew("a", "EURUSD\nBuy signal", start, start)
        val hourLater = start + 60 * 60_000L
        assertTrue(deduper.isNew("a", "EURUSD\nBuy signal", hourLater, hourLater))
    }

    @Test
    fun changedTextUnderTheSameKeyIsNew() {
        val deduper = AlertRules.Deduper()
        deduper.isNew("a", "EURUSD\nBuy signal", start, start)
        assertTrue(deduper.isNew("a", "GBPUSD\nSell signal", start + 1_000L, start + 1_000L))
    }

    @Test
    fun sameTextUnderTwoKeysAtOnceRingsOnce() {
        val deduper = AlertRules.Deduper()
        assertTrue(deduper.isNew("a", "EURUSD\nBuy signal", start, start))
        assertFalse(deduper.isNew("b", "EURUSD\nBuy signal", start + 2_000L, start + 2_000L))
        assertTrue(deduper.isNew("c", "EURUSD\nBuy signal", start + 20_000L, start + 20_000L))
    }

    @Test
    fun differentAlertsAtOnceAllRing() {
        val deduper = AlertRules.Deduper()
        assertTrue(deduper.isNew("a", "EURUSD\nBuy signal", start, start))
        assertTrue(deduper.isNew("b", "GBPUSD\nBuy signal", start + 100L, start + 100L))
    }

    @Test
    fun notificationAlreadyShowingDoesNotRingWhenUpdated() {
        val deduper = AlertRules.Deduper()
        deduper.remember("a", "EURUSD\nBuy signal", start, start)
        assertFalse(deduper.isNew("a", "EURUSD\nBuy signal", start, start + 5 * 60_000L))
    }

    @Test
    fun removedNotificationPostedAgainIsNew() {
        val deduper = AlertRules.Deduper()
        deduper.isNew("a", "EURUSD\nBuy signal", start, start)
        deduper.forget("a")
        assertTrue(deduper.isNew("a", "EURUSD\nBuy signal", start, start + 30_000L))
    }
}
