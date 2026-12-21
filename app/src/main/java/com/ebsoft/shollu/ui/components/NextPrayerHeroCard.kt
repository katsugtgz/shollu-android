package com.ebsoft.shollu.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ebsoft.shollu.data.model.PrayerTimes
import com.ebsoft.shollu.receiver.AlarmTime
import com.ebsoft.shollu.ui.screens.home.prayerWindowAnchors
import com.ebsoft.shollu.ui.theme.SholluLoadingIndicator
import com.ebsoft.shollu.ui.theme.SholluWavyLinearProgress
import com.ebsoft.shollu.ui.theme.sholluDisplaySmallEmphasized
import com.ebsoft.shollu.ui.theme.sholluHeadlineSmallEmphasized
import com.ebsoft.shollu.ui.theme.tabular

@Composable
fun NextPrayerHeroCard(
    schedule: Pair<PrayerTimes, PrayerTimes>?,
    timezoneHours: Double,
    cityName: String,
    hijriDateFormatted: String,
    clockState: State<Long>,
    onLocationClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Isolate minute-level header/target state from the 1 Hz clock so the outer card
    // (gradient, Rub el Hizb geometric Canvas, pills, prayer name/time) recomposes at
    // most once per minute instead of every second — only HeroCountdownFooter ticks at 1 Hz.
    val cityMinuteDateTime by remember(clockState, timezoneHours) {
        derivedStateOf {
            val dt = AlarmTime.cityWallClockNow(clockState.value, timezoneHours)
            java.time.LocalDateTime.of(dt.toLocalDate(), java.time.LocalTime.of(dt.hour, dt.minute))
        }
    }
    val cityDate = cityMinuteDateTime.toLocalDate()
    val datedSchedule = schedule?.takeIf { (today, tomorrow) ->
        today.date == cityDate && tomorrow.date == cityDate.plusDays(1)
    }
    val target = remember(datedSchedule, cityMinuteDateTime) {
        datedSchedule?.let { (today, tomorrow) ->
            today.getNextPrayerTarget(cityMinuteDateTime, tomorrow)
        }
    }
    val windowEpochBounds = remember(datedSchedule, cityMinuteDateTime, timezoneHours) {
        datedSchedule?.let { (today, tomorrow) ->
            prayerWindowAnchors(today, tomorrow, cityMinuteDateTime)?.let { (prevDt, nextDt) ->
                AlarmTime.epochMillisForCity(prevDt, timezoneHours) to
                    AlarmTime.epochMillisForCity(nextDt, timezoneHours)
            }
        }
    }

    val colorScheme = MaterialTheme.colorScheme
    val isDarkSurface = colorScheme.surface.luminance() < 0.5f
    val heroContentColor = if (isDarkSurface) colorScheme.onPrimaryContainer else colorScheme.onPrimary
    val heroPalette = remember(colorScheme, isDarkSurface) {
        if (isDarkSurface) {
            listOf(
                colorScheme.primaryContainer,
                lerp(colorScheme.primaryContainer, colorScheme.surfaceContainerLowest, 0.52f)
            )
        } else {
            listOf(
                colorScheme.primary,
                lerp(colorScheme.primary, Color.Black, 0.34f)
            )
        }
    }
    val heroBrush = remember(heroPalette) { Brush.verticalGradient(colors = heroPalette) }

    val targetIsTomorrow = target != null && target.third.toLocalDate() != cityDate
    val prayerName = target?.first?.displayName ?: "Memuat jadwal…"
    val prayerTimeText = target?.second?.format(PrayerTimes.HM_FORMATTER) ?: "--:--"
    val timezoneLabel = remember(timezoneHours) { AlarmTime.timezoneLabel(timezoneHours) }
    val heroShape = MaterialTheme.shapes.extraLarge
    val isCompactHeight = LocalConfiguration.current.screenHeightDp < 500
    val fontScale = LocalDensity.current.fontScale
    val cardPadV = if (isCompactHeight) 12.dp else 14.dp
    val cardPadH = if (isCompactHeight) 16.dp else 20.dp
    val pillPadH = if (isCompactHeight) 8.dp else 10.dp
    val pillGap = if (isCompactHeight) 6.dp else 8.dp
    val midGap = if (isCompactHeight) 10.dp else 16.dp
    val bottomGap = if (isCompactHeight) 10.dp else 16.dp

    Card(
        shape = heroShape,
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDarkSurface) 0.dp else 4.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(heroShape)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(brush = heroBrush)
                    // Subtle geometric Islamic star (Rub el Hizb) architectural motif tucked into top-right corner
                    val center = Offset(size.width * 0.92f, size.height * 0.16f)
                    val motifSize = size.minDimension * 0.48f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(heroContentColor.copy(alpha = 0.07f), Color.Transparent),
                            center = center,
                            radius = motifSize * 0.9f
                        ),
                        center = center,
                        radius = motifSize * 0.9f
                    )
                    val topLeft = Offset(center.x - motifSize / 2f, center.y - motifSize / 2f)
                    val stroke = Stroke(width = 1.25.dp.toPx())
                    rotate(degrees = 0f, pivot = center) {
                        drawRect(
                            color = heroContentColor.copy(alpha = 0.045f),
                            topLeft = topLeft,
                            size = Size(motifSize, motifSize),
                            style = stroke
                        )
                    }
                    rotate(degrees = 45f, pivot = center) {
                        drawRect(
                            color = heroContentColor.copy(alpha = 0.045f),
                            topLeft = topLeft,
                            size = Size(motifSize, motifSize),
                            style = stroke
                        )
                    }
                    drawCircle(
                        color = heroContentColor.copy(alpha = 0.04f),
                        radius = motifSize * 0.32f,
                        center = center,
                        style = stroke
                    )
                }
                .padding(start = cardPadH, end = cardPadH, top = cardPadV - 4.dp, bottom = cardPadV)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Top Bar: Interactive City Pill (48dp touch container) + Hijri Date Pill, responsive wrap without truncating city
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    CitySelectorHeroPill(
                        cityName = cityName,
                        heroContentColor = heroContentColor,
                        horizontalPad = pillPadH,
                        onClick = onLocationClick,
                        modifier = Modifier.padding(end = pillGap)
                    )

                    HijriDateHeroPill(
                        hijriDateFormatted = hijriDateFormatted,
                        heroContentColor = heroContentColor,
                        horizontalPad = pillPadH
                    )
                }

                Spacer(modifier = Modifier.height(midGap))

                // Focal Centerpiece: Eyebrow + Timezone above single-baseline Prayer Name & Time
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (targetIsTomorrow) "MENUJU WAKTU BESOK" else "MENUJU WAKTU",
                            color = heroContentColor.copy(alpha = 0.80f),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = timezoneLabel,
                            color = heroContentColor.copy(alpha = 0.82f),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    if (fontScale >= 1.5f) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = prayerName,
                                color = heroContentColor,
                                style = sholluDisplaySmallEmphasized(),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = prayerTimeText,
                                color = heroContentColor,
                                style = sholluDisplaySmallEmphasized().tabular(),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = prayerName,
                                color = heroContentColor,
                                style = sholluDisplaySmallEmphasized(),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .alignByBaseline()
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = prayerTimeText,
                                color = heroContentColor,
                                style = sholluDisplaySmallEmphasized().tabular(),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.alignByBaseline()
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(bottomGap))

                // Bottom: Frosted Countdown Capsule + M3 Expressive Wavy Window Progress
                // Leaf composable owns the 1 Hz clockState read so outer hero chrome stays idle.
                HeroCountdownFooter(
                    windowEpochBounds = windowEpochBounds,
                    targetDateTime = target?.third,
                    timezoneHours = timezoneHours,
                    clockState = clockState,
                    heroContentColor = heroContentColor
                )
            }
        }
    }
}

