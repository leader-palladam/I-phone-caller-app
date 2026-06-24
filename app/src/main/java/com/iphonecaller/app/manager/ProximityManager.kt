package com.iphonecaller.app.manager

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

class ProximityManager(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val proximitySensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)

    var onProximityChanged: ((isCovered: Boolean) -> Unit)? = null
    private var isCovered = false

    val isSupported: Boolean get() = proximitySensor != null

    fun start() {
        proximitySensor ?: return
        sensorManager.registerListener(this, proximitySensor, SensorManager.SENSOR_DELAY_UI)
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    fun isScreenCovered(): Boolean = isCovered

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_PROXIMITY) {
            val covered = event.values[0] < (proximitySensor?.maximumRange ?: 5f)
            if (covered != isCovered) {
                isCovered = covered
                onProximityChanged?.invoke(isCovered)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
