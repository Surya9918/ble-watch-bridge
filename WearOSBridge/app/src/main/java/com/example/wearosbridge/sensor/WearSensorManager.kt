package com.example.wearosbridge.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import com.example.wearosbridge.data.model.SensorPayload
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class WearSensorManager(context: Context) : SensorEventListener {

    private val TAG = "WearSensorManager"

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val heartRateSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_HEART_RATE)
    private val accelSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val _sensorPayload = MutableStateFlow(SensorPayload())
    val sensorPayload: StateFlow<SensorPayload> = _sensorPayload.asStateFlow()

    private var onPayloadUpdatedListener: ((SensorPayload) -> Unit)? = null

    fun setOnPayloadUpdatedListener(listener: (SensorPayload) -> Unit) {
        onPayloadUpdatedListener = listener
    }

    fun startListening() {
        heartRateSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
            Log.d(TAG, "Heart Rate sensor registered")
        } ?: Log.w(TAG, "Heart Rate sensor not available")

        accelSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
            Log.d(TAG, "Accelerometer sensor registered")
        } ?: Log.w(TAG, "Accelerometer sensor not available")
    }

    fun stopListening() {
        sensorManager.unregisterListener(this)
        Log.d(TAG, "Sensor listeners unregistered")
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return

        when (event.sensor.type) {
            Sensor.TYPE_HEART_RATE -> {
                if (event.values.isNotEmpty()) {
                    val hr = event.values[0]
                    _sensorPayload.update { it.copy(heartRate = hr, timestamp = System.currentTimeMillis()) }
                    onPayloadUpdatedListener?.invoke(_sensorPayload.value)
                }
            }
            Sensor.TYPE_ACCELEROMETER -> {
                if (event.values.size >= 3) {
                    val x = event.values[0]
                    val y = event.values[1]
                    val z = event.values[2]
                    _sensorPayload.update { it.copy(accelX = x, accelY = y, accelZ = z, timestamp = System.currentTimeMillis()) }
                    onPayloadUpdatedListener?.invoke(_sensorPayload.value)
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        Log.d(TAG, "Sensor accuracy changed: ${sensor?.name} -> $accuracy")
    }
}
