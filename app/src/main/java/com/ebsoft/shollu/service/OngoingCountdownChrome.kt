package com.ebsoft.shollu.service

import kotlin.math.abs

/**
 * Docked countdown shade-bar chrome. README: cannot swipe (`setOngoing(true)`);
 * swipe [androidx.core.app.NotificationCompat.Builder.setDeleteIntent] stays off.
 * Matikan action still wired in [OngoingNotificationService].
 */
data class OngoingCountdownChrome(
    val ongoing: Boolean,
    val attachSwipeDeleteIntent: Boolean,
)

fun ongoingCountdownChrome(): OngoingCountdownChrome =
    OngoingCountdownChrome(ongoing = true, attachSwipeDeleteIntent = false)

/**
 * Sleep duration until the next prayer boundary (+ 1s rollover buffer).
 *
 * No arbitrary 1-hour polling cap: the system Chronometer ticks natively in
 * SystemUI using `elapsedRealtime()` at zero app CPU cost, while `PrayerAlarmReceiver`,
 * `ACTION_TIME_CHANGED` / `ACTION_TIMEZONE_CHANGED`, and stale-only `ACTION_SCREEN_ON`
 * self-heal any Doze-deferred boundary. Reduces steady-state wakeups from ~24-29/day
 * to 5/day (exact prayer boundaries only).
 */
fun computeBoundarySleepMillis(durationMillis: Long): Long =
    (durationMillis.coerceAtLeast(1_000L)) + 1_000L

/**
 * Next scheduled wake-up instant for `OngoingNotificationService`: the earlier of the
 * prayer target and the city's next midnight. When a target spans midnight (e.g., Isya ->
 * tomorrow's Subuh labeled `"(Besok)"`), waking at city midnight drops the relative-day
 * suffix cleanly without restoring hourly polling.
 */
fun nextOngoingRefreshEpochMillis(
    targetEpochMillis: Long,
    cityMidnightEpochMillis: Long
): Long = minOf(targetEpochMillis, cityMidnightEpochMillis)

/**
 * Dedupe gate for `OngoingNotificationService.updateNotification`: skips RemoteViews
 * inflation and `startForeground` IPC whenever the posted target, label, and wall-vs-elapsed
 * clock alignment are unchanged (within [DRIFT_TOLERANCE_MILLIS]).
 *
 * Always returns `true` when [lastTargetEpochMillis] is null (first post of a service
 * session — required to satisfy Android's foreground-service start contract).
 */
internal const val ONGOING_DRIFT_TOLERANCE_MILLIS = 2_000L

fun shouldRepostOngoingNotification(
    lastTargetEpochMillis: Long?,
    lastTitle: String?,
    newTargetEpochMillis: Long,
    newTitle: String,
    clockDriftMillis: Long = 0L
): Boolean {
    if (lastTargetEpochMillis == null || lastTitle == null) return true
    if (lastTargetEpochMillis != newTargetEpochMillis) return true
    if (lastTitle != newTitle) return true
    return abs(clockDriftMillis) >= ONGOING_DRIFT_TOLERANCE_MILLIS
}

/**
 * True when an `ACTION_SCREEN_ON` event should poke the countdown service:
 * - Doze delayed a boundary past [lastTargetEpochMillis], OR
 * - Wall clock drifted relative to `elapsedRealtime` by >= [ONGOING_DRIFT_TOLERANCE_MILLIS], OR
 * - Deep sleep paused `uptimeMillis` (`withTimeoutOrNull` uses monotonic uptime/nanoTime)
 *   relative to `elapsedRealtime` by >= [ONGOING_DRIFT_TOLERANCE_MILLIS] — waking the loop
 *   recomputes `sleepMillis` accurately while [shouldRepostOngoingNotification] still skips
 *   `startForeground` IPC if target/title/drift are unchanged.
 *
 * Normal screen-on wakes without deep sleep or clock drift do ZERO work.
 */
fun shouldRefreshOngoingOnScreenOn(
    lastTargetEpochMillis: Long?,
    nowWallMillis: Long,
    lastPostedWallMillis: Long,
    nowElapsedMillis: Long,
    lastPostedElapsedMillis: Long,
    nowUptimeMillis: Long = nowElapsedMillis,
    lastPostedUptimeMillis: Long = lastPostedElapsedMillis,
    lastSleepCheckElapsedMillis: Long = lastPostedElapsedMillis
): Boolean {
    if (lastTargetEpochMillis == null) return false
    if (nowWallMillis >= lastTargetEpochMillis) return true
    val wallDelta = nowWallMillis - lastPostedWallMillis
    val elapsedDelta = nowElapsedMillis - lastPostedElapsedMillis
    if (abs(wallDelta - elapsedDelta) >= ONGOING_DRIFT_TOLERANCE_MILLIS) return true
    val sleepElapsedDelta = nowElapsedMillis - lastSleepCheckElapsedMillis
    val uptimeDelta = nowUptimeMillis - lastPostedUptimeMillis
    return abs(sleepElapsedDelta - uptimeDelta) >= ONGOING_DRIFT_TOLERANCE_MILLIS
}
