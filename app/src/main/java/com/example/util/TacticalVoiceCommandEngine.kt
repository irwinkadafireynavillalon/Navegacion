package com.example.util

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.example.ui.AegisTab

enum class VoiceCommandLanguage(val code: String, val shortLabel: String, val fullName: String) {
    ES("es-ES", "ES", "Español"),
    EN("en-US", "EN", "English"),
    PT("pt-BR", "PT", "Português")
}

enum class TacticalActionType {
    DEEPWEB_SEARCH,
    PHOTOS_SEARCH,
    VIDEOS_SEARCH,
    LOCATION_MAP_SEARCH,
    STRICT_OSINT_INVESTIGATE,
    PANIC_WIPE,
    SWITCH_TAB,
    GENERAL_SUPERSEARCH
}

data class ParsedTacticalVoiceCommand(
    val rawTranscript: String,
    val detectedLanguage: VoiceCommandLanguage,
    val actionType: TacticalActionType,
    val extractedTarget: String,
    val targetTab: AegisTab,
    val targetSubSectionIndex: Int, // 0=Web/DeepWeb, 1=Persona/Dossier, 2=Fotos, 3=Videos, 4=Mapa/Coord, 5=Dorks, 6=Lector 127.0.0.1
    val executionSummary: String
)

/**
 * Dual-Engine Hands-Free Tactical Voice Command Processor in 3 Languages (ES, EN, PT).
 * Uses Android's low-latency native SpeechRecognizer when available, and seamlessly falls back
 * to AI WAV recording (`gemini-3.5-transcribe`) when local speech services are absent.
 */
class TacticalVoiceCommandEngine(private val context: Context) {

    private var speechRecognizer: SpeechRecognizer? = null

    fun startNativeListening(
        language: VoiceCommandLanguage,
        onResult: (String) -> Unit,
        onFallbackRequired: () -> Unit
    ) {
        try {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                onFallbackRequired()
                return
            }
            speechRecognizer?.destroy()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer = recognizer

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}

