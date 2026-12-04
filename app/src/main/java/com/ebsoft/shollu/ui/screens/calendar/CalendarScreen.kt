package com.ebsoft.shollu.ui.screens.calendar

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ebsoft.shollu.data.model.AsrJuristic
import com.ebsoft.shollu.data.model.CalculationMethod
import com.ebsoft.shollu.data.model.City
import com.ebsoft.shollu.data.model.HijriDate
import com.ebsoft.shollu.data.model.PrayerTimes
import com.ebsoft.shollu.data.model.PrayerType
import com.ebsoft.shollu.data.repository.IPrayerRepository
import com.ebsoft.shollu.engine.HijriCalendarHelper
import com.ebsoft.shollu.receiver.AlarmTime
import com.ebsoft.shollu.ui.theme.ConnectedExclusiveToggleRow
import com.ebsoft.shollu.ui.theme.SholluSectionHeader
import com.ebsoft.shollu.ui.theme.segmentedCardShape
import com.ebsoft.shollu.ui.theme.sholluHeadlineSmallEmphasized
import com.ebsoft.shollu.ui.theme.sholluTitleLargeEmphasized
import com.ebsoft.shollu.ui.theme.tabular
import com.ebsoft.shollu.ui.util.rememberAppLocale
import com.ebsoft.shollu.ui.util.rememberTickMillis
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CalendarScreen(
    prayerRepository: IPrayerRepository,
    selectedCity: City,
    calculationMethod: CalculationMethod,
    asrJuristic: AsrJuristic,
    ihtiyatMinutes: Int,
    customOffsets: Map<String, Int>,
    hijriAdjustment: Int,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appLocale = rememberAppLocale()
    val modeSelector = remember { CalendarModeSelector() }
    val dayTick = rememberTickMillis(intervalMillis = 60_000L)
    val cityToday = remember(dayTick, selectedCity.timezone) {
        AlarmTime.cityWallClockNow(timezoneHours = selectedCity.timezone).toLocalDate()
    }

    var currentYearMonth by remember { mutableStateOf(YearMonth.from(cityToday)) }
    var browsedAway by remember { mutableStateOf(false) }
    LaunchedEffect(YearMonth.from(cityToday)) {
        if (!browsedAway) currentYearMonth = YearMonth.from(cityToday)
    }

    val monthlySchedule = remember(
        currentYearMonth,
        selectedCity,
        calculationMethod,
        asrJuristic,
        ihtiyatMinutes,
        customOffsets
    ) {
        prayerRepository.getMonthlySchedule(
            yearMonth = currentYearMonth,
            city = selectedCity,
            method = calculationMethod,
            juristic = asrJuristic,
            ihtiyat = ihtiyatMinutes,
            offsets = customOffsets
        )
    }

    val todaySchedule = remember(
        cityToday,
        selectedCity,
        calculationMethod,
        asrJuristic,
        ihtiyatMinutes,
        customOffsets
    ) {
        prayerRepository.calculateForDate(
            date = cityToday,
            city = selectedCity,
            method = calculationMethod,
            juristic = asrJuristic,
            ihtiyat = ihtiyatMinutes,
            offsets = customOffsets
        )
    }

    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val configuration = LocalConfiguration.current
    val isCompactLandscape = configuration.screenWidthDp >= 600 && configuration.screenHeightDp < 500
    val layoutDirection = LocalLayoutDirection.current
    val startInset = contentPadding.calculateStartPadding(layoutDirection)
    val endInset = contentPadding.calculateEndPadding(layoutDirection)
    val topInset = contentPadding.calculateTopPadding()
    val bottomInset = contentPadding.calculateBottomPadding()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = startInset, top = topInset + 12.dp, end = endInset)
    ) {
        val headerFontScale = LocalDensity.current.fontScale
        val calendarModes = remember { CalendarMode.entries.toList() }

        if (isCompactLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Kalender & Jadwal",
                    style = sholluTitleLargeEmphasized(),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )

                ConnectedExclusiveToggleRow(
                    items = calendarModes,
                    selected = modeSelector.selected,
                    onSelect = modeSelector::select,
                    label = { it.label },
                    modifier = Modifier.weight(1f)
                )

                if (modeSelector.selected == CalendarMode.MONTHLY) {
                    FilledTonalButton(
                        onClick = {
                            exportSchedule(context, selectedCity, currentYearMonth, monthlySchedule, appLocale)
                        },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Bagikan",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        } else {
            // Screen Header (fixed minHeight prevents tab-bar jump when Bagikan hides on other tabs)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kalender & Jadwal",
                        style = sholluHeadlineSmallEmphasized(),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Jadwal sholat, konversi & hari besar",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (headerFontScale <= 1.2f) 1 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (modeSelector.selected == CalendarMode.MONTHLY) {
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = {
                            exportSchedule(context, selectedCity, currentYearMonth, monthlySchedule, appLocale)
                        },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Bagikan",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            ConnectedExclusiveToggleRow(
                items = calendarModes,
                selected = modeSelector.selected,
                onSelect = modeSelector::select,
                label = { it.label },
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))
        }

        AnimatedContent(
            targetState = modeSelector.selected,
            transitionSpec = {
                fadeIn(animationSpec = effectsSpec) togetherWith fadeOut(animationSpec = effectsSpec)
            },
            label = "calendarModeTransition",
            modifier = Modifier.weight(1f)
        ) { mode ->
            when (mode) {
                CalendarMode.MONTHLY -> MonthlyScheduleView(
                    yearMonth = currentYearMonth,
                    schedule = monthlySchedule,
                    todaySchedule = todaySchedule,
                    city = selectedCity,
                    locale = appLocale,
                    today = cityToday,
                    hijriAdjustment = hijriAdjustment,
                    bottomInset = bottomInset,
                    showTodayReset = browsedAway && currentYearMonth != YearMonth.from(cityToday),
                    onPreviousMonth = {
                        browsedAway = true
                        currentYearMonth = currentYearMonth.minusMonths(1)
                    },
                    onNextMonth = {
                        browsedAway = true
                        currentYearMonth = currentYearMonth.plusMonths(1)
                    },
                    onResetToday = {
                        browsedAway = false
                        currentYearMonth = YearMonth.from(cityToday)
                    },
                    onOpenEventsTab = { modeSelector.select(CalendarMode.EVENTS) }
                )
                CalendarMode.CONVERTER -> DateConverterView(
                    cityToday = cityToday,
                    hijriAdjustment = hijriAdjustment,
                    locale = appLocale,
                    bottomInset = bottomInset,
                    onOpenEventsTab = { modeSelector.select(CalendarMode.EVENTS) }
                )
                CalendarMode.EVENTS -> IslamicEventsView(
                    today = cityToday,
                    hijriAdjustment = hijriAdjustment,
                    locale = appLocale,
                    bottomInset = bottomInset
                )
            }
        }
    }
}

