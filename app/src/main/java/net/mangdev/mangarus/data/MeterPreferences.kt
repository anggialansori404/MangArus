package net.mangdev.mangarus.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import net.mangdev.mangarus.ui.theme.ThemeMode

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mangarus_prefs")

data class AppPreferences(
    val meterEnabled: Boolean = true,
    val statusBarEnabled: Boolean = true,
    val persistentNotifEnabled: Boolean = true,
    val screenOnOnly: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)

class MeterPreferences(private val context: Context) {

    val preferences: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            meterEnabled = prefs[KEY_METER_ENABLED] ?: true,
            statusBarEnabled = prefs[KEY_STATUS_BAR_ENABLED] ?: true,
            persistentNotifEnabled = prefs[KEY_PERSISTENT_NOTIF_ENABLED] ?: true,
            screenOnOnly = prefs[KEY_SCREEN_ON_ONLY] ?: true,
            themeMode = prefs[KEY_THEME_MODE]?.let { raw ->
                ThemeMode.entries.firstOrNull { it.name == raw }
            } ?: ThemeMode.SYSTEM,
        )
    }

    suspend fun setMeterEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_METER_ENABLED] = enabled }
    }

    suspend fun setStatusBarEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_STATUS_BAR_ENABLED] = enabled }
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

    companion object {
        private val KEY_METER_ENABLED = booleanPreferencesKey("meter_enabled")
        private val KEY_STATUS_BAR_ENABLED = booleanPreferencesKey("status_bar_enabled")
        private val KEY_PERSISTENT_NOTIF_ENABLED = booleanPreferencesKey("persistent_notif_enabled")
        private val KEY_SCREEN_ON_ONLY = booleanPreferencesKey("screen_on_only")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
    }
}
