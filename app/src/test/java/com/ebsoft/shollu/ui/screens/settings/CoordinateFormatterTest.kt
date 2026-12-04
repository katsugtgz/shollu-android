package com.ebsoft.shollu.ui.screens.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class CoordinateFormatterTest {

    @Test
    fun testSouthEastJakartaCoordinatesUseIndonesianCompassSuffixes() {
        assertEquals("6,21° LS, 106,85° BT", formatCoordinates(-6.2088, 106.8456))
    }

    @Test
    fun testNorthEastMakkahCoordinatesUseLuAndBt() {
        assertEquals("21,42° LU, 39,83° BT", formatCoordinates(21.4225, 39.8262))
    }

    @Test
    fun testNorthWestLondonCoordinatesUseLuAndBb() {
        assertEquals("51,51° LU, 0,13° BB", formatCoordinates(51.5074, -0.1278))
    }

    @Test
    fun testZeroCoordinatesUseLuAndBt() {
        assertEquals("0,00° LU, 0,00° BT", formatCoordinates(0.0, 0.0))
    }

    @Test
    fun testSignedStepperValueFormatsPositiveZeroAndNegativeConsistently() {
        assertEquals("+2 mnt", formatSignedStepperValue(2, "mnt"))
        assertEquals("0 mnt", formatSignedStepperValue(0, "mnt"))
        assertEquals("+1 hr", formatSignedStepperValue(1, "hr"))
        assertEquals("0 hr", formatSignedStepperValue(0, "hr"))
        assertEquals("-2 hr", formatSignedStepperValue(-2, "hr"))
    }

    @Test
    fun testAngleIndonesianUsesCommaDecimalAndDegreeSymbol() {
        assertEquals("20,0°", formatAngleIndonesian(20.0))
        assertEquals("19,5°", formatAngleIndonesian(19.5))
        assertEquals("18,2°", formatAngleIndonesian(18.2))
    }
}
