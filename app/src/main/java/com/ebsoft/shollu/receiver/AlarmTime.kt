package com.ebsoft.shollu.receiver

import com.ebsoft.shollu.data.model.City
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset

/**
 * Pure time-zone math for city-fixed-offset prayer times.
 *
 * Prayer times are wall-clock times in the CITY's fixed UTC offset (e.g. 7.0 for Jakarta,
 * 5.5 for Kolkata, 0.0 for London) — never the device zone. Converting them with
 * [ZoneId.systemDefault] fires alarms at the wrong instant whenever the device is set to a
 * different zone (or a DST city crosses a transition). All conversions in the alarm pipeline
 * must go through this object.
 */
object AlarmTime {

    private class OffsetCacheEntry(val hours: Double, val offset: ZoneOffset)

    // Single immutable reference for lock-free thread-safe caching of the last-used ZoneOffset.
    @Volatile
    private var cachedOffset: OffsetCacheEntry? = null

    /**
     * [ZoneOffset] for a city timezone expressed in fractional hours (7.0, 5.5, 5.75, -3.5).
     * Rounded to whole seconds so half/quarter-hour offsets survive.
     */
    fun zoneOffsetFor(timezoneHours: Double): ZoneOffset {
        val current = cachedOffset
        if (current != null && current.hours == timezoneHours) return current.offset
        val offset = ZoneOffset.ofTotalSeconds(Math.round(timezoneHours * 3600.0).toInt())
        cachedOffset = OffsetCacheEntry(timezoneHours, offset)
        return offset
    }

    /**
     * Zero-regex `HH:MM:SS` countdown formatter for 1 Hz UI/overlay ticks.
     * Avoids `java.util.Formatter` parsing and intermediate object allocations on every second.
     */
    fun formatCountdownHms(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600L
        val minutes = ((safe % 3600L) / 60L).toInt()
        val seconds = (safe % 60L).toInt()
        if (hours < 100L) {
            val h = hours.toInt()
            val buf = CharArray(8)
            buf[0] = ('0'.code + h / 10).toChar()
            buf[1] = ('0'.code + h % 10).toChar()
            buf[2] = ':'
            buf[3] = ('0'.code + minutes / 10).toChar()
            buf[4] = ('0'.code + minutes % 10).toChar()
            buf[5] = ':'
            buf[6] = ('0'.code + seconds / 10).toChar()
            buf[7] = ('0'.code + seconds % 10).toChar()
            return String(buf)
        }
        return buildString(10) {
            append(hours)
            append(':')
            append(('0'.code + minutes / 10).toChar())
            append(('0'.code + minutes % 10).toChar())
            append(':')
            append(('0'.code + seconds / 10).toChar())
            append(('0'.code + seconds % 10).toChar())
        }
    }

    /**
     * True epoch instant (millis) of a city-wall-clock [LocalDateTime], independent of the
     * device timezone.
     */
    fun epochMillisForCity(localDateTime: LocalDateTime, timezoneHours: Double): Long =
        localDateTime.toInstant(zoneOffsetFor(timezoneHours)).toEpochMilli()

    /**
     * Current city-wall LocalDateTime derived from a device epoch reading.
     * Used to decide "which prayer is next" in the city's own frame of reference.
     */
    fun cityWallClockNow(epochMillis: Long = System.currentTimeMillis(), timezoneHours: Double): LocalDateTime =
        LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), zoneOffsetFor(timezoneHours))

    /**
     * Fixed UTC offset label (e.g. "UTC+7", "UTC+5:30", "UTC-3").
     */
    fun utcOffsetLabel(timezoneHours: Double): String {
        val totalMinutes = Math.round(timezoneHours * 60.0)
        val sign = if (totalMinutes < 0) "-" else "+"
        val absMinutes = Math.abs(totalMinutes)
        val hours = absMinutes / 60
        val minutes = absMinutes % 60
        return if (minutes == 0L) "UTC$sign$hours" else "UTC$sign$hours:${minutes.toString().padStart(2, '0')}"
    }

    /**
     * Human label for a city offset: Indonesian conventions for the archipelago's whole-hour
     * zones (WIB/WITA/WIT), "UTC+X" fallback elsewhere (fractional offsets as UTC+H:MM).
     */
    fun timezoneLabel(timezoneHours: Double): String = when (timezoneHours) {
        7.0 -> "WIB"
        8.0 -> "WITA"
        9.0 -> "WIT"
        else -> utcOffsetLabel(timezoneHours)
    }

    /**
     * Country-aware timezone label: retains Indonesian abbreviations (WIB/WITA/WIT) for
     * Indonesian cities and uses a fixed UTC offset label for foreign cities.
     */
    fun timezoneLabel(timezoneHours: Double, country: String): String =
        if (country.trim().equals("Indonesia", ignoreCase = true)) {
            timezoneLabel(timezoneHours)
        } else {
            utcOffsetLabel(timezoneHours)
        }

    /**
     * Whole seconds still remaining until a city-wall [target] instant, measured as TRUE
     * epoch deltas: the target is converted with the city's fixed offset and compared against
     * the caller's device epoch reading. Comparing city wall times to device-wall
     * LocalDateTime.now() is wrong whenever the two zones differ; this never is.
     * Clamped at 0 for targets already reached.
     */
    fun remainingSecondsUntilCityWall(
        target: LocalDateTime,
        timezoneHours: Double,
        deviceEpochMillis: Long
    ): Long = ((epochMillisForCity(target, timezoneHours) - deviceEpochMillis) / 1000L).coerceAtLeast(0L)

    /**
     * GPS-city timezone re-derivation decision (pure).
     *
     * A GPS-selected city stores the DEVICE offset at selection time — a one-time DST
     * snapshot. Only the device's TIMEZONE changing (ACTION_TIMEZONE_CHANGED) can change that
     * offset and therefore requires re-derivation; ACTION_TIME_CHANGED (manual clock changes)
     * never alters a UTC offset and must not trigger it. Non-GPS (fixed-list) cities carry
     * their canonical zone and are never touched.
     */
    fun shouldRederiveGpsTimezone(broadcastAction: String?, isGpsCity: Boolean): Boolean =
        isGpsCity && broadcastAction == "android.intent.action.TIMEZONE_CHANGED"

    /**
     * Apply a re-derived offset to a GPS city: ONLY [City.timezone] changes; name, province,
     * country and coordinates are preserved so the city keeps its identity.
     */
    fun rederiveGpsTimezone(city: City, newOffsetHours: Double): City =
        city.copy(timezone = newOffsetHours)
}
