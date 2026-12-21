package com.ebsoft.shollu.service

import android.annotation.SuppressLint
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.provider.Settings
import android.view.*
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import com.ebsoft.shollu.SholluApplication
import com.ebsoft.shollu.data.model.PrayerTimes
import com.ebsoft.shollu.data.model.ThemeMode
import com.ebsoft.shollu.data.preferences.SholluPreferences
import com.ebsoft.shollu.data.repository.IPrayerRepository
import com.ebsoft.shollu.receiver.AlarmTime
import com.ebsoft.shollu.ui.MainActivity
import com.ebsoft.shollu.ui.theme.DropzonePalette
import com.ebsoft.shollu.ui.theme.dropzonePalette
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

/** Snapshot of every preference that changes the computed prayer schedule. */
private data class ScheduleConfigKey(
    val city: com.ebsoft.shollu.data.model.City,
    val method: com.ebsoft.shollu.data.model.CalculationMethod,
    val juristic: com.ebsoft.shollu.data.model.AsrJuristic,
    val ihtiyatMinutes: Int,
    val customOffsets: Map<String, Int>
)

class FloatingDropzoneService : Service() {

    companion object {
        private val _isRunning = MutableStateFlow(false)

        /** Truthful running state so SettingsScreen can reflect it on the switch. */
        val isRunning: StateFlow<Boolean> = _isRunning
    }

    private var windowManager: WindowManager? = null
    private var floatingView: View? = null
    private var countdownTextView: TextView? = null
    private var dismissTargetView: TextView? = null

