package com.ebsoft.shollu.ui.screens.qibla

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Unwraps a raw `[0, 360)` compass azimuth onto a continuous angle timeline relative to
 * [previousContinuous], preventing `animateFloatAsState` from spinning 358 degrees backward
 * across the 0/360 North seam.
 */
fun unwrapContinuousAngle(previousContinuous: Float, newRawDegrees: Float): Float {
    val normalizedNew = ((newRawDegrees % 360f) + 360f) % 360f
    val normalizedPrev = ((previousContinuous % 360f) + 360f) % 360f
    val delta = ((normalizedNew - normalizedPrev + 540f) % 360f) - 180f
    return previousContinuous + delta
}

private val indonesianCompassSectors = listOf(
    "Utara",
    "Timur Laut",
    "Timur",
    "Tenggara",
    "Selatan",
    "Barat Daya",
    "Barat",
    "Barat Laut"
)

private val INDONESIAN_NUMBER_LOCALE: Locale = Locale.forLanguageTag("id-ID")

private fun indonesianSymbols(): DecimalFormatSymbols =
    DecimalFormatSymbols(INDONESIAN_NUMBER_LOCALE).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }

/** Maps a bearing in degrees to an 8-point Indonesian compass sector label. */
fun cardinalDirectionLabel(degrees: Float): String {
    val normalized = ((degrees % 360f) + 360f) % 360f
    val sectorIndex = (((normalized + 22.5f) % 360f) / 45f).toInt().coerceIn(0, 7)
    return indonesianCompassSectors[sectorIndex]
}

/** Formats compass degrees using Indonesian comma decimal (`"295,2°"`) without `-0,0°`. */
fun formatIndonesianDegrees(degrees: Float): String {
    val normalized = ((degrees % 360f) + 360f) % 360f
    val roundedTenths = (normalized * 10f).roundToInt() / 10.0
    val safe = if (roundedTenths >= 360.0 || roundedTenths <= 0.0) 0.0 else roundedTenths
    val formatter = DecimalFormat("0.0", indonesianSymbols())
    return "${formatter.format(safe)}°"
}

/** Formats distances in km using Indonesian dot grouping (`"7.920 km"`). */
fun formatIndonesianDistanceKm(distanceKm: Double): String {
    val rounded = distanceKm.roundToInt().coerceAtLeast(0)
    val formatter = DecimalFormat("#,##0", indonesianSymbols())
    return "${formatter.format(rounded)} km"
}

/** Computes an actionable turn prompt from [trueAzimuth] toward [qiblaBearing]. */
fun qiblaTurnGuidance(qiblaBearing: Float, trueAzimuth: Float): String {
    val delta = ((qiblaBearing - trueAzimuth + 540f) % 360f) - 180f
    val absDelta = abs(delta)
    return when {
        absDelta < 3f -> "Tepat menghadap Ka'bah"
        delta > 0f -> "Putar ${delta.roundToInt().coerceAtLeast(1)}° ke kanan"
        else -> "Putar ${absDelta.roundToInt().coerceAtLeast(1)}° ke kiri"
    }
}

/**
 * Accessible description for [QiblaDial]: never speaks misleading turn instructions when
 * compass sensors are unavailable, stale, or need figure-8 calibration.
 */
fun qiblaDialAccessibilityLabel(
    bearingLabel: String,
    guidanceLabel: String,
    sensorAvailable: Boolean,
    freshSample: Boolean,
    needsCalibration: Boolean
): String = when {
    !sensorAvailable -> "Kompas kiblat, arah Ka'bah $bearingLabel, sensor kompas tidak tersedia"
    needsCalibration -> "Kompas kiblat, arah Ka'bah $bearingLabel, kalibrasi kompas diperlukan"
    !freshSample -> "Kompas kiblat, arah Ka'bah $bearingLabel, menunggu pembacaan sensor"
    else -> "Kompas kiblat, arah Ka'bah $bearingLabel, $guidanceLabel"
}
