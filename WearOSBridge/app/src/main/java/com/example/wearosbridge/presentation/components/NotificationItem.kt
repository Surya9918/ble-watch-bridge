package com.example.wearosbridge.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material.Card
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import com.example.wearosbridge.data.model.AncsNotification

@Composable
fun NotificationItem(
    notification: AncsNotification,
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
                text = if (notification.title.isNotEmpty()) notification.title else "Notification (${notification.categoryId})",
                style = MaterialTheme.typography.title1,
                fontWeight = FontWeight.Bold
            )
            if (notification.subtitle.isNotEmpty()) {
                Text(
                    text = notification.subtitle,
                    style = MaterialTheme.typography.body2,
                    color = MaterialTheme.colors.secondary
                )
            }
            if (notification.message.isNotEmpty()) {
                Text(
                    text = notification.message,
                    style = MaterialTheme.typography.body1,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Text(
                text = "App: ${notification.appIdentifier.ifEmpty { "iOS System" }}",
                style = MaterialTheme.typography.body2,
                color = MaterialTheme.colors.onSurface.copy(alpha = 0.6f),
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