    /** True while the dragged pill's center is inside the bottom ✕ pad's hit area. */
    private var isOverDismissTarget = false
    // Reused across 60-120 Hz drag ACTION_MOVE frames to avoid per-frame IntArray allocations.
    private val pillLoc = IntArray(2)
    private val targetLoc = IntArray(2)
    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())
    private var updateJob: Job? = null

    private lateinit var preferences: SholluPreferences
    private lateinit var prayerRepository: IPrayerRepository

    // Loop-lifetime schedule config snapshot, kept fresh by ONE combine collector (see
    // createFloatingDropzone). The 1 Hz tick reads this field instead of hitting DataStore
    // five times a second; null only in the sub-frame before the collector's first
    // emission. Both the collector and the tick run on the main dispatcher, so plain
    // field visibility is enough.
    private var scheduleConfig: ScheduleConfigKey? = null

    // The pill is invisible with the screen off, yet the 1 Hz loop kept ticking anyway
    // (uptime-based, so it ran all night while the process was alive). Freeze the loop
    // while the screen is off; the loop recomputes "now" every iteration, so it
    // self-corrects on screen-on.
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> updateJob?.cancel()
                Intent.ACTION_SCREEN_ON -> startCountdownLoop()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        _isRunning.value = true
        // Shared application singletons (warm DataStore + 400-entry LRU) instead of a cold
        // repository rebuild per service start.
        preferences = SholluApplication.preferencesOf(applicationContext)
        prayerRepository = SholluApplication.prayerRepositoryOf(applicationContext)
        registerReceiver(
            screenReceiver,
            IntentFilter(Intent.ACTION_SCREEN_OFF).apply { addAction(Intent.ACTION_SCREEN_ON) }
        )
        createFloatingDropzone()
    }

    @SuppressLint("InflateParams", "ClickableViewAccessibility")
    private fun createFloatingDropzone() {
        // Overlay-permission guard: the service keeps the default START_STICKY onStartCommand,
        // so Android restarts it after a permission revoke or process death. addView() without
        // canDrawOverlays throws BadTokenException, turning every restart into a crash loop.
        // Add no views, publish the off state, and stop clean — the Settings toggle then
        // shows the truth instead of a ghost "running" service.
        if (!Settings.canDrawOverlays(this)) {
            _isRunning.value = false
            stopSelf()
            return
        }

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 50
            y = 150
        }

        // Programmatic lightweight pill view. Colors come from dropzonePalette(ThemeMode)
        // — historic emerald hex is the EMERALD row of that map, not a leftover hardcode.
        val dropzoneContainer = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.HORIZONTAL
            setPadding(32, 20, 32, 20)
        }

        val textView = TextView(this).apply {
            textSize = 13f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            text = "Shollu Dropzone..."
        }
        dropzoneContainer.addView(textView)
        countdownTextView = textView
        // Palette is applied by the theme collector below, not synchronously here: a
        // runBlocking on the service-start path would block the main thread on DataStore,
        // and a hardcoded EMERALD initial paint would flash on NAVY/AMOLED users. The view
        // carries a neutral placeholder for the (sub-frame on a warm store) moment until
        // the collector's first emission applies the saved palette.
        floatingView = dropzoneContainer

        // Dismiss target: a ✕ pad docked bottom-center in its OWN window. It is strictly
        // NOT_TOUCHABLE (a visual anchor only) — hit-testing happens against the pill's own
        // drag stream, so the pad never steals touches from what is under it. Hidden until
        // the pill is actually dragged; dropping the pill on it stops the service, the same
        // semantics as the Settings toggle (isRunning reflects off, no preference involved).
        val density = resources.displayMetrics.density
        val targetSize = (56 * density).toInt()
        val dismissTarget = TextView(this).apply {
            text = "✕"
            textSize = 16f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            visibility = View.GONE
        }
        dismissTargetView = dismissTarget

        val targetParams = WindowManager.LayoutParams(
            targetSize,
            targetSize,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            // No FLAG_LAYOUT_IN_SCREEN: BOTTOM gravity then excludes the nav bar area, so
            // the pad sits just above the gesture bar.
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = (24 * density).toInt()
        }
        windowManager?.addView(dismissTarget, targetParams)

        // Drag & Touch handling
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var isClick = true

        dropzoneContainer.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    isClick = true
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val deltaX = (event.rawX - initialTouchX).toInt()
                    val deltaY = (event.rawY - initialTouchY).toInt()
                    if (Math.abs(deltaX) > 10 || Math.abs(deltaY) > 10) {
                        isClick = false
                        // Reveal the ✕ pad only once the gesture is a confirmed drag.
                        if (dismissTarget.visibility != View.VISIBLE) {
                            dismissTarget.visibility = View.VISIBLE
                        }
                    }
                    params.x = initialX + deltaX
                    params.y = initialY + deltaY
                    windowManager?.updateViewLayout(floatingView, params)
                    updateDismissHover(dropzoneContainer, dismissTarget, density)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (isOverDismissTarget) {
                        hideDismissTarget()
                        stopSelf()
                        return@setOnTouchListener true
                    }
                    hideDismissTarget()
                    if (isClick) {
                        val intent = Intent(this, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                        startActivity(intent)
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    hideDismissTarget()
                    false
                }
                else -> false
            }
        }

        windowManager?.addView(floatingView, params)

        // Theme painter: ONE collect on the shared scope repaints only on an actual
        // ThemeMode change — no runBlocking on the start path, no per-tick DataStore
        // flow re-activation. appliedMode starts null so the first emission always
        // paints the saved palette over the neutral placeholder.
        var appliedMode: ThemeMode? = null
        serviceScope.launch {
            preferences.themeMode.collect { mode ->
                if (mode != appliedMode) {
                    appliedMode = mode
                    applyDropzonePalette(dropzoneContainer, textView, dropzonePalette(mode))
                    applyDismissTargetPalette(dismissTarget, dropzonePalette(mode))
                }
            }
        }

        // Schedule-config feeder: ONE combine over the same five flows the tick loop used to
        // .first() every second (each is mapDistinct on the shared store, so this re-emits
        // only on a real preference change — and always a consistent snapshot, never a torn
        // mid-write mix). The tick then pays zero DataStore reads: system clock + snapshot.
        serviceScope.launch {
            try {
                combine(
                    preferences.selectedCity,
                    preferences.calculationMethod,
                    preferences.asrJuristic,
                    preferences.ihtiyatMinutes,
                    preferences.customOffsets
                ) { city, method, juristic, ihtiyat, offsets ->
                    ScheduleConfigKey(city, method, juristic, ihtiyat, offsets)
                }.collect { scheduleConfig = it }
            } catch (e: Exception) {
                // safeDataStore rethrows non-IOException failures; a silently dead
                // collector would leave the pill config-less forever. Fall back to one
                // one-shot snapshot read — a frozen config beats a frozen pill.
                try {
                    scheduleConfig = ScheduleConfigKey(
                        preferences.selectedCity.first(),
                        preferences.calculationMethod.first(),
                        preferences.asrJuristic.first(),
                        preferences.ihtiyatMinutes.first(),
                        preferences.customOffsets.first()
                    )
                } catch (fallbackEx: Exception) {
                    fallbackEx.printStackTrace()
                }
            }
        }

        // Live countdown updater — but only when anyone can see it: a service restart
        // with the screen already off would otherwise run the 1 Hz loop un-gated until
        // the next ACTION_SCREEN_OFF. SCREEN_ON starts it when the display comes back.
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (powerManager.isInteractive) {
            startCountdownLoop()
        }
    }

    private fun startCountdownLoop() {
        updateJob?.cancel() // double-launch guard (ACTION_SCREEN_ON can fire repeatedly)
        updateJob = serviceScope.launch {
            var cachedDate: java.time.LocalDate? = null
            var cachedConfig: ScheduleConfigKey? = null
            var cachedTodayTimes: PrayerTimes? = null
            var cachedTomorrowTimes: PrayerTimes? = null
            var cachedTargetEpochMillis = Long.MIN_VALUE
            var cachedMidnightEpochMillis = Long.MIN_VALUE
            var lastNowEpochMillis = Long.MIN_VALUE
            var cachedTargetPrefix = ""
            var lastFormatted: String? = null
            var configWaitTicks = 0

            while (isActive) {
                // Snapshot from the feeder's cache — no DataStore read on this path. A null
                // means the first emission has not landed yet (sub-frame on a warm store).
                // Fast-poll briefly, then fall back to 1 Hz — an emission that never lands
                // (feeder + snapshot fallback both dead) must degrade to a slow idle wait,
                // never the uncapped 10 Hz spin.
                val config = scheduleConfig
                if (config == null) {
                    delay(if (configWaitTicks < 50) 100L else 1000L)
                    configWaitTicks++
                    continue
                }
                configWaitTicks = 0

                val nowEpochMillis = System.currentTimeMillis()
                // Fast path: while inside the same prayer window, same city day (so "(Besok)"
                // flips cleanly at midnight), forward-moving clock (so backward clock jumps
                // recompute immediately), and unchanged config, subtract two Longs only.
                val needsRecompute = cachedConfig != config ||
                    nowEpochMillis >= cachedTargetEpochMillis ||
                    nowEpochMillis >= cachedMidnightEpochMillis ||
                    nowEpochMillis < lastNowEpochMillis
                lastNowEpochMillis = nowEpochMillis

                if (needsRecompute) {
                    val now = AlarmTime.cityWallClockNow(nowEpochMillis, timezoneHours = config.city.timezone)
                    val today = now.toLocalDate()
                    cachedMidnightEpochMillis = AlarmTime.epochMillisForCity(
                        today.plusDays(1).atStartOfDay(),
                        config.city.timezone
                    )

                    if (cachedDate != today || cachedConfig != config || cachedTodayTimes == null || cachedTomorrowTimes == null) {
                        cachedDate = today
                        cachedConfig = config
                        cachedTodayTimes = prayerRepository.calculateForDate(
                            date = today,
                            city = config.city,
                            method = config.method,
                            juristic = config.juristic,
                            ihtiyat = config.ihtiyatMinutes,
                            offsets = config.customOffsets
                        )
                        cachedTomorrowTimes = prayerRepository.calculateForDate(
                            date = today.plusDays(1),
                            city = config.city,
                            method = config.method,
                            juristic = config.juristic,
                            ihtiyat = config.ihtiyatMinutes,
                            offsets = config.customOffsets
                        )
                    }

                    val (effectiveTargetType, effectiveTargetTime, targetDateTime) =
                        cachedTodayTimes.getNextPrayerTarget(now, cachedTomorrowTimes)

                    cachedTargetEpochMillis = AlarmTime.epochMillisForCity(targetDateTime, config.city.timezone)
                    val targetIsTomorrow = targetDateTime.toLocalDate() != today
                    val prayerName = effectiveTargetType.displayName + if (targetIsTomorrow) " (Besok)" else ""
                    cachedTargetPrefix = "$prayerName ${effectiveTargetTime.format(PrayerTimes.HM_FORMATTER)}"
                }

                val totalSeconds = ((cachedTargetEpochMillis - nowEpochMillis) / 1000L).coerceAtLeast(0L)
                // Assigning .text even to an identical string invalidates the view (a full
                // overlay relayout at 1 Hz); skip the write when nothing actually changed.
                val formatted = "$cachedTargetPrefix (${AlarmTime.formatCountdownHms(totalSeconds)})"
                if (lastFormatted != formatted) {
                    lastFormatted = formatted
                    countdownTextView?.text = formatted
                }
                delay(1000L)
            }
        }
    }

    override fun onDestroy() {
        _isRunning.value = false
        updateJob?.cancel()
        try {
            unregisterReceiver(screenReceiver)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        serviceScope.cancel()
        if (floatingView != null) {
            try {
                windowManager?.removeView(floatingView)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        dismissTargetView?.let {
            try {
                windowManager?.removeView(it)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        dismissTargetView = null
        super.onDestroy()
    }

    /**
     * Hit-test the dragged pill's center against the ✕ pad's on-screen bounds (inflated by
     * a slop ring so a fast release still lands). On transition, pop the pad and tick the
     * vibrator — [android.view.HapticFeedbackConstants] needs no VIBRATE permission here
     * and the app waveform stays owned by VibrationAlarmService.
     */
    private fun updateDismissHover(pill: View, target: TextView, density: Float) {
        pill.getLocationOnScreen(pillLoc)
        val pillCx = pillLoc[0] + pill.width / 2
        val pillCy = pillLoc[1] + pill.height / 2

        target.getLocationOnScreen(targetLoc)
        val slop = (12 * density).toInt()
        val over = pillCx >= targetLoc[0] - slop && pillCx <= targetLoc[0] + target.width + slop &&
            pillCy >= targetLoc[1] - slop && pillCy <= targetLoc[1] + target.height + slop

        if (over != isOverDismissTarget) {
            isOverDismissTarget = over
            val scale = if (over) 1.2f else 1f
            target.scaleX = scale
            target.scaleY = scale
            // Fade the pill so the ✕ is readable at the drop moment instead of the pad
            // hiding behind it (chat-heads convention).
            pill.alpha = if (over) 0.35f else 1f
            if (over) {
                target.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
            }
        }
    }

    private fun hideDismissTarget() {
        isOverDismissTarget = false
        floatingView?.alpha = 1f
        dismissTargetView?.let {
            it.visibility = View.GONE
            it.scaleX = 1f
            it.scaleY = 1f
        }
    }

    private fun applyDismissTargetPalette(target: TextView, palette: DropzonePalette) {
        val shape = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.OVAL
            setColor(palette.fill.toArgb())
            setStroke(2, palette.stroke.toArgb())
        }
        target.background = shape
        target.setTextColor(palette.onFill.toArgb())
    }

    private fun applyDropzonePalette(
        container: android.widget.LinearLayout,
        textView: TextView,
        palette: DropzonePalette
    ) {
        val shape = android.graphics.drawable.GradientDrawable().apply {
            setColor(palette.fill.toArgb())
            cornerRadius = 60f
            setStroke(2, palette.stroke.toArgb())
        }
        container.background = shape
        textView.setTextColor(palette.onFill.toArgb())
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
