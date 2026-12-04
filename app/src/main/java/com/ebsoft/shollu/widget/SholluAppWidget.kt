package com.ebsoft.shollu.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.ebsoft.shollu.data.model.PrayerTimes
import com.ebsoft.shollu.data.model.PrayerType
import com.ebsoft.shollu.data.repository.IPrayerRepository
import com.ebsoft.shollu.receiver.AlarmTime
import com.ebsoft.shollu.ui.MainActivity
import kotlinx.coroutines.flow.first
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** Glance resolves the system dark mode at render time between the day and night colors. */
private fun dayNight(day: Color, night: Color) = androidx.glance.color.ColorProvider(day, night)

/**
 * Highlights one of today's displayed mini-rows only when the next prayer target falls on
 * today (never highlighting today's slot when the target has rolled over to tomorrow).
 */
internal fun isWidgetPrayerHighlighted(
    rowType: PrayerType,
    nextPrayerType: PrayerType,
    nextPrayerIsTomorrow: Boolean
): Boolean = !nextPrayerIsTomorrow && nextPrayerType == rowType

class SholluAppWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val preferences = com.ebsoft.shollu.SholluApplication.preferencesOf(context)
        val prayerRepository: IPrayerRepository =
            com.ebsoft.shollu.SholluApplication.prayerRepositoryOf(context)

        val city = preferences.selectedCity.first()
        val method = preferences.calculationMethod.first()
        val juristic = preferences.asrJuristic.first()
        val ihtiyat = preferences.ihtiyatMinutes.first()
        val offsets = preferences.customOffsets.first()
        val themeMode = preferences.themeMode.first()
        val palette = widgetDayNightPalette(themeMode)

        val now = AlarmTime.cityWallClockNow(timezoneHours = city.timezone)
        val today = now.toLocalDate()
        val prayerTimes = prayerRepository.calculateForDate(today, city, method, juristic, ihtiyat, offsets)
        val tomorrowTimes = prayerRepository.calculateForDate(today.plusDays(1), city, method, juristic, ihtiyat, offsets)
        val (nextType, nextTime, nextTarget) = prayerTimes.getNextPrayerTarget(now, tomorrowTimes)
        val nextIsTomorrow = nextTarget.toLocalDate() != today

        provideContent {
            WidgetContent(
                palette = palette,
                cityName = city.name,
                nextPrayerType = nextType,
                nextPrayerTime = nextTime,
                nextPrayerIsTomorrow = nextIsTomorrow,
                prayerTimes = prayerTimes
            )
        }
    }

    @Composable
    private fun WidgetContent(
        palette: WidgetDayNightPalette,
        cityName: String,
        nextPrayerType: PrayerType,
        nextPrayerTime: LocalTime,
        nextPrayerIsTomorrow: Boolean,
        prayerTimes: PrayerTimes
    ) {
        val prayerName = nextPrayerType.displayName

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(dayNight(palette.light.background, palette.night.background))
                .cornerRadius(24.dp)
                .padding(14.dp)
                .clickable(actionStartActivity<MainActivity>())
        ) {
            Column(modifier = GlanceModifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SHOLLU",
                        style = TextStyle(
                            color = dayNight(palette.light.accent, palette.night.accent),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Text(
                        text = "• $cityName",
                        maxLines = 1,
                        style = TextStyle(
                            color = dayNight(palette.light.onBackground, palette.night.onBackground),
                            fontSize = 11.sp
                        )
                    )
                }

                Spacer(modifier = GlanceModifier.height(8.dp))

                // Center Next Prayer Big Text
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = if (nextPrayerIsTomorrow) "Menuju $prayerName (Besok)" else "Menuju $prayerName",
                            style = TextStyle(
                                color = dayNight(palette.light.secondaryText, palette.night.secondaryText),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                    Text(
                        text = nextPrayerTime.format(DateTimeFormatter.ofPattern("HH:mm")),
                        style = TextStyle(
                            color = dayNight(palette.light.accent, palette.night.accent),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                Spacer(modifier = GlanceModifier.height(10.dp))

                // Prayer Schedule Row
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PrayerMiniItem(palette, "Sub", prayerTimes.displayTime(PrayerType.SUBUH), isWidgetPrayerHighlighted(PrayerType.SUBUH, nextPrayerType, nextPrayerIsTomorrow))
                    Spacer(modifier = GlanceModifier.width(10.dp))
                    PrayerMiniItem(palette, "Dzu", prayerTimes.displayTime(PrayerType.DZUHUR), isWidgetPrayerHighlighted(PrayerType.DZUHUR, nextPrayerType, nextPrayerIsTomorrow))
                    Spacer(modifier = GlanceModifier.width(10.dp))
                    PrayerMiniItem(palette, "Ash", prayerTimes.displayTime(PrayerType.ASHAR), isWidgetPrayerHighlighted(PrayerType.ASHAR, nextPrayerType, nextPrayerIsTomorrow))
                    Spacer(modifier = GlanceModifier.width(10.dp))
                    PrayerMiniItem(palette, "Mag", prayerTimes.displayTime(PrayerType.MAGHRIB), isWidgetPrayerHighlighted(PrayerType.MAGHRIB, nextPrayerType, nextPrayerIsTomorrow))
                    Spacer(modifier = GlanceModifier.width(10.dp))
                    PrayerMiniItem(palette, "Isy", prayerTimes.displayTime(PrayerType.ISYA), isWidgetPrayerHighlighted(PrayerType.ISYA, nextPrayerType, nextPrayerIsTomorrow))
                }
            }
        }
    }

    @Composable
    private fun PrayerMiniItem(
        palette: WidgetDayNightPalette,
        label: String,
        time: String,
        isHighlighted: Boolean
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                style = TextStyle(
                    color = if (isHighlighted) {
                        dayNight(palette.light.accent, palette.night.accent)
                    } else {
                        dayNight(palette.light.mutedText, palette.night.mutedText)
                    },
                    fontSize = 10.sp,
                    fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Normal
                )
            )
            Text(
                text = time,
                style = TextStyle(
                    color = if (isHighlighted) {
                        dayNight(palette.light.accent, palette.night.accent)
                    } else {
                        dayNight(palette.light.onBackground, palette.night.onBackground)
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

class SholluAppWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SholluAppWidget()
}

suspend fun updateSholluWidgets(context: Context) {
    try {
        SholluAppWidget().updateAll(context)
    } catch (t: Throwable) {
        t.printStackTrace()
    }
}
