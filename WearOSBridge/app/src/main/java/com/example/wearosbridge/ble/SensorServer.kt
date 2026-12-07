package com.example.wearosbridge.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.content.Context
import android.os.ParcelUuid
import android.util.Log
import com.example.wearosbridge.data.model.SensorPayload
import java.nio.ByteBuffer
import java.nio.ByteOrder

@SuppressLint("MissingPermission")
class SensorServer(private val context: Context) {

    private val TAG = "SensorServer"

    private val bluetoothManager: BluetoothManager by lazy {
        context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    }

    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        bluetoothManager.adapter
    }

    private var gattServer: BluetoothGattServer? = null
    private var advertiser: BluetoothLeAdvertiser? = null

    private var heartRateCharacteristic: BluetoothGattCharacteristic? = null
    private var accelCharacteristic: BluetoothGattCharacteristic? = null

    private val registeredDevices = mutableSetOf<BluetoothDevice>()

    private val advertiseCallback = object : AdvertiseCallback() {
        override fun onStartSuccess(settingsInEffect: AdvertiseSettings?) {
            Log.d(TAG, "Sensor Server Advertising started successfully!")
        }

        override fun onStartFailure(errorCode: Int) {
            Log.e(TAG, "Sensor Server Advertising failed: $errorCode")
        }
    }

    private val gattServerCallback = object : BluetoothGattServerCallback() {
        override fun onConnectionStateChange(device: BluetoothDevice, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                Log.d(TAG, "iOS Central connected to Sensor GATT Server: ${device.address}")
                registeredDevices.add(device)
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                Log.d(TAG, "iOS Central disconnected from Sensor GATT Server: ${device.address}")
                registeredDevices.remove(device)
            }
        }

        override fun onCharacteristicReadRequest(
            device: BluetoothDevice,
            requestId: Int,
            offset: Int,
            characteristic: BluetoothGattCharacteristic
        ) {
            gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, characteristic.value)
        }
    }

    fun startServer() {
        val adapter = bluetoothAdapter ?: return
        if (!adapter.isEnabled) return

        gattServer = bluetoothManager.openGattServer(context, gattServerCallback)
        if (gattServer == null) {
            Log.e(TAG, "Failed to open GATT Server")
            return
        }

        val sensorService = BluetoothGattService(
            BleConstants.CUSTOM_SENSOR_SERVICE_UUID,
            BluetoothGattService.SERVICE_TYPE_PRIMARY
        )

        heartRateCharacteristic = BluetoothGattCharacteristic(
            BleConstants.HEART_RATE_CHAR_UUID,
            BluetoothGattCharacteristic.PROPERTY_READ or BluetoothGattCharacteristic.PROPERTY_NOTIFY,
            BluetoothGattCharacteristic.PERMISSION_READ
        )

        accelCharacteristic = BluetoothGattCharacteristic(
            BleConstants.ACCELEROMETER_CHAR_UUID,
            BluetoothGattCharacteristic.PROPERTY_READ or BluetoothGattCharacteristic.PROPERTY_NOTIFY,
            BluetoothGattCharacteristic.PERMISSION_READ
        )

        sensorService.addCharacteristic(heartRateCharacteristic)
        sensorService.addCharacteristic(accelCharacteristic)

        gattServer?.addService(sensorService)
        startAdvertising()
    }

    private fun startAdvertising() {
        advertiser = bluetoothAdapter?.bluetoothLeAdvertiser
        if (advertiser == null) {
            Log.e(TAG, "BluetoothLeAdvertiser not available")
            return
        }

        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_BALANCED)
            .setConnectable(true)
            .setTimeout(0)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_MEDIUM)
            .build()

        val data = AdvertiseData.Builder()
            .setIncludeDeviceName(true)
            .addServiceUuid(ParcelUuid(BleConstants.CUSTOM_SENSOR_SERVICE_UUID))
            .build()

        advertiser?.startAdvertising(settings, data, advertiseCallback)
    }

    fun updateSensorData(payload: SensorPayload) {
        // Format Heart Rate characteristic value
        val hrBuffer = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN)
        hrBuffer.putFloat(payload.heartRate)
        heartRateCharacteristic?.value = hrBuffer.array()

        // Format Accelerometer characteristic value (3 floats = 12 bytes)
        val accelBuffer = ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN)
        accelBuffer.putFloat(payload.accelX)
        accelBuffer.putFloat(payload.accelY)
        accelBuffer.putFloat(payload.accelZ)
        accelCharacteristic?.value = accelBuffer.array()

        // Notify connected devices
        for (device in registeredDevices) {
            heartRateCharacteristic?.let { char ->
                gattServer?.notifyCharacteristicChanged(device, char, false)
            }
            accelCharacteristic?.let { char ->
                gattServer?.notifyCharacteristicChanged(device, char, false)
            }
        }
    }

    fun stopServer() {
        try {
            advertiser?.stopAdvertising(advertiseCallback)
            gattServer?.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping Sensor Server", e)
        }
        gattServer = null
    }
}
