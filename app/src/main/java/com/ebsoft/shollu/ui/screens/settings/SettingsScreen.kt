package com.ebsoft.shollu.ui.screens.settings

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureInPicture
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.ebsoft.shollu.SholluApplication
import com.ebsoft.shollu.data.model.AppLanguage
import com.ebsoft.shollu.data.model.AsrJuristic
import com.ebsoft.shollu.data.model.CalculationMethod
import com.ebsoft.shollu.data.model.City
import com.ebsoft.shollu.data.model.ThemeMode
import com.ebsoft.shollu.data.preferences.SholluPreferences
import com.ebsoft.shollu.data.repository.CityRepository
import com.ebsoft.shollu.receiver.AlarmScheduler
import com.ebsoft.shollu.service.FloatingDropzoneService
import com.ebsoft.shollu.service.OngoingNotificationService
import com.ebsoft.shollu.service.VibrationAlarmService
import com.ebsoft.shollu.ui.screens.settings.health.AlarmHealthProbes
import com.ebsoft.shollu.ui.screens.settings.health.AlarmHealthReport
import com.ebsoft.shollu.ui.screens.settings.health.AlarmHealthSection
import com.ebsoft.shollu.ui.screens.settings.health.RemediationIntent
import com.ebsoft.shollu.ui.screens.settings.health.RepairOutcome
import com.ebsoft.shollu.ui.theme.SholluSectionHeader
import com.ebsoft.shollu.ui.theme.ThemePalettePreview
import com.ebsoft.shollu.ui.theme.segmentedCardShape
import com.ebsoft.shollu.ui.theme.sholluHeadlineSmallEmphasized
import com.ebsoft.shollu.ui.theme.sholluTitleLargeEmphasized
import com.ebsoft.shollu.ui.theme.tabular
import com.ebsoft.shollu.ui.theme.themePalettePreview
import com.ebsoft.shollu.ui.util.appDetailsSettingsIntent
import com.ebsoft.shollu.ui.util.batteryOptimizationListIntent
import com.ebsoft.shollu.ui.util.exactAlarmSettingsIntent
import com.ebsoft.shollu.ui.util.notificationSettingsIntent
import com.ebsoft.shollu.ui.util.rememberTickMillis
import com.ebsoft.shollu.widget.updateSholluWidgets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Composable
fun SettingsScreen(
    preferences: SholluPreferences,
    cityRepository: CityRepository,
    selectedCity: City,
    calculationMethod: CalculationMethod,
    asrJuristic: AsrJuristic,
    ihtiyatMinutes: Int,
    hijriAdjustment: Int,
    themeMode: ThemeMode,
    appLanguage: AppLanguage,
    onOpenLocationPicker: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settingsScope = (context.applicationContext as? SholluApplication)?.applicationScope
        ?: rememberCoroutineScope()

    val isOngoingRunning by OngoingNotificationService.isRunning.collectAsState()
    val isMaxVibrationEnabled by preferences.isMaxVibrationEnabled.collectAsState(initial = true)
    val isPrePrayerEnabled by preferences.isPrePrayerAlertEnabled.collectAsState(initial = true)
    val prePrayerMinutes by preferences.prePrayerMinutes.collectAsState(initial = 10)
    val isFloatingDropzoneRunning by FloatingDropzoneService.isRunning.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    var canScheduleExactAlarms by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner, context) {
        fun readCanScheduleExactAlarms(): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
            val alarmManager = context.getSystemService(AlarmManager::class.java)
            return alarmManager?.canScheduleExactAlarms() == true
        }
        canScheduleExactAlarms = readCanScheduleExactAlarms()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canScheduleExactAlarms = readCanScheduleExactAlarms()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var showMethodSheet by remember { mutableStateOf(false) }
    var showAsrSheet by remember { mutableStateOf(false) }
    var showThemeSheet by remember { mutableStateOf(false) }

    var healthReport by remember { mutableStateOf<AlarmHealthReport?>(null) }
    var isHealthRefreshFailed by remember { mutableStateOf(false) }
    var healthRepairOutcome by remember { mutableStateOf<RepairOutcome?>(null) }
    var isHealthExpanded by remember { mutableStateOf(false) }
    var isHealthRepairing by remember { mutableStateOf(false) }

    val evaluateAlarmHealth = remember(context, preferences) {
        { AlarmHealthProbes.evaluateNow(context, preferences) }
    }

    fun launchSetting(block: suspend () -> Unit) {
        settingsScope.launch(Dispatchers.IO) { block() }
    }

    val healthRefreshMutex = remember { Mutex() }

    fun performHealthRefresh(clearOutcome: Boolean = true) {
        val report = evaluateAlarmHealth()
        if (report != null) {
            healthReport = report
            isHealthRefreshFailed = false
            if (clearOutcome) {
                healthRepairOutcome = null
            }
        } else {
            isHealthRefreshFailed = true
        }
    }

    fun refreshAlarmHealth(force: Boolean = false, clearOutcome: Boolean = true) {
        if (healthRefreshMutex.tryLock()) {
            launchSetting {
                try {
                    performHealthRefresh(clearOutcome)
                } finally {
                    healthRefreshMutex.unlock()
                }
            }
        } else if (force) {
            launchSetting {
                healthRefreshMutex.withLock { performHealthRefresh(clearOutcome) }
            }
        }
    }

    val actions = remember(preferences, context, settingsScope) {
        SettingsActions(
            mutations = object : SettingsMutations {
                override suspend fun updateCalculationMethod(method: CalculationMethod) =
                    preferences.updateCalculationMethod(method)

                override suspend fun updateAsrJuristic(juristic: AsrJuristic) =
                    preferences.updateAsrJuristic(juristic)

                override suspend fun adjustIhtiyatMinutes(delta: Int) =
                    preferences.incrementIhtiyatMinutes(delta)

                override suspend fun adjustHijriAdjustment(delta: Int) =
                    preferences.incrementHijriAdjustment(delta)

                override suspend fun setPrePrayerAlert(enabled: Boolean, minutes: Int) =
                    preferences.setPrePrayerAlert(enabled, minutes)

                override suspend fun setMaxVibrationEnabled(enabled: Boolean) =
                    preferences.setMaxVibrationEnabled(enabled)

                override suspend fun setThemeMode(mode: ThemeMode) =
                    preferences.setThemeMode(mode)

                override suspend fun setOngoingNotificationEnabled(enabled: Boolean) =
                    preferences.setOngoingNotificationEnabled(enabled)
            },
            rescheduleAlarms = { AlarmScheduler.scheduleNextPrayerAlarms(context) },
            refreshWidgets = { updateSholluWidgets(context) },
            startOngoingService = { enabled ->
                val intent = Intent(context, OngoingNotificationService::class.java).apply {
                    action = if (enabled) {
                        OngoingNotificationService.ACTION_START_ONGOING
                    } else {
                        OngoingNotificationService.ACTION_STOP_ONGOING
                    }
                }
                try {
                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(intent)
                    } else {
                        context.startService(intent)
                    }
                } catch (_: Exception) {
                    if (ongoingStartFailed(enabled, OngoingNotificationService.isRunning.value)) {
                        Handler(Looper.getMainLooper()).post {
                            Toast.makeText(
                                context,
                                "Hitung mundur tidak dimulai.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            },
            startVibrationTest = {
                val intent = Intent(context, VibrationAlarmService::class.java).apply {
                    action = VibrationAlarmService.ACTION_START_VIBRATION
                    putExtra(VibrationAlarmService.EXTRA_IS_VIBRATION_TEST, vibrationTestSpec().isTest)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            },
            setDropzoneRunning = { start ->
                val dropzoneIntent = Intent(context, FloatingDropzoneService::class.java)
                if (start) {
                    context.startService(dropzoneIntent)
                } else {
                    context.stopService(dropzoneIntent)
                }
            },
            hasOverlayPermission = {
                Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)
            },
            requestOverlayPermission = {
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}")
                    )
                )
            },
            runAlarmRepair = { AlarmHealthProbes.runRepair(context) },
            onAlarmScheduleUpdated = { refreshAlarmHealth(force = true, clearOutcome = false) }
        )
    }

    val openExactAlarmSettings = remember(context) {
        {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.startActivity(exactAlarmSettingsIntent(context.packageName))
            }
        }
    }
    val openNotificationSettings = remember(context) {
        { context.startActivity(notificationSettingsIntent(context.packageName)) }
    }
    val openBatterySettings = remember(context) {
        { context.startActivity(batteryOptimizationListIntent()) }
    }
    val openAppInfoSettings = remember(context) {
        { context.startActivity(appDetailsSettingsIntent(context.packageName)) }
    }

    fun launchAlarmRepair() {
        if (isHealthRepairing) return
        isHealthRepairing = true
        launchSetting {
            try {
                healthRepairOutcome = actions.repairAlarms()
                refreshAlarmHealth(force = true, clearOutcome = false)
            } finally {
                isHealthRepairing = false
            }
        }
    }

    fun openAlarmRemediation(intent: RemediationIntent) {
        when (intent) {
            RemediationIntent.OPEN_EXACT_ALARM_SETTINGS -> openExactAlarmSettings()
            RemediationIntent.OPEN_NOTIFICATION_SETTINGS -> openNotificationSettings()
            RemediationIntent.OPEN_BATTERY_SETTINGS -> openBatterySettings()
            RemediationIntent.OPEN_APP_INFO -> openAppInfoSettings()
            RemediationIntent.RUN_REPAIR -> launchAlarmRepair()
            RemediationIntent.NONE -> Unit
        }
    }

    LaunchedEffect(
        selectedCity,
        calculationMethod,
        asrJuristic,
        ihtiyatMinutes,
        isPrePrayerEnabled,
        prePrayerMinutes
    ) {
        refreshAlarmHealth(force = true, clearOutcome = false)
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshAlarmHealth()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val healthTick = rememberTickMillis(intervalMillis = 30_000L)
    val isHealthStale = remember(healthTick, healthReport) {
        healthReport?.isStaleAgainst(System.currentTimeMillis()) ?: false
    }

    val exactAlarmMissing = AlarmScheduler.needsExactAlarmPrompt(Build.VERSION.SDK_INT, canScheduleExactAlarms)
    val themePreview = rememberResolvedThemePreview(themeMode)
    val layoutDirection = LocalLayoutDirection.current
    val startInset = contentPadding.calculateStartPadding(layoutDirection)
    val endInset = contentPadding.calculateEndPadding(layoutDirection)
    val topInset = contentPadding.calculateTopPadding()
    val bottomInset = contentPadding.calculateBottomPadding()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = startInset + 16.dp,
            top = topInset + 12.dp,
            end = endInset + 16.dp,
            bottom = bottomInset + 32.dp
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                Text(
                    text = "Pengaturan",
                    style = sholluHeadlineSmallEmphasized(),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() }
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Sesuaikan lokasi, metode hisab, getar, tampilan, dan keandalan alarm.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Section 1: Lokasi & Perhitungan Waktu (CI release gate anchor preserved)
        item {
            SholluSectionHeader(
                title = "Lokasi & Perhitungan Waktu",
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SettingsRowCard(
                    icon = Icons.Rounded.LocationOn,
                    title = "Kota / Lokasi Aktif",
                    subtitle = "${selectedCity.name} · ${formatCoordinates(selectedCity.latitude, selectedCity.longitude)}",
                    shape = segmentedCardShape(0, 5),
                    onClick = onOpenLocationPicker
                )
                SettingsRowCard(
                    icon = Icons.Rounded.Calculate,
                    title = "Metode Hisab Waktu Sholat",
                    subtitle = calculationMethod.title,
                    shape = segmentedCardShape(1, 5),
                    onClick = { showMethodSheet = true }
                )
                SettingsRowCard(
                    icon = Icons.Rounded.WbSunny,
                    title = "Penetapan Waktu Ashar",
                    subtitle = asrJuristic.displayName,
                    shape = segmentedCardShape(2, 5),
                    onClick = { showAsrSheet = true }
                )
                StepperRowCard(
                    icon = Icons.Rounded.Schedule,
                    title = "Ihtiyat",
                    subtitle = "Menit pengaman · standar Kemenag RI: +2 mnt",
                    valueText = formatSignedStepperValue(ihtiyatMinutes, "mnt"),
                    decrementEnabled = ihtiyatMinutes > 0,
                    incrementEnabled = ihtiyatMinutes < 10,
                    shape = segmentedCardShape(3, 5),
                    onDecrement = { launchSetting { actions.changeIhtiyat(delta = -1) } },
                    onIncrement = { launchSetting { actions.changeIhtiyat(delta = +1) } }
                )
                StepperRowCard(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "Koreksi Hari Hijriyah",
                    subtitle = "Sesuaikan dengan hasil rukyatul hilal",
                    valueText = formatSignedStepperValue(hijriAdjustment, "hr"),
                    decrementEnabled = hijriAdjustment > -2,
                    incrementEnabled = hijriAdjustment < 2,
                    shape = segmentedCardShape(4, 5),
                    onDecrement = { launchSetting { actions.changeHijriAdjustment(delta = -1) } },
                    onIncrement = { launchSetting { actions.changeHijriAdjustment(delta = +1) } }
                )
            }
        }

        // Section 2: Notifikasi & Alarm
        item {
            SholluSectionHeader(
                title = "Notifikasi & Alarm",
                modifier = Modifier.padding(bottom = 8.dp)
            )
            val totalRows = if (exactAlarmMissing) 4 else 3
            var rowIndex = 0
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (exactAlarmMissing) {
                    SettingsRowCard(
                        icon = Icons.Rounded.Alarm,
                        title = "Alarm tepat tidak diizinkan",
                        subtitle = "Ketuk untuk mengizinkan alarm dan pengingat tepat waktu.",
                        shape = segmentedCardShape(rowIndex++, totalRows),
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        iconContainerColor = MaterialTheme.colorScheme.error,
                        iconTint = MaterialTheme.colorScheme.onError,
                        onClick = openExactAlarmSettings
                    )
                }

                val ongoingChecked = ongoingSwitchChecked(isOngoingRunning)
                SettingsRowCard(
                    icon = Icons.Rounded.Timer,
                    title = "Hitung Mundur di Bilah Status",
                    subtitle = "Notifikasi aktif di bilah atas menampilkan sisa waktu sholat berikutnya.",
                    shape = segmentedCardShape(rowIndex++, totalRows),
                    checked = ongoingChecked,
                    onCheckedChange = { checked ->
                        launchSetting { actions.setOngoingNotification(checked) }
                    }
                )

                // Vibration switch + embedded tonal test trigger
                Card(
                    shape = segmentedCardShape(rowIndex++, totalRows),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .toggleable(
                                    value = isMaxVibrationEnabled,
                                    role = Role.Switch,
                                    onValueChange = { checked ->
                                        launchSetting { actions.setMaxVibration(checked) }
                                    }
                                )
                        ) {
                            SettingsRowContent(
                                icon = Icons.Rounded.Vibration,
                                title = "Getar Intensitas Maksimal",
                                subtitle = "Denyut getar motor kuat dan durasi maksimal saat waktu sholat.",
                                trailing = {
                                    Switch(
                                        checked = isMaxVibrationEnabled,
                                        onCheckedChange = null
                                    )
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        FilledTonalButton(
                            onClick = { actions.runVibrationTest() },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Tes Getar Alarm (30 Detik)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                SettingsRowCard(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Pengingat Sebelum Masuk Waktu",
                    subtitle = "Peringatan $prePrayerMinutes menit sebelum adzan tiba.",
                    shape = segmentedCardShape(rowIndex, totalRows),
                    checked = isPrePrayerEnabled,
                    onCheckedChange = { checked ->
                        launchSetting { actions.setPrePrayerAlert(checked, prePrayerMinutes) }
                    }
                )
            }
        }

        // Section 3: Tampilan & Bilah Mini
        item {
            SholluSectionHeader(
                title = "Tampilan & Bilah Mini",
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SettingsRowCard(
                    icon = Icons.Rounded.Palette,
                    title = "Tema Aplikasi",
                    subtitle = themeMode.title,
                    shape = segmentedCardShape(0, 2),
                    onClick = { showThemeSheet = true },
                    trailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            SwatchDot(themePreview.primary)
                            SwatchDot(themePreview.tertiary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                )

                SettingsRowCard(
                    icon = Icons.Rounded.PictureInPicture,
                    title = "Bilah Mini Melayang",
                    subtitle = "Widget melayang mini di layar ala Shollu desktop",
                    shape = segmentedCardShape(1, 2),
                    checked = isFloatingDropzoneRunning,
                    onCheckedChange = { start ->
                        launchSetting { actions.toggleDropzone(start) }
                    }
                )
            }
        }

        // Section 4: Pusat Kesehatan Alarm
        item {
            SholluSectionHeader(
                title = "Keandalan Sistem",
                modifier = Modifier.padding(bottom = 8.dp)
            )
            AlarmHealthSection(
                report = healthReport,
                repairOutcome = healthRepairOutcome,
                expanded = isHealthExpanded,
                stale = isHealthStale,
                refreshFailed = isHealthRefreshFailed,
                isRepairing = isHealthRepairing,
                onToggleExpanded = { isHealthExpanded = !isHealthExpanded },
                onRetryRefresh = { refreshAlarmHealth() },
                onRepair = { launchAlarmRepair() },
                onRunVibrationTest = { actions.runVibrationTest() },
                onRemediation = { openAlarmRemediation(it) }
            )
        }
    }

    if (showMethodSheet) {
        OptionPickerBottomSheet(
            title = "Pilih Metode Hisab",
            subtitle = "Menentukan sudut elevasi matahari untuk waktu Subuh & Isya",
            options = CalculationMethod.entries.toList(),
            selected = calculationMethod,
            label = { it.title },
            supporting = { method ->
                val ishaDesc = if (method.ishaIntervalMin > 0) {
                    "Isya +${method.ishaIntervalMin} mnt"
                } else {
                    "Isya ${formatAngleIndonesian(method.ishaAngle)}"
                }
                "Subuh ${formatAngleIndonesian(method.fajrAngle)} · $ishaDesc · Ihtiyat +${method.defaultIhtiyatMin} mnt"
            },
            onSelect = { method ->
                launchSetting { actions.setCalculationMethod(method) }
                showMethodSheet = false
            },
            onDismiss = { showMethodSheet = false }
        )
    }

    if (showAsrSheet) {
        OptionPickerBottomSheet(
            title = "Penetapan Waktu Ashar",
            subtitle = "Standar mayoritas ulama di Indonesia menggunakan 1× bayangan",
            options = AsrJuristic.entries.toList(),
            selected = asrJuristic,
            label = { it.displayName },
            supporting = { juristic ->
                if (juristic == AsrJuristic.STANDARD) {
                    "1× panjang bayangan (mayoritas ulama)"
                } else {
                    "2× panjang bayangan (Mazhab Hanafi)"
                }
            },
            onSelect = { juristic ->
                launchSetting { actions.setAsrJuristic(juristic) }
                showAsrSheet = false
            },
            onDismiss = { showAsrSheet = false }
        )
    }

    if (showThemeSheet) {
        ThemePickerBottomSheet(
            currentTheme = themeMode,
            onSelect = { mode ->
                launchSetting { actions.setThemeMode(mode) }
                showThemeSheet = false
            },
            onDismiss = { showThemeSheet = false }
        )
    }
}

@Composable
private fun rememberResolvedThemePreview(mode: ThemeMode): ThemePalettePreview {
    val isSystemDark = isSystemInDarkTheme()
    val base = remember(mode, isSystemDark) { themePalettePreview(mode, darkTheme = isSystemDark) }
    val context = LocalContext.current
    return if (mode == ThemeMode.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val dynamicScheme = remember(context, isSystemDark) {
            if (isSystemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        base.copy(
            primary = dynamicScheme.primary,
            secondary = dynamicScheme.secondary,
            tertiary = dynamicScheme.tertiary,
            surface = dynamicScheme.surfaceContainerHigh
        )
    } else if (mode == ThemeMode.DYNAMIC) {
        base.copy(tagline = "Menggunakan palet Zamrud pada Android 11 ke bawah")
    } else {
        base
    }
}

@Composable
private fun SwatchDot(color: Color) {
    Box(
        modifier = Modifier
            .size(14.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
    )
}

@Composable
private fun SettingsRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    shape: Shape,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    iconContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    iconTint: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    checked: Boolean? = null,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val interactiveModifier = when {
        checked != null && onCheckedChange != null -> Modifier.toggleable(
            value = checked,
            role = Role.Switch,
            onValueChange = onCheckedChange
        )
        onClick != null -> Modifier.clickable(onClick = onClick)
        else -> Modifier
    }

    Card(
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(interactiveModifier)
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            SettingsRowContent(
                icon = icon,
                title = title,
                subtitle = subtitle,
                titleColor = contentColor,
                subtitleColor = if (contentColor == MaterialTheme.colorScheme.onSurface) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    contentColor.copy(alpha = 0.85f)
                },
                iconContainerColor = iconContainerColor,
                iconTint = iconTint,
                trailing = trailing ?: when {
                    checked != null && onCheckedChange != null -> {
                        {
                            Switch(
                                checked = checked,
                                onCheckedChange = null
                            )
                        }
                    }
                    onClick != null -> {
                        {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = contentColor.copy(alpha = 0.7f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    else -> null
                }
            )
        }
    }
}

@Composable
private fun SettingsRowContent(
    icon: ImageVector,
    title: String,
    subtitle: String,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    iconContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    iconTint: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .background(iconContainerColor, RoundedCornerShape(12.dp))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = titleColor
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = subtitleColor
            )
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepperRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    valueText: String,
    decrementEnabled: Boolean,
    incrementEnabled: Boolean,
    shape: Shape,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val fontScale = LocalDensity.current.fontScale
    val inlineStepper = configuration.screenWidthDp >= 520 && fontScale <= 1.15f

    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (inlineStepper) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                SettingsRowContent(
                    icon = icon,
                    title = title,
                    subtitle = subtitle,
                    trailing = {
                        StepperPillControl(
                            title = title,
                            valueText = valueText,
                            decrementEnabled = decrementEnabled,
                            incrementEnabled = incrementEnabled,
                            onDecrement = onDecrement,
                            onIncrement = onIncrement
                        )
                    }
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                SettingsRowContent(
                    icon = icon,
                    title = title,
                    subtitle = subtitle
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    StepperPillControl(
                        title = title,
                        valueText = valueText,
                        decrementEnabled = decrementEnabled,
                        incrementEnabled = incrementEnabled,
                        onDecrement = onDecrement,
                        onIncrement = onIncrement
                    )
                }
            }
        }
    }
}

@Composable
private fun StepperPillControl(
    title: String,
    valueText: String,
    decrementEnabled: Boolean,
    incrementEnabled: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = colorScheme.surfaceContainerHigh
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
        ) {
            IconButton(
                onClick = onDecrement,
                enabled = decrementEnabled,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = colorScheme.secondaryContainer,
                    contentColor = colorScheme.onSecondaryContainer,
                    disabledContainerColor = colorScheme.surfaceContainer,
                    disabledContentColor = colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                ),
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "Kurangi $title",
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleSmall.tabular(),
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .widthIn(min = 76.dp)
                    .padding(horizontal = 8.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite }
            )
            IconButton(
                onClick = onIncrement,
                enabled = incrementEnabled,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = colorScheme.secondaryContainer,
                    contentColor = colorScheme.onSecondaryContainer,
                    disabledContainerColor = colorScheme.surfaceContainer,
                    disabledContentColor = colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                ),
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Tambah $title",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> OptionPickerBottomSheet(
    title: String,
    subtitle: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    supporting: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = title,
                style = sholluTitleLargeEmphasized(),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .semantics { heading() }
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))

            val unselectedOptionBg = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) {
                MaterialTheme.colorScheme.surfaceContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLowest
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                options.forEachIndexed { index, option ->
                    val isSelected = option == selected
                    val shape = segmentedCardShape(index, options.size, outerRadius = 20.dp)
                    Surface(
                        onClick = { onSelect(option) },
                        shape = shape,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            unselectedOptionBg
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics {
                                this.selected = isSelected
                                role = Role.RadioButton
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = label(option),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Text(
                                    text = supporting(option),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemePickerBottomSheet(
    currentTheme: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val previews = ThemeMode.entries.map { rememberResolvedThemePreview(it) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Pilih Tema Tampilan",
                style = sholluTitleLargeEmphasized(),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .semantics { heading() }
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Tema diterapkan ke seluruh aplikasi, widget, dan alarm layar penuh",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))

            val themeColumns = if (LocalDensity.current.fontScale >= 1.4f) 1 else 2
            val unselectedThemeCardBg = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) {
                MaterialTheme.colorScheme.surfaceContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLowest
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup()
            ) {
                previews.chunked(themeColumns).forEach { rowItems ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { preview ->
                            val isSelected = preview.mode == currentTheme
                            Surface(
                                onClick = { onSelect(preview.mode) },
                                shape = RoundedCornerShape(22.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    unselectedThemeCardBg
                                },
                                border = if (isSelected) {
                                    BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                } else {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .semantics {
                                        this.selected = isSelected
                                        role = Role.RadioButton
                                    }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    // Mini Palette Bar Preview
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 44.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(preview.surface)
                                            .border(
                                                1.dp,
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                                RoundedCornerShape(14.dp)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                listOf(preview.primary, preview.secondary, preview.tertiary).forEach { dotColor ->
                                                    Box(
                                                        modifier = Modifier
                                                            .size(16.dp)
                                                            .clip(CircleShape)
                                                            .background(dotColor)
                                                            .border(
                                                                1.dp,
                                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                                                                CircleShape
                                                            )
                                                    )
                                                }
                                            }
                                            if (isSelected) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = preview.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            } else if (preview.mode == ThemeMode.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                                ) {
                                                    Text(
                                                        text = "Dinamis",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Text(
                                        text = preview.mode.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = preview.tagline,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }
}
