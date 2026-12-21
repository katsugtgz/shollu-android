package com.ebsoft.shollu.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.ebsoft.shollu.data.model.*
import com.ebsoft.shollu.data.update.CachedRelease
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

/**
 * Atomic single-read snapshot of every preference needed by background schedulers,
 * the Glance widget, and cold-start boot paths. Eliminates 6-8 sequential DataStore
 * Flow subscriptions per run and prevents torn mid-write snapshots.
 */
data class SchedulePrefsSnapshot(
    val city: City,
    val calculationMethod: CalculationMethod,
    val asrJuristic: AsrJuristic,
    val ihtiyatMinutes: Int,
    val hijriAdjustment: Int,
    val customOffsets: Map<String, Int>,
    val isPrePrayerAlertEnabled: Boolean,
    val prePrayerMinutes: Int,
    val themeMode: ThemeMode,
    val isOngoingNotificationEnabled: Boolean,
    val isSelectedCityGps: Boolean,
    val alarmArmFingerprint: String?,
    val reminderArmFingerprint: String?
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "shollu_settings",
    corruptionHandler = ReplaceFileCorruptionHandler(
        produceNewData = { emptyPreferences() }
    )
)

class SholluPreferences(private val context: Context) {

    companion object {
        val SELECTED_CITY_NAME = stringPreferencesKey("selected_city_name")
        val SELECTED_LATITUDE = doublePreferencesKey("selected_latitude")
        val SELECTED_LONGITUDE = doublePreferencesKey("selected_longitude")
        val SELECTED_ELEVATION = doublePreferencesKey("selected_elevation")
        val SELECTED_TIMEZONE = doublePreferencesKey("selected_timezone")

        /**
         * True when the selected city came from GPS: its stored timezone is a one-time DST
         * snapshot of the device offset and must be re-derived on ACTION_TIMEZONE_CHANGED.
         * Fixed-list cities keep their canonical zone and are never re-derived.
         */
        val SELECTED_CITY_IS_GPS = booleanPreferencesKey("selected_city_is_gps")

        /** Seeded-once marker for the default preset reminders (see SholluDatabase.seedPlan). */
        val DEFAULT_PRESETS_SEEDED = booleanPreferencesKey("default_presets_seeded")

        /** Last applied [com.ebsoft.shollu.data.db.SholluDatabase.PRESET_CATALOG_GENERATION]. */
        val PRESET_CATALOG_GENERATION = intPreferencesKey("preset_catalog_generation")

        /**
         * Fingerprint of the last COMPLETED prayer-fleet arm pass
         * (see AlarmScheduler.armingFingerprint). Absent = never armed since install (or the
         * DataStore was recreated) — the next arm must run, never skip.
         */
        val ALARM_ARM_FINGERPRINT = stringPreferencesKey("alarm_arm_fingerprint")

        /** Same contract as [ALARM_ARM_FINGERPRINT], for the agenda-reminder fleet. */
        val REMINDER_ARM_FINGERPRINT = stringPreferencesKey("reminder_arm_fingerprint")

        val CALCULATION_METHOD = stringPreferencesKey("calculation_method")
        val ASR_JURISTIC = stringPreferencesKey("asr_juristic")
        val IHTIYAT_MINUTES = intPreferencesKey("ihtiyat_minutes")
        val HIJRI_ADJUSTMENT = intPreferencesKey("hijri_adjustment")

        val ONGOING_NOTIFICATION = booleanPreferencesKey("ongoing_notification_enabled")
        val MAX_VIBRATION = booleanPreferencesKey("max_vibration_enabled")
        val PRE_PRAYER_ALERT = booleanPreferencesKey("pre_prayer_alert_enabled")
        val PRE_PRAYER_MINUTES = intPreferencesKey("pre_prayer_minutes")
        val IQOMAH_COUNTDOWN = booleanPreferencesKey("iqomah_countdown_enabled")
        val IQOMAH_MINUTES = intPreferencesKey("iqomah_minutes")

        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_LANGUAGE = stringPreferencesKey("app_language")

        // Custom Per-Prayer Adjustments
        val OFFSET_SUBUH = intPreferencesKey("offset_subuh")
        val OFFSET_DZUHUR = intPreferencesKey("offset_dzuhur")
        val OFFSET_ASHAR = intPreferencesKey("offset_ashar")
        val OFFSET_MAGHRIB = intPreferencesKey("offset_maghrib")
        val OFFSET_ISYA = intPreferencesKey("offset_isya")

        val UPDATE_LAST_CHECK_EPOCH = longPreferencesKey("update_last_check_epoch")
        val UPDATE_ETAG = stringPreferencesKey("update_etag")
        val UPDATE_SNOOZED_TAG = stringPreferencesKey("update_snoozed_tag")
        val UPDATE_SNOOZED_UNTIL = longPreferencesKey("update_snoozed_until")
        val UPDATE_CACHED_TAG = stringPreferencesKey("update_cached_tag")
        val UPDATE_CACHED_APK_URL = stringPreferencesKey("update_cached_apk_url")
        val UPDATE_CACHED_APK_SIZE = longPreferencesKey("update_cached_apk_size")
        val UPDATE_CACHED_DIGEST = stringPreferencesKey("update_cached_digest")
    }

