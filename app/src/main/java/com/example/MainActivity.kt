package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AegisTab
import com.example.ui.AegisViewModel
import com.example.ui.screens.AntiTrackingShieldScreen
import com.example.ui.screens.ExplorerScreen
import com.example.ui.screens.LiveVideoCallScreen
import com.example.ui.screens.SettingsDialog
import com.example.ui.screens.ShareAppDialog
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.MyApplicationTheme

data class NavDestination(
    val tab: AegisTab,
    val labelRes: Int,
    val icon: ImageVector,
    val tag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: AegisViewModel = viewModel()
            val currentThemeId by viewModel.currentThemeId.collectAsStateWithLifecycle()
            
            MyApplicationTheme(themeId = currentThemeId) {
                AegisCyberApp(viewModel)
            }
        }
    }
}

@Composable
fun AegisCyberApp(
    viewModel: AegisViewModel
) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val localServer by viewModel.localServerTelemetry.collectAsStateWithLifecycle()
    val isPremium by viewModel.isPremium.collectAsStateWithLifecycle()
    
    var showPrototypeSecurityBanner by rememberSaveable { mutableStateOf(true) }
    var showShareDialog by rememberSaveable { mutableStateOf(false) }
    var showSettingsDialog by rememberSaveable { mutableStateOf(false) }
    val panicWipeConfirmationRequired by viewModel.panicWipeConfirmationRequired.collectAsStateWithLifecycle()
    var panicWipeConfirmationText by rememberSaveable { mutableStateOf("") }

    val destinations = listOf(
        NavDestination(AegisTab.EXPLORER, R.string.nav_explorer, Icons.Default.Search, "nav_tab_explorer"),
        NavDestination(AegisTab.VIDEOCALL, R.string.nav_videocall, Icons.Default.Videocam, "nav_tab_videocall"),
        NavDestination(AegisTab.SHIELD, R.string.nav_shield, Icons.Default.Shield, "nav_tab_shield"),
        NavDestination(AegisTab.VAULT, R.string.nav_vault, Icons.Default.FolderSpecial, "nav_tab_vault")
    )

    if (panicWipeConfirmationRequired) {
        AlertDialog(
            onDismissRequest = {
                panicWipeConfirmationText = ""
                viewModel.cancelEmergencyPanicWipe()
            },
            title = { Text("Confirmar borrado de datos locales") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Se eliminarán la bóveda de marcadores, cookies y datos WebView de esta aplicación. " +
                            "No borra archivos personales, fotos, contactos ni datos de otras aplicaciones."
                    )
                    OutlinedTextField(
                        value = panicWipeConfirmationText,
                        onValueChange = { panicWipeConfirmationText = it },
                        singleLine = true,
                        label = { Text("Escribe BORRAR para confirmar") }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = panicWipeConfirmationText.trim().equals("BORRAR", ignoreCase = true),
                    onClick = {
                        panicWipeConfirmationText = ""
                        viewModel.confirmEmergencyPanicWipe()
                    }
                ) {
                    Text("Borrar datos locales")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        panicWipeConfirmationText = ""
                        viewModel.cancelEmergencyPanicWipe()
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showShareDialog) {
        ShareAppDialog(
            onDismiss = { showShareDialog = false },
            onChannelSelected = { channel ->
                viewModel.shareAppVia(channel)
            }
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isExpandedScreen = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!isExpandedScreen) {
                    // Ultra-compact bottom navigation bar so maximum vertical space is preserved
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            destinations.forEach { dest ->
                                val isSelected = currentTab == dest.tab
                                val itemColor = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { viewModel.selectTab(dest.tab) }
                                        .testTag(dest.tag),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = dest.icon,
                                        contentDescription = stringResource(id = dest.labelRes),
                                        tint = itemColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = stringResource(id = dest.labelRes),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        color = itemColor,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpandedScreen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        destinations.forEach { dest ->
                            NavigationRailItem(
                                selected = currentTab == dest.tab,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = dest.icon,
                                        contentDescription = stringResource(id = dest.labelRes),
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(id = dest.labelRes),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                                    )
                                },
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    // Ultra-Compact Top Bar with 127.0.0.1 local reader status and Share
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "🛡️ AEGIS • Lector local 127.0.0.1:${localServer.port}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                // Borrado local con confirmación escrita
                                Surface(
                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .border(1.dp, MaterialTheme.colorScheme.error, RoundedCornerShape(6.dp))
                                        .clickable { viewModel.requestEmergencyPanicWipeConfirmation() }
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                        .testTag("top_panic_wipe_button")
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteForever,
                                            contentDescription = "Solicitar borrado de datos locales",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "BORRADO LOCAL",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = MaterialTheme.colorScheme.error,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { showSettingsDialog = true },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("open_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = "Ajustes",
                                        tint = if (isPremium) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { showShareDialog = true },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("open_share_dialog_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = "Compartir aplicación",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (showSettingsDialog) {
                        SettingsDialog(
                            viewModel = viewModel,
                            onDismiss = { showSettingsDialog = false }
                        )
                    }

                    // Compact Prototype API Key Security Notice
                    AnimatedVisibility(visible = showPrototypeSecurityBanner) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(id = R.string.security_prototype_notice),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1
                                )
                                IconButton(
                                    onClick = { showPrototypeSecurityBanner = false },
                                    modifier = Modifier
                                        .size(24.dp)
                                        .testTag("dismiss_security_notice")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Cerrar aviso",
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Transient Status Banner
                    AnimatedVisibility(visible = statusBanner != null) {
                        statusBanner?.let { bannerText ->
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 3.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = bannerText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { viewModel.dismissBanner() },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Cerrar notificación",
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Active Screen Content
                    Box(modifier = Modifier.weight(1f)) {
                        when (currentTab) {
                            AegisTab.EXPLORER -> ExplorerScreen(viewModel = viewModel)
                            AegisTab.VIDEOCALL -> LiveVideoCallScreen(viewModel = viewModel)
                            AegisTab.SHIELD -> AntiTrackingShieldScreen(viewModel = viewModel)
                            AegisTab.VAULT -> VaultScreen(viewModel = viewModel)
                        }
                    }
                }
            }
        }
    }
}
