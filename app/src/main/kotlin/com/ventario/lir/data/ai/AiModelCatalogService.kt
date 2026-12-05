package com.ventario.lir.data.ai

import com.ventario.lir.data.prefs.AiAuthStyle
import com.ventario.lir.data.prefs.AiProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class AiModelOption(
    val id: String,
    val displayName: String,
)

data class AiModelCatalog(
    val models: List<AiModelOption>,
    val recommendedId: String?,
) {
    val recommended: AiModelOption?
        get() = models.firstOrNull { it.id == recommendedId }
}

/**
 * Discovers the models available to a saved provider key and ranks the ones suitable for
 * LIR research. The key is only sent to the selected provider's model endpoint.
 */
object AiModelCatalogService {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun fetch(provider: AiProvider, rawKey: String): Result<AiModelCatalog> =
        withContext(Dispatchers.IO) {
            val key = rawKey.trim()
            if (key.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Guarda una clave primero."))
            }

            runCatching {
                val endpoint = when (provider) {
                    AiProvider.GEMINI ->
                        "${provider.testUrl}?key=${URLEncoder.encode(key, "UTF-8")}&pageSize=200"
                    AiProvider.ANTHROPIC -> "${provider.testUrl}?limit=100"
                    else -> provider.testUrl
                }
                val body = request(provider, key, endpoint)
                val models = parseModels(provider, body)
                if (models.isEmpty()) {
                    error("El proveedor no devolvió modelos compatibles para investigación.")
                }
                val ranked = rank(provider, models)
                AiModelCatalog(
                    models = ranked,
                    recommendedId = ranked.firstOrNull()?.id,
                )
            }
        }

    private fun request(provider: AiProvider, key: String, endpoint: String): String {
        val connection = URL(endpoint).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.useCaches = false
            connection.setRequestProperty("Accept", "application/json")
            when (provider.authStyle) {
                AiAuthStyle.BEARER -> connection.setRequestProperty("Authorization", "Bearer $key")
                AiAuthStyle.ANTHROPIC -> {
                    connection.setRequestProperty("x-api-key", key)
                    connection.setRequestProperty("anthropic-version", "2023-06-01")
                }
                AiAuthStyle.QUERY_KEY -> Unit
            }

            val code = connection.responseCode
            val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException(friendlyError(code, body))
            }
            return body
        } finally {
            connection.disconnect()
        }
    }

    private fun parseModels(provider: AiProvider, body: String): List<AiModelOption> {
        val root = runCatching { json.parseToJsonElement(body) }.getOrNull() ?: return emptyList()
        val array = when (root) {
            is JsonArray -> root
            is JsonObject -> root["models"]?.jsonArray
                ?: root["data"]?.jsonArray
                ?: return emptyList()
            else -> return emptyList()
        }

        val models = array.mapNotNull { element ->
            val item = element as? JsonObject ?: return@mapNotNull null
            val rawId = item["id"]?.jsonPrimitive?.contentOrNull
                ?: item["name"]?.jsonPrimitive?.contentOrNull
                ?: return@mapNotNull null
            val id = rawId.removePrefix("models/").trim()
            if (id.isBlank()) return@mapNotNull null

            if (provider == AiProvider.GEMINI) {
                val methods = item["supportedGenerationMethods"]?.jsonArray
                    ?.mapNotNull { it.jsonPrimitive.contentOrNull }
                if (methods != null && "generateContent" !in methods) return@mapNotNull null
            }

            val display = item["display_name"]?.jsonPrimitive?.contentOrNull
                ?: item["displayName"]?.jsonPrimitive?.contentOrNull
                ?: id
            AiModelOption(id = id, displayName = display)
        }

        return models.distinctBy { it.id }
    }

    private fun rank(provider: AiProvider, models: List<AiModelOption>): List<AiModelOption> =
        models
            .map { model -> model to score(provider, model) }
            .filter { (_, score) -> score > EXCLUDED_SCORE }
            .sortedWith(
                compareByDescending<Pair<AiModelOption, Int>> { it.second }
                    .thenBy { it.first.id.length }
                    .thenBy { it.first.id },
            )
            .map { it.first }

    private fun score(provider: AiProvider, model: AiModelOption): Int {
        val id = model.id.lowercase()
        val text = "${model.id} ${model.displayName}".lowercase()
        val excluded = listOf(
            "embedding", "embed-", "text-embedding", "tts", "whisper", "dall-e",
            "moderation", "realtime", "transcribe", "rerank", "image", "audio",
        )
        if (excluded.any { it in text }) return EXCLUDED_SCORE

        var score = when (provider) {
            AiProvider.GEMINI -> when {
                "gemini-3" in id && "pro" in id -> 135
                "gemini-3" in id -> 110
                "gemini-2.5-pro" in id -> 125
                "gemini-2.5-flash" in id -> 92
                "gemini-2.0" in id -> 62
                "gemini-1.5-pro" in id -> 40
                else -> 10
            }
            AiProvider.OPENAI -> when {
                "gpt-5" in id -> 110
                "gpt-4.1" in id -> 95
                "o4" in id -> 92
                "o3" in id -> 88
                "gpt-4o" in id -> 78
                else -> 10
            }
            AiProvider.ANTHROPIC -> when {
                "opus-4" in id -> 110
                "sonnet-4" in id -> 100
                "claude-3-7" in id -> 75
                "claude-3-5" in id -> 55
                else -> 10
            }
            AiProvider.OPENCODE -> when {
                "pro" in id || "max" in id -> 30
                else -> 10
            }
        }

        if ("pro" in id && provider != AiProvider.ANTHROPIC) score += 8
        if ("flash" in id || "haiku" in id) score += 3
        if ("latest" in id) score += 8
        if ("preview" in id) score += 2
        if ("legacy" in id || "deprecated" in id || "old" in id) score -= 40
        if (Regex("""(0301|0314|0613|1106)""").containsMatchIn(id)) score -= 8
        return score
    }

    private fun friendlyError(code: Int, body: String): String {
        val providerMessage = Regex("\"message\"\\s*:\\s*\"([^\"]+)\"")
            .find(body)
            ?.groupValues
            ?.get(1)
            ?: Regex("\"error_description\"\\s*:\\s*\"([^\"]+)\"")
                .find(body)
                ?.groupValues
                ?.get(1)

        val base = when (code) {
            401, 403 -> "Clave rechazada (HTTP $code)"
            404 -> "Endpoint de modelos no disponible (HTTP $code)"
            429 -> "Límite de consultas alcanzado (HTTP 429)"
            in 500..599 -> "El proveedor no respondió (HTTP $code)"
            else -> "Error HTTP $code"
        }
        return if (providerMessage.isNullOrBlank()) base else "$base · ${providerMessage.take(140)}"
    }

    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 12_000
    private const val EXCLUDED_SCORE = -1000
}
