package net.mangdev.mangarus.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import net.mangdev.mangarus.data.MeterPreferences
import net.mangdev.mangarus.meter.UsagePermissionHelper

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = MeterPreferences(appContext).preferences.first()
                if (prefs.meterEnabled &&
                    UsagePermissionHelper.hasNotificationPermission(appContext)) {
                    if (prefs.hideStatusBarIcon || RomDetect.isColorOs()) {
                        ShadeUpdaterService.start(appContext)
                    } else {
                        runCatching { MeterService.start(appContext) }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
