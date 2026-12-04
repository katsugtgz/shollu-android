package com.ebsoft.shollu.ui.screens.settings

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

private fun indonesianCoordinateFormatter(): DecimalFormat {
    val symbols = DecimalFormatSymbols(Locale.US).apply {
        decimalSeparator = ','
    }
    return DecimalFormat("0.00", symbols)
}

/**
 * Formats geographic coordinates concisely with Indonesian cardinal suffixes (`LU`/`LS`, `BT`/`BB`),
 * Indonesian comma decimals (`"6,21° LS, 106,85° BT"`), and guaranteed ASCII digits.
 */
fun formatCoordinates(latitude: Double, longitude: Double): String {
    val latHemisphere = if (latitude < 0) "LS" else "LU"
    val lonHemisphere = if (longitude < 0) "BB" else "BT"
    val formatter = indonesianCoordinateFormatter()
    val latStr = formatter.format(abs(latitude))
    val lonStr = formatter.format(abs(longitude))
    return "$latStr° $latHemisphere, $lonStr° $lonHemisphere"
}

/** Formats an elevation angle in degrees with an Indonesian comma decimal (`"20,0°"`). */
fun formatAngleIndonesian(angle: Double): String =
    String.format(Locale.US, "%.1f", angle).replace('.', ',') + "°"

/** Formats signed integer stepper values uniformly (`"+2 mnt"`, `"0 mnt"`, `"-1 hr"`). */
fun formatSignedStepperValue(value: Int, unit: String): String = when {
    value > 0 -> "+$value $unit"
    else -> "$value $unit"
}
