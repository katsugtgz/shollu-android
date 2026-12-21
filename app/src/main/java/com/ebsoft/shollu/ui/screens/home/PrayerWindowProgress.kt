package com.ebsoft.shollu.ui.screens.home

import com.ebsoft.shollu.data.model.PrayerTimes
import com.ebsoft.shollu.data.model.PrayerType
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime

/** Visual state of one daily prayer row on the Home schedule. */
enum class PrayerSlotStatus {
    PASSED,
    NEXT,
    UPCOMING
}

/**
 * Classifies one prayer slot against [cityNow] and whether it is the active [isNext] target.
 * Polar-invalid slots are kept non-passed so placeholders never dim as completed prayers.
 */
fun prayerSlotStatus(
    type: PrayerType,
    slotTime: LocalTime,
    isValid: Boolean,
    cityNow: LocalTime,
    isNext: Boolean
): PrayerSlotStatus = when {
    isNext -> PrayerSlotStatus.NEXT
    !isValid -> PrayerSlotStatus.UPCOMING
    !slotTime.isAfter(cityNow) -> PrayerSlotStatus.PASSED
    else -> PrayerSlotStatus.UPCOMING
}

/** True when a daily schedule row holds a valid solar time (Imsak tracks Subuh). */
fun isPrayerSlotValid(times: PrayerTimes, type: PrayerType): Boolean = when (type) {
    PrayerType.IMSAK -> times.isSubuhValid
    else -> times.isValidMajor(type)
}

/** True for the five obligatory daily prayers; false for informational/sunnah markers. */
fun isObligatoryPrayer(type: PrayerType): Boolean = type.isMajorPrayer

/**
 * Maps an index inside a vertical segmented stack to its detached sub-group position around [nextIndex],
 * so neighbors facing a detached highlighted "next prayer" card get fully rounded facing corners.
 */
fun prayerSegmentedGroupPosition(index: Int, count: Int, nextIndex: Int): Pair<Int, Int> {
    if (nextIndex !in 0 until count) return index to count
    return when {
        index == nextIndex -> 0 to 1
        index < nextIndex -> index to nextIndex
        else -> (index - nextIndex - 1) to (count - nextIndex - 1)
    }
}

private val majorPrayerOrder = listOf(
    PrayerType.SUBUH,
    PrayerType.DZUHUR,
    PrayerType.ASHAR,
    PrayerType.MAGHRIB,
    PrayerType.ISYA
)

/**
 * Returns the `(previousAnchor, nextTarget)` wall-clock bounds of the current inter-prayer
 * window in the city's frame, or `null` when degenerate (`<= 0` seconds). Allows 1 Hz UI
 * tickers to precompute epoch bounds once per window and compute progress with a single
 * subtraction/division instead of allocating lists and Durations every second.
 */
fun prayerWindowAnchors(
    today: PrayerTimes,
    tomorrow: PrayerTimes,
    cityNow: LocalDateTime
): Pair<LocalDateTime, LocalDateTime>? {
    val validTodayTimes = majorPrayerOrder
        .filter { today.isValidMajor(it) }
        .map { LocalDateTime.of(today.date, today.getTimeFor(it)) }
    if (validTodayTimes.isEmpty()) return null

    val (_, _, nextTargetDateTime) = today.getNextPrayerTarget(cityNow, tomorrow)
    val previousAnchor = if (nextTargetDateTime.toLocalDate() == today.date) {
        validTodayTimes.lastOrNull { it.isBefore(nextTargetDateTime) }
            ?: validTodayTimes.last().minusDays(1)
    } else {
        validTodayTimes.last()
    }

    val totalSeconds = Duration.between(previousAnchor, nextTargetDateTime).seconds
    if (totalSeconds <= 0L) return null
    return previousAnchor to nextTargetDateTime
}

/**
 * Computes normalized elapsed progress (`0f..1f`) across the current inter-prayer window in the
 * city's wall-clock frame. Returns `null` when the span is degenerate (`<= 0` seconds).
 */
fun prayerWindowProgress(
    today: PrayerTimes,
    tomorrow: PrayerTimes,
    cityNow: LocalDateTime
): Float? {
    val (previousAnchor, nextTargetDateTime) = prayerWindowAnchors(today, tomorrow, cityNow) ?: return null
    val totalSeconds = Duration.between(previousAnchor, nextTargetDateTime).seconds
    val elapsedSeconds = Duration.between(previousAnchor, cityNow).seconds
    return (elapsedSeconds.toDouble() / totalSeconds.toDouble()).toFloat().coerceIn(0f, 1f)
}