@Composable
private fun HeroCountdownFooter(
    windowEpochBounds: Pair<Long, Long>?,
    targetDateTime: java.time.LocalDateTime?,
    timezoneHours: Double,
    clockState: State<Long>,
    heroContentColor: Color
) {
    val deviceEpochMillis = clockState.value
    val targetEpochMillis = remember(targetDateTime, timezoneHours) {
        targetDateTime?.let { AlarmTime.epochMillisForCity(it, timezoneHours) }
    }
    val countdownText = if (targetEpochMillis != null) {
        val totalSeconds = ((targetEpochMillis - deviceEpochMillis) / 1000L).coerceAtLeast(0L)
        AlarmTime.formatCountdownHms(totalSeconds)
    } else {
        "--:--:--"
    }
    // O(1) zero-allocation progress calculation from precomputed prayer-window epoch bounds.
    val windowProgress = windowEpochBounds?.let { (prevEpoch, nextEpoch) ->
        val totalMillis = nextEpoch - prevEpoch
        if (totalMillis <= 0L) null
        else ((deviceEpochMillis - prevEpoch).toDouble() / totalMillis.toDouble()).toFloat().coerceIn(0f, 1f)
    }

    Surface(
        color = heroContentColor.copy(alpha = 0.12f),
        contentColor = heroContentColor,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (targetEpochMillis == null) {
                        SholluLoadingIndicator(
                            modifier = Modifier.size(22.dp),
                            color = heroContentColor
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (targetEpochMillis == null) "Memuat jadwal…" else "Sisa Waktu",
                        style = MaterialTheme.typography.labelLarge,
                        color = heroContentColor.copy(alpha = 0.90f)
                    )
                }

                if (targetEpochMillis != null) {
                    Text(
                        text = countdownText,
                        style = sholluHeadlineSmallEmphasized().tabular(),
                        color = heroContentColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (windowProgress != null) {
                Spacer(modifier = Modifier.height(10.dp))
                SholluWavyLinearProgress(
                    progress = { windowProgress },
                    color = heroContentColor,
                    trackColor = heroContentColor.copy(alpha = 0.50f),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun CitySelectorHeroPill(
    cityName: String,
    heroContentColor: Color,
    horizontalPad: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Surface(
            color = heroContentColor.copy(alpha = 0.14f),
            contentColor = heroContentColor,
            shape = CircleShape
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = horizontalPad, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = cityName,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Ganti lokasi",
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun HijriDateHeroPill(
    hijriDateFormatted: String,
    heroContentColor: Color,
    horizontalPad: androidx.compose.ui.unit.Dp
) {
    Surface(
        color = heroContentColor.copy(alpha = 0.14f),
        contentColor = heroContentColor,
        shape = CircleShape
    ) {
        Text(
            text = hijriDateFormatted,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = horizontalPad, vertical = 6.dp)
        )
    }
}
