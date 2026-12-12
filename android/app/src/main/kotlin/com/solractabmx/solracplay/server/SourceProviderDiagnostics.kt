package com.solractabmx.solracplay.server

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject

data class ProviderDiagnostic(
    val providerId: String,
    val status: String,
    val checkedAt: Long,
    val durationMs: Long,
    val resultCount: Int,
    val totalRequests: Int,
    val successfulRequests: Int,
    val lastError: String
) {
    val successRate: Int
        get() = if (totalRequests <= 0) 0 else (successfulRequests * 100 / totalRequests).coerceIn(0, 100)
}

/** Local diagnostics for real discovery requests; it does not probe or authorize media streams. */
object SourceProviderDiagnostics {
    private const val PREFS_NAME = "solracplay_provider_diagnostics"
    private const val KEY_PREFIX = "diagnostic_"
    @Volatile private var preferences: SharedPreferences? = null

    fun initialize(context: Context) {
        if (preferences == null) synchronized(this) {
            if (preferences == null) preferences = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    @Synchronized
    fun recordSuccess(providerId: String, durationMs: Long, resultCount: Int) {
        update(providerId, "ONLINE", durationMs, resultCount.coerceAtLeast(0), "")
    }

    @Synchronized
    fun recordFailure(providerId: String, durationMs: Long, error: String) {
        update(providerId, "ERROR", durationMs, 0, error.take(240).ifBlank { "Error sin descripción." })
    }

    @Synchronized
    fun recordSkipped(providerId: String, durationMs: Long, reason: String) {
        update(providerId, "PAUSED", durationMs, 0, reason.take(240), countAttempt = false)
    }

    @Synchronized
    private fun update(providerId: String, status: String, durationMs: Long, resultCount: Int, error: String, countAttempt: Boolean = true) {
        if (SourceProviderRegistry.find(providerId) == null) return
        val previous = read(providerId)
        val total = (previous?.totalRequests ?: 0) + if (countAttempt) 1 else 0
        val successes = (previous?.successfulRequests ?: 0) + if (status == "ONLINE") 1 else 0
        val json = JSONObject()
            .put("providerId", providerId)
            .put("status", status)
            .put("checkedAt", System.currentTimeMillis())
            .put("durationMs", durationMs.coerceAtLeast(0))
            .put("resultCount", resultCount)
            .put("totalRequests", total)
            .put("successfulRequests", successes)
            .put("lastError", if (error.isNotBlank()) error else previous?.lastError.orEmpty())
        preferences?.edit()?.putString(KEY_PREFIX + providerId, json.toString())?.apply()
    }

    fun all(): List<ProviderDiagnostic> = SourceProviderRegistry.all().mapNotNull { read(it.id) }

    fun get(providerId: String): ProviderDiagnostic? = read(providerId)

    fun clear(providerId: String) {
        if (SourceProviderRegistry.find(providerId) == null) return
        preferences?.edit()?.remove(KEY_PREFIX + providerId)?.apply()
    }

    fun clearAll() {
        val editor = preferences?.edit() ?: return
        SourceProviderRegistry.all().forEach { editor.remove(KEY_PREFIX + it.id) }
        editor.apply()
    }

    private fun read(providerId: String): ProviderDiagnostic? {
        val raw = preferences?.getString(KEY_PREFIX + providerId, null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            ProviderDiagnostic(
                providerId = json.optString("providerId", providerId),
                status = json.optString("status", "UNKNOWN"),
                checkedAt = json.optLong("checkedAt"),
                durationMs = json.optLong("durationMs"),
                resultCount = json.optInt("resultCount"),
                totalRequests = json.optInt("totalRequests"),
                successfulRequests = json.optInt("successfulRequests"),
                lastError = json.optString("lastError")
            )
        }.getOrNull()
    }
}