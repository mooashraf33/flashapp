package expo.modules.flashalert

import android.content.Context
import android.content.SharedPreferences
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log

class NotificationListener : NotificationListenerService() {
    companion object {
        const val PREFS_NAME = "FlashAlertPrefs"
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        val prefs = applicationContext.getSharedPreferences("FlashPrefs", Context.MODE_PRIVATE)
        val serviceEnabled = prefs.getBoolean("service_enabled", true)
        val notifsEnabled = prefs.getBoolean("notifs_enabled", true)

        if (!serviceEnabled || !notifsEnabled) return

        val packageName = sbn.packageName
        // Check if it's messaging/notification app (SMS, WhatsApp, Telegram, Gmail, etc.)
        // We can trigger for notifications except system/our own app
        if (packageName == applicationContext.packageName) return

        Log.d("NotificationListener", "Notification received from: $packageName")
        FlashService.triggerLightningBurst(applicationContext, 2)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
    }
}
