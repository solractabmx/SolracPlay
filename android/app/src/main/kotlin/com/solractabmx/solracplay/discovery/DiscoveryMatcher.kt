package com.solractabmx.solracplay.discovery

import com.solractabmx.solracplay.server.SourceProviderDiagnostics
import java.text.Normalizer
import java.util.Locale

/**
 * Search ranking combines textual relevance with conservative provider diagnostics.
 * Technical history is only a tie-breaker; it never proves rights or playback eligibility.
 */
object DiscoveryMatcher {
    fun rank(query: String, candidates: List<DiscoveredMedia>): List<DiscoveredMedia> {
        if (candidates.isEmpty()) return emptyList()
        val normalizedQuery = normalize(query)
        val queryTokens = tokens(normalizedQuery)
        if (queryTokens.isEmpty()) return candidates.distinctBy { it.id.trim().lowercase(Locale.ROOT) }

        val bestByIdentity = LinkedHashMap<String, DiscoveredMedia>()
        candidates.forEach { candidate ->
            if (candidate.id.isBlank() || candidate.title.isBlank()) return@forEach
            val textScore = score(normalizedQuery, queryTokens, candidate)
            val provider = providerScore(candidate.providerName)
            val combinedScore = (textScore * 0.85 + provider.first * 0.15).toInt()
            val ranked = candidate.copy(
                relevanceScore = combinedScore,
                rankingReason = buildReason(textScore, provider),
                rightsStatus = "REVIEW_REQUIRED",
                playable = false
            )
            val identity = identityKey(candidate)
            val previous = bestByIdentity[identity]
            if (previous == null || ranked.relevanceScore > previous.relevanceScore ||
                (ranked.relevanceScore == previous.relevanceScore &&
                    ranked.providerName.lowercase(Locale.ROOT) < previous.providerName.lowercase(Locale.ROOT))) {
                bestByIdentity[identity] = ranked
            }
        }
        return bestByIdentity.values.sortedWith(
            compareByDescending<DiscoveredMedia> { it.relevanceScore }
                .thenBy { normalize(it.title) }
                .thenBy { it.providerName.lowercase(Locale.ROOT) }
                .thenBy { it.id.lowercase(Locale.ROOT) }
        )
    }

    private fun providerScore(providerName: String): Pair<Int, String> {
        val id = when {
            providerName.contains("Internet Archive", true) -> "internet-archive"
            providerName.contains("Wikimedia", true) -> "wikimedia-commons"
            providerName.contains("NASA", true) -> "nasa-media"
            providerName.contains("IPTV-org", true) -> "iptv-org-directory"
            providerName.contains("TVmaze", true) -> "tvmaze"
            else -> return 50 to "sin historial técnico; prioridad neutral"
        }
        val diagnostic = SourceProviderDiagnostics.get(id)
            ?: return 50 to "sin historial suficiente; prioridad neutral"
        if (diagnostic.status == "PAUSED" || diagnostic.totalRequests < 3) {
            return 50 to "historial insuficiente; prioridad neutral"
        }
        val reliability = diagnostic.successRate.toDouble()
        val latency = (100.0 - diagnostic.durationMs.toDouble() / 100.0).coerceIn(0.0, 100.0)
        var score = (reliability * 0.8 + latency * 0.2).toInt()
        if (diagnostic.status == "ERROR") score = minOf(score, 35)
        val reason = "historial " + diagnostic.successRate + "% de éxito, respuesta " + diagnostic.durationMs + " ms"
        return score.coerceIn(0, 100) to reason
    }

    private fun buildReason(textScore: Int, provider: Pair<Int, String>): String {
        val relevance = when {
            textScore >= 150 -> "coincidencia alta"
            textScore >= 85 -> "coincidencia media"
            else -> "coincidencia parcial"
        }
        return relevance + "; " + provider.second
    }

    private fun identityKey(candidate: DiscoveredMedia): String {
        val title = normalize(candidate.title)
        val year = candidate.year.filter(Char::isDigit).take(4)
        val type = normalize(candidate.mediaType)
        return if (year.length == 4) "$title|$year|$type"
        else candidate.id.trim().lowercase(Locale.ROOT)
    }

    private fun score(query: String, queryTokens: Set<String>, candidate: DiscoveredMedia): Int {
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
            val synopsisOverlap = queryTokens.intersect(tokens(synopsis)).size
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
