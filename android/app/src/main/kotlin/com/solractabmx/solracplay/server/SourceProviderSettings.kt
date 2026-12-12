package com.solractabmx.solracplay.server
import android.content.Context
import android.content.SharedPreferences

/** Local-only provider preferences; they never change playback rights. */
object SourceProviderSettings {
    private const val PREFS_NAME = "solracplay_provider_settings"
    private const val KEY_ENABLED = "provider_enabled_"
    private const val KEY_LIMIT = "provider_limit_"
    @Volatile private var preferences: SharedPreferences? = null
    fun initialize(context: Context) {
        if (preferences == null) synchronized(this) {
            if (preferences == null) preferences = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
    }
    fun isEnabled(id: String): Boolean {
        val descriptor = SourceProviderRegistry.find(id) ?: return false
        return preferences?.getBoolean(KEY_ENABLED + id, descriptor.enabledByDefault) ?: descriptor.enabledByDefault
    }
    fun setEnabled(id: String, enabled: Boolean) {
        if (SourceProviderRegistry.find(id) == null) return
        preferences?.edit()?.putBoolean(KEY_ENABLED + id, enabled)?.apply()
    }
    fun limit(id: String): Int {
        val descriptor = SourceProviderRegistry.find(id) ?: return 1
        val value = preferences?.getInt(KEY_LIMIT + id, descriptor.maxResultsPerSearch) ?: descriptor.maxResultsPerSearch
        return value.coerceIn(1, descriptor.maxResultsPerSearch)
    }
    fun setLimit(id: String, limit: Int) {
        val descriptor = SourceProviderRegistry.find(id) ?: return
        preferences?.edit()?.putInt(KEY_LIMIT + id, limit.coerceIn(1, descriptor.maxResultsPerSearch))?.apply()
    }
    fun reset(id: String) {
        preferences?.edit()?.remove(KEY_ENABLED + id)?.remove(KEY_LIMIT + id)?.apply()
    }
}