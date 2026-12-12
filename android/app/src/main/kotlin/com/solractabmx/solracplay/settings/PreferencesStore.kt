package com.solractabmx.solracplay.settings

import android.content.Context

data class AppPreferences(
    val language: String = "Automático",
    val theme: String = "Oscuro",
    val subtitleMode: String = "Automáticos",
    val preferredAudio: String = "Idioma del dispositivo",
    val autoPlayNext: Boolean = true,
    val rememberPosition: Boolean = true,
    val safeExternalLinks: Boolean = true,
    val recommendationsEnabled: Boolean = true
)

object PreferencesStore {
    private const val FILE = "solracplay_preferences"

    fun load(context: Context): AppPreferences {
        val p = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        return AppPreferences(
            language = p.getString("language", "Automático") ?: "Automático",
            theme = p.getString("theme", "Oscuro") ?: "Oscuro",
            subtitleMode = p.getString("subtitle_mode", "Automáticos") ?: "Automáticos",
            preferredAudio = p.getString("preferred_audio", "Idioma del dispositivo") ?: "Idioma del dispositivo",
            autoPlayNext = p.getBoolean("auto_play_next", true),
            rememberPosition = p.getBoolean("remember_position", true),
            safeExternalLinks = p.getBoolean("safe_external_links", true),
            recommendationsEnabled = p.getBoolean("recommendations_enabled", true)
        )
    }

    fun save(context: Context, preferences: AppPreferences) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putString("language", preferences.language)
            .putString("theme", preferences.theme)
            .putString("subtitle_mode", preferences.subtitleMode)
            .putString("preferred_audio", preferences.preferredAudio)
            .putBoolean("auto_play_next", preferences.autoPlayNext)
            .putBoolean("remember_position", preferences.rememberPosition)
            .putBoolean("safe_external_links", preferences.safeExternalLinks)
            .putBoolean("recommendations_enabled", preferences.recommendationsEnabled)
            .apply()
    }
}