@Composable
private fun MonthlyScheduleView(
    yearMonth: YearMonth,
    schedule: List<PrayerTimes>,
    todaySchedule: PrayerTimes,
    city: City,
    locale: Locale,
    today: LocalDate,
    hijriAdjustment: Int,
    bottomInset: Dp,
    showTodayReset: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onResetToday: () -> Unit,
    onOpenEventsTab: () -> Unit
) {
    val monthTitle = remember(yearMonth, locale) {
        yearMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))
    }
    val timezoneLabel = remember(city.timezone) { AlarmTime.timezoneLabel(city.timezone) }
    val isWideLayout = LocalConfiguration.current.screenWidthDp >= 600
    val listState = rememberLazyListState()
    val isCurrentMonth = YearMonth.from(today) == yearMonth

    LaunchedEffect(yearMonth, today, schedule.size) {
        if (schedule.isEmpty()) return@LaunchedEffect
        if (isCurrentMonth) {
            val todayIdx = (today.dayOfMonth - 1).coerceIn(0, schedule.lastIndex)
            listState.scrollToItem(todayIdx)
        } else {
            listState.scrollToItem(0)
        }
    }

    val monthControls: @Composable () -> Unit = {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = if (isWideLayout) 6.dp else 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(
                        onClick = onPreviousMonth,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Bulan Lalu")
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                    ) {
                        Text(
                            text = monthTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${city.name} · $timezoneLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    FilledTonalIconButton(
                        onClick = onNextMonth,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Bulan Depan")
                    }
                }

                if (showTodayReset) {
                    Spacer(modifier = Modifier.height(6.dp))
                    FilledTonalButton(
                        onClick = onResetToday,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Today,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kembali ke Bulan Ini", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    val scheduleTableCard: @Composable (Modifier) -> Unit = { cardModifier ->
        val fontScale = LocalDensity.current.fontScale
        val useHorizontalScroll = fontScale > 1.15f
        val colScale = fontScale.coerceAtLeast(1f)
        val dayColWidth = (48f * colScale).dp
        val timeColWidth = (74f * colScale).dp
        val maghribColWidth = (80f * colScale).dp
        val colMod: RowScope.(Float, Dp) -> Modifier = { weight, scaledWidth ->
            if (useHorizontalScroll) Modifier.width(scaledWidth) else Modifier.weight(weight)
        }
        val tableScrollState = rememberScrollState()
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(24.dp),
            modifier = cardModifier
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .let { if (useHorizontalScroll) it.horizontalScroll(tableScrollState) else it }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(vertical = 11.dp, horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ScheduleHeaderCell("Tgl", colMod(0.68f, dayColWidth))
                    ScheduleHeaderCell("Subuh", colMod(1f, timeColWidth))
                    ScheduleHeaderCell("Dzuhur", colMod(1f, timeColWidth))
                    ScheduleHeaderCell("Ashar", colMod(1f, timeColWidth))
                    ScheduleHeaderCell("Maghrib", colMod(1f, maghribColWidth))
                    ScheduleHeaderCell("Isya", colMod(1f, timeColWidth))
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    itemsIndexed(schedule, key = { _, item -> item.date.toEpochDay() }) { index, item ->
                        val isToday = item.date == today
                        val rowBg = when {
                            isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            index % 2 == 1 -> MaterialTheme.colorScheme.surfaceContainer
                            else -> Color.Transparent
                        }
                        val textColor = if (isToday) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(rowBg)
                                .padding(vertical = 9.dp, horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = colMod(0.68f, dayColWidth)
                            ) {
                                if (isToday) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 28.dp, minHeight = 28.dp)
                                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "${item.date.dayOfMonth}",
                                            style = MaterialTheme.typography.labelMedium.tabular(),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "${item.date.dayOfMonth}",
                                        style = MaterialTheme.typography.labelMedium.tabular(),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            ScheduleTimeCell(item.displayTime(PrayerType.SUBUH), isToday, textColor, colMod(1f, timeColWidth))
                            ScheduleTimeCell(item.displayTime(PrayerType.DZUHUR), isToday, textColor, colMod(1f, timeColWidth))
                            ScheduleTimeCell(item.displayTime(PrayerType.ASHAR), isToday, textColor, colMod(1f, timeColWidth))
                            ScheduleTimeCell(item.displayTime(PrayerType.MAGHRIB), isToday, textColor, colMod(1f, maghribColWidth))
                            ScheduleTimeCell(item.displayTime(PrayerType.ISYA), isToday, textColor, colMod(1f, timeColWidth))
                        }
                    }
                }
            }
        }
    }

    if (isWideLayout) {
        val todayHijri = remember(today, hijriAdjustment) {
            HijriCalendarHelper.gregorianToHijri(today, hijriAdjustment)
        }
        val nearestEvent = remember(today, hijriAdjustment) {
            upcomingIslamicEvents(today = today, hijriAdjustment = hijriAdjustment).firstOrNull()
        }
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.39f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = bottomInset + 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                monthControls()
                LandscapeMonthlySummaryCards(
                    todayHijri = todayHijri,
                    todaySchedule = todaySchedule,
                    nearestEvent = nearestEvent,
                    onOpenEventsTab = onOpenEventsTab
                )
            }
            scheduleTableCard(
                Modifier
                    .weight(0.61f)
                    .fillMaxHeight()
                    .padding(bottom = bottomInset + 12.dp)
            )
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(bottom = bottomInset + 12.dp)
        ) {
            monthControls()
            Spacer(modifier = Modifier.height(10.dp))
            scheduleTableCard(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}

@Composable
private fun LandscapeMonthlySummaryCards(
    todayHijri: HijriDate,
    todaySchedule: PrayerTimes?,
    nearestEvent: UpcomingIslamicEvent?,
    onOpenEventsTab: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "HARI INI",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = todayHijri.formatDisplay(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (todaySchedule != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "Imsak" to todaySchedule.displayTime(PrayerType.IMSAK),
                        "Terbit" to todaySchedule.displayTime(PrayerType.TERBIT),
                        "Maghrib" to todaySchedule.displayTime(PrayerType.MAGHRIB)
                    ).forEach { (label, value) ->
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = value,
                                style = MaterialTheme.typography.labelLarge.tabular(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }

    if (nearestEvent != null) {
        Surface(
            onClick = onOpenEventsTab,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "HARI BESAR TERDEKAT",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = cleanIslamicEventTitle(nearestEvent.event.name),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${nearestEvent.event.hijriDay} ${HijriCalendarHelper.monthName(nearestEvent.event.hijriMonth)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Text(
                            text = countdownDaysLabel(nearestEvent.daysUntil),
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleHeaderCell(label: String, modifier: Modifier = Modifier) {
    Text(
        text = label,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
private fun ScheduleTimeCell(
    time: String,
    isToday: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    Text(
        text = time,
        color = color,
        style = MaterialTheme.typography.labelMedium.tabular(),
        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DateConverterView(
    cityToday: LocalDate,
    hijriAdjustment: Int,
    locale: Locale,
    bottomInset: Dp,
    onOpenEventsTab: () -> Unit
) {
    var gregDate by remember { mutableStateOf(clampConverterGregorianDate(cityToday)) }
    var hijriToGregorian by remember { mutableStateOf(false) }
    var selectedHijri by remember {
        mutableStateOf(HijriCalendarHelper.gregorianToHijri(cityToday, hijriAdjustment))
    }
    var followToday by remember { mutableStateOf(true) }
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(cityToday, hijriAdjustment) {
        if (followToday) {
            gregDate = clampConverterGregorianDate(cityToday)
            selectedHijri = HijriCalendarHelper.gregorianToHijri(cityToday, hijriAdjustment)
        }
    }

    val activeHijri = remember(gregDate, selectedHijri, hijriToGregorian, hijriAdjustment) {
        if (hijriToGregorian) selectedHijri
        else HijriCalendarHelper.gregorianToHijri(gregDate, hijriAdjustment)
    }
    val activeGregorian = remember(gregDate, selectedHijri, hijriToGregorian, hijriAdjustment) {
        if (hijriToGregorian) {
            HijriCalendarHelper.hijriToGregorian(
                hDay = selectedHijri.day,
                hMonth = selectedHijri.month,
                hYear = selectedHijri.year,
                dayAdjustment = hijriAdjustment
            )
        } else {
            gregDate
        }
    }
    val isAyyamulBidh = remember(activeHijri) { HijriCalendarHelper.isAyyamulBidh(activeHijri) }
    val monthEvents = remember(activeHijri.year, activeHijri.month, cityToday, hijriAdjustment) {
        val inMonth = islamicEventsForHijriMonth(
            hijriYear = activeHijri.year,
            hijriMonth = activeHijri.month,
            today = cityToday,
            hijriAdjustment = hijriAdjustment
        )
        if (inMonth.isNotEmpty()) {
            inMonth to true
        } else {
            upcomingIslamicEvents(cityToday, hijriAdjustment).take(2) to false
        }
    }

    val gregDayOfWeek = remember(activeGregorian, locale) {
        activeGregorian.format(DateTimeFormatter.ofPattern("EEEE", locale))
    }
    val gregFormatted = remember(activeGregorian, locale) {
        activeGregorian.format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale))
    }
    val monthLengthDays = remember(activeHijri.year, activeHijri.month) {
        HijriCalendarHelper.getDaysInHijriMonth(activeHijri.year, activeHijri.month)
    }
    val isLeapYear = remember(activeHijri.year) {
        HijriCalendarHelper.isHijriLeapYear(activeHijri.year)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = bottomInset + 24.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Input Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (hijriToGregorian) "TANGGAL HIJRIYAH" else "TANGGAL MASEHI",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (activeGregorian != cityToday) {
                        TextButton(
                            onClick = {
                                followToday = true
                                gregDate = clampConverterGregorianDate(cityToday)
                                selectedHijri = HijriCalendarHelper.gregorianToHijri(cityToday, hijriAdjustment)
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Today,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Hari Ini", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .let { if (!hijriToGregorian) it.clickable { showDatePicker = true } else it }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (hijriToGregorian) "${activeHijri.monthName} · $monthLengthDays hari" else gregDayOfWeek,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (hijriToGregorian) activeHijri.formatDisplay() else gregFormatted,
                                style = MaterialTheme.typography.titleLarge.tabular(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (!hijriToGregorian) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = "Pilih tanggal",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (!hijriToGregorian) {
                    val canStepPrev = canStepConverterGregorianDays(gregDate, -1L)
                    val canStepNext = canStepConverterGregorianDays(gregDate, +1L)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                followToday = false
                                gregDate = stepConverterGregorianDays(gregDate, -1L)
                            },
                            enabled = canStepPrev,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Sebelumnya",
                                style = MaterialTheme.typography.labelLarge,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                softWrap = true
                            )
                        }

                        FilledTonalButton(
                            onClick = {
                                followToday = false
                                gregDate = stepConverterGregorianDays(gregDate, +1L)
                            },
                            enabled = canStepNext,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = "Berikutnya",
                                style = MaterialTheme.typography.labelLarge,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                softWrap = true
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    followToday = false
                                    selectedHijri = stepHijriDays(selectedHijri, -1)
                                },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("-1 Hari", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                            FilledTonalButton(
                                onClick = {
                                    followToday = false
                                    selectedHijri = stepHijriDays(selectedHijri, +1)
                                },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Text("+1 Hari", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }

                        val compactSteppers = LocalDensity.current.fontScale >= 1.25f
                        val coarseButtons: List<Pair<String, () -> Unit>> = listOf(
                            "-1 Thn" to { followToday = false; selectedHijri = stepHijriYears(selectedHijri, -1) },
                            "-1 Bln" to { followToday = false; selectedHijri = stepHijriMonths(selectedHijri, -1) },
                            "+1 Bln" to { followToday = false; selectedHijri = stepHijriMonths(selectedHijri, +1) },
                            "+1 Thn" to { followToday = false; selectedHijri = stepHijriYears(selectedHijri, +1) }
                        )
                        val rows = if (compactSteppers) coarseButtons.chunked(2) else listOf(coarseButtons)
                        rows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowItems.forEach { (stepLabel, onStep) ->
                                    FilledTonalButton(
                                        onClick = onStep,
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Text(
                                            text = stepLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Interactive Conversion Direction Switch
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            FilledTonalButton(
                onClick = {
                    followToday = false
                    if (!hijriToGregorian) {
                        selectedHijri = HijriCalendarHelper.gregorianToHijri(gregDate, hijriAdjustment)
                    } else {
                        gregDate = clampConverterGregorianDate(
                            HijriCalendarHelper.hijriToGregorian(
                                hDay = selectedHijri.day,
                                hMonth = selectedHijri.month,
                                hYear = selectedHijri.year,
                                dayAdjustment = hijriAdjustment
                            )
                        )
                    }
                    hijriToGregorian = !hijriToGregorian
                },
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapVert,
                    contentDescription = "Tukar arah konversi",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (hijriToGregorian) "Tukar: Hijriyah → Masehi" else "Tukar: Masehi → Hijriyah",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    softWrap = true
                )
            }
        }

        // Conversion Result Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = if (hijriToGregorian) "HASIL KONVERSI MASEHI" else "PENANGGALAN HIJRIYAH",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (hijriToGregorian) "$gregDayOfWeek, $gregFormatted" else activeHijri.formatDisplay(),
                    style = sholluHeadlineSmallEmphasized().tabular(),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = buildString {
                        append("Tahun ${if (isLeapYear) "Kabisat" else "Basithah"} · ${activeHijri.monthName} ($monthLengthDays hari)")
                        if (hijriAdjustment != 0) {
                            append(" · koreksi ${if (hijriAdjustment > 0) "+$hijriAdjustment" else "$hijriAdjustment"} hr")
                        }
                    },
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                )

                if (isAyyamulBidh) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    ) {
                        Text(
                            text = "Momen Puasa Sunnah Ayyamul Bidh",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        val (displayEvents, hasMonthEvents) = monthEvents
        val compactEvents = displayEvents.take(2)
        if (compactEvents.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SholluSectionHeader(
                    title = if (hasMonthEvents) {
                        "Momen Penting di Bulan ${activeHijri.monthName}"
                    } else {
                        "Hari Besar Islam Terdekat"
                    }
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    compactEvents.forEachIndexed { index, item ->
                        IslamicEventRow(
                            item = item,
                            locale = locale,
                            shape = segmentedCardShape(index, compactEvents.size),
                            highlightNearest = false
                        )
                    }
                }
                TextButton(
                    onClick = onOpenEventsTab,
                    modifier = Modifier
                        .align(Alignment.End)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Lihat semua hari besar →")
                }
            }
        }
    }

    if (showDatePicker) {
        val boundedGregDate = clampConverterGregorianDate(gregDate)
        val initialMillis = boundedGregDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
            yearRange = CONVERTER_YEAR_RANGE
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                Button(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        followToday = false
                        gregDate = clampConverterGregorianDate(
                            Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        )
                    }
                    showDatePicker = false
                }) {
                    Text("Pilih")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Batal")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun IslamicEventsView(
    today: LocalDate,
    hijriAdjustment: Int,
    locale: Locale,
    bottomInset: Dp
) {
    val events = remember(today, hijriAdjustment) {
        upcomingIslamicEvents(today = today, hijriAdjustment = hijriAdjustment)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomInset + 24.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        item {
            SholluSectionHeader(
                title = "Hari Besar & Puasa Sunnah",
                trailing = "${events.size} momen",
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        itemsIndexed(events, key = { _, item -> item.event.name }) { index, item ->
            IslamicEventRow(
                item = item,
                locale = locale,
                shape = segmentedCardShape(index, events.size)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IslamicEventRow(
    item: UpcomingIslamicEvent,
    locale: Locale,
    shape: RoundedCornerShape,
    highlightNearest: Boolean = true
) {
    val event = item.event
    val colorScheme = MaterialTheme.colorScheme
    val isNearest = highlightNearest && item.isNearestUpcoming
    val cardBg = if (isNearest) colorScheme.primaryContainer else colorScheme.surfaceContainerLow
    val titleColor = if (isNearest) colorScheme.onPrimaryContainer else colorScheme.onSurface
    val bodyColor = if (isNearest) colorScheme.onPrimaryContainer.copy(alpha = 0.86f) else colorScheme.onSurfaceVariant

    val badgeBg = when {
        isNearest -> colorScheme.primary
        event.isFastingDay -> colorScheme.tertiaryContainer
        else -> colorScheme.secondaryContainer
    }
    val badgeFg = when {
        isNearest -> colorScheme.onPrimary
        event.isFastingDay -> colorScheme.onTertiaryContainer
        else -> colorScheme.onSecondaryContainer
    }
    val estGregorian = remember(item.nextGregorianDate, locale) {
        "~${item.nextGregorianDate.format(DateTimeFormatter.ofPattern("d MMM yyyy", locale))}"
    }

    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = cardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .background(badgeBg, RoundedCornerShape(14.dp))
            ) {
                Icon(
                    imageVector = if (event.isFastingDay) Icons.Rounded.NightsStay else Icons.Rounded.Event,
                    contentDescription = null,
                    tint = badgeFg,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.cleanTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = titleColor
                    )
                    if (isNearest) {
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.primary,
                            contentColor = colorScheme.onPrimary
                        ) {
                            Text(
                                text = "Terdekat",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = event.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = bodyColor
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    EventMetaChip(
                        text = item.hijriDateLabel,
                        containerColor = if (isNearest) colorScheme.surface.copy(alpha = 0.85f) else colorScheme.surfaceContainerHigh,
                        contentColor = colorScheme.onSurface,
                        tabularDigits = true
                    )
                    EventMetaChip(
                        text = estGregorian,
                        containerColor = if (isNearest) colorScheme.surface.copy(alpha = 0.72f) else colorScheme.surfaceContainer,
                        contentColor = colorScheme.onSurfaceVariant,
                        tabularDigits = true
                    )
                    EventMetaChip(
                        text = countdownDaysLabel(item.daysUntil),
                        containerColor = if (event.isFastingDay && !isNearest) colorScheme.tertiaryContainer else badgeBg.copy(alpha = if (isNearest) 1f else 0.75f),
                        contentColor = if (event.isFastingDay && !isNearest) colorScheme.onTertiaryContainer else badgeFg,
                        tabularDigits = true
                    )
                }
            }
        }
    }
}

@Composable
private fun EventMetaChip(
    text: String,
    containerColor: Color,
    contentColor: Color,
    tabularDigits: Boolean = false
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor
    ) {
        Text(
            text = text,
            style = if (tabularDigits) MaterialTheme.typography.labelSmall.tabular() else MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

private fun exportSchedule(
    context: Context,
    city: City,
    yearMonth: YearMonth,
    schedule: List<PrayerTimes>,
    locale: Locale = Locale.getDefault()
) {
    val monthName = yearMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))
    val tableLines = schedule.map { item ->
        listOf(
            item.date.dayOfMonth.toString(),
            item.displayTime(PrayerType.IMSAK),
            item.displayTime(PrayerType.SUBUH),
            item.displayTime(PrayerType.TERBIT),
            item.displayTime(PrayerType.DHUHA),
            item.displayTime(PrayerType.DZUHUR),
            item.displayTime(PrayerType.ASHAR),
            item.displayTime(PrayerType.MAGHRIB),
            item.displayTime(PrayerType.ISYA)
        )
    }
    val payload = ScheduleShare.build(city.name, monthName, tableLines)
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = payload.mimeType
        putExtra(Intent.EXTRA_SUBJECT, payload.subject)
        putExtra(Intent.EXTRA_TEXT, payload.plain)
        putExtra(Intent.EXTRA_HTML_TEXT, payload.html)
    }
    context.startActivity(Intent.createChooser(sendIntent, "Ekspor Jadwal Sholat"))
}
