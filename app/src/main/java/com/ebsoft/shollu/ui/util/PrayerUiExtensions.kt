package com.ebsoft.shollu.ui.util

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Brightness3
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.ebsoft.shollu.R
import com.ebsoft.shollu.data.model.PrayerType

/**
 * UI extension helpers to map pure domain PrayerType to Android string resources,
 * localized strings, and Compose rounded icons.
 */

@get:StringRes
val PrayerType.stringResId: Int
    get() = when (this) {
        PrayerType.IMSAK -> R.string.prayer_imsak
        PrayerType.SUBUH -> R.string.prayer_subuh
        PrayerType.TERBIT -> R.string.prayer_terbit
        PrayerType.DHUHA -> R.string.prayer_dhuha
        PrayerType.DZUHUR -> R.string.prayer_dzuhur
        PrayerType.ASHAR -> R.string.prayer_ashar
        PrayerType.MAGHRIB -> R.string.prayer_maghrib
        PrayerType.ISYA -> R.string.prayer_isya
    }

fun PrayerType.getLocalizedName(context: Context): String {
    return context.getString(this.stringResId)
}

@Composable
fun PrayerType.getComposableName(): String {
    return stringResource(id = this.stringResId)
}

val PrayerType.icon: ImageVector
    get() = when (this) {
        PrayerType.IMSAK -> Icons.Rounded.Bedtime
        PrayerType.SUBUH -> Icons.Rounded.Brightness3
        PrayerType.TERBIT -> Icons.Rounded.WbTwilight
        PrayerType.DHUHA -> Icons.Rounded.WbSunny
        PrayerType.DZUHUR -> Icons.Rounded.LightMode
        PrayerType.ASHAR -> Icons.Rounded.Brightness6
        PrayerType.MAGHRIB -> Icons.Rounded.NightsStay
        PrayerType.ISYA -> Icons.Rounded.DarkMode
    }
