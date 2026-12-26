# Shollu architecture

The [README](../README.md) covers what the app does. This page covers how.

## Layers

```
┌─────────────────────────────────────────────────────────────┐
│                       UI & Widgets                          │
│  (Compose Screens, Glance Widget, Dropzone — no ViewModel)  │
└───────────────┬─────────────────────────────┬───────────────┘
                │ (Clean Seam)                │ (Clean Seam)
┌───────────────▼──────────────┐ ┌────────────▼───────────────┐
│     Repository Interfaces    │ │    System Alarm Schedulers  │
│ - IPrayerRepository          │ │ - AlarmScheduler            │
│ - IReminderRepository        │ │ - ReminderAlarmScheduler    │
│ - SholluPreferences          │ └────────────┬───────────────┘
└───────────────┬──────────────┘              │
                │                             │
┌───────────────▼─────────────────────────────▼───────────────┐
│              Domain calculators                             │
│ - AstroCalculator / GpsOffset / HijriCalendarHelper         │
│   (Android-free)                                            │
│ - QiblaCalculator (SensorManager + spherical trig)          │
└─────────────────────────────────────────────────────────────┘
```

- **Domain Isolation**: Prayer math, GPS offset bands, and Hijri arithmetic in `engine/` stay Android-free. Qibla compass helpers import `SensorManager`.
- **Deep Seams**: Repositories expose Flow interfaces; prefs are concrete `SholluPreferences` (no ViewModel).
- **Tests**: `./gradlew test` runs the JVM suite, including polar latitudes, midnight rollover and alarm request codes. Doze itself is not simulated on the JVM.

## Behaviour in detail

### Persistent Status Bar Countdown
* **Docked Notification Shade Bar**: `setOngoing(true)` non-dismissible notification that cannot be accidentally swiped away by user.
* **Live Countdown Timer**: Real-time seconds countdown until the next prayer (`Menuju Dzuhur 11:58 WIB • 00:42:15 lagi`).
* **Doze Survival**: Foreground `SPECIAL_USE` service + system Chronometer; channel is `IMPORTANCE_LOW` (no DND bypass).
* **Master Switch**: Settings toggle or the notification **Matikan** action. Swipe-dismiss is off (`setOngoing(true)`).

### Maximum-Intensity Vibration Alerting
* **Auditory Silence with Firm Haptics**: Silent notification channel; app-owned waveform at amplitude 255 when the vibrator supports it. Alarm pattern is duty-cycled (`[0, 400, 250, 400, 250, 800, 1900]` ms) so the motor is not pegged for the full 45s cap.
* **Doze & WakeLock Resilient**: Prayer alerts arm with `AlarmManager.setAlarmClock`. API 31+ prompts `SCHEDULE_EXACT_ALARM` when `canScheduleExactAlarms()` is false. WakeLocks are capped at 60s.
* **Lockscreen Alert**: Displays a full-screen alarm overlay on lockscreen with immediate *"Hentikan Getar"* (Stop Vibration) and *"Tunda"* (Snooze) controls.

### Offline Astronomical Engine
* **Hisab never needs internet**: Calculations for Subuh, Terbit, Dhuha, Dzuhur, Ashar, Maghrib, and Isya run completely on-device via Jean Meeus solar ephemeris algorithms.
* **Kemenag RI Standard**: Subuh 20°, Isya 18°, with standard +2 minute safety *Ihtiyat*.
* **Calculation methods**: ten, listed with their angles in `CalculationMethod.kt`.
* **Asr Juristic Rules**: Shafi'i / Maliki / Hanbali (1x shadow) and Hanafi (2x shadow).

### Shollu Islamic Scheduler
* **Sunnah Agenda Presets**:
  * *Surat Al-Kahfi*: Friday morning reminder with hadith context.
  * *Puasa Sunnah Senin & Kamis*: Night-before and Sahur alarms.
  * *Puasa Ayyamul Bidh*: Automatic 13th, 14th, 15th Hijri month notifications.
  * *Sholat Tahajjud (Qiyamullail)*: 45 minutes before Subuh.
  * *Sholat Dhuha*: Daily 08:30 morning reminder.
* **Custom Agenda Creator**: Create unlimited custom one-time or recurring Islamic reminders with custom notes and haptic alerts.

### Offline City Seed + GPS
* Bundled `cities.json` seed: **63** places (55 Indonesian cities across 36 provinces + 8 capitals: Makkah, Madinah, Al-Quds, Kuala Lumpur, Cairo, Istanbul, London, Tokyo) with fixed WIB/WITA/WIT (or local) offsets.
* One-tap GPS: fused location when Play Services exists (lazy client), else `LocationManager`; reverse-geocode for the label; prayer offset from coordinates (`GpsOffset`), not the phone's zone.

### Interactive Qibla Compass & Calendar
* Sensor-fused real-time compass with shortest-angular-delta smoothing (no 360° flip artifacts).
* Accurate Kaaba bearing and distance in km.
* Hijri-Gregorian converter (100-year verified arithmetic) and one-tap Monthly Schedule export to HTML/Text.

### Glance App Widgets & Floating Dropzone
* **Jetpack Glance Widget**: One home-screen provider — next-prayer header plus a five-prayer row (not two separate widgets).
* **Floating Dropzone**: Draggable floating pill overlay for desktop-style experience on Android.

## Stack

- **Language**: Kotlin 2.4.10
- **UI Framework**: Jetpack Compose + Material 3 (Material You Dynamic Theming, Emerald Green, Navy Gold, AMOLED Dark)
- **Database**: Room Database 2.8.4 + KSP
- **Preferences**: Jetpack DataStore
- **Background & Alarms**: `AlarmManager.setAlarmClock` (`SCHEDULE_EXACT_ALARM`, `USE_EXACT_ALARM`), Foreground Services, Coroutines & Flow
- **Widgets**: Jetpack Glance 1.1.1
- **Location**: Google Play Services Location & Android Geocoder
- **Target SDK**: Android 16 (API 36) | **Min SDK**: Android 8.0 (API 26)
