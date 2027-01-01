package net.mangdev.mangarus.data

import androidx.compose.runtime.Immutable

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import net.mangdev.mangarus.meter.SpeedUnit
import net.mangdev.mangarus.ui.theme.ThemeMode

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mangarus_prefs")

enum class StatusBarIconSize(val label: String, val scale: Float) {
    KECIL("Kecil", 0.85f),
    SEDANG("Sedang", 1.0f),
    BESAR("Besar", 1.3f),
    SANGAT_BESAR("Sangat besar", 1.6f),
}

enum class IconMode(val label: String) {
    AUTO("Otomatis"),
    HIDE("Sembunyikan"),
    SHOW("Tampilkan"),
}

@Immutable
data class AppPreferences(
    val onboardingDone: Boolean = true,
    val meterEnabled: Boolean = true,
    val statusBarEnabled: Boolean = true,
    val statusBarIconSize: StatusBarIconSize = StatusBarIconSize.BESAR,
    /** High-importance channel so the icon ranks first among app icons. */
    val statusBarHighPriority: Boolean = true,
    /** Android 16+ Live Update chip; off by default (Boss, 2027-01-01). */
    val liveUpdateEnabled: Boolean = false,
    /** Status-bar icon mode; AUTO hides on ColorOS, SHOW forces normal. */
    val iconMode: IconMode = IconMode.AUTO,
    val statusBarUnit: SpeedUnit = SpeedUnit.MBPS,
    /** Last speedtest result for the widget; 0 timestamp = never tested. */
    val lastSpeedtestDownMbps: Double = 0.0,
    val lastSpeedtestUpMbps: Double = 0.0,
    val lastSpeedtestAtMs: Long = 0L,
    val persistentNotifEnabled: Boolean = true,
    val screenOnOnly: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Manual mobile-data quota in GB. 0.0 means the user has not set one. */
    val quotaGb: Double = 0.0,
    /** Day of month the quota resets, 1..31 (clamped to month length). */
    val quotaResetDay: Int = 1,
    val quotaWarningsEnabled: Boolean = true,
    val autoUpdateCheckEnabled: Boolean = true,
    /** Period key (period-start ISO date) of the last quota warning sent. */
    val lastQuotaWarningPeriod: String = "",
    /** Lowest threshold already warned in that period (20 or 5); 0 = none. */
    val lastQuotaWarningThreshold: Int = 0,
)

class MeterPreferences(private val context: Context) {

