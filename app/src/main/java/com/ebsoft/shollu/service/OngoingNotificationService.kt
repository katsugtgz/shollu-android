package com.ebsoft.shollu.service

import android.app.*
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.*
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.ebsoft.shollu.R
import com.ebsoft.shollu.data.model.AsrJuristic
import com.ebsoft.shollu.data.model.CalculationMethod
import com.ebsoft.shollu.data.model.City
import com.ebsoft.shollu.data.model.PrayerTimes
import com.ebsoft.shollu.data.preferences.SholluPreferences
import com.ebsoft.shollu.data.repository.IPrayerRepository
import com.ebsoft.shollu.receiver.AlarmTime
import com.ebsoft.shollu.ui.MainActivity
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine

class OngoingNotificationService : Service() {

    companion object {
        private val _isRunning = MutableStateFlow(false)

        /** Truthful running state: true only while the countdown notification is up. */
        val isRunning: StateFlow<Boolean> = _isRunning

        // Guards runningSession + the isRunning flag, and serializes the post path
        // (updateNotification's session check + startForeground) against the stop/removal
        // path (stopOngoingCountdown / onDestroy) so a cancelled countdown's late post
        // cannot run startForeground after the removal and resurrect the notification
        // (foreground + posted while isRunning — and the Settings switch — say off).
        private val runningLock = Any()
        private var runningSession = 0

        @Volatile
        private var activeInstance: OngoingNotificationService? = null

        /**
         * In-process boundary poke (e.g. from `PrayerAlarmReceiver`): wakes the running
         * countdown loop with zero Binder `startService` IPC and zero TOCTOU resurrection
         * risk if the service just stopped.
         */
        fun requestRefreshIfRunning() {
            activeInstance?.refreshTriggers?.trySend(Unit)
        }

        private fun beginRunningSession(): Int = synchronized(runningLock) { ++runningSession }

        private fun publishStopped() = synchronized(runningLock) {
            runningSession++
            _isRunning.value = false
        }

        const val ACTION_START_ONGOING = "com.ebsoft.shollu.ACTION_START_ONGOING"
        const val ACTION_STOP_ONGOING = "com.ebsoft.shollu.ACTION_STOP_ONGOING"
        const val ACTION_UPDATE_ONGOING = "com.ebsoft.shollu.ACTION_UPDATE_ONGOING"
        const val NOTIFICATION_ID = 1001
        const val CHANNEL_ID = "shollu_ongoing_countdown_channel"

        /**
         * Big-countdown RemoteViews gate. false = stock template (system chronometer,
         * standard size) — the one-const revert path for OEM render issues.
         */
        private const val USE_REMOTE_COUNTDOWN = true
    }

    private val serviceScope = CoroutineScope(Dispatchers.Default + Job())
    private var countdownJob: Job? = null
    @Volatile private var postingEnabled = false
    private lateinit var preferences: SholluPreferences
    private lateinit var prayerRepository: IPrayerRepository
    private lateinit var openAppPendingIntent: PendingIntent
    private lateinit var dismissPendingIntent: PendingIntent

    // Conflated wakeup channel for event-driven boundary sync (prayer alarm fire, clock/tz
    // jump, or Doze/deep-sleep screen-on). Unlike SharedFlow(replay=0), a CONFLATED Channel
    // retains a pending signal if it arrives while the loop is executing before suspending.
    private val refreshTriggers = Channel<Unit>(Channel.CONFLATED)

    private data class PostedOngoingState(
        val targetEpochMillis: Long,
        val nextRefreshEpochMillis: Long,
        val title: String,
        // Clock reference actually sent to SystemUI's Chronometer (mutated ONLY on startForeground).
        val postedWallMillis: Long,
        val postedElapsedMillis: Long,
        // Monotonic anchors for deep-sleep uptime-pause detection (may advance on skipped posts).
        val sleepCheckElapsedMillis: Long,
        val sleepCheckUptimeMillis: Long
    )

    // Single immutable snapshot of the last-posted notification state (no torn reads).
    @Volatile private var lastPosted: PostedOngoingState? = null

