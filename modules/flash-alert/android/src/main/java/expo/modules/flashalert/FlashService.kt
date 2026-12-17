package expo.modules.flashalert

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat

object FlashService {
    private const val TAG = "FlashService"
    private var isFlashing = false
    private val handler = Handler(Looper.getMainLooper())

    fun canFlash(context: Context): Boolean {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val ringerMode = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
        return ringerMode == AudioManager.RINGER_MODE_NORMAL
    }

    // Blocking: 2 quick flashes. Call from a background thread only.
    fun doBurst(context: Context) {
        try {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            val cameraId = cameraManager?.cameraIdList?.get(0)
            if (cameraId != null && cameraManager != null) {
                for (i in 0 until 2) {
                    try {
                        cameraManager.setTorchMode(cameraId, true)
                        Thread.sleep(50)
                        cameraManager.setTorchMode(cameraId, false)
                        Thread.sleep(50)
                    } catch (e: InterruptedException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e(TAG, "Error flashing torch ON/OFF", e)
                    }
                }
            }
        } finally {
            turnOffTorch(context)
        }
    }

    fun triggerLightningBurst(context: Context, burstCount: Int = 1) {
        if (!canFlash(context)) {
            Log.d(TAG, "Skipping flash: Device is in Silent, Vibrate, or DND mode.")
            return
        }
        if (isFlashing) return
        isFlashing = true

        Thread {
            try {
                doBurst(context)
            } catch (e: Exception) {
                Log.e(TAG, "Error in lightning flash", e)
            } finally {
                isFlashing = false
            }
        }.start()
    }

    fun turnOffTorch(context: Context) {
        try {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            val cameraId = cameraManager?.cameraIdList?.get(0)
            if (cameraId != null && cameraManager != null) {
                cameraManager.setTorchMode(cameraId, false)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error turning off torch", e)
        }
    }

    private var callFlashRunning = false
    private var callFlashRunnable: Runnable? = null

    fun startCallFlashing(context: Context) {
        if (!canFlash(context)) return
        val appContext = context.applicationContext
        try {
            ContextCompat.startForegroundService(
                appContext,
                Intent(appContext, CallFlashService::class.java)
            )
        } catch (e: Exception) {
            Log.e(TAG, "Foreground service failed, using fallback", e)
            startFallback(appContext)
        }
    }

    fun stopCallFlashing(context: Context) {
        val appContext = context.applicationContext
        try {
            appContext.stopService(Intent(appContext, CallFlashService::class.java))
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping service", e)
        }
        callFlashRunning = false
        callFlashRunnable?.let { handler.removeCallbacks(it) }
    }

    private fun startFallback(context: Context) {
        if (callFlashRunning) return
        callFlashRunning = true
        val runnable = object : Runnable {
            override fun run() {
                if (!callFlashRunning) return
                triggerLightningBurst(context, 1)
                handler.postDelayed(this, 3000)
            }
        }
        callFlashRunnable = runnable
        handler.post(runnable)
    }
}