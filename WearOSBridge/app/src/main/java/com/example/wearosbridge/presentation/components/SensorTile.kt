package com.example.wearosbridge.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material.Card
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import com.example.wearosbridge.data.model.SensorPayload

@Composable
fun SensorTile(
    sensorPayload: SensorPayload,
    isAdvertising: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = {},
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(modifier = Modifier.padding(4.dp)) {
            Text(
                text = "Live Telemetry Server",
                style = MaterialTheme.typography.title1
            )
            Text(
                text = "HR: %.1f BPM".format(sensorPayload.heartRate),
                style = MaterialTheme.typography.body1,
                color = MaterialTheme.colors.primary,
                modifier = Modifier.padding(top = 2.dp)
            )
            Text(
                text = "Accel: X=%.1f Y=%.1f Z=%.1f".format(
                    sensorPayload.accelX,
                    sensorPayload.accelY,
                    sensorPayload.accelZ
                ),
                style = MaterialTheme.typography.body2,
                modifier = Modifier.padding(top = 2.dp)
            )
            Text(
                text = if (isAdvertising) "GATT Server: Advertising" else "GATT Server: Stopped",
                style = MaterialTheme.typography.body2,
                color = if (isAdvertising) MaterialTheme.colors.secondary else MaterialTheme.colors.error,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
