package expo.modules.flashalert

import android.content.Context
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.util.Log

object FlashService {
    private const val TAG = "FlashService"
    private var isFlashing = false
    private val handler = Handler(Looper.getMainLooper())

    fun canFlash(context: Context): Boolean {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val ringerMode = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
        // ONLY trigger if RINGER_MODE_NORMAL
        return ringerMode == AudioManager.RINGER_MODE_NORMAL
    }

    fun triggerLightningBurst(context: Context, burstCount: Int = 3) {
        if (!canFlash(context)) {
            Log.d(TAG, "Skipping flash: Device is in Silent, Vibrate, or DND mode.")
            return
        }

        if (isFlashing) return
        isFlashing = true

        Thread {
            try {
                val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
                val cameraId = cameraManager?.cameraIdList?.get(0)

                if (cameraId != null && cameraManager != null) {
                    for (b in 0 until burstCount) {
                        // 3-4 quick flashes per burst (~50ms ON / ~50ms OFF)
                        for (i in 0 until 4) {
                            try {
                                cameraManager.setTorchMode(cameraId, true)
                                Thread.sleep(50)
                                cameraManager.setTorchMode(cameraId, false)
                                Thread.sleep(50)
                            } catch (e: Exception) {
                                Log.e(TAG, "Error flashing torch ON/OFF", e)
                            }
                        }
                        if (b < burstCount - 1) {
                            Thread.sleep(300) // brief pause between bursts
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error in lightning flash", e)
            } finally {
                isFlashing = false
                turnOffTorch(context)
            }
        }.start()
    }

    private fun turnOffTorch(context: Context) {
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

    // For continuous flashing during incoming call until call answers/ends
    private var callFlashRunning = false
    private var callFlashRunnable: Runnable? = null

    fun startCallFlashing(context: Context) {
        if (callFlashRunning) return
        if (!canFlash(context)) return

        callFlashRunning = true
        val runnable = object : Runnable {
            override fun run() {
                if (!callFlashRunning) return
                triggerLightningBurst(context, 1)
                handler.postDelayed(this, 1200) // repeat every 1.2s while ringing
            }
        }
        callFlashRunnable = runnable
        handler.post(runnable)
    }

    fun stopCallFlashing() {
        callFlashRunning = false
        callFlashRunnable?.let { handler.removeCallbacks(it) }
    }
}
