package com.solractabmx.solracplay.discovery

import java.text.Normalizer
import java.util.Locale

/**
 * Relevance ordering and duplicate suppression for discovery candidates.
 *
 * This class evaluates textual relevance only. It never evaluates legal rights,
 * source authorization, stream compatibility, or playback eligibility.
 */
object DiscoveryMatcher {
    fun rank(query: String, candidates: List<DiscoveredMedia>): List<DiscoveredMedia> {
        if (candidates.isEmpty()) return emptyList()
        val normalizedQuery = normalize(query)
        val queryTokens = tokens(normalizedQuery)
        if (queryTokens.isEmpty()) return candidates.distinctBy { it.id }

        val bestById = LinkedHashMap<String, DiscoveredMedia>()
        candidates.forEach { candidate ->
            if (candidate.id.isBlank()) return@forEach
            val score = score(normalizedQuery, queryTokens, candidate)
            val ranked = candidate.copy(
                relevanceScore = score,
                // Network discovery is never an authorization decision.
                rightsStatus = "REVIEW_REQUIRED",
                playable = false
            )
            val previous = bestById[candidate.id]
            if (previous == null || ranked.relevanceScore > previous.relevanceScore) {
                bestById[candidate.id] = ranked
            }
        }
        return bestById.values.sortedWith(
            compareByDescending<DiscoveredMedia> { it.relevanceScore }
                .thenBy { it.title.lowercase(Locale.ROOT) }
                .thenBy { it.providerName.lowercase(Locale.ROOT) }
        )
    }

    private fun score(
        query: String,
        queryTokens: Set<String>,
        candidate: DiscoveredMedia
    ): Int {
        val title = normalize(candidate.title)
        val synopsis = normalize(candidate.synopsis)
        if (title.isBlank()) return 0

        var value = when {
            title == query -> 120
            title.startsWith(query) -> 105
            title.contains(query) -> 90
            else -> 0
        }

        val titleTokens = tokens(title)
        val overlap = queryTokens.intersect(titleTokens).size
        val coverage = overlap.toDouble() / queryTokens.size.coerceAtLeast(1)
        value += (coverage * 75).toInt()

        if (queryTokens.all { it in titleTokens }) value += 20
        if (synopsis.contains(query)) value += 8
        else {
            val synopsisTokens = tokens(synopsis)
            val synopsisOverlap = queryTokens.intersect(synopsisTokens).size
            value += (synopsisOverlap.toDouble() / queryTokens.size.coerceAtLeast(1) * 8).toInt()
        }
        return value
    }

    private fun tokens(value: String): Set<String> =
        normalize(value).split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.length >= 2 }
            .toSet()

    private fun normalize(value: String): String =
        Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .trim()
}
