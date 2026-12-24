package expo.modules.flashalert

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition

class FlashAlertModule : Module() {
    override fun definition() = ModuleDefinition {
        Name("FlashAlert")

        Function("testFlash") {
            val context = appContext.reactContext ?: return@Function false
            FlashService.triggerLightningBurst(context, 3)
            return@Function true
        }

        Function("setSettings") { enabled: Boolean, callsEnabled: Boolean, notifsEnabled: Boolean ->
            val context = appContext.reactContext ?: return@Function false
            val prefs = context.getSharedPreferences("FlashPrefs", Context.MODE_PRIVATE)
            prefs.edit()
                .putBoolean("service_enabled", enabled)
                .putBoolean("calls_enabled", callsEnabled)
                .putBoolean("notifs_enabled", notifsEnabled)
                .apply()
            return@Function true
        }

        Function("checkPermissions") {
            val context = appContext.reactContext ?: return@Function mapOf(
                "camera" to false,
                "phoneState" to false,
                "notificationListener" to false,
                "batteryOptimization" to false,
                "service_enabled" to false,
                "calls_enabled" to false,
                "notifs_enabled" to false
            )

            val camera = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
            val phoneState = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
            
            val notifListenerSet = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            val notifListener = notifListenerSet != null && notifListenerSet.contains(context.packageName)

            val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val batteryOpt = powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: false

            val prefs = context.getSharedPreferences("FlashPrefs", Context.MODE_PRIVATE)
            val serviceEnabled = prefs.getBoolean("service_enabled", true)
            val callsEnabled = prefs.getBoolean("calls_enabled", true)
            val notifsEnabled = prefs.getBoolean("notifs_enabled", true)

            return@Function mapOf(
                "camera" to camera,
                "phoneState" to phoneState,
                "notificationListener" to notifListener,
                "batteryOptimization" to batteryOpt,
                "service_enabled" to serviceEnabled,
                "calls_enabled" to callsEnabled,
                "notifs_enabled" to notifsEnabled
            )
        }

        Function("requestNotificationAccess") {
            val context = appContext.reactContext ?: return@Function Unit
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }

        Function("requestNotificationListenerAccess") {
            val context = appContext.reactContext ?: return@Function Unit
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }

        Function("requestPhoneStatePermission") {
            // Handled via React Native permissions request or intent
            val activity = appContext.currentActivity ?: return@Function Unit
            androidx.core.app.ActivityCompat.requestPermissions(
                activity,
                arrayOf(Manifest.permission.READ_PHONE_STATE, Manifest.permission.READ_CALL_LOG),
                101
            )
        }

        Function("requestCameraPermission") {
            val activity = appContext.currentActivity ?: return@Function Unit
            androidx.core.app.ActivityCompat.requestPermissions(
                activity,
                arrayOf(Manifest.permission.CAMERA),
                102
            )
        }

        Function("requestIgnoreBatteryOptimizations") {
            val context = appContext.reactContext ?: return@Function Unit
            try {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (e: Exception) {
                val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }
}