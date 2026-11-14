package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.AegisViewModel
import com.example.util.EnhancementPreset
import com.example.util.ExtractedWebMedia
import com.example.util.SearchEngineProvider
import com.example.util.VoiceCommandLanguage

@Composable
fun ExplorerScreen(
    viewModel: AegisViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentTarget by viewModel.currentSearchTarget.collectAsStateWithLifecycle()
    val activeSubTab by viewModel.activeExplorerSubTab.collectAsStateWithLifecycle()
    val strictExactMatch by viewModel.strictExactMatchEnabled.collectAsStateWithLifecycle()
    val selectedEngine by viewModel.selectedSearchEngine.collectAsStateWithLifecycle()
    val localServer by viewModel.localServerTelemetry.collectAsStateWithLifecycle()
    val webReaderMode by viewModel.webReaderMode.collectAsStateWithLifecycle()
    val disinfectedPage by viewModel.disinfectedPage.collectAsStateWithLifecycle()
    val isReaderLoading by viewModel.isReaderLoading.collectAsStateWithLifecycle()
    val selectedVoiceLang by viewModel.selectedVoiceLang.collectAsStateWithLifecycle()
    val isListeningVoice by viewModel.isListeningVoice.collectAsStateWithLifecycle()
    val deviceCoordinates by viewModel.deviceCoordinates.collectAsStateWithLifecycle()

    var searchInput by rememberSaveable(currentTarget) { mutableStateOf(currentTarget) }
    var selectedLightboxMedia by remember { mutableStateOf<Pair<ExtractedWebMedia, String>?>(null) }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startTacticalVoiceCommandListening()
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val ok = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) {
            viewModel.fetchRealDeviceLocationIfPermitted()
        }
    }

    selectedLightboxMedia?.let { (media, targetName) ->
        InlineMediaLightboxDialog(
            media = media,
            personOrQuery = targetName,
            onDismiss = { selectedLightboxMedia = null },
            onApplySuperResolution = {
                viewModel.enhanceEvidenceWithHardware(null, EnhancementPreset.SUPER_RES_2X)
            },
            onAskGeminiDeepAnalysis = {
                selectedLightboxMedia = null
                viewModel.executeSearch("${media.label} $targetName")
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Compact Search Bar + Voice Command Mic + Direct Search Trigger
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(12.dp),
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OutlinedTextField(
                    value = searchInput,
                    onValueChange = { searchInput = it },
                    placeholder = {
                        Text(
                            text = stringResource(id = R.string.chat_placeholder),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            maxLines = 1
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("explorer_search_input")
                )

                if (searchInput.isNotBlank()) {
                    IconButton(
                        onClick = { searchInput = "" },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Limpiar texto",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Voice Command Mic Button (ES, EN, PT)
                IconButton(
                    onClick = {
                        val hasMic = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!hasMic) {
                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            if (isListeningVoice) {
                                viewModel.stopTacticalVoiceCommandListening()
                            } else {
                                viewModel.startTacticalVoiceCommandListening()
                            }
                        }
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            if (isListeningVoice) MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
                            else MaterialTheme.colorScheme.secondaryContainer,
                            RoundedCornerShape(8.dp)
                        )
                        .testTag("explorer_voice_command_button")
                ) {
                    Icon(
                        imageVector = if (isListeningVoice) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = "Comando por voz",
                        tint = if (isListeningVoice) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Execute Search Button
                IconButton(
                    onClick = {
                        if (searchInput.isNotBlank()) {
                            viewModel.executeSearch(searchInput)
                        }
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                        .testTag("explorer_execute_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Ejecutar búsqueda",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Ordered Compact Toolbar: Row 1 - Engine Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Motor:",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )

            SearchEngineProvider.entries.forEach { engine ->
                val isSelected = selectedEngine == engine
                FilterChip(
                    selected = isSelected,
                    onClick = { viewModel.selectSearchEngine(engine) },
                    label = {
                        Text(
                            text = engine.badge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.height(26.dp)
                )
            }
        }

        // Ordered Compact Toolbar: Row 2 - Tactical Filters & Tools
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Strict Exact Match ("Cero falsos positivos por homónimos")
            FilterChip(
                selected = strictExactMatch,
                onClick = { viewModel.toggleStrictExactMatch(!strictExactMatch) },
                label = {
                    Text(
                        text = if (strictExactMatch) "🎯 Exacto (0 Homónimos)" else "🎯 Exacto: Off",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp)
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.GpsFixed,
                        contentDescription = null,
                        modifier = Modifier.size(11.dp)
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                modifier = Modifier
                    .height(26.dp)
                    .testTag("chip_strict_exact_match")
            )

            // Localhost 127.0.0.1 Zero-Captcha indicator
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Dns,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "127.0.0.1:${localServer.port}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Voice Language Selector: ES / EN / PT
            VoiceCommandLanguage.entries.forEach { lang ->
                val isSelected = selectedVoiceLang == lang
                FilterChip(
                    selected = isSelected,
                    onClick = { viewModel.selectVoiceLanguage(lang) },
                    label = {
                        Text(
                            text = "🎙️ ${lang.code.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp)
                        )
                    },
                    modifier = Modifier.height(26.dp)
                )
            }

            // GPS Pin trigger
            FilterChip(
                selected = deviceCoordinates != null,
                onClick = {
                    val hasLoc = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_FINE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!hasLoc) {
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    } else {
                        viewModel.fetchRealDeviceLocationIfPermitted()
                    }
                },
                label = {
                    Text(
                        text = if (deviceCoordinates != null) "📍 GPS Activo" else "📍 Sincronizar GPS",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp)
                    )
                },
                modifier = Modifier.height(26.dp)
            )
        }

        // Main 8-Engine Interactive SuperBuscador Panel
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            InlineSuperBuscador8EnginesPanel(
                targetQuery = currentTarget,
                activeSubTab = activeSubTab,
                onSelectSubTab = { subTabIdx ->
                    viewModel.selectExplorerSubTab(subTabIdx)
                },
                strictExactMatch = strictExactMatch,
                selectedEngine = selectedEngine,
                localServerTelemetry = localServer,
                webReaderMode = webReaderMode,
                disinfectedPage = disinfectedPage,
                isReaderLoading = isReaderLoading,
                deviceCoordinates = deviceCoordinates,
                onSelectReaderMode = { mode -> viewModel.setWebReaderDisplayMode(mode) },
                onLoadUrlInLocalhost = { url, target -> viewModel.loadUrlInDisinfectedReader(url, target) },
                onRequestGpsSync = {
                    locationPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                },
                onSaveBookmark = { title, url, tags -> viewModel.saveDirectBookmark(title, url, tags) },
                onTriggerHardwareSuperRes = { preset -> viewModel.enhanceEvidenceWithHardware(null, preset) },
                onOpenMediaLightbox = { media -> selectedLightboxMedia = Pair(media, currentTarget) },
                onFollowUpSearch = { newTarget ->
                    searchInput = newTarget
                    viewModel.executeSearch(newTarget)
                }
            )
        }
    }
}
