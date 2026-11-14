package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.util.AppShareHelper
import com.example.util.ShareChannel

@Composable
fun ShareAppDialog(
    onDismiss: () -> Unit,
    onChannelSelected: (ShareChannel) -> Unit
) {
    val context = LocalContext.current
    val apkSizeLabel = remember { AppShareHelper.getInstalledApkSizeMb(context) }
    var showQrMatrix by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(22.dp))
                .testTag("share_app_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "COMPARTIR APP DEL DISPOSITIVO",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Paquete APK listo ($apkSizeLabel) • P2P & Mensajería",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_share_dialog_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cerrar ventana de compartir"
                        )
                    }
                }

                // Row 1: WhatsApp & Email
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ShareOptionTile(
                        title = "WhatsApp",
                        subtitle = "APK + Mensaje",
                        icon = Icons.AutoMirrored.Filled.Chat,
                        accent = Color(0xFF25D366),
                        tag = "share_channel_whatsapp",
                        modifier = Modifier.weight(1f),
                        onClick = { onChannelSelected(ShareChannel.WHATSAPP) }
                    )
                    ShareOptionTile(
                        title = "Correo",
                        subtitle = "Email + Adjunto",
                        icon = Icons.Default.Email,
                        accent = MaterialTheme.colorScheme.primary,
                        tag = "share_channel_email",
                        modifier = Modifier.weight(1f),
                        onClick = { onChannelSelected(ShareChannel.EMAIL) }
                    )
                }

                // Row 2: Bluetooth & Wi-Fi Direct / Quick Share
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ShareOptionTile(
                        title = "Bluetooth",
                        subtitle = "Enviar APK P2P",
                        icon = Icons.Default.Bluetooth,
                        accent = Color(0xFF448AFF),
                        tag = "share_channel_bluetooth",
                        modifier = Modifier.weight(1f),
                        onClick = { onChannelSelected(ShareChannel.BLUETOOTH_APK) }
                    )
                    ShareOptionTile(
                        title = "Wi-Fi Direct",
                        subtitle = "Quick / Nearby",
                        icon = Icons.Default.WifiTethering,
                        accent = MaterialTheme.colorScheme.secondary,
                        tag = "share_channel_wifi",
                        modifier = Modifier.weight(1f),
                        onClick = { onChannelSelected(ShareChannel.WIFI_DIRECT_APK) }
                    )
                }

                // Row 3: SMS & Telegram
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ShareOptionTile(
                        title = "Mensaje SMS",
                        subtitle = "Texto Directo",
                        icon = Icons.Default.Sms,
                        accent = Color(0xFFFFB300),
                        tag = "share_channel_sms",
                        modifier = Modifier.weight(1f),
                        onClick = { onChannelSelected(ShareChannel.SMS) }
                    )
                    ShareOptionTile(
                        title = "Telegram",
                        subtitle = "Canal Cifrado",
                        icon = Icons.AutoMirrored.Filled.Send,
                        accent = Color(0xFF29B6F6),
                        tag = "share_channel_telegram",
                        modifier = Modifier.weight(1f),
                        onClick = { onChannelSelected(ShareChannel.TELEGRAM) }
                    )
                }

                // Row 4: Universal APK Exporter & Copy Link
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ShareOptionTile(
                        title = "Exportar APK",
                        subtitle = "Todas las Apps",
                        icon = Icons.Default.Android,
                        accent = MaterialTheme.colorScheme.secondary,
                        tag = "share_channel_universal_apk",
                        modifier = Modifier.weight(1f),
                        onClick = { onChannelSelected(ShareChannel.UNIVERSAL_APK) }
                    )
                    ShareOptionTile(
                        title = "Copiar Ficha",
                        subtitle = "Portapapeles",
                        icon = Icons.Default.ContentCopy,
                        accent = MaterialTheme.colorScheme.tertiary,
                        tag = "share_channel_copy",
                        modifier = Modifier.weight(1f),
                        onClick = { onChannelSelected(ShareChannel.COPY_LINK) }
                    )
                }

                // QR Code Local Wi-Fi Toggle
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showQrMatrix = !showQrMatrix }
                        .testTag("toggle_qr_share_button")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCode2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (showQrMatrix) {
                                    "Ocultar Código QR de Emparejamiento Wi-Fi"
                                } else {
                                    "Mostrar Código QR para Escanear en Red Local Wi-Fi"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (showQrMatrix) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .size(150.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White)
                                    .padding(10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size(130.dp)) {
                                    val grid = 15
                                    val cell = size.width / grid
                                    for (r in 0 until grid) {
                                        for (c in 0 until grid) {
                                            val isFinder = (r < 4 && c < 4) ||
                                                (r < 4 && c >= grid - 4) ||
                                                (r >= grid - 4 && c < 4)
                                            val isPattern = ((r * 7 + c * 13 + r * c) % 3 == 0)
                                            if (isFinder || isPattern) {
                                                drawRect(
                                                    color = Color(0xFF070D19),
                                                    topLeft = Offset(c * cell, r * cell),
                                                    size = Size(cell * 0.92f, cell * 0.92f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Escanea desde otro dispositivo cercano o usa Wi-Fi Direct / Bluetooth arriba para enviar el archivo APK completo.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareOptionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(accent.copy(alpha = 0.18f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
