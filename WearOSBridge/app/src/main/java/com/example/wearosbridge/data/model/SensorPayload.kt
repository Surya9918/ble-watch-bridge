package com.example.wearosbridge.data.model

data class SensorPayload(
    val heartRate: Float = 0f,
    val accelX: Float = 0f,
    val accelY: Float = 0f,
    val accelZ: Float = 0f,
    val timestamp: Long = System.currentTimeMillis()
)
