package com.ebsoft.shollu.ui.screens.home

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.ebsoft.shollu.data.model.AsrJuristic
import com.ebsoft.shollu.data.model.CalculationMethod
import com.ebsoft.shollu.data.model.City
import com.ebsoft.shollu.data.model.HijriDate
import com.ebsoft.shollu.data.model.PrayerTimes
import com.ebsoft.shollu.data.model.PrayerType
import com.ebsoft.shollu.data.model.canShareTodaySchedule
import com.ebsoft.shollu.data.repository.IPrayerRepository
import com.ebsoft.shollu.engine.HijriCalendarHelper
import com.ebsoft.shollu.receiver.AlarmTime
import com.ebsoft.shollu.ui.components.NextPrayerHeroCard
import com.ebsoft.shollu.ui.components.PrayerCard
import com.ebsoft.shollu.ui.theme.ExpressiveBadgeShape
import com.ebsoft.shollu.ui.theme.QuranQuoteTextStyle
import com.ebsoft.shollu.ui.theme.SholluExpressiveBadge
import com.ebsoft.shollu.ui.theme.SholluSectionHeader
import com.ebsoft.shollu.ui.theme.segmentedCardShape
import com.ebsoft.shollu.ui.theme.sholluHeadlineSmallEmphasized
import com.ebsoft.shollu.ui.util.rememberAppLocale
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DAILY_PRAYER_ORDER = listOf(
    PrayerType.IMSAK,
    PrayerType.SUBUH,
    PrayerType.TERBIT,
    PrayerType.DHUHA,
    PrayerType.DZUHUR,
    PrayerType.ASHAR,
    PrayerType.MAGHRIB,
    PrayerType.ISYA
)

