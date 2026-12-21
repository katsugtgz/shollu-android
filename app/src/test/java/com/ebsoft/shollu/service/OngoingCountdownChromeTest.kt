package com.ebsoft.shollu.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Seam: [ongoingCountdownChrome] pins the chrome constants the service applies
 * (`setOngoing` / swipe deleteIntent), and pins the event-driven battery policy
 * (boundary-only sleep, IPC dedupe, and Doze-stale screen-on self-heal).
 */
class OngoingCountdownChromeTest {

    @Test
    fun testOngoingCountdownChromeIsNonDismissibleAndOmitsSwipeDeleteIntent() {
        val chrome = ongoingCountdownChrome()
        assertTrue("countdown FGS chrome must be ongoing (cannot swipe)", chrome.ongoing)
        assertEquals(
            "swipe deleteIntent must stay off; Matikan action still wired in the service",
            false,
            chrome.attachSwipeDeleteIntent,
        )
    }

    @Test
    fun testComputeBoundarySleepMillisSleepsFullOvernightGapWithoutHourlyPolling() {
        val eightHoursMs = 8L * 3_600_000L
        assertEquals(
            "Overnight Isya->Subuh must sleep directly to prayer boundary (+1s), not 1h polling",
            eightHoursMs + 1_000L,
            computeBoundarySleepMillis(eightHoursMs)
        )
        assertEquals(
            "Past/zero duration clamps to safe 1s + 1s buffer",
            2_000L,
            computeBoundarySleepMillis(-500L)
        )
    }

    @Test
    fun testShouldRepostOngoingNotificationDeduplicatesUnchangedTargetAndTitle() {
        val target = 1_800_000_000_000L
        val title = "Menuju Subuh (04:32 WIB)"

        assertTrue(
            "First post of a service session must always call startForeground",
            shouldRepostOngoingNotification(null, null, target, title)
        )
        assertFalse(
            "Identical target + title within drift tolerance must skip startForeground IPC",
            shouldRepostOngoingNotification(target, title, target, title, clockDriftMillis = 400L)
        )
        assertTrue(
            "Target prayer change must repost",
            shouldRepostOngoingNotification(target, title, target + 60_000L, title)
        )
        assertTrue(
            "Title change (e.g. city rename) must repost",
            shouldRepostOngoingNotification(target, title, target, "Menuju Dzuhur (11:55 WIB)")
        )
        assertTrue(
            "Clock drift >= 2s must resync Chronometer base",
            shouldRepostOngoingNotification(target, title, target, title, clockDriftMillis = -2_500L)
        )
    }

    @Test
    fun testShouldRefreshOngoingOnScreenOnIsNoOpDuringNormalWakeups() {
        val postedWall = 1_000_000L
        val postedElapsed = 500_000L
        val targetEpoch = postedWall + 3_600_000L // 1 hour ahead

        // Normal screen-on 10 minutes later: wall & elapsed advanced identically
        assertFalse(
            "Normal screen-on before prayer boundary must do zero work",
            shouldRefreshOngoingOnScreenOn(
                lastTargetEpochMillis = targetEpoch,
                nowWallMillis = postedWall + 600_000L,
                lastPostedWallMillis = postedWall,
                nowElapsedMillis = postedElapsed + 600_000L,
                lastPostedElapsedMillis = postedElapsed
            )
        )

        // Doze delayed boundary: screen turns on 5s past target prayer
        assertTrue(
            "Doze-delayed boundary past targetEpoch must self-heal on screen-on",
            shouldRefreshOngoingOnScreenOn(
                lastTargetEpochMillis = targetEpoch,
                nowWallMillis = targetEpoch + 5_000L,
                lastPostedWallMillis = postedWall,
                nowElapsedMillis = postedElapsed + 3_605_000L,
                lastPostedElapsedMillis = postedElapsed
            )
        )

        // Wall clock jumped +5s while screen was off (NTP sync / manual change)
        assertTrue(
            "Wall-vs-elapsed drift >= 2s must resync on screen-on",
            shouldRefreshOngoingOnScreenOn(
                lastTargetEpochMillis = targetEpoch,
                nowWallMillis = postedWall + 605_000L,
                lastPostedWallMillis = postedWall,
                nowElapsedMillis = postedElapsed + 600_000L,
                lastPostedElapsedMillis = postedElapsed
            )
        )

        // Deep sleep paused uptimeMillis (withTimeoutOrNull) by 5 minutes relative to elapsedRealtime
        assertTrue(
            "Deep-sleep uptime pause >= 2s must wake loop to recompute sleepMillis accurately",
            shouldRefreshOngoingOnScreenOn(
                lastTargetEpochMillis = targetEpoch,
                nowWallMillis = postedWall + 600_000L,
                lastPostedWallMillis = postedWall,
                nowElapsedMillis = postedElapsed + 600_000L,
                lastPostedElapsedMillis = postedElapsed,
                nowUptimeMillis = postedElapsed + 300_000L,
                lastPostedUptimeMillis = postedElapsed
            )
        )

        // After a skipped wakeup advanced sleepCheckElapsed/Uptime, cumulative wall drift
        // against the original postedWall/postedElapsed must STILL trigger a resync.
        assertTrue(
            "Cumulative wall drift >= 2s against posted Chronometer base must trigger refresh even after sleepCheck anchors advanced",
            shouldRefreshOngoingOnScreenOn(
                lastTargetEpochMillis = targetEpoch,
                nowWallMillis = postedWall + 602_400L, // +2.4s cumulative wall drift across two +1.2s ticks
                lastPostedWallMillis = postedWall,
                nowElapsedMillis = postedElapsed + 600_000L,
                lastPostedElapsedMillis = postedElapsed,
                nowUptimeMillis = postedElapsed + 600_000L,
                lastPostedUptimeMillis = postedElapsed + 300_000L,
                lastSleepCheckElapsedMillis = postedElapsed + 300_000L
            )
        )
    }

    @Test
    fun testNextOngoingRefreshEpochMillisCapsAtCityMidnightWhenTargetSpansMidnight() {
        val cityMidnight = 1_800_000_000_000L
        val tomorrowSubuh = cityMidnight + 4L * 3_600_000L + 30L * 60_000L
        val todayDzuhur = cityMidnight - 12L * 3_600_000L

        assertEquals(
            "Tomorrow's target must wake at city midnight to clear '(Besok)' label",
            cityMidnight,
            nextOngoingRefreshEpochMillis(tomorrowSubuh, cityMidnight)
        )
        assertEquals(
            "Same-day target must wake directly at the prayer boundary",
            todayDzuhur,
            nextOngoingRefreshEpochMillis(todayDzuhur, cityMidnight)
        )
    }
}
