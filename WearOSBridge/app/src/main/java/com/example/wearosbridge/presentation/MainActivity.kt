package com.example.wearosbridge.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.wear.compose.material.AutoCenteringParams
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.ScalingLazyColumn
import androidx.wear.compose.material.ScalingLazyColumnDefaults
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import androidx.wear.compose.material.rememberScalingLazyListState
import com.example.wearosbridge.ble.AncsClient
import com.example.wearosbridge.ble.SensorServer
import com.example.wearosbridge.presentation.components.ConnectionChip
import com.example.wearosbridge.presentation.components.NotificationItem
import com.example.wearosbridge.presentation.components.SensorTile
import com.example.wearosbridge.presentation.theme.WearOSBridgeTheme
import com.example.wearosbridge.sensor.WearSensorManager

class MainActivity : ComponentActivity() {

    private val TAG = "MainActivity"

    private lateinit var ancsClient: AncsClient
    private lateinit var sensorServer: SensorServer
    private lateinit var wearSensorManager: WearSensorManager

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.entries.all { it.value }
        if (allGranted) {
            Log.d(TAG, "All permissions granted. Starting BLE services...")
            initBleServices()
        } else {
            Log.e(TAG, "Some permissions were denied: $permissions")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        ancsClient = AncsClient(applicationContext)
        sensorServer = SensorServer(applicationContext)
        wearSensorManager = WearSensorManager(applicationContext)

        checkAndRequestPermissions()

        setContent {
            WearOSBridgeTheme {
                MainAppScreen(
                    ancsClient = ancsClient,
                    sensorServer = sensorServer,
                    wearSensorManager = wearSensorManager
                )
            }
        }
    }

    private fun checkAndRequestPermissions() {
        val requiredPermissions = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            requiredPermissions.add(Manifest.permission.BLUETOOTH_SCAN)
            requiredPermissions.add(Manifest.permission.BLUETOOTH_CONNECT)
            requiredPermissions.add(Manifest.permission.BLUETOOTH_ADVERTISE)
        } else {
            requiredPermissions.add(Manifest.permission.BLUETOOTH)
            requiredPermissions.add(Manifest.permission.BLUETOOTH_ADMIN)
        }

        requiredPermissions.add(Manifest.permission.ACCESS_FINE_LOCATION)
        requiredPermissions.add(Manifest.permission.BODY_SENSORS)

        val missingPermissions = requiredPermissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (missingPermissions.isNotEmpty()) {
            permissionLauncher.launch(missingPermissions.toTypedArray())
        } else {
            initBleServices()
        }
    }

    private fun initBleServices() {
        sensorServer.startServer()
        wearSensorManager.setOnPayloadUpdatedListener { payload ->
            sensorServer.updateSensorData(payload)
        }
        wearSensorManager.startListening()
        ancsClient.startScan()
    }

    override fun onDestroy() {
        super.onDestroy()
        ancsClient.disconnect()
        sensorServer.stopServer()
        wearSensorManager.stopListening()
    }
}

@Composable
fun MainAppScreen(
    ancsClient: AncsClient,
    sensorServer: SensorServer,
    wearSensorManager: WearSensorManager
) {
    val bleState by ancsClient.bleState.collectAsState()
    val sensorPayload by wearSensorManager.sensorPayload.collectAsState()
    val listState = rememberScalingLazyListState()

    Scaffold(
        timeText = { TimeText() },
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
    ) {
        ScalingLazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            state = listState,
            autoCentering = AutoCenteringParams(itemIndex = 0),
            scalingParams = ScalingLazyColumnDefaults.scalingParams()
        ) {
            item {
                Text(
                    text = "Wear OS BLE Bridge",
                    style = MaterialTheme.typography.title1,
                    color = MaterialTheme.colors.primary,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            item {
                ConnectionChip(
                    connectionState = bleState.connectionState,
                    statusMessage = bleState.statusMessage,
                    onClick = {
                        ancsClient.startScan()
                    }
                )
            }

            item {
                SensorTile(
                    sensorPayload = sensorPayload,
                    isAdvertising = true
                )
            }

            item {
                Text(
                    text = "ANCS Notifications (${bleState.notifications.size})",
                    style = MaterialTheme.typography.title1,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )
            }

            if (bleState.notifications.isEmpty()) {
                item {
                    Text(
                        text = "No active notifications synced.",
                        style = MaterialTheme.typography.body2,
                        color = MaterialTheme.colors.onSurface.copy(alpha = 0.6f)
                    )
                }
            } else {
                items(bleState.notifications.size) { index ->
                    NotificationItem(notification = bleState.notifications[index])
                }
            }
        }
    }
}
