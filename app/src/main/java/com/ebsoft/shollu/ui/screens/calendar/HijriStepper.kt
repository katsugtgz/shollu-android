package com.ebsoft.shollu.ui.screens.calendar

import com.ebsoft.shollu.data.model.HijriDate
import com.ebsoft.shollu.engine.HijriCalendarHelper
import java.time.LocalDate

val CONVERTER_YEAR_RANGE: IntRange = 1900..2100
val CONVERTER_MIN_GREGORIAN_DATE: LocalDate = LocalDate.of(CONVERTER_YEAR_RANGE.first, 1, 1)
val CONVERTER_MAX_GREGORIAN_DATE: LocalDate = LocalDate.of(CONVERTER_YEAR_RANGE.last, 12, 31)

fun clampConverterGregorianDate(date: LocalDate): LocalDate = when {
    date.isBefore(CONVERTER_MIN_GREGORIAN_DATE) -> CONVERTER_MIN_GREGORIAN_DATE
    date.isAfter(CONVERTER_MAX_GREGORIAN_DATE) -> CONVERTER_MAX_GREGORIAN_DATE
    else -> date
}

fun stepConverterGregorianDays(date: LocalDate, deltaDays: Long): LocalDate =
    clampConverterGregorianDate(clampConverterGregorianDate(date).plusDays(deltaDays))

fun canStepConverterGregorianDays(date: LocalDate, deltaDays: Long): Boolean {
    val bounded = clampConverterGregorianDate(date)
    return stepConverterGregorianDays(bounded, deltaDays) != bounded
}

/**
 * Pure Hijri calendar stepping helpers used by the Date Converter tab.
 * All steppers clamp lower bounds at year `1 H` (`1 Muharram 1 H`) so conversion never produces `<= 0 H`.
 */
fun stepHijriDays(date: HijriDate, delta: Int): HijriDate {
    var day = date.day + delta
    var month = date.month
    var year = date.year
    while (day > HijriCalendarHelper.getDaysInHijriMonth(year, month)) {
        day -= HijriCalendarHelper.getDaysInHijriMonth(year, month)
        month++
        if (month > 12) {
            month = 1
            year++
        }
    }
    while (day < 1) {
        month--
        if (month < 1) {
            if (year <= 1) {
                return HijriDate(1, 1, HijriCalendarHelper.monthName(1), 1)
            }
            month = 12
            year--
        }
        day += HijriCalendarHelper.getDaysInHijriMonth(year, month)
    }
    return HijriDate(day, month, HijriCalendarHelper.monthName(month), year)
}

fun stepHijriMonths(date: HijriDate, delta: Int): HijriDate {
    val zeroBasedMonth = ((date.year - 1) * 12 + (date.month - 1) + delta).coerceAtLeast(0)
    val newYear = (zeroBasedMonth / 12) + 1
    val newMonth = (zeroBasedMonth % 12) + 1
    val newDay = date.day.coerceAtMost(HijriCalendarHelper.getDaysInHijriMonth(newYear, newMonth))
    return HijriDate(newDay, newMonth, HijriCalendarHelper.monthName(newMonth), newYear)
}

fun stepHijriYears(date: HijriDate, delta: Int): HijriDate {
    val newYear = (date.year + delta).coerceAtLeast(1)
    val newDay = date.day.coerceAtMost(HijriCalendarHelper.getDaysInHijriMonth(newYear, date.month))
    return HijriDate(newDay, date.month, HijriCalendarHelper.monthName(date.month), newYear)
}
