package com.iphonecaller.app.manager

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper

class FlashlightManager(private val context: Context) {

    private val cameraManager = context.getSystemService(CameraManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var isFlashing = false
    private var cameraId: String? = null

    init {
        if (context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)) {
            cameraId = try { cameraManager.cameraIdList.firstOrNull() } catch (e: Exception) { null }
        }
    }

    val isSupported: Boolean get() = cameraId != null

    fun startFlashing(intervalMs: Long = 500L) {
        if (!isSupported || isFlashing) return
        isFlashing = true
        flashLoop(intervalMs, on = true)
    }

    private fun flashLoop(intervalMs: Long, on: Boolean) {
        if (!isFlashing) return
        try {
            cameraManager.setTorchMode(cameraId!!, on)
        } catch (e: Exception) { /* camera in use */ }
        handler.postDelayed({ flashLoop(intervalMs, !on) }, intervalMs)
    }

    fun stopFlashing() {
        isFlashing = false
        handler.removeCallbacksAndMessages(null)
        try { cameraManager.setTorchMode(cameraId ?: return, false) } catch (e: Exception) {}
    }
}
