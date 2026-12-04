package com.ebsoft.shollu.ui.screens.calendar

import com.ebsoft.shollu.engine.HijriCalendarHelper
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** UI model for an Islamic calendar milestone anchored to its next occurrence from today. */
data class UpcomingIslamicEvent(
    val event: HijriCalendarHelper.IslamicEvent,
    val cleanTitle: String,
    val hijriDateLabel: String,
    val nextGregorianDate: LocalDate,
    val daysUntil: Int,
    val isNearestUpcoming: Boolean
)

private val REDUNDANT_DATE_SUFFIX_REGEX = Regex(
    """\s*\(\d{1,2}\s+(?:Muharram|Safar|Rabi'ul Awwal|Rabi'ul Akhir|Jumadil Awwal|Jumadil Akhir|Rajab|Sya'ban|Ramadhan|Syawal|Dzulqa'dah|Dzulhijjah)\)\s*$"""
)

/** Strips duplicate date-only parentheticals while keeping meaningful qualifiers like `(6 Hari)`. */
fun cleanIslamicEventTitle(name: String): String =
    name.replace(REDUNDANT_DATE_SUFFIX_REGEX, "").trim()

/** Formats a signed day delta for the Islamic events badge. */
fun countdownDaysLabel(daysUntil: Int): String = when {
    daysUntil < -1 -> "${kotlin.math.abs(daysUntil.toLong())} hari lalu"
    daysUntil == -1 -> "Kemarin"
    daysUntil == 0 -> "Hari ini"
    daysUntil == 1 -> "Besok"
    else -> "$daysUntil hari lagi"
}

/**
 * Computes every [HijriCalendarHelper.IMPORTANT_EVENTS] entry occurring in [hijriYear]/[hijriMonth],
 * sorted chronologically by Hijri day ascending.
 */
fun islamicEventsForHijriMonth(
    hijriYear: Int,
    hijriMonth: Int,
    today: LocalDate,
    hijriAdjustment: Int = 0
): List<UpcomingIslamicEvent> {
    return HijriCalendarHelper.getEventsForMonth(hijriMonth)
        .sortedBy { it.hijriDay }
        .map { event ->
            val gregorianDate = HijriCalendarHelper.hijriToGregorian(
                hDay = event.hijriDay,
                hMonth = hijriMonth,
                hYear = hijriYear,
                dayAdjustment = hijriAdjustment
            )
            val daysUntil = ChronoUnit.DAYS.between(today, gregorianDate)
                .coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong())
                .toInt()
            UpcomingIslamicEvent(
                event = event,
                cleanTitle = cleanIslamicEventTitle(event.name),
                hijriDateLabel = "${event.hijriDay} ${HijriCalendarHelper.monthName(hijriMonth)}",
                nextGregorianDate = gregorianDate,
                daysUntil = daysUntil,
                isNearestUpcoming = false
            )
        }
}

/**
 * Computes every [HijriCalendarHelper.IMPORTANT_EVENTS] entry's next occurrence >= [today],
 * sorted chronologically ascending with [UpcomingIslamicEvent.isNearestUpcoming] flagged on the soonest day.
 */
fun upcomingIslamicEvents(
    today: LocalDate,
    hijriAdjustment: Int = 0
): List<UpcomingIslamicEvent> {
    val currentHijriYear = HijriCalendarHelper.gregorianToHijri(today, hijriAdjustment).year
    val candidateYears = listOf(currentHijriYear - 1, currentHijriYear, currentHijriYear + 1, currentHijriYear + 2)

    val computed = HijriCalendarHelper.IMPORTANT_EVENTS.map { event ->
        val nextGregorian = candidateYears
            .map { hYear ->
                HijriCalendarHelper.hijriToGregorian(
                    hDay = event.hijriDay,
                    hMonth = event.hijriMonth,
                    hYear = hYear,
                    dayAdjustment = hijriAdjustment
                )
            }
            .firstOrNull { !it.isBefore(today) }
            ?: HijriCalendarHelper.hijriToGregorian(
                hDay = event.hijriDay,
                hMonth = event.hijriMonth,
                hYear = currentHijriYear + 1,
                dayAdjustment = hijriAdjustment
            )

        val daysUntil = ChronoUnit.DAYS.between(today, nextGregorian).toInt().coerceAtLeast(0)
        UpcomingIslamicEvent(
            event = event,
            cleanTitle = cleanIslamicEventTitle(event.name),
            hijriDateLabel = "${event.hijriDay} ${HijriCalendarHelper.monthName(event.hijriMonth)}",
            nextGregorianDate = nextGregorian,
            daysUntil = daysUntil,
            isNearestUpcoming = false
        )
    }.sortedWith(
        compareBy<UpcomingIslamicEvent> { it.daysUntil }
            .thenBy { it.event.hijriMonth }
            .thenBy { it.event.hijriDay }
    )

    val minDays = computed.minOfOrNull { it.daysUntil } ?: return computed
    return computed.map { item ->
        if (item.daysUntil == minDays) item.copy(isNearestUpcoming = true) else item
    }
}