    private val safeDataStore: Flow<Preferences> = context.dataStore.data.catch { exception ->
        if (exception is IOException) {
            emit(emptyPreferences())
        } else {
            throw exception
        }
    }

    private fun Preferences.toCity(): City = City(
        name = this[SELECTED_CITY_NAME] ?: "Jakarta (DKI Jakarta)",
        province = "DKI Jakarta",
        country = "Indonesia",
        latitude = this[SELECTED_LATITUDE] ?: -6.2088,
        longitude = this[SELECTED_LONGITUDE] ?: 106.8456,
        elevation = this[SELECTED_ELEVATION] ?: 8.0,
        timezone = this[SELECTED_TIMEZONE] ?: 7.0
    )

    private fun Preferences.toCalculationMethod(): CalculationMethod {
        val name = this[CALCULATION_METHOD] ?: CalculationMethod.KEMENAG_RI.name
        return try { CalculationMethod.valueOf(name) } catch (_: Exception) { CalculationMethod.KEMENAG_RI }
    }

    private fun Preferences.toAsrJuristic(): AsrJuristic {
        val name = this[ASR_JURISTIC] ?: AsrJuristic.STANDARD.name
        return try { AsrJuristic.valueOf(name) } catch (_: Exception) { AsrJuristic.STANDARD }
    }

    private fun Preferences.toThemeMode(): ThemeMode {
        val name = this[THEME_MODE] ?: ThemeMode.EMERALD.name
        return try { ThemeMode.valueOf(name) } catch (_: Exception) { ThemeMode.EMERALD }
    }

    private fun Preferences.toCustomOffsets(): Map<String, Int> = mapOf(
        "SUBUH" to (this[OFFSET_SUBUH] ?: 0),
        "DZUHUR" to (this[OFFSET_DZUHUR] ?: 0),
        "ASHAR" to (this[OFFSET_ASHAR] ?: 0),
        "MAGHRIB" to (this[OFFSET_MAGHRIB] ?: 0),
        "ISYA" to (this[OFFSET_ISYA] ?: 0)
    )

    val selectedCity: Flow<City> = safeDataStore.mapDistinct { it.toCity() }

    val calculationMethod: Flow<CalculationMethod> = safeDataStore.mapDistinct { it.toCalculationMethod() }

    val asrJuristic: Flow<AsrJuristic> = safeDataStore.mapDistinct { it.toAsrJuristic() }

    val ihtiyatMinutes: Flow<Int> = safeDataStore.mapDistinct { prefs ->
        prefs[IHTIYAT_MINUTES] ?: 2
    }

    val hijriAdjustment: Flow<Int> = safeDataStore.mapDistinct { prefs ->
        prefs[HIJRI_ADJUSTMENT] ?: 0
    }

    val isOngoingNotificationEnabled: Flow<Boolean> = safeDataStore.mapDistinct { prefs ->
        prefs[ONGOING_NOTIFICATION] ?: true
    }

