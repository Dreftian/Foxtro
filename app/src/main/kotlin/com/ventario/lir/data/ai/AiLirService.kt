package com.ventario.lir.data.ai

import com.ventario.lir.data.prefs.AiAuthStyle
import com.ventario.lir.data.prefs.AiProvider
import com.ventario.lir.domain.ParsedLirResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class AiLirAssessment(
    val provider: AiProvider,
    val modelId: String,
    val standardPallets: Int?,
    val fullLockPallets: Int?,
    val dollys: Int?,
    val bulkCarts: Int?,
    val notes: List<String>,
    val agreesWithLocal: Boolean = false,
) {
    val totalPallets: Int?
        get() = if (standardPallets != null && fullLockPallets != null) {
            standardPallets + fullLockPallets
        } else {
            null
        }
}

/**
 * Optional second-opinion request. The local parser remains authoritative; the model receives
 * the LIR plus the local result and returns a structured cross-check.
 */
object AiLirService {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun analyze(
        provider: AiProvider,
        modelId: String,
        rawKey: String,
        prompt: String,
    ): Result<AiLirAssessment> = withContext(Dispatchers.IO) {
        runCatching {
            val key = rawKey.trim()
            require(key.isNotEmpty()) { "No hay una clave configurada." }
            require(modelId.isNotBlank()) { "Selecciona primero un modelo de IA." }

            val (endpoint, body) = when (provider) {
                AiProvider.GEMINI -> {
                    val url = "https://generativelanguage.googleapis.com/v1beta/models/" +
                        "${URLEncoder.encode(modelId, "UTF-8")}:generateContent" +
                        "?key=${URLEncoder.encode(key, "UTF-8")}"
                    url to buildJsonObject {
                        putJsonArray("contents") {
                            add(
                                buildJsonObject {
                                    put("role", "user")
                                    putJsonArray("parts") {
                                        add(buildJsonObject { put("text", prompt) })
                                    }
                                },
                            )
                        }
                        putJsonObject("generationConfig") {
                            put("temperature", 0.1)
                            put("responseMimeType", "application/json")
                        }
                    }.toString()
                }

                AiProvider.ANTHROPIC -> {
                    val url = "https://api.anthropic.com/v1/messages"
                    url to buildJsonObject {
                        put("model", modelId)
                        put("max_tokens", 1400)
                        put("temperature", 0.1)
                        put(
                            "system",
                            "Eres un supervisor de rampa Talma/LAP en LIM. " +
                                "Devuelve solo el JSON solicitado, sin markdown.",
                        )
                        putJsonArray("messages") {
                            add(
                                buildJsonObject {
                                    put("role", "user")
                                    put("content", prompt)
                                },
                            )
                        }
                    }.toString()
                }

                AiProvider.OPENAI, AiProvider.OPENCODE -> {
                    val base = provider.testUrl.removeSuffix("/models")
                    val url = "$base/chat/completions"
                    url to buildJsonObject {
                        put("model", modelId)
                        put("temperature", 0.1)
                        putJsonArray("messages") {
                            add(
                                buildJsonObject {
                                    put("role", "system")
                                    put(
                                        "content",
                                        "Eres un supervisor de rampa Talma/LAP en LIM. " +
                                            "Devuelve solo el JSON solicitado, sin markdown.",
                                    )
                                },
                            )
                            add(
                                buildJsonObject {
                                    put("role", "user")
                                    put("content", prompt)
                                },
                            )
                        }
                    }.toString()
                }
            }

            val response = request(provider, key, endpoint, body)
            val bodyJson = json.parseToJsonElement(response).jsonObject
            val text = when (provider) {
                AiProvider.GEMINI -> bodyJson["candidates"]?.jsonArray
                    ?.firstOrNull()?.jsonObject
                    ?.get("content")?.jsonObject
                    ?.get("parts")?.jsonArray
                    ?.mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.contentOrNull }
                    ?.joinToString("\n")
                    .orEmpty()

                AiProvider.ANTHROPIC -> bodyJson["content"]?.jsonArray
                    ?.mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.contentOrNull }
                    ?.joinToString("\n")
                    .orEmpty()

                AiProvider.OPENAI, AiProvider.OPENCODE -> bodyJson["choices"]?.jsonArray
                    ?.firstOrNull()?.jsonObject
                    ?.get("message")?.jsonObject
                    ?.get("content")?.jsonPrimitive
                    ?.contentOrNull
                    .orEmpty()
            }

