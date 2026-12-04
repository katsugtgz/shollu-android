package com.ebsoft.shollu.ui.screens.calendar

import com.ebsoft.shollu.engine.HijriCalendarHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class IslamicEventsUiTest {

    @Test
    fun testCleanIslamicEventTitleRemovesRedundantDateSuffixesOnly() {
        assertEquals("Tahun Baru Islam", cleanIslamicEventTitle("Tahun Baru Islam (1 Muharram)"))
        assertEquals("Puasa Tasu'a", cleanIslamicEventTitle("Puasa Tasu'a (9 Muharram)"))
        assertEquals("Hari Raya Idul Fitri", cleanIslamicEventTitle("Hari Raya Idul Fitri (1 Syawal)"))
        assertEquals("Hari Raya Idul Adha", cleanIslamicEventTitle("Hari Raya Idul Adha (10 Dzulhijjah)"))
        assertEquals(
            "Puasa Sunnah Syawal (6 Hari)",
            cleanIslamicEventTitle("Puasa Sunnah Syawal (6 Hari)")
        )
        assertEquals(
            "Awal Dzulhijjah (10 Hari Pertama)",
            cleanIslamicEventTitle("Awal Dzulhijjah (10 Hari Pertama)")
        )
        assertEquals(
            "Hari Tasyrik (11–13 Dzulhijjah)",
            cleanIslamicEventTitle("Hari Tasyrik (11–13 Dzulhijjah)")
        )
    }

    @Test
    fun testCountdownDaysLabelFormatsTodayTomorrowAndFutureDays() {
        assertEquals("5 hari lalu", countdownDaysLabel(-5))
        assertEquals("Kemarin", countdownDaysLabel(-1))
        assertEquals("Hari ini", countdownDaysLabel(0))
        assertEquals("Besok", countdownDaysLabel(1))
        assertEquals("14 hari lagi", countdownDaysLabel(14))
    }

    @Test
    fun testIslamicEventsForHijriMonthGeneratesActiveYearOccurrences() {
        val today = LocalDate.of(2026, 12, 4) // 1448 H
        val pastRamadhan = islamicEventsForHijriMonth(
            hijriYear = 1445,
            hijriMonth = 9,
            today = today,
            hijriAdjustment = 0
        )
        assertEquals(2, pastRamadhan.size)
        assertEquals(listOf(1, 17), pastRamadhan.map { it.event.hijriDay })
        assertTrue(pastRamadhan.all { it.nextGregorianDate.year == 2024 })
        assertTrue(pastRamadhan.all { it.daysUntil < 0 })

        val futureDzulhijjah = islamicEventsForHijriMonth(
            hijriYear = 1450,
            hijriMonth = 12,
            today = today,
            hijriAdjustment = 0
        )
        assertEquals(listOf(1, 8, 9, 10, 11), futureDzulhijjah.map { it.event.hijriDay })
        assertTrue(futureDzulhijjah.all { it.daysUntil > 0 })
        assertTrue(futureDzulhijjah.none { it.isNearestUpcoming })

        val emptySafar = islamicEventsForHijriMonth(
            hijriYear = 1448,
            hijriMonth = 2,
            today = today,
            hijriAdjustment = 0
        )
        assertTrue(emptySafar.isEmpty())
    }

    @Test
    fun testUpcomingIslamicEventsSortsAscendingAndMarksNearestEvent() {
        val today = LocalDate.of(2026, 12, 4)
        val upcoming = upcomingIslamicEvents(today = today, hijriAdjustment = 0)

        assertEquals(HijriCalendarHelper.IMPORTANT_EVENTS.size, upcoming.size)
        assertTrue(upcoming.all { !it.nextGregorianDate.isBefore(today) })
        assertTrue(upcoming.all { it.daysUntil >= 0 })
        assertTrue(upcoming.all { it.hijriDateLabel.isNotBlank() })

        val days = upcoming.map { it.daysUntil }
        assertEquals(days.sorted(), days)

        val minDays = days.min()
        assertTrue(upcoming.filter { it.daysUntil == minDays }.all { it.isNearestUpcoming })
        assertTrue(upcoming.filter { it.daysUntil > minDays }.none { it.isNearestUpcoming })
    }
}
