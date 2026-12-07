package com.example.wearosbridge.presentation.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.Text
import com.example.wearosbridge.ble.ConnectionState
import com.example.wearosbridge.presentation.theme.GreenSuccess
import com.example.wearosbridge.presentation.theme.RedError

@Composable
fun ConnectionChip(
    connectionState: ConnectionState,
    statusMessage: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chipColor = when (connectionState) {
        ConnectionState.CONNECTED -> GreenSuccess
        ConnectionState.ERROR -> RedError
        ConnectionState.SCANNING, ConnectionState.CONNECTING, ConnectionState.BONDING -> Color(0xFFFF9F0A)
        else -> Color.DarkGray
    }

    Chip(
        onClick = onClick,
        label = {
            Text(
                text = "State: ${connectionState.name}",
                maxLines = 1
            )
        },
        secondaryLabel = {
            Text(
                text = statusMessage,
                maxLines = 1
            )
        },
        colors = ChipDefaults.chipColors(backgroundColor = chipColor),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    )
}
