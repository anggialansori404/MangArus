package net.mangdev.mangarus

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import net.mangdev.mangarus.data.AppPreferences
import net.mangdev.mangarus.data.MeterPreferences
import net.mangdev.mangarus.meter.MeterRepository
import net.mangdev.mangarus.ui.MangArusApp
import net.mangdev.mangarus.ui.theme.MangArusTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val preferences = MeterPreferences(applicationContext)
        setContent {
            val prefs by preferences.preferences.collectAsState(initial = AppPreferences())
            val meterState by MeterRepository.state.collectAsState()

            MangArusTheme(themeMode = prefs.themeMode) {
                MangArusApp(
                    prefs = prefs,
                    meter = meterState,
                    preferences = preferences,
                )
            }
        }
    }
}
