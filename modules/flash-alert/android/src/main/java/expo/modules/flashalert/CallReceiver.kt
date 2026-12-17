package expo.modules.flashalert

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import android.util.Log

class CallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == TelephonyManager.ACTION_PHONE_STATE_CHANGED) {
            val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
            val prefs = context.getSharedPreferences("FlashPrefs", Context.MODE_PRIVATE)
            val serviceEnabled = prefs.getBoolean("service_enabled", true)
            val callsEnabled = prefs.getBoolean("calls_enabled", true)

            if (!serviceEnabled || !callsEnabled) return

            when (state) {
                TelephonyManager.EXTRA_STATE_RINGING -> {
                    Log.d("CallReceiver", "Incoming call ringing...")
                    FlashService.startCallFlashing(context)
                }
                TelephonyManager.EXTRA_STATE_IDLE, TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                    Log.d("CallReceiver", "Call ended or answered. Stopping flash.")
                    FlashService.stopCallFlashing(context)
                }
            }
        }
    }
}
