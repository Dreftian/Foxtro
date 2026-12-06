package com.ventario.lir.data.prefs

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * User-tunable Foxtro behavior persisted outside Room so it survives report wipes.
 */
enum class FoxtroTextSize(val label: String, val scale: Float) {
    COMPACT("Compacto", 0.90f),
    NORMAL("Normal", 1.00f),
    LARGE("Grande", 1.15f),
    XL("Muy grande", 1.30f),
}

enum class FoxtroPoster(val label: String, val description: String) {
    OLED("OLED negro", "Máximo contraste y ahorro de batería"),
    MIDNIGHT("Azul nocturno", "Gradiente profundo con halo cian"),
    TALMA("Grafito Talma", "Textura de plataforma y acentos de estación"),
}

data class FoxtroSettings(
    val autoSaveReports: Boolean = false,
    val confirmDelete: Boolean = true,
    val keepScreenOn: Boolean = false,
    val hapticFeedback: Boolean = true,
    val showSamplesOnHome: Boolean = true,
    val textSize: FoxtroTextSize = FoxtroTextSize.NORMAL,
    val poster: FoxtroPoster = FoxtroPoster.OLED,
    val lastUpdateCheckEpochMs: Long = 0L,
)

/**
 * Small SharedPreferences-backed store exposing settings as a hot [StateFlow].
 */
class AppPreferences(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<FoxtroSettings> = _settings.asStateFlow()

    val lastUpdateCheckEpochMs: Long
        get() = _settings.value.lastUpdateCheckEpochMs

    fun update(transform: (FoxtroSettings) -> FoxtroSettings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        prefs.edit()
            .putBoolean(KEY_AUTO_SAVE, updated.autoSaveReports)
            .putBoolean(KEY_CONFIRM_DELETE, updated.confirmDelete)
            .putBoolean(KEY_KEEP_SCREEN_ON, updated.keepScreenOn)
            .putBoolean(KEY_HAPTICS, updated.hapticFeedback)
            .putBoolean(KEY_SHOW_SAMPLES, updated.showSamplesOnHome)
            .putString(KEY_TEXT_SIZE, updated.textSize.name)
            .putString(KEY_POSTER, updated.poster.name)
            .putLong(KEY_LAST_UPDATE_CHECK, updated.lastUpdateCheckEpochMs)
            .apply()
    }

    fun markUpdateChecked(epochMs: Long = System.currentTimeMillis()) {
        update { it.copy(lastUpdateCheckEpochMs = epochMs) }
    }

    fun reset() {
        update { FoxtroSettings() }
    }

    private fun read(): FoxtroSettings = FoxtroSettings(
        autoSaveReports = prefs.getBoolean(KEY_AUTO_SAVE, false),
        confirmDelete = prefs.getBoolean(KEY_CONFIRM_DELETE, true),
        keepScreenOn = prefs.getBoolean(KEY_KEEP_SCREEN_ON, false),
        hapticFeedback = prefs.getBoolean(KEY_HAPTICS, true),
        showSamplesOnHome = prefs.getBoolean(KEY_SHOW_SAMPLES, true),
        textSize = prefs.getString(KEY_TEXT_SIZE, null)
            ?.let { runCatching { FoxtroTextSize.valueOf(it) }.getOrNull() }
            ?: FoxtroTextSize.NORMAL,
        poster = prefs.getString(KEY_POSTER, null)
            ?.let { runCatching { FoxtroPoster.valueOf(it) }.getOrNull() }
            ?: FoxtroPoster.OLED,
        lastUpdateCheckEpochMs = prefs.getLong(KEY_LAST_UPDATE_CHECK, 0L),
    )

    private companion object {
        const val PREFS_NAME = "foxtro_settings"
        const val KEY_AUTO_SAVE = "auto_save_reports"
        const val KEY_CONFIRM_DELETE = "confirm_delete"
        const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        const val KEY_HAPTICS = "haptic_feedback"
        const val KEY_SHOW_SAMPLES = "show_samples_on_home"
        const val KEY_TEXT_SIZE = "text_size"
        const val KEY_POSTER = "poster_style"
        const val KEY_LAST_UPDATE_CHECK = "last_update_check_epoch_ms"
    }
}
