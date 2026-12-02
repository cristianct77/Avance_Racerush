package com.racerush.app.ui.race

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

/** Control por inclinación usando el acelerómetro: devuelve la dirección de -1 a 1. */
class TiltController(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    @Volatile
    var steer: Float = 0f
        private set

    val isAvailable: Boolean get() = accelerometer != null

    fun start() {
        accelerometer?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
        steer = 0f
    }

    override fun onSensorChanged(event: SensorEvent) {
        // En vertical, inclinar a la izquierda da x positivo. Zona muerta pequeña y saturación a ±4.5 m/s².
        val x = -event.values[0]
        val value = if (kotlin.math.abs(x) < 0.6f) 0f else (x / 4.5f).coerceIn(-1f, 1f)
        steer = steer * 0.6f + value * 0.4f   // suavizado
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