    val isMaxVibrationEnabled: Flow<Boolean> = safeDataStore.mapDistinct { prefs ->
        prefs[MAX_VIBRATION] ?: true
    }

    val isPrePrayerAlertEnabled: Flow<Boolean> = safeDataStore.mapDistinct { prefs ->
        prefs[PRE_PRAYER_ALERT] ?: true
    }

    val prePrayerMinutes: Flow<Int> = safeDataStore.mapDistinct { prefs ->
        prefs[PRE_PRAYER_MINUTES] ?: 10
    }

    val isIqomahCountdownEnabled: Flow<Boolean> = safeDataStore.mapDistinct { prefs ->
        prefs[IQOMAH_COUNTDOWN] ?: true
    }

    val iqomahMinutes: Flow<Int> = safeDataStore.mapDistinct { prefs ->
        prefs[IQOMAH_MINUTES] ?: 10
    }

    val themeMode: Flow<ThemeMode> = safeDataStore.mapDistinct { it.toThemeMode() }

    val appLanguage: Flow<AppLanguage> = safeDataStore.mapDistinct { prefs ->
        val name = prefs[APP_LANGUAGE] ?: AppLanguage.INDONESIAN.name
        try { AppLanguage.valueOf(name) } catch (e: Exception) { AppLanguage.INDONESIAN }
    }

    val customOffsets: Flow<Map<String, Int>> = safeDataStore.mapDistinct { it.toCustomOffsets() }

    /** True when the selected city was GPS-derived (offset from lat/lon via GpsOffset). */
    val isSelectedCityGps: Flow<Boolean> = safeDataStore.mapDistinct { prefs ->
        prefs[SELECTED_CITY_IS_GPS] ?: false
    }

    /** Seeded-once marker: true once default presets have been seeded (successfully). */
    val defaultPresetsSeeded: Flow<Boolean> = safeDataStore.mapDistinct { prefs ->
        prefs[DEFAULT_PRESETS_SEEDED] ?: false
    }

    /**
     * Read all schedule/widget/boot preferences from ONE single DataStore emission.
     * Reuses the same mappers as the individual Flows so defaults can never drift.
     */
    suspend fun readScheduleSnapshot(): SchedulePrefsSnapshot {
        val prefs = safeDataStore.first()
        return SchedulePrefsSnapshot(
            city = prefs.toCity(),
            calculationMethod = prefs.toCalculationMethod(),
            asrJuristic = prefs.toAsrJuristic(),
            ihtiyatMinutes = prefs[IHTIYAT_MINUTES] ?: 2,
            hijriAdjustment = prefs[HIJRI_ADJUSTMENT] ?: 0,
            customOffsets = prefs.toCustomOffsets(),
            isPrePrayerAlertEnabled = prefs[PRE_PRAYER_ALERT] ?: true,
            prePrayerMinutes = prefs[PRE_PRAYER_MINUTES] ?: 10,
            themeMode = prefs.toThemeMode(),
            isOngoingNotificationEnabled = prefs[ONGOING_NOTIFICATION] ?: true,
            isSelectedCityGps = prefs[SELECTED_CITY_IS_GPS] ?: false,
            alarmArmFingerprint = prefs[ALARM_ARM_FINGERPRINT],
            reminderArmFingerprint = prefs[REMINDER_ARM_FINGERPRINT]
        )
    }

    /** 0 if unset. [ensureDefaultPresets] treats 0+seeded as generation 1. */
    val presetCatalogGeneration: Flow<Int> = safeDataStore.mapDistinct { prefs ->
        prefs[PRESET_CATALOG_GENERATION] ?: 0
    }

    val updateLastCheckEpoch: Flow<Long> = safeDataStore.mapDistinct { prefs ->
        prefs[UPDATE_LAST_CHECK_EPOCH] ?: 0L
    }

    val updateEtag: Flow<String?> = safeDataStore.mapDistinct { prefs ->
        prefs[UPDATE_ETAG]
    }

    val updateSnoozedTag: Flow<String?> = safeDataStore.mapDistinct { prefs ->
        prefs[UPDATE_SNOOZED_TAG]
    }