            val payload = extractJsonObject(text)
            AiLirAssessment(
                provider = provider,
                modelId = modelId,
                standardPallets = payload.intValue("pallets_standard", "standard_pallets", "palletsStandard"),
                fullLockPallets = payload.intValue("pallets_full_lock", "full_lock_pallets", "palletsFullLock"),
                dollys = payload.intValue("dollys", "dollies", "dolly_count"),
                bulkCarts = payload.intValue("bulk_carts", "carretas_bulk", "bulkCarts"),
                notes = payload.stringList("notes", "alertas", "observaciones"),
            )
        }
    }

    private fun request(
        provider: AiProvider,
        key: String,
        endpoint: String,
        body: String,
    ): String {
        val connection = URL(endpoint).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.doOutput = true
            connection.useCaches = false
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.setRequestProperty("Accept", "application/json")
            when (provider.authStyle) {
                AiAuthStyle.BEARER -> connection.setRequestProperty("Authorization", "Bearer $key")
                AiAuthStyle.ANTHROPIC -> {
                    connection.setRequestProperty("x-api-key", key)
                    connection.setRequestProperty("anthropic-version", "2023-06-01")
                }
                AiAuthStyle.QUERY_KEY -> Unit
            }
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }

            val code = connection.responseCode
            val response = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException(friendlyError(code, response))
            }
            return response
        } finally {
            connection.disconnect()
        }
    }

    private fun extractJsonObject(text: String): JsonObject {
        val cleaned = text
            .replace("```json", "")
            .replace("```", "")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        require(start >= 0 && end > start) {
            "La IA no devolvió un JSON válido."
        }
        return json.parseToJsonElement(cleaned.substring(start, end + 1)).jsonObject
    }

    private fun JsonObject.intValue(vararg keys: String): Int? =
        keys.firstNotNullOfOrNull { key ->
            val element = this[key] ?: return@firstNotNullOfOrNull null
            element.jsonPrimitive.intOrNull
                ?: element.jsonPrimitive.contentOrNull?.trim()?.toIntOrNull()
        }

    private fun JsonObject.stringList(vararg keys: String): List<String> =
        keys.firstNotNullOfOrNull { key ->
            val element = this[key] ?: return@firstNotNullOfOrNull null
            when (element) {
                is JsonArray -> element.mapNotNull { it.jsonPrimitive.contentOrNull }
                else -> element.jsonPrimitive.contentOrNull?.let(::listOf)
            }
        }.orEmpty()

    private fun friendlyError(code: Int, body: String): String {
        val providerMessage = Regex("\"message\"\\s*:\\s*\"([^\"]+)\"")
            .find(body)
            ?.groupValues
            ?.get(1)
        val base = when (code) {
            401, 403 -> "Clave rechazada (HTTP $code)"
            404 -> "Modelo o endpoint no disponible (HTTP $code)"
            429 -> "Límite de consultas alcanzado (HTTP 429)"
            in 500..599 -> "El proveedor no respondió (HTTP $code)"
            else -> "Error HTTP $code"
        }
        return if (providerMessage.isNullOrBlank()) base else "$base · ${providerMessage.take(140)}"
    }

    private const val CONNECT_TIMEOUT_MS = 20_000
    private const val READ_TIMEOUT_MS = 90_000
}

/**
 * Builds a compact, deterministic prompt with the local result as a reference.
 */
object AiLirPromptBuilder {

    fun build(result: ParsedLirResult): String {
        val local = result.gseReport
        val positions = result.items
            .filter { it.category.name != "EMPTY_SLOT" }
            .joinToString("\n") { item ->
                "${item.position} | ${item.uldSerial} | ${item.uldType.name} | " +
                    "${item.category.name} | ${item.grossWeightKg ?: "-"} kg | " +
                    item.specialCodes.joinToString("/")
            }
            .take(MAX_POSITIONS_CHARS)
        val bulkReference = if (local.bulkCartsRecommended > local.bulkCartsRequired) {
            "${local.bulkCartsRequired} base / ${local.bulkCartsRecommended} recomendadas"
        } else {
            "${local.bulkCartsRequired}"
        }

        return """
            Analiza esta LIR de LLEGADA a LIM para Talma / LAP.
            Aerolínea: ${result.airline.displayName} (${result.airline.code})
            Formato: ${result.format.displayName}
            Vuelo: ${result.flightNumber}
            Ruta: ${result.route ?: "LIM"}
            ETA: ${result.etaLocal ?: "no indicada"}

            Reglas obligatorias:
            - PMC/PAG completos: 1 porta-palets estándar por cada uno.
            - PLA: 1 porta-palets con todos los seguros por cada media paleta.
            - AKE/AKY de carga: 2 contenedores por porta-palets con seguros; si es impar, el suelto ocupa 1 full-lock propio.
            - KLM/Air France FULL DPL o 2DPL: equivale a 2 pallets completos y se transporta en 1 dolly grande (1 porta-palets estándar), nunca 2.
            - AKE/AKY de equipaje, conexión o correo: 1 dolly por contenedor.
            - Bulk: 1 carreta si es solo equipaje; 2 si mezcla equipaje con carga o correo.
            - C, C. y C.<SHC> significan carga; nunca dolly.
            - No cuentes dos veces un ULD que mezcla categorías.

            Cálculo local de referencia:
            - Estándar: ${local.palletDolliesStandardRequired}
            - Full-lock: ${local.palletDolliesFullLocksRequired}
            - Dollys: ${local.containerDolliesRequired}
            - Carretas bulk: $bulkReference

            Posiciones detectadas:
            $positions

            Texto LIR:
            ${result.rawText.take(MAX_RAW_CHARS)}

            Devuelve SOLO un objeto JSON, sin markdown, con esta forma:
            {"pallets_standard":0,"pallets_full_lock":0,"dollys":0,"bulk_carts":0,"notes":["..."]}
            Los cuatro números deben ser enteros y notes debe explicar cualquier diferencia.
        """.trimIndent()
    }

    private const val MAX_RAW_CHARS = 12_000
    private const val MAX_POSITIONS_CHARS = 6_000
}
