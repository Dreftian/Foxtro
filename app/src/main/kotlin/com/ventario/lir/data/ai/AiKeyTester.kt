package com.ventario.lir.data.ai

import com.ventario.lir.data.prefs.AiAuthStyle
import com.ventario.lir.data.prefs.AiProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Validates an optional AI provider key with a lightweight models request.
 * The key is sent only to the provider selected by the user, never to a Foxtro server.
 */
object AiKeyTester {

    suspend fun test(provider: AiProvider, rawKey: String): Result<String> = withContext(Dispatchers.IO) {
        val key = rawKey.trim()
        if (key.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Ingresa una clave para probar."))
        }

        runCatching {
            val endpoint = if (provider.authStyle == AiAuthStyle.QUERY_KEY) {
                "${provider.testUrl}?key=${URLEncoder.encode(key, "UTF-8")}"
            } else {
                provider.testUrl
            }
            val connection = URL(endpoint).openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "GET"
                connection.connectTimeout = CONNECT_TIMEOUT_MS
                connection.readTimeout = READ_TIMEOUT_MS
                connection.setRequestProperty("Accept", "application/json")
                when (provider.authStyle) {
                    AiAuthStyle.BEARER ->
                        connection.setRequestProperty("Authorization", "Bearer $key")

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

                if (code in 200..299) {
                    "Conexión correcta (HTTP $code)"
                } else {
                    throw IllegalStateException(friendlyError(code, body))
                }
            } finally {
                connection.disconnect()
            }
        }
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
            404 -> "Endpoint no disponible (HTTP $code)"
            429 -> "Límite de consultas alcanzado (HTTP 429)"
            in 500..599 -> "El proveedor no respondió (HTTP $code)"
            else -> "Error HTTP $code"
        }
        return if (providerMessage.isNullOrBlank()) {
            base
        } else {
            "$base · ${providerMessage.take(140)}"
        }
    }

    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 12_000
}