    val updateSnoozedUntilEpoch: Flow<Long> = safeDataStore.mapDistinct { prefs ->
        prefs[UPDATE_SNOOZED_UNTIL] ?: 0L
    }

    val updateCachedRelease: Flow<CachedRelease?> = safeDataStore.mapDistinct { prefs ->
        val tag = prefs[UPDATE_CACHED_TAG]
        val url = prefs[UPDATE_CACHED_APK_URL]
        val size = prefs[UPDATE_CACHED_APK_SIZE]
        if (tag.isNullOrBlank() || url.isNullOrBlank() || size == null) {
            null
        } else {
            CachedRelease(tag, url, size, prefs[UPDATE_CACHED_DIGEST].orEmpty())
        }
    }

    /**
     * Fingerprint of the last COMPLETED prayer-fleet arm pass; null until the first
     * successful sweep persists one. Written only by AlarmScheduler, only after its
     * arm-or-cancel sweep finished.
     */
    val alarmArmFingerprint: Flow<String?> = safeDataStore.mapDistinct { prefs ->
        prefs[ALARM_ARM_FINGERPRINT]
    }

    /** Same contract as [alarmArmFingerprint], for the agenda-reminder fleet. */
    val reminderArmFingerprint: Flow<String?> = safeDataStore.mapDistinct { prefs ->
        prefs[REMINDER_ARM_FINGERPRINT]
    }

    /**
     * Persist the selected city. [isGps] marks a GPS-derived city (`GpsOffset` from coordinates,
     * re-derived on TIMEZONE_CHANGED); fixed-list selections keep the default false.
     */
    suspend fun updateCity(city: City, isGps: Boolean = false) {
        context.dataStore.edit { prefs ->
            prefs[SELECTED_CITY_NAME] = city.name
            prefs[SELECTED_LATITUDE] = city.latitude
            prefs[SELECTED_LONGITUDE] = city.longitude
            prefs[SELECTED_ELEVATION] = city.elevation
            prefs[SELECTED_TIMEZONE] = city.timezone
            prefs[SELECTED_CITY_IS_GPS] = isGps
        }
    }

    /** Write the seeded-once marker after a successful default-preset seeding. */
    suspend fun markDefaultPresetsSeeded() {
        context.dataStore.edit { prefs ->
            prefs[DEFAULT_PRESETS_SEEDED] = true
        }
    }

    suspend fun setPresetCatalogGeneration(generation: Int) {
        context.dataStore.edit { prefs ->
            prefs[PRESET_CATALOG_GENERATION] = generation
        }
    }

    /**
     * Record the prayer fleet's armed fingerprint. Only AlarmScheduler writes this, and only
     * AFTER a completed arm-or-cancel sweep — a mid-sweep crash must leave the previous value
     * so the next run re-arms instead of skipping on a stale "armed" marker.
     */
    suspend fun setAlarmArmFingerprint(value: String) {
        context.dataStore.edit { prefs ->
            prefs[ALARM_ARM_FINGERPRINT] = value
        }
    }

    /** Same ordering contract as [setAlarmArmFingerprint], for the reminder fleet. */
    suspend fun setReminderArmFingerprint(value: String) {
        context.dataStore.edit { prefs ->
            prefs[REMINDER_ARM_FINGERPRINT] = value
        }
    }

    suspend fun updateCalculationMethod(method: CalculationMethod) {
        context.dataStore.edit { prefs ->
            prefs[CALCULATION_METHOD] = method.name
        }
    }

    suspend fun updateAsrJuristic(juristic: AsrJuristic) {
        context.dataStore.edit { prefs ->
            prefs[ASR_JURISTIC] = juristic.name
        }
    }

    /**
     * Atomic stepper read-modify-write (cubic #23 round 2): the delta is applied to the
     * PERSISTED value inside a single [edit] transform, and DataStore serializes edit
     * transforms — so rapid taps and recreated-Activity instances can never lose an
     * increment, unlike compute-then-write from a composition snapshot.
     */
    suspend fun incrementIhtiyatMinutes(delta: Int) {
        context.dataStore.edit { prefs ->
            val current = prefs[IHTIYAT_MINUTES] ?: 2
            // Long sum before clamping: an overflowing delta must clamp, not wrap.
            prefs[IHTIYAT_MINUTES] = (current.toLong() + delta).coerceIn(0, 10).toInt()
        }
    }

