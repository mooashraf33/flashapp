package expo.modules.flashalert

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED || intent?.action == "android.intent.action.QUICKBOOT_POWER_ON") {
            Log.d("BootReceiver", "Device booted, restarting flash service")
            val prefs = context.getSharedPreferences("FlashPrefs", Context.MODE_PRIVATE)
            val serviceEnabled = prefs.getBoolean("service_enabled", true)
            val callsEnabled = prefs.getBoolean("calls_enabled", true)

            if (serviceEnabled && callsEnabled) {
                FlashService.startCallFlashing(context)
            }
        }
    }
}