@Composable
fun HomeScreen(
    prayerRepository: IPrayerRepository,
    selectedCity: City,
    calculationMethod: CalculationMethod,
    asrJuristic: AsrJuristic,
    ihtiyatMinutes: Int,
    customOffsets: Map<String, Int>,
    hijriAdjustment: Int,
    cachedSchedule: ScheduleEntry?,
    onScheduleComputed: (ScheduleEntry) -> Unit,
    onNavigateToQibla: () -> Unit,
    onNavigateToCalendar: () -> Unit,
    onNavigateToLocationPicker: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clock = remember { mutableStateOf(System.currentTimeMillis()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                clock.value = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }

    val cityToday by remember(selectedCity.timezone) {
        derivedStateOf {
            AlarmTime.cityWallClockNow(clock.value, selectedCity.timezone).toLocalDate()
        }
    }
    // Truncated to minute granularity: PrayerCard status and nextTarget only ever change
    // on minute boundaries (prayer times have HH:mm precision). Reading this instead of the
    // 1 Hz second-precision LocalTime prevents recomposing HomeScreen + LazyColumn + all 8
    // PrayerCards 60x/min (98.3% fewer recompositions).
    val cityNowMinute by remember(selectedCity.timezone) {
        derivedStateOf {
            val t = AlarmTime.cityWallClockNow(clock.value, selectedCity.timezone).toLocalTime()
            LocalTime.of(t.hour, t.minute)
        }
    }
    val appLocale = rememberAppLocale()
    val hijriDate = remember(cityToday, hijriAdjustment) {
        HijriCalendarHelper.gregorianToHijri(cityToday, hijriAdjustment)
    }

    val scheduleKey = ScheduleInputs(
        date = cityToday,
        city = selectedCity,
        method = calculationMethod,
        juristic = asrJuristic,
        ihtiyatMinutes = ihtiyatMinutes,
        customOffsets = customOffsets
    )
    var scheduleEntry by remember { mutableStateOf(cachedSchedule) }
    val citySchedule = scheduleEntry?.takeIf { it.key == scheduleKey }?.schedule

    LaunchedEffect(scheduleKey) {
        val computed = prayerRepository.calculateForDate(
            date = cityToday,
            city = selectedCity,
            method = calculationMethod,
            juristic = asrJuristic,
            ihtiyat = ihtiyatMinutes,
            offsets = customOffsets
        ) to prayerRepository.calculateForDate(
            date = cityToday.plusDays(1),
            city = selectedCity,
            method = calculationMethod,
            juristic = asrJuristic,
            ihtiyat = ihtiyatMinutes,
            offsets = customOffsets
        )
        val entry = ScheduleEntry(scheduleKey, computed)
        scheduleEntry = entry
        onScheduleComputed(entry)
    }

    val nextTarget = remember(citySchedule, cityToday, cityNowMinute) {
        citySchedule?.let { (today, tomorrow) ->
            today.getNextPrayerTarget(
                java.time.LocalDateTime.of(cityToday, cityNowMinute),
                tomorrow
            )
        }
    }

    val timezoneLabel = remember(selectedCity.timezone) {
        AlarmTime.timezoneLabel(selectedCity.timezone)
    }
    val formattedToday = remember(cityToday, appLocale) {
        cityToday.format(DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", appLocale))
    }
    val configuration = LocalConfiguration.current
    val isWideLayout = configuration.screenWidthDp >= 600
    val layoutDirection = LocalLayoutDirection.current
    val startInset = contentPadding.calculateStartPadding(layoutDirection)
    val endInset = contentPadding.calculateEndPadding(layoutDirection)
    val topInset = contentPadding.calculateTopPadding()
    val bottomInset = contentPadding.calculateBottomPadding()

    val onShareSchedule: () -> Unit = {
        citySchedule?.let { schedule ->
            shareTodaySchedule(
                context = context,
                city = selectedCity,
                times = schedule.first,
                hijriDate = hijriDate.formatDisplay(),
                today = cityToday,
                locale = appLocale
            )
        }
    }

    if (isWideLayout) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .padding(start = startInset + 16.dp, end = endInset + 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.52f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(top = topInset + 12.dp, bottom = bottomInset + 20.dp)
            ) {
                HomeEditorialHeader(formattedToday = formattedToday)
                Spacer(modifier = Modifier.height(10.dp))
                NextPrayerHeroCard(
                    schedule = citySchedule,
                    timezoneHours = selectedCity.timezone,
                    cityName = selectedCity.name,
                    hijriDateFormatted = hijriDate.formatDisplay(),
                    clockState = clock,
                    onLocationClick = onNavigateToLocationPicker
                )
                Spacer(modifier = Modifier.height(12.dp))
                HomeQuickActionsBar(
                    canShare = canShareTodaySchedule(citySchedule?.first),
                    onNavigateToQibla = onNavigateToQibla,
                    onNavigateToCalendar = onNavigateToCalendar,
                    onShareSchedule = onShareSchedule
                )
            }

            LazyColumn(
                modifier = Modifier
                    .weight(0.48f)
                    .fillMaxHeight(),
                contentPadding = PaddingValues(top = topInset + 12.dp, bottom = bottomInset + 32.dp)
            ) {
                scheduleAndVerseItems(
                    calculationMethod = calculationMethod,
                    citySchedule = citySchedule,
                    nextTarget = nextTarget,
                    cityToday = cityToday,
                    cityNowTime = cityNowMinute
                )
            }
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = startInset + 16.dp,
                top = topInset + 12.dp,
                end = endInset + 16.dp,
                bottom = bottomInset + 24.dp
            )
        ) {
            item {
                HomeEditorialHeader(formattedToday = formattedToday)
                Spacer(modifier = Modifier.height(10.dp))
            }

            item {
                NextPrayerHeroCard(
                    schedule = citySchedule,
                    timezoneHours = selectedCity.timezone,
                    cityName = selectedCity.name,
                    hijriDateFormatted = hijriDate.formatDisplay(),
                    clockState = clock,
                    onLocationClick = onNavigateToLocationPicker
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            item {
                HomeQuickActionsBar(
                    canShare = canShareTodaySchedule(citySchedule?.first),
                    onNavigateToQibla = onNavigateToQibla,
                    onNavigateToCalendar = onNavigateToCalendar,
                    onShareSchedule = onShareSchedule
                )
                Spacer(modifier = Modifier.height(20.dp))
            }

            scheduleAndVerseItems(
                calculationMethod = calculationMethod,
                citySchedule = citySchedule,
                nextTarget = nextTarget,
                cityToday = cityToday,
                cityNowTime = cityNowMinute
            )
        }
    }
}

@Composable
private fun HomeEditorialHeader(formattedToday: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
    ) {
        Text(
            text = "Shollu",
            style = sholluHeadlineSmallEmphasized(),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = formattedToday,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HomeQuickActionsBar(
    canShare: Boolean,
    onNavigateToQibla: () -> Unit,
    onNavigateToCalendar: () -> Unit,
    onShareSchedule: () -> Unit
) {
    ButtonGroup(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState) }
    ) {
        homeQuickActions.forEach { action ->
            val enabled = action.id != QuickActionId.SHARE || canShare
            val triggerAction: () -> Unit = {
                when (action.id) {
                    QuickActionId.QIBLA -> onNavigateToQibla()
                    QuickActionId.SCHEDULE -> onNavigateToCalendar()
                    QuickActionId.SHARE -> onShareSchedule()
                }
            }
            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    FilledTonalButton(
                        onClick = triggerAction,
                        enabled = enabled,
                        interactionSource = interactionSource,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .animateWidth(interactionSource)
                    ) {
                        Icon(
                            imageVector = quickActionIcon(action.id),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = action.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                menuContent = { menuState ->
                    DropdownMenuItem(
                        text = { Text(action.label) },
                        leadingIcon = {
                            Icon(quickActionIcon(action.id), contentDescription = null)
                        },
                        enabled = enabled,
                        onClick = {
                            menuState.dismiss()
                            triggerAction()
                        }
                    )
                }
            )
        }
    }
}

private fun LazyListScope.scheduleAndVerseItems(
    calculationMethod: CalculationMethod,
    citySchedule: Pair<PrayerTimes, PrayerTimes>?,
    nextTarget: Triple<PrayerType, LocalTime, java.time.LocalDateTime>?,
    cityToday: LocalDate,
    cityNowTime: LocalTime
) {
    item {
        SholluSectionHeader(
            title = "Jadwal Sholat Hari Ini",
            trailing = calculationMethod.shortLabel()
        )
        Spacer(modifier = Modifier.height(10.dp))
    }

    val times = citySchedule?.first
    if (times != null) {
        val nextIndex = DAILY_PRAYER_ORDER.indexOfFirst { type ->
            isNextPrayerRow(nextTarget, type, cityToday)
        }
        items(DAILY_PRAYER_ORDER.size, key = { index -> DAILY_PRAYER_ORDER[index].name }) { index ->
            val type = DAILY_PRAYER_ORDER[index]
            val formatted = times.displayTime(type)
            val isNext = index == nextIndex
            val isValid = isPrayerSlotValid(times, type)
            val slotStatus = prayerSlotStatus(
                type = type,
                slotTime = times.getTimeFor(type),
                isValid = isValid,
                cityNow = cityNowTime,
                isNext = isNext
            )
            val (groupIdx, groupCount) = prayerSegmentedGroupPosition(
                index = index,
                count = DAILY_PRAYER_ORDER.size,
                nextIndex = nextIndex
            )
            val topGap = if (isNext && index > 0) 6.dp else 0.dp
            val bottomGap = when {
                isNext && index < DAILY_PRAYER_ORDER.lastIndex -> 6.dp
                index < DAILY_PRAYER_ORDER.lastIndex && index + 1 != nextIndex -> 2.dp
                else -> 0.dp
            }
            PrayerCard(
                prayerType = type,
                timeFormatted = formatted,
                isNext = isNext,
                status = slotStatus,
                shape = segmentedCardShape(index = groupIdx, count = groupCount),
                modifier = Modifier.padding(top = topGap, bottom = bottomGap)
            )
        }
    }

    item {
        Spacer(modifier = Modifier.height(18.dp))
        DailyVerseCard()
    }
}

@Composable
private fun DailyVerseCard() {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SholluExpressiveBadge(
                shapeKind = ExpressiveBadgeShape.SOFT_BURST,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                size = 44.dp
            ) {
                Icon(
                    imageVector = Icons.Rounded.FormatQuote,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "“Sesungguhnya sholat itu adalah fardhu yang ditentukan waktunya atas orang-orang yang beriman.”",
                    style = QuranQuoteTextStyle,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "QS. An-Nisa: 103",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

private fun CalculationMethod.shortLabel(): String = when (this) {
    CalculationMethod.KEMENAG_RI -> "Kemenag RI"
    CalculationMethod.MUSLIM_WORLD_LEAGUE -> "MWL"
    CalculationMethod.EGYPTIAN -> "Egyptian"
    CalculationMethod.UMM_AL_QURA -> "Umm Al-Qura"
    CalculationMethod.KARACHI -> "Karachi"
    CalculationMethod.ISNA -> "ISNA"
    CalculationMethod.DUBAI -> "Dubai"
    CalculationMethod.KUWAIT -> "Kuwait"
    CalculationMethod.QATAR -> "Qatar"
    CalculationMethod.SINGAPORE_MUIS -> "MUIS"
}

/** Icon per quick action — pure UI mapping, kept out of the testable descriptor model. */
private fun quickActionIcon(id: QuickActionId): ImageVector = when (id) {
    QuickActionId.QIBLA -> Icons.Rounded.Explore
    QuickActionId.SCHEDULE -> Icons.Rounded.CalendarMonth
    QuickActionId.SHARE -> Icons.Rounded.Share
}

private fun shareTodaySchedule(
    context: Context,
    city: City,
    times: PrayerTimes,
    hijriDate: String,
    today: LocalDate,
    locale: Locale = Locale.getDefault()
) {
    val timezoneLabel = AlarmTime.timezoneLabel(city.timezone)
    val text = buildString {
        appendLine("🕌 JADWAL SHOLAT HARI INI")
        appendLine("📍 Lokasi: ${city.name}")
        appendLine("📅 Masehi: ${today.format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale))}")
        appendLine("🌙 Hijriyah: $hijriDate")
        appendLine("------------------------------")
        appendLine("• Imsak   : ${times.displayTime(PrayerType.IMSAK)} $timezoneLabel")
        appendLine("• Subuh   : ${times.displayTime(PrayerType.SUBUH)} $timezoneLabel")
        appendLine("• Terbit  : ${times.displayTime(PrayerType.TERBIT)} $timezoneLabel")
        appendLine("• Dhuha   : ${times.displayTime(PrayerType.DHUHA)} $timezoneLabel")
        appendLine("• Dzuhur  : ${times.displayTime(PrayerType.DZUHUR)} $timezoneLabel")
        appendLine("• Ashar   : ${times.displayTime(PrayerType.ASHAR)} $timezoneLabel")
        appendLine("• Maghrib : ${times.displayTime(PrayerType.MAGHRIB)} $timezoneLabel")
        appendLine("• Isya    : ${times.displayTime(PrayerType.ISYA)} $timezoneLabel")
        appendLine("------------------------------")
        appendLine("Dihitung secara akurat dengan Shollu")
    }

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Jadwal Sholat ${city.name}")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Bagikan Jadwal Sholat"))
}

/** Identity of the inputs a schedule pair was computed for — a mismatch means "stale". */
data class ScheduleInputs(
    val date: LocalDate,
    val city: City,
    val method: CalculationMethod,
    val juristic: AsrJuristic,
    val ihtiyatMinutes: Int,
    val customOffsets: Map<String, Int>
)

/** A schedule pair plus the [ScheduleInputs] it was computed for. */
data class ScheduleEntry(
    val key: ScheduleInputs,
    val schedule: Pair<PrayerTimes, PrayerTimes>
)
