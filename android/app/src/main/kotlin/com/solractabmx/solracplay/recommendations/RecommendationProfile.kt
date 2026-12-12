package com.solractabmx.solracplay.recommendations

import android.content.Context
import java.text.Normalizer
import java.util.Locale

/**
 * Private on-device taste signals. Stores normalized search terms only;
 * never stores full queries, titles, streams, or account identifiers.
 */
object RecommendationProfile {
    private const val FILE = "solracplay_recommendation_profile"
    private const val KEY_TERMS = "recent_search_terms"
    private const val MAX_TERMS = 40

    fun recordSearch(context: Context, query: String) {
        val terms = tokenize(query)
        if (terms.isEmpty()) return
        val preferences = context.applicationContext
            .getSharedPreferences(FILE, Context.MODE_PRIVATE)
        val previous = preferences.getStringSet(KEY_TERMS, emptySet()).orEmpty()
        val updated = (terms + previous).distinct().take(MAX_TERMS).toSet()
        preferences.edit().putStringSet(KEY_TERMS, updated).apply()
    }

    fun searchTerms(context: Context): Set<String> =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getStringSet(KEY_TERMS, emptySet()).orEmpty().toSet()

    fun clear(context: Context) {
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit().clear().apply()
    }

    fun tokenize(value: String): List<String> {
        val normalized = Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
        return Regex("[\\p{L}\\p{N}]{3,}")
            .findAll(normalized)
            .map { it.value }
            .filterNot { it in STOP_WORDS }
            .distinct()
            .take(8)
            .toList()
    }

    private val STOP_WORDS = setOf(
        "the", "and", "for", "with", "from", "that", "this", "una", "uno",
        "las", "los", "por", "para", "con", "del", "que", "como", "sobre",
        "pelicula", "peliculas", "serie", "series", "documental", "documentales"
    )
}
