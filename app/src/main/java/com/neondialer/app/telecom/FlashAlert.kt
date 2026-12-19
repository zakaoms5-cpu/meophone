package com.neondialer.app.telecom

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Optional camera torch blink alert for incoming calls.
 * Always fails safely and restores torch OFF immediately on stop.
 */
object FlashAlert {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var blinkJob: Job? = null
    private var activeCameraId: String? = null

    fun start(context: Context) {
        stop(context)
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
        val cameraId = findFlashCameraId(cm) ?: return
        activeCameraId = cameraId

        blinkJob = scope.launch {
            var on = false
            try {
                while (isActive) {
                    on = !on
                    runCatching { cm.setTorchMode(cameraId, on) }
                    delay(if (on) 220L else 380L)
                }
            } finally {
                runCatching { cm.setTorchMode(cameraId, false) }
            }
        }
    }

    fun stop(context: Context) {
        blinkJob?.cancel()
        blinkJob = null
        val cameraId = activeCameraId ?: return
        activeCameraId = null
        runCatching {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            cm?.setTorchMode(cameraId, false)
        }
    }

    private fun findFlashCameraId(cm: CameraManager): String? = runCatching {
        cm.cameraIdList.firstOrNull { id ->
            val chars = cm.getCameraCharacteristics(id)
            val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            val facing = chars.get(CameraCharacteristics.LENS_FACING)
            hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK
        } ?: cm.cameraIdList.firstOrNull { id ->
            cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    }.getOrNull()
}
