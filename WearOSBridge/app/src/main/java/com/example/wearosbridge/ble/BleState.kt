package com.example.wearosbridge.ble

import com.example.wearosbridge.data.model.AncsNotification
import com.example.wearosbridge.data.model.SensorPayload

enum class ConnectionState {
    DISCONNECTED,
    SCANNING,
    CONNECTING,
    BONDING,
    BONDED,
    CONNECTED,
    ERROR
}

data class BleState(
    val connectionState: ConnectionState = ConnectionState.DISCONNECTED,
    val connectedDeviceName: String? = null,
    val statusMessage: String = "Idle",
    val notifications: List<AncsNotification> = emptyList(),
    val sensorPayload: SensorPayload = SensorPayload(),
    val isSensorAdvertising: Boolean = false
)