    /** Atomic stepper RMW for the Hijri adjustment, clamped to -2..2. See [incrementIhtiyatMinutes]. */
    suspend fun incrementHijriAdjustment(delta: Int) {
        context.dataStore.edit { prefs ->
            val current = prefs[HIJRI_ADJUSTMENT] ?: 0
            prefs[HIJRI_ADJUSTMENT] = (current.toLong() + delta).coerceIn(-2, 2).toInt()
        }
    }

    suspend fun setOngoingNotificationEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[ONGOING_NOTIFICATION] = enabled
        }
    }

    suspend fun setMaxVibrationEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[MAX_VIBRATION] = enabled
        }
    }

    suspend fun setPrePrayerAlert(enabled: Boolean, minutes: Int = 10) {
        context.dataStore.edit { prefs ->
            prefs[PRE_PRAYER_ALERT] = enabled
            prefs[PRE_PRAYER_MINUTES] = minutes
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[THEME_MODE] = mode.name
        }
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[APP_LANGUAGE] = language.name
        }
    }

    suspend fun stampUpdateCheck(epochMs: Long, etag: String?) {
        context.dataStore.edit { prefs ->
            prefs[UPDATE_LAST_CHECK_EPOCH] = epochMs
            if (etag.isNullOrBlank()) prefs.remove(UPDATE_ETAG) else prefs[UPDATE_ETAG] = etag
        }
    }

    suspend fun recordUpdateCheck(
        epochMs: Long,
        etag: String?,
        cachedTag: String?,
        cachedUrl: String?,
        cachedSize: Long?,
        cachedDigest: String?
    ) {
        context.dataStore.edit { prefs ->
            prefs[UPDATE_LAST_CHECK_EPOCH] = epochMs
            if (etag.isNullOrBlank()) prefs.remove(UPDATE_ETAG) else prefs[UPDATE_ETAG] = etag
            if (cachedTag.isNullOrBlank() || cachedUrl.isNullOrBlank() || cachedSize == null) {
                prefs.remove(UPDATE_CACHED_TAG)
                prefs.remove(UPDATE_CACHED_APK_URL)
                prefs.remove(UPDATE_CACHED_APK_SIZE)
                prefs.remove(UPDATE_CACHED_DIGEST)
            } else {
                prefs[UPDATE_CACHED_TAG] = cachedTag
                prefs[UPDATE_CACHED_APK_URL] = cachedUrl
                prefs[UPDATE_CACHED_APK_SIZE] = cachedSize
                prefs[UPDATE_CACHED_DIGEST] = cachedDigest.orEmpty()
            }
        }
    }

    suspend fun snoozeUpdateTag(tagName: String, untilEpochMs: Long) {
        context.dataStore.edit { prefs ->
            prefs[UPDATE_SNOOZED_TAG] = tagName
            prefs[UPDATE_SNOOZED_UNTIL] = untilEpochMs
        }
    }

    suspend fun setPrayerOffset(prayerKey: String, offsetMinutes: Int) {
        context.dataStore.edit { prefs ->
            when (prayerKey) {
                "SUBUH" -> prefs[OFFSET_SUBUH] = offsetMinutes
                "DZUHUR" -> prefs[OFFSET_DZUHUR] = offsetMinutes
                "ASHAR" -> prefs[OFFSET_ASHAR] = offsetMinutes
                "MAGHRIB" -> prefs[OFFSET_MAGHRIB] = offsetMinutes
                "ISYA" -> prefs[OFFSET_ISYA] = offsetMinutes
            }
        }
    }
}

/**
 * DataStore emits the full snapshot on any key write. Without distinctUntilChanged,
 * unrelated toggles (theme, vibration, …) retrigger every mapped Flow, which then
 * restarts combine collectors (todayPrayerTimes, ongoing notification, dropzone).
 */
private fun <T> Flow<Preferences>.mapDistinct(transform: (Preferences) -> T): Flow<T> =
    map(transform).distinctUntilChanged()