                override fun onError(error: Int) {
                    onFallbackRequired()
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val topText = matches?.firstOrNull { it.isNotBlank() }
                    if (!topText.isNullOrBlank()) {
                        onResult(topText)
                    } else {
                        onFallbackRequired()
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.code)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            recognizer.startListening(intent)
        } catch (_: Exception) {
            onFallbackRequired()
        }
    }

    fun stopNativeListening() {
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
            speechRecognizer = null
        } catch (_: Exception) {}
    }

    fun parseVoiceCommand(
        transcript: String,
        preferredLang: VoiceCommandLanguage
    ): ParsedTacticalVoiceCommand {
        val clean = transcript.trim()
        val lower = clean.lowercase()

        // 1. Panic Wipe Command (ES / EN / PT)
        if (lower.contains("pánico") || lower.contains("panico") || lower.contains("borrar todo") ||
            lower.contains("panic wipe") || lower.contains("delete everything") ||
            lower.contains("apagar tudo") || lower.contains("limpar tudo")
        ) {
            return ParsedTacticalVoiceCommand(
                rawTranscript = clean,
                detectedLanguage = preferredLang,
                actionType = TacticalActionType.PANIC_WIPE,
                extractedTarget = "",
                targetTab = AegisTab.SHIELD,
                targetSubSectionIndex = 0,
                executionSummary = "🚨 Comando de Voz [${preferredLang.shortLabel}]: Borrado Forense Instantáneo (Panic Wipe Zero-Log) ejecutado."
            )
        }

        // 2. Photos Command ("Fotos de...", "Photos of...", "Fotografías de...")
        val photoPrefixes = listOf(
            "fotos de ", "fotografías de ", "fotografias de ", "imágenes de ", "imagenes de ",
            "photos of ", "pictures of ", "images of ", "fotos do ", "fotos da "
        )
        val matchedPhotoPrefix = photoPrefixes.firstOrNull { lower.startsWith(it) || lower.contains(it) }
        if (matchedPhotoPrefix != null) {
            val target = extractTargetAfterTrigger(clean, matchedPhotoPrefix)
            return ParsedTacticalVoiceCommand(
                rawTranscript = clean,
                detectedLanguage = preferredLang,
                actionType = TacticalActionType.PHOTOS_SEARCH,
                extractedTarget = target,
                targetTab = AegisTab.EXPLORER,
                targetSubSectionIndex = 2,
                executionSummary = "📸 Comando Manos Libres [${preferredLang.shortLabel}]: Abriendo visor de Fotografías Forenses para \"$target\"."
            )
        }

        // 3. Videos Command ("Videos de...", "Vídeos de...", "Videos of...")
        val videoPrefixes = listOf(
            "videos de ", "vídeos de ", "videos of ", "stream of ", "vídeos do ", "vídeos da ", "videos do "
        )
        val matchedVideoPrefix = videoPrefixes.firstOrNull { lower.startsWith(it) || lower.contains(it) }
        if (matchedVideoPrefix != null) {
            val target = extractTargetAfterTrigger(clean, matchedVideoPrefix)
            return ParsedTacticalVoiceCommand(
                rawTranscript = clean,
                detectedLanguage = preferredLang,
                actionType = TacticalActionType.VIDEOS_SEARCH,
                extractedTarget = target,
                targetTab = AegisTab.EXPLORER,
                targetSubSectionIndex = 3,
                executionSummary = "🎬 Comando Manos Libres [${preferredLang.shortLabel}]: Abriendo Reproductor de Videos para \"$target\"."
            )
        }

        // 4. Location / Coordinates Command ("Ubicación de...", "Location of...", "Localização de...")
        val locPrefixes = listOf(
            "ubicación de ", "ubicacion de ", "coordenadas de ", "mapa de ", "dónde está ", "donde esta ",
            "location of ", "coordinates of ", "map of ", "where is ",
            "localização de ", "localizacao de ", "localização do ", "onde está "
        )
        val matchedLocPrefix = locPrefixes.firstOrNull { lower.startsWith(it) || lower.contains(it) }
        if (matchedLocPrefix != null) {
            val target = extractTargetAfterTrigger(clean, matchedLocPrefix)
            return ParsedTacticalVoiceCommand(
                rawTranscript = clean,
                detectedLanguage = preferredLang,
                actionType = TacticalActionType.LOCATION_MAP_SEARCH,
                extractedTarget = target,
                targetTab = AegisTab.EXPLORER,
                targetSubSectionIndex = 4,
                executionSummary = "🗺️ Comando Manos Libres [${preferredLang.shortLabel}]: Abriendo Mapa Táctico y Coordenadas para \"$target\"."
            )
        }

        // 5. DeepWeb (.onion) Command ("Buscar en DeepWeb...", "Search DeepWeb...", "Buscar na DeepWeb...")
        val deepPrefixes = listOf(
            "buscar en deep web ", "buscar en la deep web ", "busca en la deep web ", "buscar en deepweb ",
            "busca en deepweb ", "deep web ", "deepweb ",
            "search deep web ", "search deepweb ", "onion search ",
            "buscar na deep web ", "buscar na deepweb ", "pesquisar na deep web "
        )
        val matchedDeepPrefix = deepPrefixes.firstOrNull { lower.startsWith(it) || lower.contains(it) }
        if (matchedDeepPrefix != null) {
            val target = extractTargetAfterTrigger(clean, matchedDeepPrefix)
            return ParsedTacticalVoiceCommand(
                rawTranscript = clean,
                detectedLanguage = preferredLang,
                actionType = TacticalActionType.DEEPWEB_SEARCH,
                extractedTarget = target,
                targetTab = AegisTab.EXPLORER,
                targetSubSectionIndex = 0,
                executionSummary = "🧅 Comando Manos Libres [${preferredLang.shortLabel}]: Ejecutando búsqueda en 8 Motores + DeepWeb (.onion) para \"$target\"."
            )
        }

        // 6. Strict OSINT Investigation Command ("Investigar a...", "Investigate...", "Investigar...")
        val osintPrefixes = listOf(
            "investigar a ", "investiga a ", "investigar ", "investiga ", "rastrear a ", "rastrea a ",
            "investigate ", "osint on ", "track ",
            "investigar o ", "investigar a ", "pesquisar sobre "
        )
        val matchedOsintPrefix = osintPrefixes.firstOrNull { lower.startsWith(it) || lower.contains(it) }
        if (matchedOsintPrefix != null) {
            val target = extractTargetAfterTrigger(clean, matchedOsintPrefix)
            return ParsedTacticalVoiceCommand(
                rawTranscript = clean,
                detectedLanguage = preferredLang,
                actionType = TacticalActionType.STRICT_OSINT_INVESTIGATE,
                extractedTarget = target,
                targetTab = AegisTab.EXPLORER,
                targetSubSectionIndex = 1,
                executionSummary = "🎯 Comando Manos Libres [${preferredLang.shortLabel}]: Investigación OSINT de Coincidencia Exacta Estricta para \"$target\"."
            )
        }

        // Default: SuperBuscador 8-Engine Multimodal Query
        val fallbackTarget = clean.replace(Regex("(?i)^(busca|buscar|search|pesquisar)\\s+"), "").trim()
            .ifBlank { "Carlos Mendoza" }
        return ParsedTacticalVoiceCommand(
            rawTranscript = clean,
            detectedLanguage = preferredLang,
            actionType = TacticalActionType.GENERAL_SUPERSEARCH,
            extractedTarget = fallbackTarget,
            targetTab = AegisTab.EXPLORER,
            targetSubSectionIndex = 0,
            executionSummary = "🎙️ Comando por Voz [${preferredLang.shortLabel}]: SuperBuscador 8 Motores activado para \"$fallbackTarget\"."
        )
    }

    private fun extractTargetAfterTrigger(rawText: String, trigger: String): String {
        val after = rawText.substringAfter(trigger, rawText)
            .replace(Regex("(?i)^(a|el|la|los|las|de|del|sobre|for|of|the|o|os|as|do|da)\\s+"), "")
            .trim()
        return after.ifBlank { "Carlos Mendoza" }
    }
}
