package com.solractabmx.solracplay.discovery

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Locale

/**
 * Small on-device metadata cache. It stores catalogue descriptions only,
 * never stream URLs or playback authorization.
 */
object DiscoveryCache {
    private const val PREFS = "solracplay_discovery_cache"
    private const val PREFIX = "entry_"
    private const val FRESH_TTL_MS = 6L * 60L * 60L * 1000L
    private const val MAX_STALE_MS = 7L * 24L * 60L * 60L * 1000L
    private const val MAX_ENTRIES = 40

    data class Entry(val result: DiscoveryResult, val storedAt: Long, val isFresh: Boolean)

    fun get(context: Context, key: String, allowStale: Boolean): DiscoveryResult? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val storageKey = storageKey(key)
        val raw = prefs.getString(storageKey, null) ?: return null
        return runCatching {
            val root = JSONObject(raw)
            val storedAt = root.optLong("storedAt", 0L)
            val age = System.currentTimeMillis() - storedAt
            if (storedAt <= 0L || age < 0L || age > MAX_STALE_MS) return null
            val fresh = age <= FRESH_TTL_MS
            if (!fresh && !allowStale) return null
            val items = root.optJSONArray("results") ?: JSONArray()
            val results = buildList {
                for (i in 0 until items.length()) {
                    val item = items.optJSONObject(i) ?: continue
                    add(
                        DiscoveredMedia(
                            id = item.optString("id"),
                            providerName = item.optString("providerName"),
                            title = item.optString("title"),
                            mediaType = item.optString("mediaType"),
                            synopsis = item.optString("synopsis"),
                            year = item.optString("year"),
                            language = item.optString("language"),
                            country = item.optString("country"),
                            posterUrl = item.optString("posterUrl").takeIf { it.startsWith("https://") },
                            sourcePageUrl = item.optString("sourcePageUrl").takeIf { it.startsWith("https://") },
                            licenseName = item.optString("licenseName", "No especificada"),
                            licenseUrl = item.optString("licenseUrl").takeIf { it.startsWith("https://") },
                            attribution = item.optString("attribution").takeIf { it.isNotBlank() },
                            rightsStatus = "REVIEW_REQUIRED",
                            playable = false,
                            relevanceScore = item.optInt("relevanceScore"),
                            rankingReason = item.optString("rankingReason")
                        )
                    )
                }
            }
            DiscoveryResult(
                results = results,
                providersSearched = root.optJSONArray("providersSearched").toStringList(),
                warnings = root.optJSONArray("warnings").toStringList(),
                cacheStatus = if (fresh) "CACHE" else "STALE"
            )
        }.getOrNull()
    }

    fun put(context: Context, key: String, result: DiscoveryResult) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val items = JSONArray()
        result.results.forEach { media ->
            items.put(
                JSONObject()
                    .put("id", media.id)
                    .put("providerName", media.providerName)
                    .put("title", media.title)
                    .put("mediaType", media.mediaType)
                    .put("synopsis", media.synopsis)
                    .put("year", media.year)
                    .put("language", media.language)
                    .put("country", media.country)
                    .put("posterUrl", media.posterUrl ?: JSONObject.NULL)
                    .put("sourcePageUrl", media.sourcePageUrl ?: JSONObject.NULL)
                    .put("licenseName", media.licenseName)
                    .put("licenseUrl", media.licenseUrl ?: JSONObject.NULL)
                    .put("attribution", media.attribution ?: JSONObject.NULL)
                    .put("relevanceScore", media.relevanceScore)
                    .put("rankingReason", media.rankingReason)
            )
        }
        val root = JSONObject()
            .put("storedAt", now)
            .put("results", items)
            .put("providersSearched", JSONArray(result.providersSearched))
            .put("warnings", JSONArray(result.warnings))
        prefs.edit().putString(storageKey(key), root.toString()).apply()
        trim(prefs, now)
    }

    private fun trim(prefs: android.content.SharedPreferences, now: Long) {
        val entries = prefs.all.entries
            .filter { it.key.startsWith(PREFIX) }
            .mapNotNull { entry ->
                val raw = entry.value as? String ?: return@mapNotNull null
                val storedAt = runCatching { JSONObject(raw).optLong("storedAt") }.getOrDefault(0L)
                Triple(entry.key, storedAt, raw.length)
            }
            .sortedByDescending { it.second }
        val editor = prefs.edit()
        entries.forEachIndexed { index, entry ->
            if (index >= MAX_ENTRIES || entry.second <= 0L || now - entry.second > MAX_STALE_MS) {
                editor.remove(entry.first)
            }
        }
        editor.apply()
    }

    private fun storageKey(key: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(key.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ").toByteArray(Charsets.UTF_8))
        return PREFIX + digest.joinToString("") { "%02x".format(it) }
    }

    private fun JSONArray?.toStringList(): List<String> {
        val array = this ?: return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                array.optString(i).takeIf { it.isNotBlank() }?.let(::add)
            }
        }
    }
}
