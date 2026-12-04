package com.example.util

import android.net.Uri

enum class BrowserSearchCategory(val title: String) {
    ALL_WEB("Todo Web"),
    PEOPLE_OSINT("Personas"),
    PHOTOS("Fotos e Imágenes"),
    VIDEOS("Videos"),
    LOCATIONS_MAP("Ubicación y Mapa"),
    CYBER_TOOLS("Ciberpolicía OSINT"),
    DEEP_ONION("Deep Web"),
    LOCALHOST_READER("Lector 127.0.0.1")
}

enum class SearchEngineProvider(
    val id: String,
    val badge: String,
    val baseUrlTemplate: String,
    val isDeepWeb: Boolean = false
) {
    ALL_8("ALL_8", "DuckDuckGo (HTML)", "https://html.duckduckgo.com/html/?q=%s"),
    GOOGLE("GOOGLE", "Google", "https://www.google.com/search?q=%s"),
    BING("BING", "🅱️ Bing", "https://www.bing.com/search?q=%s"),
    DUCKDUCKGO("DDG", "🦆 DuckDuckGo", "https://html.duckduckgo.com/html/?q=%s"),
    BRAVE("BRAVE", "🦁 Brave", "https://search.brave.com/search?q=%s"),
    ARCHIVE("ARCHIVE", "🏛️ Internet Archive", "https://web.archive.org/web/*/%s"),
    DEEPSEEK("DEEPSEEK", "DuckDuckGo · análisis", "https://html.duckduckgo.com/html/?q=%s+analysis"),
    AHMIA_ONION("AHMIA", "Ahmia · índice .onion", "https://ahmia.fi/search/?q=%s", isDeepWeb = true),
    TOR_INDEX("TOR_INDEX", "Ahmia · búsqueda pública", "https://ahmia.fi/search/?q=%s+onion", isDeepWeb = true)
}

enum class WebReaderDisplayMode(val label: String) {
    DISINFECTED_LOCALHOST("Lector local de texto filtrado"),
    LIVE_WEBVIEW("🌐 WebView Chromium"),
    DESKTOP_MODE("🖥️ Modo Escritorio")
}

data class StrictMatchAudit(
    val fullTargetPhrase: String,
    val tokensRequired: List<String>,
    val exactMatchesRetained: Int,
    val homonymFalsePositivesDiscarded: Int,
    val discardedExamples: List<String>
)

data class TacticalLocationNode(
    val id: String,
    val label: String,
    val latitude: Double,
    val longitude: Double,
    val confidence: String,
    val sourceEngine: String,
    val asnOrNetwork: String
)

data class ExtractedWebMedia(
    val id: String,
    val url: String,
    val type: String, // "IMAGE" or "VIDEO"
    val label: String,
    val subtitle: String,
    val seedHue: Int,
    val variantIndex: Int = 0
)

data class PersonOsintProfile(
    val fullNameOrTarget: String,
    val handleSlug: String,
    val biometricHashId: String,
    val confidenceScore: String,
    val locationCorrelation: String,
    val networkFootprints: List<Pair<String, String>>,
    val seedHue: Int,
    val strictAudit: StrictMatchAudit
)

data class BrowserVideoStream(
    val index: Int,
    val title: String,
    val duration: String,
    val resolution: String,
    val description: String,
    val seedHue: Int
)

data class CyberDorkTool(
    val id: String,
    val title: String,
    val dorkSyntax: String,
    val executionResult: String,
    val targetUrlForWebView: String
)

data class WebSearchResultItem(
    val engineBadge: String,
    val displayUrl: String,
    val realTargetUrl: String,
    val title: String,
    val snippet: String,
    val targetCategory: BrowserSearchCategory,
    val isOnion: Boolean = false,
    val isExactFullNameMatch: Boolean = false
)

object CyberBrowserEngine {

    fun cleanSearchQuery(rawInput: String): String {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return ""
        if (trimmed.contains("?q=")) {
            val qPart = trimmed.substringAfter("?q=").substringBefore("&")
            if (qPart.isNotBlank()) {
                return try {
                    java.net.URLDecoder.decode(qPart, "UTF-8").trim()
                } catch (_: Exception) {
                    qPart.trim()
                }
            }
        }
        return trimmed
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .removeSuffix("/")
            .replace("\"", "")
            .trim()
    }

    fun buildStrictMatchAudit(rawQuery: String): StrictMatchAudit {
        val clean = cleanSearchQuery(rawQuery)
        val tokens = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
        return StrictMatchAudit(
            fullTargetPhrase = if (clean.isBlank()) "" else "\"$clean\"",
            tokensRequired = tokens,
            exactMatchesRetained = 0,
            homonymFalsePositivesDiscarded = 0,
            discardedExamples = listOf(
                "Infinity todavía no ha consultado ni verificado resultados de identidad.",
                "Usar una frase entre comillas solicita una búsqueda exacta al motor, pero no confirma que los resultados correspondan a una persona concreta."
            )
        )
    }

