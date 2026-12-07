package com.example.wearosbridge.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Build
import android.os.ParcelUuid
import android.util.Log
import com.example.wearosbridge.data.model.AncsNotification
import com.example.wearosbridge.data.model.EventId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.LinkedList
import java.util.Queue

@SuppressLint("MissingPermission")
class AncsClient(private val context: Context) {

    private val TAG = "AncsClient"
    private val scope = CoroutineScope(Dispatchers.IO + Job())

    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? android.bluetooth.BluetoothManager
        manager?.adapter
    }

    private var bluetoothGatt: BluetoothGatt? = null
    private val _bleState = MutableStateFlow(BleState())
    val bleState: StateFlow<BleState> = _bleState.asStateFlow()

    private var notificationSourceChar: BluetoothGattCharacteristic? = null
    private var controlPointChar: BluetoothGattCharacteristic? = null
    private var dataSourceChar: BluetoothGattCharacteristic? = null

    private val pendingAttributeRequests: Queue<AncsNotification> = LinkedList()
    private var activeRequestNotification: AncsNotification? = null

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult?) {
            result?.device?.let { device ->
                Log.d(TAG, "Discovered iOS Device: ${device.name ?: "Unknown"} [${device.address}]")
                stopScan()
                connectToDevice(device)
            }
        }

        override fun onScanFailed(errorCode: Int) {
            Log.e(TAG, "Scan failed with error code: $errorCode")
            _bleState.update { it.copy(connectionState = ConnectionState.ERROR, statusMessage = "Scan failed ($errorCode)") }
        }
    }

    fun startScan() {
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            _bleState.update { it.copy(connectionState = ConnectionState.ERROR, statusMessage = "Bluetooth disabled") }
            return
        }

        _bleState.update { it.copy(connectionState = ConnectionState.SCANNING, statusMessage = "Scanning for iOS...") }

        val scanner = adapter.bluetoothLeScanner
        val filter = ScanFilter.Builder()
            .setServiceUuid(ParcelUuid(BleConstants.CUSTOM_IOS_DISCOVERY_SERVICE_UUID))
            .build()

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        scanner?.startScan(listOf(filter), settings, scanCallback)
    }

    fun stopScan() {
        bluetoothAdapter?.bluetoothLeScanner?.stopScan(scanCallback)
    }

    private fun connectToDevice(device: BluetoothDevice) {
        _bleState.update {
            it.copy(
                connectionState = ConnectionState.CONNECTING,
                connectedDeviceName = device.name ?: device.address,
                statusMessage = "Connecting..."
            )
        }

        bluetoothGatt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        } else {
            device.connectGatt(context, false, gattCallback)
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    Log.d(TAG, "Connected to GATT Server. Checking bond state...")
                    val device = gatt.device
                    if (device.bondState == BluetoothDevice.BOND_NONE) {
                        _bleState.update { it.copy(connectionState = ConnectionState.BONDING, statusMessage = "Pairing with iOS...") }
                        device.createBond()
                    } else {
                        _bleState.update { it.copy(connectionState = ConnectionState.CONNECTED, statusMessage = "Discovering services...") }
                        gatt.discoverServices()
                    }
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    Log.w(TAG, "Disconnected from GATT Server")
                    _bleState.update { it.copy(connectionState = ConnectionState.DISCONNECTED, statusMessage = "Disconnected") }
                    closeGatt()
                }
            } else {
                Log.e(TAG, "GATT Connection state change error: $status")
                _bleState.update { it.copy(connectionState = ConnectionState.ERROR, statusMessage = "GATT error $status") }
                closeGatt()
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                val ancsService = gatt.getService(BleConstants.ANCS_SERVICE_UUID)
                if (ancsService != null) {
                    Log.d(TAG, "ANCS Service discovered!")
                    notificationSourceChar = ancsService.getCharacteristic(BleConstants.ANCS_NOTIFICATION_SOURCE_UUID)
                    controlPointChar = ancsService.getCharacteristic(BleConstants.ANCS_CONTROL_POINT_UUID)
                    dataSourceChar = ancsService.getCharacteristic(BleConstants.ANCS_DATA_SOURCE_UUID)

                    _bleState.update { it.copy(connectionState = ConnectionState.CONNECTED, statusMessage = "Subscribing to ANCS...") }
                    subscribeToNotifications(gatt)
                } else {
                    Log.e(TAG, "ANCS Service not found on device")
                    _bleState.update { it.copy(statusMessage = "ANCS Service Missing") }
                }
            }
        }

        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            val value = characteristic.value ?: return
            when (characteristic.uuid) {
                BleConstants.ANCS_NOTIFICATION_SOURCE_UUID -> {
                    val notif = AncsParser.parseNotificationSource(value)
                    if (notif != null) {
                        Log.d(TAG, "Received ANCS Notification Source: UID=${notif.uid}, Event=${notif.eventId}")
                        if (notif.eventId == EventId.REMOVED) {
                            _bleState.update { state ->
                                state.copy(notifications = state.notifications.filterNot { it.uid == notif.uid })
                            }
                        } else {
                            pendingAttributeRequests.add(notif)
                            processNextAttributeRequest()
                        }
                    }
                }
                BleConstants.ANCS_DATA_SOURCE_UUID -> {
                    activeRequestNotification?.let { notif ->
                        val success = AncsParser.parseDataSourceAttributes(value, notif)
                        if (success) {
                            Log.d(TAG, "Parsed ANCS Data Source for UID ${notif.uid}: Title='${notif.title}'")
                            _bleState.update { state ->
                                val existingList = state.notifications.toMutableList()
                                val index = existingList.indexOfFirst { it.uid == notif.uid }
                                if (index >= 0) {
                                    existingList[index] = notif
                                } else {
                                    existingList.add(0, notif)
                                }
                                state.copy(notifications = existingList)
                            }
                        }
                    }
                    activeRequestNotification = null
                    processNextAttributeRequest()
                }
            }
        }

        override fun onDescriptorWrite(gatt: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                Log.d(TAG, "Descriptor write success for: ${descriptor.characteristic.uuid}")
                if (descriptor.characteristic.uuid == BleConstants.ANCS_NOTIFICATION_SOURCE_UUID) {
                    // Subscribe to Data Source next
                    dataSourceChar?.let { char ->
                        gatt.setCharacteristicNotification(char, true)
                        val cccd = char.getDescriptor(BleConstants.CLIENT_CHARACTERISTIC_CONFIG_UUID)
                        cccd?.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        gatt.writeDescriptor(cccd)
                    }
                } else if (descriptor.characteristic.uuid == BleConstants.ANCS_DATA_SOURCE_UUID) {
                    _bleState.update { it.copy(connectionState = ConnectionState.CONNECTED, statusMessage = "ANCS Connected & Active") }
                }
            }
        }
    }

    private fun subscribeToNotifications(gatt: BluetoothGatt) {
        notificationSourceChar?.let { char ->
            gatt.setCharacteristicNotification(char, true)
            val cccd = char.getDescriptor(BleConstants.CLIENT_CHARACTERISTIC_CONFIG_UUID)
            if (cccd != null) {
                cccd.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                gatt.writeDescriptor(cccd)
            }
        }
    }

    @Synchronized
    private fun processNextAttributeRequest() {
        if (activeRequestNotification != null) return
        val nextNotif = pendingAttributeRequests.poll() ?: return

        controlPointChar?.let { char ->
            val gatt = bluetoothGatt ?: return
            activeRequestNotification = nextNotif
            val requestBytes = AncsParser.buildGetNotificationAttributesRequest(nextNotif.uid)
            char.value = requestBytes
            val written = gatt.writeCharacteristic(char)
            if (!written) {
                Log.e(TAG, "Failed to write Control Point request for UID ${nextNotif.uid}")
                activeRequestNotification = null
                processNextAttributeRequest()
            }
        }
    }

    fun disconnect() {
        stopScan()
        bluetoothGatt?.disconnect()
        closeGatt()
    }

    private fun closeGatt() {
        try {
            bluetoothGatt?.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error closing GATT", e)
        }
        bluetoothGatt = null
    }
}
