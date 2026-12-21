package com.ebsoft.shollu.data.model

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class PrayerTimes(
    val date: LocalDate,
    val imsak: LocalTime,
    val subuh: LocalTime,
    val terbit: LocalTime,
    val dhuha: LocalTime,
    val dzuhur: LocalTime,
    val ashar: LocalTime,
    val maghrib: LocalTime,
    val isya: LocalTime,
    /**
     * False when the sun never reaches the Subuh angle on this date/location
     * (high-latitude summer). The displayed [subuh] time is only a clamped
     * placeholder and must not be used for scheduling.
     */
    val isSubuhValid: Boolean = true,
    /** See [isSubuhValid]; false when the sun never reaches the Isya angle. */
    val isIsyaValid: Boolean = true
) {
    fun getTimeFor(prayerType: PrayerType): LocalTime {
        return when (prayerType) {
            PrayerType.IMSAK -> imsak
            PrayerType.SUBUH -> subuh
            PrayerType.TERBIT -> terbit
            PrayerType.DHUHA -> dhuha
            PrayerType.DZUHUR -> dzuhur
            PrayerType.ASHAR -> ashar
            PrayerType.MAGHRIB -> maghrib
            PrayerType.ISYA -> isya
        }
    }

    fun getFormattedTimeFor(prayerType: PrayerType): String {
        return getTimeFor(prayerType).format(HM_FORMATTER)
    }

    /**
     * Clock shown to the user. Polar-invalid Subuh and Isya are an em dash, and Imsak
     * follows Subuh (it is fajr minus 10 minutes, so the same invalid hour). Every other
     * type, and a valid Subuh/Isya/Imsak, is the raw HH:mm from [getFormattedTimeFor].
     */
    fun displayTime(type: PrayerType): String {
        val hidden = when (type) {
            PrayerType.SUBUH, PrayerType.IMSAK -> !isSubuhValid
            PrayerType.ISYA -> !isIsyaValid
            else -> false
        }
        return if (hidden) "—" else getFormattedTimeFor(type)
    }

    /**
     * Single source of truth for "may this major prayer be selected/armed": false for the
     * polar-invalid Subuh/Isya placeholders. AlarmScheduler.isPrayerValid delegates here so
     * presentation and arming can never drift apart.
     */
    fun isValidMajor(type: PrayerType): Boolean = when (type) {
        PrayerType.SUBUH -> isSubuhValid
        PrayerType.ISYA -> isIsyaValid
        else -> true
    }

    /** First valid major prayer of this day (zero-allocation direct check). */
    private fun firstValidMajor(): Pair<PrayerType, LocalTime> =
        if (isSubuhValid) PrayerType.SUBUH to subuh else PrayerType.DZUHUR to dzuhur

    /**
     * Determines the next obligatory prayer with complete LocalDateTime target,
     * ensuring proper date rollover across midnight and after Isya. Polar-invalid
     * Subuh/Isya placeholders are never the target; after the last valid major today the
     * target is tomorrow's first valid major (always exists: Dzuhur/Ashar/Maghrib are
     * always valid). This is the single next-prayer selector for presentation AND a
     * drop-in mirror of the scheduler's arming filter.
     */
    fun getNextPrayerTarget(
        now: LocalDateTime,
        tomorrow: PrayerTimes? = null
    ): Triple<PrayerType, LocalTime, LocalDateTime> {
        val currentTime = now.toLocalTime()
        val todayDate = now.toLocalDate()

        if (isSubuhValid && currentTime.isBefore(subuh)) {
            return Triple(PrayerType.SUBUH, subuh, LocalDateTime.of(todayDate, subuh))
        }
        if (currentTime.isBefore(dzuhur)) {
            return Triple(PrayerType.DZUHUR, dzuhur, LocalDateTime.of(todayDate, dzuhur))
        }
        if (currentTime.isBefore(ashar)) {
            return Triple(PrayerType.ASHAR, ashar, LocalDateTime.of(todayDate, ashar))
        }
        if (currentTime.isBefore(maghrib)) {
            return Triple(PrayerType.MAGHRIB, maghrib, LocalDateTime.of(todayDate, maghrib))
        }
        if (isIsyaValid && currentTime.isBefore(isya)) {
            return Triple(PrayerType.ISYA, isya, LocalDateTime.of(todayDate, isya))
        }

        // Past the last valid major: tomorrow's first valid major prayer. Prefer the real
        // tomorrow instance when supplied (equinox drift: times shift day to day).
        val rollover = tomorrow ?: this
        val (type, time) = rollover.firstValidMajor()
        return Triple(type, time, LocalDateTime.of(todayDate.plusDays(1), time))
    }

    companion object {
        internal val HM_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    }
}

/** Share is allowed for any computed schedule, including polar-invalid hours. */
fun canShareTodaySchedule(times: PrayerTimes?): Boolean = times != null
