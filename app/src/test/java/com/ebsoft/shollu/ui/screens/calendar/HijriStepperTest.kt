package com.ebsoft.shollu.ui.screens.calendar

import com.ebsoft.shollu.data.model.HijriDate
import com.ebsoft.shollu.engine.HijriCalendarHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HijriStepperTest {

    @Test
    fun testStepHijriDaysWrapsYearForwardAndBackward() {
        val lastDay1447 = HijriDate(
            day = HijriCalendarHelper.getDaysInHijriMonth(1447, 12),
            month = 12,
            monthName = HijriCalendarHelper.monthName(12),
            year = 1447
        )
        val firstDay1448 = stepHijriDays(lastDay1447, +1)
        assertEquals(HijriDate(1, 1, "Muharram", 1448), firstDay1448)
        assertEquals(lastDay1447, stepHijriDays(firstDay1448, -1))
    }

    @Test
    fun testStepHijriDaysClampsLowerBoundAtYear1Muharram1() {
        val origin = HijriDate(1, 1, "Muharram", 1)
        assertEquals(origin, stepHijriDays(origin, -1))
        assertEquals(origin, stepHijriDays(HijriDate(2, 1, "Muharram", 1), -5))
    }

    @Test
    fun testStepHijriMonthsClampsDayToShorterMonthAndYear1Floor() {
        // Odd Hijri months (Muharram = 1) have 30 days; even (Safar = 2) have 29 days.
        val day30Muharram = HijriDate(30, 1, "Muharram", 1448)
        assertEquals(HijriDate(29, 2, "Safar", 1448), stepHijriMonths(day30Muharram, +1))

        val earlyYear1 = HijriDate(15, 1, "Muharram", 1)
        assertEquals(HijriDate(15, 1, "Muharram", 1), stepHijriMonths(earlyYear1, -1))
    }

    @Test
    fun testStepHijriYearsClampsDzulhijjahLeapDayAndYear1Floor() {
        // 1445 H is a Kabisat year in 30-year tabular cycle (1445 % 30 = 5, leap) -> 30 Dzulhijjah
        // 1446 H is a Basithah year -> 29 Dzulhijjah
        val leapDzulhijjah = HijriDate(30, 12, "Dzulhijjah", 1445)
        assertEquals(HijriDate(29, 12, "Dzulhijjah", 1446), stepHijriYears(leapDzulhijjah, +1))
        assertEquals(HijriDate(10, 1, "Muharram", 1), stepHijriYears(HijriDate(10, 1, "Muharram", 1), -5))
    }

    @Test
    fun testConverterGregorianBoundsAlignSteppersWithPickerYearRange() {
        val minDate = CONVERTER_MIN_GREGORIAN_DATE
        val maxDate = CONVERTER_MAX_GREGORIAN_DATE

        assertEquals(LocalDate.of(1900, 1, 1), minDate)
        assertEquals(LocalDate.of(2100, 12, 31), maxDate)
        assertEquals(minDate, clampConverterGregorianDate(LocalDate.of(1899, 12, 31)))
        assertEquals(maxDate, clampConverterGregorianDate(LocalDate.of(2101, 1, 1)))

        val midDate = LocalDate.of(2026, 12, 4)
        assertEquals(midDate, clampConverterGregorianDate(midDate))
        assertEquals(LocalDate.of(2026, 12, 3), stepConverterGregorianDays(midDate, -1L))
        assertEquals(LocalDate.of(2026, 12, 5), stepConverterGregorianDays(midDate, +1L))

        assertFalse(canStepConverterGregorianDays(minDate, -1L))
        assertTrue(canStepConverterGregorianDays(minDate, +1L))
        assertEquals(minDate, stepConverterGregorianDays(minDate, -1L))

        assertTrue(canStepConverterGregorianDays(maxDate, -1L))
        assertFalse(canStepConverterGregorianDays(maxDate, +1L))
        assertEquals(maxDate, stepConverterGregorianDays(maxDate, +1L))
    }
}
