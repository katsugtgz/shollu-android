package com.ebsoft.shollu.ui.screens.home

import com.ebsoft.shollu.data.model.PrayerTimes
import com.ebsoft.shollu.data.model.PrayerType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class PrayerWindowProgressTest {

    private fun sampleDay(
        date: LocalDate,
        isSubuhValid: Boolean = true,
        isIsyaValid: Boolean = true
    ) = PrayerTimes(
        date = date,
        imsak = LocalTime.of(4, 20),
        subuh = LocalTime.of(4, 30),
        terbit = LocalTime.of(5, 45),
        dhuha = LocalTime.of(6, 15),
        dzuhur = LocalTime.of(12, 0),
        ashar = LocalTime.of(15, 15),
        maghrib = LocalTime.of(18, 0),
        isya = LocalTime.of(19, 15),
        isSubuhValid = isSubuhValid,
        isIsyaValid = isIsyaValid
    )

    @Test
    fun testMidpointBetweenSubuhAndDzuhurIsHalf() {
        val today = sampleDay(LocalDate.of(2026, 8, 1))
        val tomorrow = sampleDay(LocalDate.of(2026, 8, 2))
        val now = LocalDateTime.of(2026, 8, 1, 8, 15)

        val progress = prayerWindowProgress(today, tomorrow, now)
        assertNotNull(progress)
        assertEquals(0.5f, progress!!, 0.001f)
    }

    @Test
    fun testBeforeSubuhUsesPreviousDayLastValidMajor() {
        val today = sampleDay(LocalDate.of(2026, 8, 1))
        val tomorrow = sampleDay(LocalDate.of(2026, 8, 2))
        val now = LocalDateTime.of(2026, 8, 1, 2, 0)

        val progress = prayerWindowProgress(today, tomorrow, now)
        assertNotNull(progress)
        // 19:15 prev day -> 04:30 today = 555 min; elapsed 02:00 - 19:15 = 405 min
        assertEquals(405f / 555f, progress!!, 0.002f)
    }

    @Test
    fun testAfterIsyaRollsOverIntoTomorrowSubuhWindow() {
        val today = sampleDay(LocalDate.of(2026, 8, 1))
        val tomorrow = sampleDay(LocalDate.of(2026, 8, 2))
        val now = LocalDateTime.of(2026, 8, 1, 22, 15)

        val progress = prayerWindowProgress(today, tomorrow, now)
        assertNotNull(progress)
        // 19:15 -> 04:30 next day = 555 min; elapsed 180 min
        assertEquals(180f / 555f, progress!!, 0.002f)
    }

    @Test
    fun testPolarInvalidSubuhAndIsyaUsesDzuhurAndMaghribAnchors() {
        val today = sampleDay(LocalDate.of(2026, 6, 21), isSubuhValid = false, isIsyaValid = false)
        val tomorrow = sampleDay(LocalDate.of(2026, 6, 22), isSubuhValid = false, isIsyaValid = false)
        val now = LocalDateTime.of(2026, 6, 21, 6, 0)

        val progress = prayerWindowProgress(today, tomorrow, now)
        assertNotNull(progress)
        assertTrue(progress!! in 0f..1f)
        // Prev Maghrib 18:00 -> Dzuhur 12:00 = 18h; elapsed 12h
        assertEquals(12f / 18f, progress, 0.002f)
    }

    @Test
    fun testSlotStatusPrioritizesNextThenPassedThenUpcoming() {
        val now = LocalTime.of(13, 0)
        assertEquals(
            PrayerSlotStatus.NEXT,
            prayerSlotStatus(PrayerType.ASHAR, LocalTime.of(15, 15), isValid = true, cityNow = now, isNext = true)
        )
        assertEquals(
            PrayerSlotStatus.PASSED,
            prayerSlotStatus(PrayerType.DZUHUR, LocalTime.of(12, 0), isValid = true, cityNow = now, isNext = false)
        )
        assertEquals(
            "Exact prayer minute boundary (slotTime == cityNow) must classify as PASSED, not UPCOMING",
            PrayerSlotStatus.PASSED,
            prayerSlotStatus(PrayerType.DZUHUR, LocalTime.of(13, 0), isValid = true, cityNow = now, isNext = false)
        )
        assertEquals(
            PrayerSlotStatus.UPCOMING,
            prayerSlotStatus(PrayerType.MAGHRIB, LocalTime.of(18, 0), isValid = true, cityNow = now, isNext = false)
        )
        assertEquals(
            PrayerSlotStatus.UPCOMING,
            prayerSlotStatus(PrayerType.SUBUH, LocalTime.MIDNIGHT, isValid = false, cityNow = now, isNext = false)
        )
    }

    @Test
    fun testPolarInvalidImsakFollowsSubuhValidityAndNeverMarksPassed() {
        val polarDay = sampleDay(
            date = LocalDate.of(2026, 6, 21),
            isSubuhValid = false,
            isIsyaValid = false
        ).copy(imsak = LocalTime.MIDNIGHT, subuh = LocalTime.MIDNIGHT, isya = LocalTime.MIDNIGHT)

        assertTrue(!isPrayerSlotValid(polarDay, PrayerType.IMSAK))
        assertTrue(!isPrayerSlotValid(polarDay, PrayerType.SUBUH))
        assertTrue(!isPrayerSlotValid(polarDay, PrayerType.ISYA))
        assertTrue(isPrayerSlotValid(polarDay, PrayerType.DZUHUR))

        val normalDay = sampleDay(LocalDate.of(2026, 8, 1))
        assertTrue(isPrayerSlotValid(normalDay, PrayerType.IMSAK))

        assertEquals(
            PrayerSlotStatus.UPCOMING,
            prayerSlotStatus(
                type = PrayerType.IMSAK,
                slotTime = polarDay.getTimeFor(PrayerType.IMSAK),
                isValid = isPrayerSlotValid(polarDay, PrayerType.IMSAK),
                cityNow = LocalTime.of(13, 0),
                isNext = false
            )
        )
    }

    @Test
    fun testSegmentedGroupPositionDetachesNextSlotCleanlyWithoutJaggedSeams() {
        // 8 slots with nextIndex = 4 (Dzuhur): [0..3], [4] standalone, [5..7]
        assertEquals(0 to 4, prayerSegmentedGroupPosition(index = 0, count = 8, nextIndex = 4))
        assertEquals(3 to 4, prayerSegmentedGroupPosition(index = 3, count = 8, nextIndex = 4))
        assertEquals(0 to 1, prayerSegmentedGroupPosition(index = 4, count = 8, nextIndex = 4))
        assertEquals(0 to 3, prayerSegmentedGroupPosition(index = 5, count = 8, nextIndex = 4))
        assertEquals(2 to 3, prayerSegmentedGroupPosition(index = 7, count = 8, nextIndex = 4))
    }

    @Test
    fun testSegmentedGroupPositionFallsBackToSingleGroupWhenNoSlotIsNext() {
        assertEquals(0 to 8, prayerSegmentedGroupPosition(index = 0, count = 8, nextIndex = -1))
        assertEquals(7 to 8, prayerSegmentedGroupPosition(index = 7, count = 8, nextIndex = -1))
    }
}
