package com.ebsoft.shollu.ui.update

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ebsoft.shollu.data.update.UpdateOffer
import com.ebsoft.shollu.ui.theme.SholluWavyLinearProgress

@Composable
fun UpdatePromptDialog(
    offer: UpdateOffer,
    progress: Float?,
    error: String?,
    onDismiss: () -> Unit,
    onLater: () -> Unit,
    onUpdate: () -> Unit
) {
    val downloading = progress != null
    AlertDialog(
        onDismissRequest = { if (!downloading) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Pembaruan tersedia", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("Terpasang v${offer.installedVersionName} → v${offer.remoteVersionName}")
                val shown = progress
                if (shown != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    SholluWavyLinearProgress(
                        progress = { shown.coerceIn(0f, 1f) },
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (error != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(error, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = onUpdate, enabled = !downloading) {
                Text("Perbarui")
            }
        },
        dismissButton = {
            TextButton(onClick = onLater, enabled = !downloading) {
                Text("Nanti")
            }
        }
    )
}