    private val systemEventReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_ON -> {
                    val prev = lastPosted ?: return
                    if (shouldRefreshOngoingOnScreenOn(
                            lastTargetEpochMillis = prev.nextRefreshEpochMillis,
                            nowWallMillis = System.currentTimeMillis(),
                            lastPostedWallMillis = prev.postedWallMillis,
                            nowElapsedMillis = SystemClock.elapsedRealtime(),
                            lastPostedElapsedMillis = prev.postedElapsedMillis,
                            nowUptimeMillis = SystemClock.uptimeMillis(),
                            lastPostedUptimeMillis = prev.sleepCheckUptimeMillis,
                            lastSleepCheckElapsedMillis = prev.sleepCheckElapsedMillis
                        )
                    ) {
                        refreshTriggers.trySend(Unit)
                    }
                }
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED -> {
                    refreshTriggers.trySend(Unit)
                }
            }
        }
    }

    private data class OngoingConfig(
        val isEnabled: Boolean,
        val city: City,
        val method: CalculationMethod,
        val juristic: AsrJuristic,
        val ihtiyat: Int,
        val offsets: Map<String, Int>
    )

    override fun onCreate() {
        super.onCreate()
        // Shared application singletons (warm DataStore + LRU cache) instead of a cold
        // preferences/repository rebuild on every service start.
        preferences = com.ebsoft.shollu.SholluApplication.preferencesOf(applicationContext)
        prayerRepository = com.ebsoft.shollu.SholluApplication.prayerRepositoryOf(applicationContext)

        // Cache PendingIntents once per service lifetime — avoids Intent/PendingIntent
        // allocation on every prayer boundary update.
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        openAppPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // "Matikan" persists pref=false (else SholluApplication / BootCompletedReceiver
        // resurrect the countdown) via the dismiss receiver, which then stops this service.
        val dismissIntent = Intent(this, OngoingNotificationDismissReceiver::class.java).apply {
            action = OngoingNotificationDismissReceiver.ACTION_DISMISS_ONGOING
        }
        dismissPendingIntent = PendingIntent.getBroadcast(
            this,
            1,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        createNotificationChannel()
        activeInstance = this
        ContextCompat.registerReceiver(
            this,
            systemEventReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START_ONGOING

        if (action == ACTION_STOP_ONGOING) {
            stopOngoingCountdown()
            return START_NOT_STICKY
        }

        if (action == ACTION_UPDATE_ONGOING) {
            if (countdownJob?.isActive == true) {
                refreshTriggers.trySend(Unit)
                return START_STICKY
            }
            stopSelf(startId)
            return START_NOT_STICKY
        }

        startOngoingCountdown()
        return START_STICKY
    }

    private fun startOngoingCountdown() {
        countdownJob?.cancel()
        lastPosted = null
        postingEnabled = true
        val session = beginRunningSession()
        countdownJob = serviceScope.launch {
            combine(
                preferences.isOngoingNotificationEnabled,
                preferences.selectedCity,
                preferences.calculationMethod,
                preferences.asrJuristic,
                preferences.ihtiyatMinutes,
                preferences.customOffsets
            ) { args: Array<Any?> ->
                @Suppress("UNCHECKED_CAST")
                OngoingConfig(
                    isEnabled = args[0] as Boolean,
                    city = args[1] as City,
                    method = args[2] as CalculationMethod,
                    juristic = args[3] as AsrJuristic,
                    ihtiyat = args[4] as Int,
                    offsets = args[5] as Map<String, Int>
                )
            }.collectLatest { config ->
                if (!config.isEnabled) {
                    stopOngoingCountdown()
                    return@collectLatest
                }

                // Update notification on prayer boundaries without 1Hz heavy polling loop
                while (isActive) {
                    // "Now" in the CITY's frame of reference: prayer times are city wall times,
                    // so the next-prayer selection must not compare them to the device zone.
                    val now = AlarmTime.cityWallClockNow(timezoneHours = config.city.timezone)
                    val todayPrayerTimes = prayerRepository.calculateForDate(
                        date = now.toLocalDate(),
                        city = config.city,
                        method = config.method,
                        juristic = config.juristic,
                        ihtiyat = config.ihtiyat,
                        offsets = config.offsets
                    )
                    val tomorrowPrayerTimes = prayerRepository.calculateForDate(
                        date = now.toLocalDate().plusDays(1),
                        city = config.city,
                        method = config.method,
                        juristic = config.juristic,
                        ihtiyat = config.ihtiyat,
                        offsets = config.offsets
                    )

                    // Shared polar-aware selector (PrayerTimes.getNextPrayerTarget): skips
                    // invalid Subuh/Isya and rolls over to tomorrow's first valid major —
                    // identical to the scheduler's arming filter by construction.
                    val (nextPrayerType, nextPrayerTime, targetDateTime) =
                        todayPrayerTimes.getNextPrayerTarget(now, tomorrowPrayerTimes)

                    // Convert using the CITY's fixed offset — never the device zone.
                    val targetEpochMillis = AlarmTime.epochMillisForCity(targetDateTime, config.city.timezone)
                    val cityMidnightEpochMillis = AlarmTime.epochMillisForCity(
                        now.toLocalDate().plusDays(1).atStartOfDay(),
                        config.city.timezone
                    )
                    val nextRefreshEpochMillis = nextOngoingRefreshEpochMillis(
                        targetEpochMillis = targetEpochMillis,
                        cityMidnightEpochMillis = cityMidnightEpochMillis
                    )
                    val prayerDisplayName = nextPrayerType.displayName
                    val formattedPrayerTime = nextPrayerTime.format(PrayerTimes.HM_FORMATTER)
                    // After today's last valid major the target is TOMORROW's slot — label it,
                    // or the countdown reads as today's already-passed prayer.
                    val targetIsTomorrow = targetDateTime.toLocalDate() != now.toLocalDate()
                    val displayNameWithDay = if (targetIsTomorrow) "$prayerDisplayName (Besok)" else prayerDisplayName

                    updateNotification(
                        title = "Menuju $displayNameWithDay ($formattedPrayerTime ${AlarmTime.timezoneLabel(config.city.timezone)})",
                        content = "${config.city.name} • Shollu Pengingat Sholat",
                        subText = "Hitung Mundur Sholat",
                        targetEpochMillis = targetEpochMillis,
                        nextRefreshEpochMillis = nextRefreshEpochMillis,
                        session = session
                    )

                    // Real-instant countdown: sleep until the earlier of the prayer boundary
                    // and city midnight (so "(Besok)" clears at midnight with no hourly polling).
                    // Wakes early only on prayer alarm fire, clock/timezone jump, or Doze screen-on.
                    val durationMillis = nextRefreshEpochMillis - System.currentTimeMillis()
                    val sleepMillis = computeBoundarySleepMillis(durationMillis)
                    withTimeoutOrNull(sleepMillis) {
                        refreshTriggers.receive()
                    }
                }
            }
        }
    }

    private fun updateNotification(
        title: String,
        content: String,
        subText: String,
        targetEpochMillis: Long,
        nextRefreshEpochMillis: Long,
        session: Int
    ) {
        if (!postingEnabled) return
        val nowWall = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        val nowUptime = SystemClock.uptimeMillis()
        val prev = lastPosted
        val clockDrift = if (prev != null) {
            (nowWall - prev.postedWallMillis) - (nowElapsed - prev.postedElapsedMillis)
        } else {
            0L
        }
        if (!shouldRepostOngoingNotification(
                lastTargetEpochMillis = prev?.targetEpochMillis,
                lastTitle = prev?.title,
                newTargetEpochMillis = targetEpochMillis,
                newTitle = title,
                clockDriftMillis = clockDrift
            )
        ) {
            // Advance ONLY the sleep-check anchors (and nextRefreshEpochMillis), preserving
            // postedWallMillis/postedElapsedMillis so cumulative clock drift against SystemUI's
            // live Chronometer base is never masked across skipped refreshes.
            lastPosted = prev?.copy(
                nextRefreshEpochMillis = nextRefreshEpochMillis,
                sleepCheckElapsedMillis = nowElapsed,
                sleepCheckUptimeMillis = nowUptime
            )
            return
        }

        // Swipe is off: chrome.ongoing + no deleteIntent (NotificationCompat.setOngoing /
        // setDeleteIntent; FGS still startForeground + FOREGROUND_SERVICE_TYPE_SPECIAL_USE).
        val chrome = ongoingCountdownChrome()
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_prayer)
            .setOngoing(chrome.ongoing)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW) // Quiet ongoing status, stays docked
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openAppPendingIntent)
            .addAction(
                R.drawable.ic_notification_prayer,
                "Matikan",
                dismissPendingIntent
            )
        if (chrome.attachSwipeDeleteIntent) {
            builder.setDeleteIntent(dismissPendingIntent)
        }

        val notification = if (USE_REMOTE_COUNTDOWN) {
            // Big self-ticking countdown: the system Chronometer counts down to the
            // target epoch on its own — the service keeps its prayer-boundary update
            // cadence, no per-second work added. Sanitized to the system template
            // chrome on Android 12+; only the content views are ours.
            val views = android.widget.RemoteViews(packageName, R.layout.notification_ongoing_countdown)
            views.setTextViewText(R.id.prayer_label, title)
            // Chronometer.base lives in the SystemClock.elapsedRealtime() frame, NOT in
            // epoch millis — a raw epoch base renders the age of the epoch (days in the
            // hundreds of thousands). Translate the target into the uptime frame.
            val chronometerBase = nowElapsed + (targetEpochMillis - nowWall)
            views.setChronometer(R.id.countdown, chronometerBase, null, false)
            views.setChronometerCountDown(R.id.countdown, true)
            // setChronometer only binds base/format — the chronometer still needs to be
            // STARTED, via its @RemotableViewMethod setStarted(boolean) (hidden but
            // reachable through RemoteViews reflection actions; start() is not).
            views.setBoolean(R.id.countdown, "setStarted", true)
            // DecoratedCustomViewStyle keeps the system chrome AND the action row around
            // the custom content — without it the custom views replace the whole
            // template and "Matikan" never renders.
            builder.setStyle(NotificationCompat.DecoratedCustomViewStyle())
            builder.setCustomBigContentView(views).setCustomContentView(views).build()
        } else {
            // Stock fallback (system-rendered chronometer, standard size): kept
            // reachable via USE_REMOTE_COUNTDOWN for a one-const revert.
            builder
                .setContentTitle(title)
                .setContentText(content)
                .setSubText(subText)
                .setWhen(targetEpochMillis)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setShowWhen(true)
                .build()
        }

        if (!postingEnabled) return
        // postingEnabled is only a cheap non-atomic pre-gate; the locked session check
        // below is the authoritative one. A session superseded by stopOngoingCountdown /
        // onDestroy skips its startForeground entirely instead of resurrecting the
        // notification the removal path just took down.
        synchronized(runningLock) {
            if (runningSession == session) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                lastPosted = PostedOngoingState(
                    targetEpochMillis = targetEpochMillis,
                    nextRefreshEpochMillis = nextRefreshEpochMillis,
                    title = title,
                    postedWallMillis = nowWall,
                    postedElapsedMillis = nowElapsed,
                    sleepCheckElapsedMillis = nowElapsed,
                    sleepCheckUptimeMillis = nowUptime
                )
                _isRunning.value = true
            }
        }
    }

    private fun stopOngoingCountdown() {
        postingEnabled = false
        countdownJob?.cancel()
        lastPosted = null
        // Same lock as the post path: the session bump + notification removal happen
        // atomically against updateNotification's session check + startForeground.
        synchronized(runningLock) {
            publishStopped()
            stopForeground(STOP_FOREGROUND_REMOVE)
        }
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Hitung Mundur di Bilah Status",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Notifikasi status bar persisten hitung mundur sholat berikutnya"
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        if (activeInstance === this) {
            activeInstance = null
        }
        postingEnabled = false
        countdownJob?.cancel()
        lastPosted = null
        refreshTriggers.close()
        try {
            unregisterReceiver(systemEventReceiver)
        } catch (_: Exception) {
            // Receiver was never registered or already unregistered.
        }
        synchronized(runningLock) {
            publishStopped()
            try {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } catch (_: Exception) {
                // Already torn down, or never started as FGS.
            }
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .cancel(NOTIFICATION_ID)
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
