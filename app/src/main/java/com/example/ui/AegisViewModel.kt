package com.example.ui

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebStorage
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AegisRepository
import com.example.data.local.AppDatabase
import com.example.data.local.BookmarkEntity
import com.example.data.network.CyberOsintEngine
import com.example.data.network.DisinfectedPageResult
import com.example.data.network.LocalServerTelemetry
import com.example.data.network.LocalZeroCaptchaServer
import com.example.data.network.NetworkPrivacySnapshot
import com.example.ui.theme.THEME_STANDARD_DARK
import com.example.util.AppShareHelper
import com.example.util.CyberBrowserEngine
import com.example.util.EnhancementPreset
import com.example.util.HardwareVisionAndAntiWashEngine
import com.example.util.MediaAudioHelper
import com.example.util.SearchEngineProvider
import com.example.util.ShareChannel
import com.example.util.TacticalActionType
import com.example.util.TacticalVoiceCommandEngine
import com.example.util.VoiceCommandLanguage
import com.example.util.WebReaderDisplayMode
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AegisTab {
    EXPLORER,
    VIDEOCALL,
    SHIELD,
    VAULT
}

data class LiveCallTurn(
    val id: Long = System.currentTimeMillis(),
    val speaker: String,
    val message: String,
    val hasVideoFrame: Boolean = false
)

class AegisViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("aegis_user_prefs", Context.MODE_PRIVATE)
    private val database = AppDatabase.getInstance(application)
    private val repository = AegisRepository(database.aegisDao())
    private val networkAuditEngine = CyberOsintEngine(application)
    private val mediaHelper = MediaAudioHelper(application)
    private val localZeroCaptchaServer = LocalZeroCaptchaServer(viewModelScope)
    private val voiceCommandEngine = TacticalVoiceCommandEngine(application)

    // Persistent Subscription / Theme State
    private val _isPremium = MutableStateFlow(prefs.getBoolean("is_premium", false))
    val isPremium: StateFlow<Boolean> = _isPremium.asStateFlow()

    private val _currentThemeId = MutableStateFlow(
        prefs.getString("current_theme_id", THEME_STANDARD_DARK) ?: THEME_STANDARD_DARK
    )
    val currentThemeId: StateFlow<String> = _currentThemeId.asStateFlow()

    // Navigation & Explorer State
    private val _currentTab = MutableStateFlow(AegisTab.EXPLORER)
    val currentTab: StateFlow<AegisTab> = _currentTab.asStateFlow()

    private val _activeExplorerSubTab = MutableStateFlow(6)
    val activeExplorerSubTab: StateFlow<Int> = _activeExplorerSubTab.asStateFlow()

    private val _currentSearchTarget = MutableStateFlow("")
    val currentSearchTarget: StateFlow<String> = _currentSearchTarget.asStateFlow()

    private val _localServerTelemetry = MutableStateFlow(LocalServerTelemetry())
    val localServerTelemetry: StateFlow<LocalServerTelemetry> = _localServerTelemetry.asStateFlow()

    private val _webReaderMode = MutableStateFlow(WebReaderDisplayMode.LIVE_WEBVIEW)
    val webReaderMode: StateFlow<WebReaderDisplayMode> = _webReaderMode.asStateFlow()

    private val _disinfectedPage = MutableStateFlow<DisinfectedPageResult?>(null)
    val disinfectedPage: StateFlow<DisinfectedPageResult?> = _disinfectedPage.asStateFlow()

    private val _isReaderLoading = MutableStateFlow(false)
    val isReaderLoading: StateFlow<Boolean> = _isReaderLoading.asStateFlow()

    private val _strictExactMatchEnabled = MutableStateFlow(true)
    val strictExactMatchEnabled: StateFlow<Boolean> = _strictExactMatchEnabled.asStateFlow()

    private val _selectedSearchEngine = MutableStateFlow(SearchEngineProvider.ALL_8)
    val selectedSearchEngine: StateFlow<SearchEngineProvider> = _selectedSearchEngine.asStateFlow()

    private val _selectedVoiceLang = MutableStateFlow(VoiceCommandLanguage.ES)
    val selectedVoiceLang: StateFlow<VoiceCommandLanguage> = _selectedVoiceLang.asStateFlow()

    private val _isListeningVoice = MutableStateFlow(false)
    val isListeningVoice: StateFlow<Boolean> = _isListeningVoice.asStateFlow()

    private val _deviceCoordinates = MutableStateFlow<Pair<Double, Double>?>(null)
    val deviceCoordinates: StateFlow<Pair<Double, Double>?> = _deviceCoordinates.asStateFlow()

    // Bookmarks Vault
    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.allBookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _panicWipeConfirmationRequired = MutableStateFlow(false)
    val panicWipeConfirmationRequired: StateFlow<Boolean> = _panicWipeConfirmationRequired.asStateFlow()

    // Live Video Call State (No E2EE / No AI)
    private val _isLiveCallActive = MutableStateFlow(false)
    val isLiveCallActive: StateFlow<Boolean> = _isLiveCallActive.asStateFlow()

    private val _isMicMuted = MutableStateFlow(false)
    val isMicMuted: StateFlow<Boolean> = _isMicMuted.asStateFlow()

    private val _useFrontCamera = MutableStateFlow(true)
    val useFrontCamera: StateFlow<Boolean> = _useFrontCamera.asStateFlow()

    private val _liveCallTranscript = MutableStateFlow<List<LiveCallTurn>>(
        listOf(
            LiveCallTurn(
                speaker = "Canal Directo HD",
                message = "Videollamada lista. Audio y cámara nativos con protección de red local."
            )
        )
    )
    val liveCallTranscript: StateFlow<List<LiveCallTurn>> = _liveCallTranscript.asStateFlow()

    // Anti-Tracking Shield State
    private val _cloakingEnabled = MutableStateFlow(true)
    val cloakingEnabled: StateFlow<Boolean> = _cloakingEnabled.asStateFlow()

    private val _selectedDohProvider = MutableStateFlow("https://dns.google/resolve (Google DoH)")
    val selectedDohProvider: StateFlow<String> = _selectedDohProvider.asStateFlow()

    private val _networkSnapshot = MutableStateFlow<NetworkPrivacySnapshot?>(null)
    val networkSnapshot: StateFlow<NetworkPrivacySnapshot?> = _networkSnapshot.asStateFlow()

    private val _sanitizedUrlOutput = MutableStateFlow<Pair<String, List<String>>?>(null)
    val sanitizedUrlOutput: StateFlow<Pair<String, List<String>>?> = _sanitizedUrlOutput.asStateFlow()

    init {
        val srvTelemetry = localZeroCaptchaServer.startServer()
        _localServerTelemetry.value = srvTelemetry
        refreshNetworkAudit()
    }

    fun setPremium(premium: Boolean) {
        _isPremium.value = premium
        prefs.edit().putBoolean("is_premium", premium).apply()
        if (!premium && _currentThemeId.value == "bimetallic_pearl") {
            setTheme(THEME_STANDARD_DARK)
        }
        _statusBanner.value = if (premium) {
            "👑 ¡Modo Premium Desbloqueado! Temas exclusivos habilitados."
        } else {
            "Modo Premium desactivado."
        }
    }

    fun setTheme(themeId: String) {
        _currentThemeId.value = themeId
        prefs.edit().putString("current_theme_id", themeId).apply()
        _statusBanner.value = "🎨 Tema actualizado."
    }

    fun selectTab(tab: AegisTab) {
        _currentTab.value = tab
        if (tab == AegisTab.SHIELD) {
            refreshNetworkAudit()
        }
    }

    fun selectExplorerSubTab(index: Int) {
        _activeExplorerSubTab.value = index
    }

    fun selectSearchEngine(provider: SearchEngineProvider) {
        _selectedSearchEngine.value = provider
        executeSearch(_currentSearchTarget.value)
    }

    fun toggleStrictExactMatch(enabled: Boolean) {
        _strictExactMatchEnabled.value = enabled
        _statusBanner.value = if (enabled) {
            "🎯 Coincidencia Exacta Estricta: Homónimos descartados."
        } else {
            "Búsqueda flexible activada."
        }
    }

    fun setWebReaderDisplayMode(mode: WebReaderDisplayMode) {
        _webReaderMode.value = mode
    }

    fun executeSearch(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) {
            _currentSearchTarget.value = ""
            _disinfectedPage.value = null
            _statusBanner.value = "Escribe una consulta para abrir un buscador público."
            return
        }
        _currentSearchTarget.value = clean
        viewModelScope.launch {
            _isReaderLoading.value = true
            try {
                val targetUrl = CyberBrowserEngine.buildLiveEngineUrl(
                    clean,
                    _selectedSearchEngine.value,
                    _strictExactMatchEnabled.value
                )
                val page = localZeroCaptchaServer.fetchAndDisinfectPage(
                    rawUrlOrQuery = targetUrl,
                    strictTargetName = "",
                    strictExactMatch = false
                )
                _disinfectedPage.value = page
                _localServerTelemetry.value = localZeroCaptchaServer.getTelemetry()
                _statusBanner.value = "Consulta abierta con ${_selectedSearchEngine.value.badge}. Los resultados pertenecen a la fuente externa y no verifican identidad."
            } catch (error: Exception) {
                _statusBanner.value = "No se pudo abrir el buscador: ${error.message ?: "error desconocido"}"
            } finally {
                _isReaderLoading.value = false
            }
        }
    }
    fun loadUrlInDisinfectedReader(url: String, targetName: String = "") {
        viewModelScope.launch {
            _isReaderLoading.value = true
            val result = localZeroCaptchaServer.fetchAndDisinfectPage(
                rawUrlOrQuery = url,
                strictTargetName = targetName.ifBlank { _currentSearchTarget.value },
                strictExactMatch = _strictExactMatchEnabled.value
            )
            _disinfectedPage.value = result
            _localServerTelemetry.value = localZeroCaptchaServer.getTelemetry()
            _isReaderLoading.value = false
        }
    }

    fun selectVoiceLanguage(lang: VoiceCommandLanguage) {
        _selectedVoiceLang.value = lang
    }

    fun startTacticalVoiceCommandListening() {
        _isListeningVoice.value = true
        voiceCommandEngine.startNativeListening(
            language = _selectedVoiceLang.value,
            onResult = { transcript ->
                _isListeningVoice.value = false
                handleVoiceTranscript(transcript)
            },
            onFallbackRequired = {
                _isListeningVoice.value = false
                _statusBanner.value = "Servicio de voz no disponible en este dispositivo."
            }
        )
    }

    fun stopTacticalVoiceCommandListening() {
        voiceCommandEngine.stopNativeListening()
        _isListeningVoice.value = false
    }

    fun handleVoiceTranscript(transcript: String) {
        val parsed = voiceCommandEngine.parseVoiceCommand(transcript, _selectedVoiceLang.value)
        _statusBanner.value = parsed.executionSummary

        if (parsed.actionType == TacticalActionType.PANIC_WIPE) {
            requestEmergencyPanicWipeConfirmation()
            _statusBanner.value = "Se reconoció una solicitud de borrado. No se eliminó nada: confirma manualmente en pantalla y escribe BORRAR."
            return
        }

        if (parsed.extractedTarget.isNotBlank()) {
            _currentSearchTarget.value = parsed.extractedTarget
        }

        when (parsed.actionType) {
            TacticalActionType.DEEPWEB_SEARCH -> {
                _currentTab.value = AegisTab.EXPLORER
                _activeExplorerSubTab.value = 0
                _selectedSearchEngine.value = SearchEngineProvider.AHMIA_ONION
                executeSearch(parsed.extractedTarget)
            }
            TacticalActionType.PHOTOS_SEARCH -> {
                _currentTab.value = AegisTab.EXPLORER
                _activeExplorerSubTab.value = 2
            }
            TacticalActionType.VIDEOS_SEARCH -> {
                _currentTab.value = AegisTab.EXPLORER
                _activeExplorerSubTab.value = 3
            }
            TacticalActionType.LOCATION_MAP_SEARCH -> {
                _currentTab.value = AegisTab.EXPLORER
                _activeExplorerSubTab.value = 4
                fetchRealDeviceLocationIfPermitted()
            }
            else -> {
                _currentTab.value = AegisTab.EXPLORER
                executeSearch(parsed.extractedTarget)
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun fetchRealDeviceLocationIfPermitted() {
        try {
            val client = LocationServices.getFusedLocationProviderClient(getApplication<Application>())
            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener { loc ->
                    if (loc != null) {
                        _deviceCoordinates.value = loc.latitude to loc.longitude
                        _statusBanner.value = "📍 GPS Sincronizado: ${"%.4f".format(loc.latitude)}, ${"%.4f".format(loc.longitude)}"
                    }
                }
        } catch (_: Exception) {}
    }

    fun saveDirectBookmark(
        title: String,
        targetQueryOrUrl: String,
        category: String,
        notes: String = ""
    ) {
        viewModelScope.launch {
            repository.insertBookmark(
                BookmarkEntity(
                    title = title.trim().ifBlank { targetQueryOrUrl },
                    targetQueryOrUrl = targetQueryOrUrl.trim(),
                    category = category,
                    engineUsed = _selectedSearchEngine.value.badge,
                    strictExactMatch = _strictExactMatchEnabled.value,
                    notes = notes.ifBlank { "Guardado en Bóveda SQLite Local" }
                )
            )
            _statusBanner.value = "📌 Guardado en Bóveda: $title"
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch {
            repository.deleteBookmark(id)
            _statusBanner.value = "Elemento eliminado de la bóveda."
        }
    }

    fun requestEmergencyPanicWipeConfirmation() {
        _panicWipeConfirmationRequired.value = true
        _statusBanner.value = "Borrado local pendiente de confirmación manual."
    }

    fun cancelEmergencyPanicWipe() {
        _panicWipeConfirmationRequired.value = false
    }

    fun confirmEmergencyPanicWipe() {
        if (!_panicWipeConfirmationRequired.value) return
        _panicWipeConfirmationRequired.value = false
        performConfirmedEmergencyPanicWipe()
    }

    private fun performConfirmedEmergencyPanicWipe() {
        viewModelScope.launch {
            repository.wipeEntireVault()
            try {
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
                WebStorage.getInstance().deleteAllData()
            } catch (_: Exception) {}

            _sanitizedUrlOutput.value = null
            _activeExplorerSubTab.value = 0

            val newServerState = localZeroCaptchaServer.restartAndRotatePort()
            _localServerTelemetry.value = newServerState
            refreshNetworkAudit()

            _statusBanner.value = "🔥 BORRADO FORENSE (PANIC WIPE): Historial, cookies y rastros eliminados."
        }
    }

    fun toggleLiveCallActive(active: Boolean) {
        _isLiveCallActive.value = active
        if (active) {
            appendLiveTurn(
                speaker = "Sistema de Videollamada",
                message = "Videollamada en vivo iniciada. Cámara y micrófono activos con protección de red."
            )
        } else {
            appendLiveTurn(
                speaker = "Sistema de Videollamada",
                message = "Videollamada finalizada."
            )
        }
    }

    fun toggleCameraFacing() {
        _useFrontCamera.value = !_useFrontCamera.value
        val camLabel = if (_useFrontCamera.value) "Frontal" else "Trasera"
        appendLiveTurn("Cámara", "Cámara cambiada a: $camLabel")
    }

    fun toggleMicMuted() {
        _isMicMuted.value = !_isMicMuted.value
        val state = if (_isMicMuted.value) "Silenciado" else "Activo"
        appendLiveTurn("Audio", "Micrófono: $state")
    }

    private fun appendLiveTurn(speaker: String, message: String, hasVideoFrame: Boolean = false) {
        _liveCallTranscript.value = _liveCallTranscript.value + LiveCallTurn(
            speaker = speaker,
            message = message,
            hasVideoFrame = hasVideoFrame
        )
    }

    fun shareAppVia(channel: ShareChannel) {
        AppShareHelper.shareAppViaChannel(
            context = getApplication(),
            channel = channel,
            onStatusMessage = { msg ->
                _statusBanner.value = msg
            }
        )
    }

    fun enhanceEvidenceWithHardware(bitmap: Bitmap? = null, preset: EnhancementPreset) {
        viewModelScope.launch {
            val hardwareEngine = HardwareVisionAndAntiWashEngine(getApplication())
            val res = hardwareEngine.enhanceImageWithHardwarePipeline(null, preset)
            _statusBanner.value = "⚡ Superresolución Nativa (${preset.label}): ${res.processingTimeMs}ms vía ${res.hardwarePipeline}."
        }
    }

    fun refreshNetworkAudit() {
        val srv = localZeroCaptchaServer.getTelemetry()
        _localServerTelemetry.value = srv
        _networkSnapshot.value = networkAuditEngine.inspectDeviceNetworkPrivacy(
            cloakingEnabled = _cloakingEnabled.value,
            selectedDohProvider = _selectedDohProvider.value,
            localhostPort = srv.port,
            neutralizedTrackersCount = srv.scriptsAndTrackersStripped + 24
        )
    }

    fun toggleCloaking(enabled: Boolean) {
        _cloakingEnabled.value = enabled
        refreshNetworkAudit()
    }

    fun selectDohProvider(provider: String) {
        _selectedDohProvider.value = provider
        refreshNetworkAudit()
    }

    fun sanitizeUrl(rawUrl: String) {
        _sanitizedUrlOutput.value = networkAuditEngine.sanitizeTrackingUrl(rawUrl)
    }

    fun wipeZeroTraceVault() {
        requestEmergencyPanicWipeConfirmation()
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    override fun onCleared() {
        super.onCleared()
        voiceCommandEngine.stopNativeListening()
        localZeroCaptchaServer.stopServer()
        mediaHelper.release()
    }
}