    val preferences: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            onboardingDone = prefs[KEY_ONBOARDING_DONE] ?: false,
            meterEnabled = prefs[KEY_METER_ENABLED] ?: true,
            statusBarEnabled = prefs[KEY_STATUS_BAR_ENABLED] ?: true,
            statusBarIconSize = prefs[KEY_STATUS_BAR_ICON_SIZE]?.let { raw ->
                StatusBarIconSize.entries.firstOrNull { it.name == raw }
            } ?: StatusBarIconSize.BESAR,
            statusBarHighPriority = prefs[KEY_STATUS_BAR_HIGH_PRIORITY] ?: true,
            liveUpdateEnabled = prefs[KEY_LIVE_UPDATE_ENABLED] ?: false,
            iconMode = prefs[KEY_ICON_MODE]?.let { raw ->
                IconMode.entries.firstOrNull { it.name == raw }
            } ?: IconMode.AUTO,
            statusBarUnit = prefs[KEY_STATUS_BAR_UNIT]?.let { raw ->
                SpeedUnit.entries.firstOrNull { it.name == raw }
            } ?: SpeedUnit.MBPS,
            lastSpeedtestDownMbps = prefs[KEY_LAST_SPEEDTEST_DOWN] ?: 0.0,
            lastSpeedtestUpMbps = prefs[KEY_LAST_SPEEDTEST_UP] ?: 0.0,
            lastSpeedtestAtMs = prefs[KEY_LAST_SPEEDTEST_AT] ?: 0L,
            persistentNotifEnabled = prefs[KEY_PERSISTENT_NOTIF_ENABLED] ?: true,
            screenOnOnly = prefs[KEY_SCREEN_ON_ONLY] ?: true,
            themeMode = prefs[KEY_THEME_MODE]?.let { raw ->
                ThemeMode.entries.firstOrNull { it.name == raw }
            } ?: ThemeMode.SYSTEM,
            quotaGb = prefs[KEY_QUOTA_GB] ?: 0.0,
            quotaResetDay = (prefs[KEY_QUOTA_RESET_DAY] ?: 1).coerceIn(1, 31),
            quotaWarningsEnabled = prefs[KEY_QUOTA_WARNINGS_ENABLED] ?: true,
            autoUpdateCheckEnabled = prefs[KEY_AUTO_UPDATE_CHECK_ENABLED] ?: true,
            lastQuotaWarningPeriod = prefs[KEY_LAST_QUOTA_WARNING_PERIOD] ?: "",
            lastQuotaWarningThreshold = prefs[KEY_LAST_QUOTA_WARNING_THRESHOLD] ?: 0,
        )
    }

    suspend fun setOnboardingDone() {
        context.dataStore.edit { it[KEY_ONBOARDING_DONE] = true }
    }

    suspend fun setMeterEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_METER_ENABLED] = enabled }
    }

    suspend fun setStatusBarEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_STATUS_BAR_ENABLED] = enabled }
    }

    suspend fun setStatusBarIconSize(size: StatusBarIconSize) {
        context.dataStore.edit { it[KEY_STATUS_BAR_ICON_SIZE] = size.name }
    }

    suspend fun setStatusBarHighPriority(enabled: Boolean) {
        context.dataStore.edit { it[KEY_STATUS_BAR_HIGH_PRIORITY] = enabled }
    }

    suspend fun setLiveUpdateEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_LIVE_UPDATE_ENABLED] = enabled }
    }

    suspend fun setIconMode(mode: IconMode) {
        context.dataStore.edit { it[KEY_ICON_MODE] = mode.name }
    }

    suspend fun setStatusBarUnit(unit: SpeedUnit) {
        context.dataStore.edit { it[KEY_STATUS_BAR_UNIT] = unit.name }
    }

    suspend fun recordSpeedtest(downMbps: Double, upMbps: Double, atMs: Long) {
        context.dataStore.edit {
            it[KEY_LAST_SPEEDTEST_DOWN] = downMbps
            it[KEY_LAST_SPEEDTEST_UP] = upMbps
            it[KEY_LAST_SPEEDTEST_AT] = atMs
        }
    }

    suspend fun setPersistentNotifEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_PERSISTENT_NOTIF_ENABLED] = enabled }
    }

    suspend fun setScreenOnOnly(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SCREEN_ON_ONLY] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun setQuota(quotaGb: Double, resetDay: Int) {
        context.dataStore.edit {
            it[KEY_QUOTA_GB] = quotaGb.coerceAtLeast(0.0)
            it[KEY_QUOTA_RESET_DAY] = resetDay.coerceIn(1, 31)
        }
    }

    suspend fun setQuotaWarningsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_QUOTA_WARNINGS_ENABLED] = enabled }
    }

    suspend fun setAutoUpdateCheckEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AUTO_UPDATE_CHECK_ENABLED] = enabled }
    }

    suspend fun recordQuotaWarning(periodKey: String, threshold: Int) {
        context.dataStore.edit {
            it[KEY_LAST_QUOTA_WARNING_PERIOD] = periodKey
            it[KEY_LAST_QUOTA_WARNING_THRESHOLD] = threshold
        }
    }

    companion object {
        private val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_done_v2")
        private val KEY_METER_ENABLED = booleanPreferencesKey("meter_enabled")
        private val KEY_STATUS_BAR_ENABLED = booleanPreferencesKey("status_bar_enabled")
        private val KEY_STATUS_BAR_ICON_SIZE = stringPreferencesKey("status_bar_icon_size")
        private val KEY_STATUS_BAR_HIGH_PRIORITY =
            booleanPreferencesKey("status_bar_high_priority")
        private val KEY_LIVE_UPDATE_ENABLED =
            booleanPreferencesKey("live_update_enabled")
        private val KEY_ICON_MODE = stringPreferencesKey("icon_mode")
        private val KEY_STATUS_BAR_UNIT = stringPreferencesKey("status_bar_unit")
        private val KEY_LAST_SPEEDTEST_DOWN = doublePreferencesKey("last_speedtest_down")
        private val KEY_LAST_SPEEDTEST_UP = doublePreferencesKey("last_speedtest_up")
        private val KEY_LAST_SPEEDTEST_AT = longPreferencesKey("last_speedtest_at")
        private val KEY_PERSISTENT_NOTIF_ENABLED = booleanPreferencesKey("persistent_notif_enabled")
        private val KEY_SCREEN_ON_ONLY = booleanPreferencesKey("screen_on_only")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_QUOTA_GB = doublePreferencesKey("quota_gb")
        private val KEY_QUOTA_RESET_DAY = intPreferencesKey("quota_reset_day")
        private val KEY_QUOTA_WARNINGS_ENABLED = booleanPreferencesKey("quota_warnings_enabled")
        private val KEY_AUTO_UPDATE_CHECK_ENABLED = booleanPreferencesKey("auto_update_check_enabled")
        private val KEY_LAST_QUOTA_WARNING_PERIOD = stringPreferencesKey("last_quota_warning_period")
        private val KEY_LAST_QUOTA_WARNING_THRESHOLD = intPreferencesKey("last_quota_warning_threshold")
    }
}
