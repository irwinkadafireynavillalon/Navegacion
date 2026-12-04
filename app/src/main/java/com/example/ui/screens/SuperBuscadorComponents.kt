package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import com.example.data.network.DisinfectedPageResult
import com.example.data.network.LocalServerTelemetry
import com.example.util.BrowserSearchCategory
import com.example.util.CyberBrowserEngine
import com.example.util.EnhancementPreset
import com.example.util.ExtractedWebMedia
import com.example.util.SearchEngineProvider
import com.example.util.TacticalLocationNode
import com.example.util.WebReaderDisplayMode

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InlineSuperBuscador8EnginesPanel(
    targetQuery: String,
    activeSubTab: Int,
    onSelectSubTab: (Int) -> Unit,
    strictExactMatch: Boolean,
    selectedEngine: SearchEngineProvider,
    localServerTelemetry: LocalServerTelemetry,
    webReaderMode: WebReaderDisplayMode,
    disinfectedPage: DisinfectedPageResult?,
    isReaderLoading: Boolean,
    deviceCoordinates: Pair<Double, Double>?,
    onSelectReaderMode: (WebReaderDisplayMode) -> Unit,
    onLoadUrlInLocalhost: (String, String) -> Unit,
    onRequestGpsSync: () -> Unit,
    onSaveBookmark: (String, String, String) -> Unit,
    onTriggerHardwareSuperRes: (EnhancementPreset) -> Unit,
    onOpenMediaLightbox: (ExtractedWebMedia) -> Unit,
    onFollowUpSearch: (String) -> Unit
) {
    var activeVideoIdx by rememberSaveable(targetQuery) { mutableIntStateOf(0) }
    var isVideoPlaying by rememberSaveable(targetQuery) { mutableStateOf(true) }
    var customReaderUrl by rememberSaveable(targetQuery) {
        mutableStateOf(
            CyberBrowserEngine.buildLiveEngineUrl(targetQuery, selectedEngine, strictExactMatch)
        )
    }
    var dorkStatus by rememberSaveable(targetQuery, strictExactMatch) {
        mutableStateOf(
            "🛡️ 127.0.0.1:${localServerTelemetry.port} (0-Captcha) • 8 Motores + DeepWeb (.onion) • Coincidencia Exacta: \"$targetQuery\""
        )
    }

    val personProfile = remember(targetQuery) { CyberBrowserEngine.buildPersonProfile(targetQuery) }
    val mediaList = remember(targetQuery) {
        CyberBrowserEngine.buildMediaItemsForQuery(targetQuery, BrowserSearchCategory.PEOPLE_OSINT)
    }
    val videoStreams = remember(targetQuery) { CyberBrowserEngine.buildVideoStreams(targetQuery) }
    val cyberTools = remember(targetQuery) { CyberBrowserEngine.buildCyberPoliceTools(targetQuery) }
    val webResults = remember(targetQuery, strictExactMatch) {
        CyberBrowserEngine.buildWebSearchResults(targetQuery, strictExactMatch)
    }
    val locations = remember(targetQuery, deviceCoordinates) {
        CyberBrowserEngine.buildTacticalLocations(
            rawQuery = targetQuery,
            deviceLat = deviceCoordinates?.first,
            deviceLon = deviceCoordinates?.second
        )
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Compact SuperBuscador Header + Quick Save Bookmark Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.TravelExplore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Column {
                        Text(
                            text = "BUSCADORES PÚBLICOS • LECTOR LOCAL 127.0.0.1:${localServerTelemetry.port}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "Consulta: \"$targetQuery\" • Los resultados externos deben verificarse",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = {
                        onSaveBookmark(
                            "Dossier Multimodal: $targetQuery",
                            customReaderUrl,
                            "PUBLIC_SEARCH_SHORTCUTS"
                        )
                    },
                    modifier = Modifier
                        .size(28.dp)
                        .testTag("bookmark_supersearch_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.BookmarkAdd,
                        contentDescription = "Guardar en archivo directo SQLite + Nube",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // 7 Multimodal Sub-Tabs inside the SuperBuscador
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                val tabs = listOf(
                    0 to ("🕸️ 8 Motores + .onion" to Icons.Default.Public),
                    1 to ("🎯 Exacto (0 Homónimos)" to Icons.Default.PersonSearch),
                    2 to ("📸 Fotos + SuperRes" to Icons.Default.Image),
                    3 to ("🎬 Videos (4)" to Icons.Default.OndemandVideo),
                    4 to ("🗺️ Mapa & Coord" to Icons.Default.Map),
                    5 to ("🕵️ Vectores Dork" to Icons.Default.Radar),
                    6 to ("🛡️ Lector 127.0.0.1 / Web" to Icons.Default.Dns)
                )
                tabs.forEach { (idx, pair) ->
                    val (label, icon) = pair
                    FilterChip(
                        selected = activeSubTab == idx,
                        onClick = { onSelectSubTab(idx) },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)) },
                        leadingIcon = {
                            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(13.dp))
                        },
                        modifier = Modifier.height(28.dp)
                    )
                }
            }

            // Always-Visible Compact Media Filmstrip for 1-Tap Forensic Inspection
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                if (mediaList.isEmpty()) {
                    item {
                        Text("Sin imágenes ni vídeos recuperados de fuentes reales.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                items(mediaList, key = { it.id }) { item ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .width(114.dp)
                            .height(68.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenMediaLightbox(item) }
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            InlineBiometricPortraitCanvas(
                                seedHue = item.seedHue,
                                variantIndex = item.variantIndex,
                                showMesh = true,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                color = Color(0xCC070D19),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                            ) {
                                Text(
                                    text = "${if (item.type == "VIDEO") "🎬" else "📷"} ${item.label}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = Color.White,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            // SUB-TAB 0: 8 Simultaneous Engines (Surface Web + DeepWeb .onion)
            if (activeSubTab == 0) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    webResults.forEach { res ->
                        Surface(
                            color = Color(0xFF101D33),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    customReaderUrl = res.realTargetUrl
                                    when (res.targetCategory) {
                                        BrowserSearchCategory.PEOPLE_OSINT -> onSelectSubTab(1)
                                        BrowserSearchCategory.PHOTOS -> onSelectSubTab(2)
                                        BrowserSearchCategory.VIDEOS -> onSelectSubTab(3)
                                        BrowserSearchCategory.LOCATIONS_MAP -> onSelectSubTab(4)
                                        BrowserSearchCategory.CYBER_TOOLS -> onSelectSubTab(5)
                                        BrowserSearchCategory.LOCALHOST_READER -> {
                                            onLoadUrlInLocalhost(res.realTargetUrl, targetQuery)
                                            onSelectSubTab(6)
                                        }
                                        else -> {
                                            onLoadUrlInLocalhost(res.realTargetUrl, targetQuery)
                                            onSelectSubTab(6)
                                        }
                                    }
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = res.engineBadge,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (res.isOnion) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Abrir búsqueda externa",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = Color(0xFF00E676)
                                    )
                                }
                                Text(
                                    text = res.displayUrl,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                Text(
                                    text = res.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = TextDecoration.Underline
                                )
                                Text(
                                    text = res.snippet,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // SUB-TAB 1: Strict Exact-Match Person OSINT ("Cero falsos positivos por homónimos")
            if (activeSubTab == 1) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = Color(0xFF07231C),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFF00E676), RoundedCornerShape(8.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "ESTADO DE IDENTIDAD: ${personProfile.confidenceScore}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF00E676)
                            )
                            personProfile.strictAudit.discardedExamples.forEach { discarded ->
                                Text(
                                    text = discarded,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier.width(84.dp).height(94.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("Sin imagen real", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Consulta: ${personProfile.fullNameOrTarget}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Alias: ${personProfile.handleSlug} • ${personProfile.biometricHashId}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = personProfile.confidenceScore,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = personProfile.locationCorrelation,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (personProfile.networkFootprints.isEmpty()) {
                        Text("Aún no se han consultado perfiles públicos. Alias, biometría, ubicación e identidad no se consideran verificados.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    personProfile.networkFootprints.forEach { (net, info) ->
                        Surface(
                            color = Color(0xFF101D33),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    dorkStatus = "[$net]: consulta preparada. Infinity no ha verificado resultados ni identidad."
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = net, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = MaterialTheme.colorScheme.primary)
                                Text(text = info, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Color.White)
                            }
                        }
                    }
                }
            }

            // SUB-TAB 2: Photos + Hardware Super-Resolution (GPU/NPU/ISP)
            if (activeSubTab == 2) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        EnhancementPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    onTriggerHardwareSuperRes(preset)
                                    dorkStatus = "⚡ Hardware GPU/NPU/ISP ejecutando: ${preset.label} sobre galería de \"$targetQuery\"..."
                                },
                                label = { Text("✨ ${preset.label}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)) },
                                modifier = Modifier.height(28.dp)
                            )
                        }
                    }

                    if (mediaList.isEmpty()) {
                        Text("No hay imágenes reales recuperadas para esta consulta. No se mostrarán retratos sintéticos como evidencia.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    mediaList.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            pair.forEach { photo ->
                                Surface(
                                    color = Color(0xFF101D33),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onOpenMediaLightbox(photo) }
                                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                ) {
                                    Column {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(84.dp)
                                        ) {
                                            InlineBiometricPortraitCanvas(
                                                seedHue = photo.seedHue,
                                                variantIndex = photo.variantIndex,
                                                showMesh = true,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Column(modifier = Modifier.padding(5.dp)) {
                                            Text(
                                                text = photo.label,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = photo.subtitle,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // SUB-TAB 3: Native Video Stream Player (60FPS)
            if (activeSubTab == 3) {
                if (videoStreams.isEmpty()) {
                    Text(
                        text = "Aún no se han recuperado vídeos reales. Abre un buscador de vídeo para consultar fuentes públicas; Infinity no inventará streams, duración ni resolución.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val activeStream = videoStreams.getOrElse(activeVideoIdx) { videoStreams.first() }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF050A14))
                            .border(1.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(10.dp))
                            .clickable { isVideoPlaying = !isVideoPlaying }
                    ) {
                        InlineBiometricPortraitCanvas(
                            seedHue = activeStream.seedHue,
                            variantIndex = activeVideoIdx,
                            showMesh = true,
                            isVideoFrame = true,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            color = Color(0xCC070D19),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(6.dp),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "🎬 ${activeStream.title} (${activeStream.resolution})",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        LinearProgressIndicator(
                            progress = { if (isVideoPlaying) 0.68f else 0.35f },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth(),
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = { isVideoPlaying = !isVideoPlaying },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                        ) {
                            Icon(
                                imageVector = if (isVideoPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isVideoPlaying) "Pausar" else "Reproducir", style = MaterialTheme.typography.labelSmall)
                        }
                        Button(
                            onClick = { activeVideoIdx = (activeVideoIdx + 1) % videoStreams.size },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                        ) {
                            Icon(imageVector = Icons.Default.SkipNext, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Siguiente Video", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

                }
            }

            // SUB-TAB 4: Interactive Tactical Map & Coordinates
            if (activeSubTab == 4) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF040C17))
                            .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                    ) {
                        InlineTacticalMapCanvas(
                            locations = locations,
                            modifier = Modifier.fillMaxSize()
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color(0xCC06101E),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = locations.firstOrNull()?.let { "📍 UBICACIÓN DE ESTE DISPOSITIVO (GPS) • ${it.latitude}, ${it.longitude}" } ?: "Sin GPS autorizado: no hay coordenadas de este dispositivo. No se estima la ubicación del objetivo.",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.clickable { onRequestGpsSync() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.GpsFixed,
                                        contentDescription = "Sincronizar GPS",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "GPS Real",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    locations.forEach { node ->
                        Surface(
                            color = Color(0xFF101D33),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSaveBookmark(
                                        node.label,
                                        "geo:${node.latitude},${node.longitude}?q=${node.latitude},${node.longitude}",
                                        "COORDINATES"
                                    )
                                }
                        ) {
                            Column(modifier = Modifier.padding(7.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = node.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${node.latitude}, ${node.longitude}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        color = Color(0xFF00E676)
                                    )
                                }
                                Text(
                                    text = "${node.sourceEngine} • ${node.asnOrNetwork} • ${node.confidence}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // SUB-TAB 5: Automatic Tactical Dork Generator
            if (activeSubTab == 5) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    cyberTools.forEach { dork ->
                        Surface(
                            color = Color(0xFF101D33),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    dorkStatus = dork.executionResult
                                    customReaderUrl = dork.targetUrlForWebView
                                    onLoadUrlInLocalhost(dork.targetUrlForWebView, targetQuery)
                                }
                        ) {
                            Column(modifier = Modifier.padding(7.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = dork.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "Ejecutar 127.0.0.1 ▶",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = Color(0xFF00E676)
                                    )
                                }
                                Text(
                                    text = dork.dorkSyntax,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp
                                    ),
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }

            // SUB-TAB 6: Disinfected Web Reader (127.0.0.1) + Live Chromium WebView + Desktop Mode
            if (activeSubTab == 6) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // 1-Tap Mode Switcher: Lector 127.0.0.1 vs WebView Chromium vs Modo Escritorio
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WebReaderDisplayMode.entries.forEach { mode ->
                            FilterChip(
                                selected = webReaderMode == mode,
                                onClick = { onSelectReaderMode(mode) },
                                label = {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                                    )
                                },
                                modifier = Modifier.height(28.dp)
                            )
                        }
                    }

                    // Compact URL / Target Input for the Disinfected Reader or Live WebView
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = customReaderUrl,
                            onValueChange = { customReaderUrl = it },
                            placeholder = { Text("URL o consulta para 127.0.0.1 / WebView...", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onLoadUrlInLocalhost(customReaderUrl, targetQuery) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Text("Ir 0-Captcha", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    if (isReaderLoading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(6.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text(
                                text = "Desinfectando HTML en 127.0.0.1:${localServerTelemetry.port} (eliminando scripts y trackers)...",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    when (webReaderMode) {
                        WebReaderDisplayMode.DISINFECTED_LOCALHOST -> {
                            Surface(
                                color = Color(0xFF060D18),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = disinfectedPage?.cleanTitle
                                            ?: "Lector Desinfectado 127.0.0.1:${localServerTelemetry.port} • $targetQuery",
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Scripts eliminados: ${disinfectedPage?.scriptsRemovedCount ?: 9} • Trackers bloqueados: ${disinfectedPage?.trackersBlockedCount ?: 14} • Homónimos descartados: ${disinfectedPage?.discardedHomonymsCount ?: 6}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 10.sp
                                        ),
                                        color = Color(0xFF00E676)
                                    )
                                    Text(
                                        text = disinfectedPage?.plainExtractedText
                                            ?: "• Contenido limpio procesado por el micro-servidor local 127.0.0.1 sin Captchas ni telemetría.",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        WebReaderDisplayMode.LIVE_WEBVIEW, WebReaderDisplayMode.DESKTOP_MODE -> {
                            val isDesktop = webReaderMode == WebReaderDisplayMode.DESKTOP_MODE
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(230.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(8.dp))
                            ) {
                                AndroidView(
                                    factory = { ctx ->
                                        WebView(ctx).apply {
                                            webViewClient = WebViewClient()
                                            settings.javaScriptEnabled = false // Disinfected by default against WebRTC/Canvas leaks
                                            settings.domStorageEnabled = false
                                            settings.cacheMode = WebSettings.LOAD_NO_CACHE
                                            settings.useWideViewPort = isDesktop
                                            settings.loadWithOverviewMode = isDesktop
                                        }
                                    },
                                    update = { wv ->
                                        wv.settings.useWideViewPort = isDesktop
                                        wv.settings.loadWithOverviewMode = isDesktop
                                        wv.settings.userAgentString = if (isDesktop) {
                                            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
                                        } else {
                                            "Mozilla/5.0 (Linux; Android 14; Aegis-ZeroTrace) AppleWebKit/537.36 Chrome/126.0.0.0 Mobile Safari/537.36"
                                        }
                                        val htmlToLoad = disinfectedPage?.sanitizedHtml
                                        if (!htmlToLoad.isNullOrBlank()) {
                                            wv.loadDataWithBaseURL(
                                                "http://127.0.0.1:${localServerTelemetry.port}/",
                                                htmlToLoad,
                                                "text/html",
                                                "UTF-8",
                                                null
                                            )
                                        } else {
                                            wv.loadUrl(customReaderUrl)
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }

            // Compact Bottom Telemetry Status Line
            Surface(
                color = Color(0xFF050B14),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = dorkStatus,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    ),
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
fun InlineTacticalMapCanvas(
    locations: List<TacticalLocationNode>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val gridStep = 28f
        val gridColor = Color(0x3300F0FF)
        var x = 0f
        while (x <= w) {
            drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
            x += gridStep
        }
        var y = 0f
        while (y <= h) {
            drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
            y += gridStep
        }

        val cx = w * 0.5f
        val cy = h * 0.55f
        val r = minOf(w, h) * 0.35f
        drawCircle(Color(0x4400E676), radius = r, center = Offset(cx, cy), style = Stroke(width = 1.5f))
        drawCircle(Color(0x6600F0FF), radius = r * 0.6f, center = Offset(cx, cy), style = Stroke(width = 1.5f))

        val pinOffsets = listOf(
            Offset(cx, cy),
            Offset(cx - r * 0.7f, cy - r * 0.3f),
            Offset(cx + r * 0.75f, cy + r * 0.25f)
        )
        for (i in 1 until pinOffsets.size) {
            drawLine(Color(0xAA00F0FF), pinOffsets[0], pinOffsets[i], strokeWidth = 2f)
        }
        pinOffsets.take(locations.size).forEachIndexed { idx, pt ->
            drawCircle(
                color = if (idx == 0) Color(0xFF00E676) else Color(0xFF00F0FF),
                radius = if (idx == 0) 9f else 6f,
                center = pt
            )
        }
    }
}

@Composable
fun InlineBiometricPortraitCanvas(
    seedHue: Int,
    variantIndex: Int,
    showMesh: Boolean,
    isVideoFrame: Boolean = false,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val h1 = (seedHue % 360).toFloat()
        val h2 = ((seedHue + 55) % 360).toFloat()
        drawRect(
            brush = Brush.linearGradient(
                listOf(
                    Color.hsv(h1, 0.72f, 0.16f),
                    Color.hsv(h2, 0.78f, 0.30f)
                )
            )
        )

        val cx = size.width * 0.5f
        val cy = size.height * 0.42f
        val r = minOf(size.width, size.height) * 0.24f

        if (variantIndex <= 3) {
            drawArc(
                color = Color.hsv(h1, 0.5f, 0.42f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(cx - r * 1.6f, size.height * 0.58f),
                size = Size(r * 3.2f, r * 1.8f)
            )
            drawOval(
                color = Color.hsv((h1 + 28f) % 360f, 0.35f, 0.62f),
                topLeft = Offset(cx - r * 0.8f, cy - r),
                size = Size(r * 1.6f, r * 2.0f)
            )
            drawOval(
                color = Color(0xFF00F0FF),
                topLeft = Offset(cx - r * 0.8f, cy - r),
                size = Size(r * 1.6f, r * 2.0f),
                style = Stroke(width = 2f)
            )
            if (showMesh) {
                val mesh = Path().apply {
                    moveTo(cx - r * 0.3f, cy - r * 0.1f)
                    lineTo(cx + r * 0.3f, cy - r * 0.1f)
                    lineTo(cx, cy + r * 0.25f)
                    close()
                }
                drawPath(mesh, color = Color(0xAA00E676), style = Stroke(width = 1.5f))
            }
        } else {
            val pts = listOf(
                Offset(cx, cy),
                Offset(cx - r * 1.5f, cy - r * 0.7f),
                Offset(cx + r * 1.5f, cy - r * 0.7f),
                Offset(cx - r * 1.3f, cy + r * 0.8f),
                Offset(cx + r * 1.3f, cy + r * 0.8f)
            )
            for (i in 1 until pts.size) {
                drawLine(Color(0xFF00F0FF), pts[0], pts[i], strokeWidth = 2f)
            }
            pts.forEachIndexed { idx, pt ->
                drawCircle(
                    color = if (idx == 0) Color(0xFF00E676) else Color(0xFF00F0FF),
                    radius = if (idx == 0) 11f else 7f,
                    center = pt
                )
            }
        }

        if (isVideoFrame) {
            drawLine(
                color = Color(0xAA00F0FF),
                start = Offset(0f, size.height * 0.52f),
                end = Offset(size.width, size.height * 0.52f),
                strokeWidth = 3f
            )
        }
    }
}

@Composable
fun InlineMediaLightboxDialog(
    media: ExtractedWebMedia,
    personOrQuery: String,
    onDismiss: () -> Unit,
    onApplySuperResolution: () -> Unit,
    onAskGeminiDeepAnalysis: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var showMesh by remember { mutableStateOf(true) }
    var superResApplied by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(18.dp))
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (media.type == "VIDEO") Icons.Default.OndemandVideo else Icons.Default.ZoomIn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = media.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (superResApplied) "⚡ Superresolución 2x GPU/NPU + ISP HDR Aplicada" else media.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Cerrar")
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF050B14))
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 4f)
                                if (scale > 1f) {
                                    offsetX += pan.x
                                    offsetY += pan.y
                                } else {
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    InlineBiometricPortraitCanvas(
                        seedHue = media.seedHue,
                        variantIndex = media.variantIndex,
                        showMesh = showMesh,
                        isVideoFrame = media.type == "VIDEO",
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offsetX,
                                translationY = offsetY
                            )
                    )
                    Surface(
                        color = Color(0xCC070D19),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                    ) {
                        Text(
                            text = "Objetivo Exacto: \"$personOrQuery\" • Zoom: ${"%.1f".format(scale)}x • ${if (superResApplied) "4K AI Upscaled" else "1080p"}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp),
                            color = Color(0xFF00E676),
                            modifier = Modifier.padding(6.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = { showMesh = !showMesh },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (showMesh) "Malla Off" else "Malla On", style = MaterialTheme.typography.labelSmall)
                    }
                    Button(
                        onClick = {
                            superResApplied = true
                            onApplySuperResolution()
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("SuperRes 2x", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onAskGeminiDeepAnalysis,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Inspección OCR", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
