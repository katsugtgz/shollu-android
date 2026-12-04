package com.ebsoft.shollu.ui.screens.qibla

import org.junit.Assert.assertEquals
import org.junit.Test

class CompassAngleUnwrapperTest {

    @Test
    fun testClockwiseWrapAcrossNorthAdvancesSmoothlyPast360() {
        val next = unwrapContinuousAngle(previousContinuous = 355f, newRawDegrees = 5f)
        assertEquals(365f, next, 0.001f)
    }

    @Test
    fun testCounterClockwiseWrapAcrossNorthRetreatsSmoothlyBelowZero() {
        val next = unwrapContinuousAngle(previousContinuous = 4f, newRawDegrees = 356f)
        assertEquals(-4f, next, 0.001f)
    }

    @Test
    fun testMultiTurnContinuousAngleUnwrapsAcross720Boundary() {
        val next = unwrapContinuousAngle(previousContinuous = 718f, newRawDegrees = 3f)
        assertEquals(723f, next, 0.001f)
    }

    @Test
    fun testCardinalDirectionLabelsCoverAllEightSectors() {
        assertEquals("Utara", cardinalDirectionLabel(0f))
        assertEquals("Utara", cardinalDirectionLabel(359f))
        assertEquals("Timur Laut", cardinalDirectionLabel(45f))
        assertEquals("Timur", cardinalDirectionLabel(90f))
        assertEquals("Tenggara", cardinalDirectionLabel(135f))
        assertEquals("Selatan", cardinalDirectionLabel(180f))
        assertEquals("Barat Daya", cardinalDirectionLabel(225f))
        assertEquals("Barat", cardinalDirectionLabel(270f))
        assertEquals("Barat Laut", cardinalDirectionLabel(295.1f))
    }

    @Test
    fun testIndonesianDegreesUsesCommaDecimalWithoutNegativeZero() {
        assertEquals("295,2°", formatIndonesianDegrees(295.2f))
        assertEquals("0,0°", formatIndonesianDegrees(-0.01f))
        assertEquals("0,0°", formatIndonesianDegrees(359.99f))
    }

    @Test
    fun testIndonesianDistanceUsesDotThousandsGrouping() {
        assertEquals("7.920 km", formatIndonesianDistanceKm(7920.4))
        assertEquals("845 km", formatIndonesianDistanceKm(845.2))
    }

    @Test
    fun testQiblaTurnGuidanceReturnsShortestLeftRightOrAlignedCopy() {
        assertEquals("Tepat menghadap Ka'bah", qiblaTurnGuidance(295.2f, 293.0f))
        assertEquals("Putar 63° ke kiri", qiblaTurnGuidance(295.2f, 358.2f))
        assertEquals("Putar 45° ke kanan", qiblaTurnGuidance(295.2f, 250.2f))
        assertEquals("Putar 10° ke kanan", qiblaTurnGuidance(5f, 355f))
    }

    @Test
    fun testQiblaDialAccessibilityLabelSuppressesStaleGuidanceWhenSensorNotReady() {
        assertEquals(
            "Kompas kiblat, arah Ka'bah 295,2°, sensor kompas tidak tersedia",
            qiblaDialAccessibilityLabel("295,2°", "Putar 63° ke kiri", sensorAvailable = false, freshSample = false, needsCalibration = false)
        )
        assertEquals(
            "Kompas kiblat, arah Ka'bah 295,2°, kalibrasi kompas diperlukan",
            qiblaDialAccessibilityLabel("295,2°", "Putar 63° ke kiri", sensorAvailable = true, freshSample = true, needsCalibration = true)
        )
        assertEquals(
            "Kompas kiblat, arah Ka'bah 295,2°, menunggu pembacaan sensor",
            qiblaDialAccessibilityLabel("295,2°", "Putar 63° ke kiri", sensorAvailable = true, freshSample = false, needsCalibration = false)
        )
        assertEquals(
            "Kompas kiblat, arah Ka'bah 295,2°, Putar 63° ke kiri",
            qiblaDialAccessibilityLabel("295,2°", "Putar 63° ke kiri", sensorAvailable = true, freshSample = true, needsCalibration = false)
        )
    }
}
