package com.ventario.lir.data.prefs

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Optional AI assistants whose API keys can be stored on-device for research support.
 * LIR parsing never depends on these keys; Foxtro stays fully offline without them.
 */
enum class AiProvider(
    val id: String,
    val displayName: String,
    val shortName: String,
    val keyHint: String,
    val consoleUrl: String,
    val testUrl: String,
    val authStyle: AiAuthStyle,
) {
    GEMINI(
        id = "gemini",
        displayName = "Google Antigravity · Gemini",
        shortName = "G",
        keyHint = "AIza...",
        consoleUrl = "https://aistudio.google.com/app/apikey",
        testUrl = "https://generativelanguage.googleapis.com/v1beta/models",
        authStyle = AiAuthStyle.QUERY_KEY,
    ),
    ANTHROPIC(
        id = "anthropic",
        displayName = "Claude Code · Anthropic",
        shortName = "C",
        keyHint = "sk-ant-...",
        consoleUrl = "https://console.anthropic.com/settings/keys",
        testUrl = "https://api.anthropic.com/v1/models",
        authStyle = AiAuthStyle.ANTHROPIC,
    ),
    OPENAI(
        id = "openai",
        displayName = "ChatGPT · OpenAI",
        shortName = "GPT",
        keyHint = "sk-...",
        consoleUrl = "https://platform.openai.com/api-keys",
        testUrl = "https://api.openai.com/v1/models",
        authStyle = AiAuthStyle.BEARER,
    ),
    OPENCODE(
        id = "opencode",
        displayName = "OpenCode Zen",
        shortName = "OC",
        keyHint = "Clave de OpenCode Zen",
        consoleUrl = "https://opencode.ai/auth",
        testUrl = "https://opencode.ai/zen/v1/models",
        authStyle = AiAuthStyle.BEARER,
    ),
}

enum class AiAuthStyle {
    QUERY_KEY,
    BEARER,
    ANTHROPIC,
}

/**
 * Stores optional AI API keys encrypted with an Android Keystore AES/GCM key.
 * Only masked values are exposed to the UI; the full key is read on demand for a connection test.
 */
class AiKeyStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _maskedKeys = MutableStateFlow(readMaskedKeys())
    val maskedKeys: StateFlow<Map<AiProvider, String?>> = _maskedKeys.asStateFlow()

    private val _selectedModels = MutableStateFlow(readSelectedModels())
    val selectedModels: StateFlow<Map<AiProvider, String>> = _selectedModels.asStateFlow()

    fun save(provider: AiProvider, rawKey: String) {
        val key = rawKey.trim()
        synchronized(LOCK) {
            if (key.isEmpty()) {
                prefs.edit().remove(prefKey(provider)).apply()
            } else {
                prefs.edit().putString(prefKey(provider), encrypt(key)).apply()
            }
            _maskedKeys.value = readMaskedKeys()
        }
    }

    fun delete(provider: AiProvider) {
        synchronized(LOCK) {
            prefs.edit().remove(prefKey(provider)).apply()
            _maskedKeys.value = readMaskedKeys()
        }
    }

    fun reveal(provider: AiProvider): String? = synchronized(LOCK) {
        decrypt(prefs.getString(prefKey(provider), null))
    }

    fun saveSelectedModel(provider: AiProvider, modelId: String) {
        prefs.edit().putString(modelPrefKey(provider), modelId).apply()
        _selectedModels.value = readSelectedModels()
    }

    private fun readSelectedModels(): Map<AiProvider, String> =
        AiProvider.entries.mapNotNull { provider ->
            val model = prefs.getString(modelPrefKey(provider), null)?.trim()
            if (model.isNullOrBlank()) null else provider to model
        }.toMap()

    private fun readMaskedKeys(): Map<AiProvider, String?> = AiProvider.entries.associateWith { provider ->
        val key = decrypt(prefs.getString(prefKey(provider), null)) ?: return@associateWith null
        if (key.length <= 4) "••••" else "•••• ${key.takeLast(4)}"
    }

    private fun prefKey(provider: AiProvider): String = "$KEY_PREFIX${provider.id}"

    private fun modelPrefKey(provider: AiProvider): String = "${MODEL_KEY_PREFIX}${provider.id}"

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val payload = Base64.encodeToString(
            cipher.doFinal(plainText.toByteArray(Charsets.UTF_8)),
            Base64.NO_WRAP,
        )
        return "$iv:$payload"
    }

    private fun decrypt(stored: String?): String? {
        if (stored.isNullOrBlank()) return null
        return runCatching {
            val parts = stored.split(':', limit = 2)
            if (parts.size != 2) return@runCatching null
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                secretKey(),
                GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)),
            )
            String(
                cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)),
                Charsets.UTF_8,
            )
        }.getOrNull()
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }

    private companion object {
        const val PREFS_NAME = "foxtro_ai_keys"
        const val KEY_PREFIX = "key_"
        const val MODEL_KEY_PREFIX = "model_"
        const val KEY_ALIAS = "foxtro_ai_keys_v1"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        val LOCK = Any()
    }
}