    fun buildLiveEngineUrl(
        query: String,
        provider: SearchEngineProvider,
        strictExactMatch: Boolean
    ): String {
        val clean = cleanSearchQuery(query)
        val formattedQuery = if (strictExactMatch && clean.contains(" ")) {
            "\"$clean\""
        } else {
            clean
        }
        val encoded = Uri.encode(formattedQuery)
        return String.format(provider.baseUrlTemplate, encoded)
    }

    fun buildPersonProfile(rawQuery: String): PersonOsintProfile {
        val q = cleanSearchQuery(rawQuery)
        val hue = q.hashCode() and 0x7fffffff
        return PersonOsintProfile(
            fullNameOrTarget = q,
            handleSlug = "No asignado",
            biometricHashId = "No calculado",
            confidenceScore = "Identidad no verificada",
            locationCorrelation = "Sin datos de ubicación de la persona.",
            networkFootprints = emptyList(),
            seedHue = hue % 360,
            strictAudit = buildStrictMatchAudit(q)
        )
    }

    fun buildTacticalLocations(
        rawQuery: String,
        deviceLat: Double? = null,
        deviceLon: Double? = null
    ): List<TacticalLocationNode> {
        if (deviceLat == null || deviceLon == null) return emptyList()
        return listOf(
            TacticalLocationNode(
                id = "device_location",
                label = "Ubicación de este dispositivo",
                latitude = deviceLat,
                longitude = deviceLon,
                confidence = "GPS del dispositivo; no es la ubicación del objetivo",
                sourceEngine = "FusedLocationProvider",
                asnOrNetwork = "No consultado"
            )
        )
    }

    fun buildMediaItemsForQuery(
        rawQuery: String,
        category: BrowserSearchCategory
    ): List<ExtractedWebMedia> {
        // No se fabrican miniaturas, rostros ni URLs multimedia sin resultados de una fuente real.
        return emptyList()
    }

    fun buildVideoStreams(rawQuery: String): List<BrowserVideoStream> {
        // No se inventan títulos, duraciones ni streams. Los vídeos se muestran al consultar un motor real.
        return emptyList()
    }

    fun buildCyberPoliceTools(rawQuery: String): List<CyberDorkTool> {
        val q = cleanSearchQuery(rawQuery)
        if (q.isBlank()) return emptyList()
        val quoted = "\"" + q + "\""
        val queries = listOf(
            Triple("public_profiles", "Perfiles públicos", "site:linkedin.com OR site:github.com OR site:facebook.com $quoted"),
            Triple("public_documents", "Documentos públicos", "filetype:pdf OR filetype:docx $quoted"),
            Triple("public_archive", "Archivo web público", "site:archive.org $quoted")
        )
        return queries.map { (id, title, syntax) ->
            CyberDorkTool(
                id = id,
                title = title,
                dorkSyntax = syntax,
                executionResult = "Consulta preparada. El resultado se obtiene al abrir el buscador; Infinity aún no lo ha verificado.",
                targetUrlForWebView = "https://html.duckduckgo.com/html/?q=" + Uri.encode(syntax)
            )
        }
    }

    fun buildWebSearchResults(
        rawQuery: String,
        strictExactMatch: Boolean = true
    ): List<WebSearchResultItem> {
        val q = cleanSearchQuery(rawQuery)
        if (q.isBlank()) return emptyList()
        val searchText = if (strictExactMatch && q.contains(" ")) "\"" + q + "\"" else q
        val encoded = Uri.encode(searchText)
        val sources = listOf(
            Triple("Google", "https://www.google.com/search?q=$encoded", BrowserSearchCategory.ALL_WEB),
            Triple("Bing", "https://www.bing.com/search?q=$encoded", BrowserSearchCategory.ALL_WEB),
            Triple("DuckDuckGo", "https://html.duckduckgo.com/html/?q=$encoded", BrowserSearchCategory.ALL_WEB),
            Triple("Brave", "https://search.brave.com/search?q=$encoded", BrowserSearchCategory.ALL_WEB),
            Triple("Brave Images", "https://search.brave.com/images?q=$encoded", BrowserSearchCategory.ALL_WEB),
            Triple("DuckDuckGo Videos", "https://duckduckgo.com/?q=$encoded&ia=videos", BrowserSearchCategory.ALL_WEB),
            Triple("Internet Archive", "https://web.archive.org/web/*/$encoded", BrowserSearchCategory.ALL_WEB),
            Triple("Ahmia (índice público)", "https://ahmia.fi/search/?q=$encoded", BrowserSearchCategory.ALL_WEB)
        )
        return sources.mapIndexed { index, item ->
            WebSearchResultItem(
                engineBadge = item.first,
                displayUrl = item.second,
                realTargetUrl = item.second,
                title = "Abrir búsqueda en " + item.first,
                snippet = "La consulta se abrirá en el servicio externo. Infinity no ha verificado los resultados ni la identidad de las coincidencias.",
                targetCategory = item.third,
                isOnion = false,
                isExactFullNameMatch = false
            )
        }
    }


}
