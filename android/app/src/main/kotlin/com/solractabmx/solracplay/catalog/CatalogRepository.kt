package com.solractabmx.solracplay.catalog

import android.content.Context
import com.solractabmx.solracplay.data.LocalLibraryDatabase
import com.solractabmx.solracplay.discovery.DiscoveredMedia
import com.solractabmx.solracplay.recommendations.RecommendationProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale


data class ContinueWatchingEntry(
    val series: CatalogItem,
    val season: CatalogSeason,
    val episode: CatalogEpisode,
    val progress: EpisodePlaybackProgress
)

data class RecommendationEntry(
    val item: CatalogItem,
    val reason: String,
    val score: Int
)

object CatalogRepository {
    suspend fun cacheDiscovery(context: Context, items: List<DiscoveredMedia>) = withContext(Dispatchers.IO) {
        val database = CatalogDatabase.get(context)
        items.forEach { discovered ->
            val kind = when (discovered.mediaType.lowercase()) {
                "series", "tv", "show" -> MediaKind.SERIES
                "documentary" -> MediaKind.DOCUMENTARY
                "live", "channel" -> MediaKind.LIVE
                else -> MediaKind.MOVIE
            }
            val year = discovered.year.toIntOrNull()
            database.saveItem(
                CatalogItem(
                    id = discovered.id,
                    title = discovered.title,
                    kind = kind,
                    synopsis = discovered.synopsis,
                    year = year,
                    country = discovered.country,
                    language = discovered.language,
                    posterUrl = discovered.posterUrl,
                    providerId = discovered.providerName,
                    providerPageUrl = discovered.sourcePageUrl
                )
            )
            val page = discovered.sourcePageUrl ?: return@forEach
            val rights = runCatching {
                RightsStatus.valueOf(discovered.rightsStatus)
            }.getOrDefault(RightsStatus.REVIEW_REQUIRED)
            database.saveSource(
                CatalogSource(
                    id = discovered.id + ":" + discovered.providerName.lowercase().replace(" ", "-"),
                    mediaId = discovered.id,
                    providerName = discovered.providerName,
                    pageUrl = page,
                    licenseName = discovered.licenseName,
                    licenseUrl = discovered.licenseUrl,
                    attribution = discovered.attribution,
                    rightsStatus = rights,
                    playable = false
                )
            )
        }
    }

    fun continueExploring(context: Context, limit: Int = 8): List<CatalogItem> {
        val library = LocalLibraryDatabase.get(context)
        val ids = library.getHistory(limit.coerceIn(1, 30)).map { it.mediaId }
        val byId = CatalogDatabase.get(context).getItemsByIds(ids).associateBy { it.id }
        return ids.mapNotNull { byId[it] }.take(limit)
    }

    /**
     * Returns the most recently watched, unfinished episodes with their parent
     * series. Completed episodes remain in history but are not shown as resume items.
     */
    fun continueWatching(context: Context, limit: Int = 8): List<ContinueWatchingEntry> {
        val database = CatalogDatabase.get(context)
        val progress = database.getRecentEpisodeProgress(50)
            .filterNot { it.completed }
            .take(50)
        if (progress.isEmpty()) return emptyList()

        val seriesById = database.getItemsByIds(progress.map { it.seriesId })
            .associateBy { it.id }
        return progress.mapNotNull { saved ->
            val series = seriesById[saved.seriesId] ?: return@mapNotNull null
            val seasonAndEpisode = database.getSeasons(series.id)
                .asSequence()
                .mapNotNull { season ->
                    database.getEpisodes(season.id)
                        .firstOrNull { it.id == saved.episodeId }
                        ?.let { season to it }
                }
                .firstOrNull()
                ?: return@mapNotNull null
            ContinueWatchingEntry(series, seasonAndEpisode.first, seasonAndEpisode.second, saved)
        }.take(limit.coerceIn(1, 20))
    }

    fun recommendations(
        context: Context,
        limit: Int = 12,
        enabled: Boolean = true
    ): List<RecommendationEntry> {
        val catalog = CatalogDatabase.get(context)
        val library = LocalLibraryDatabase.get(context)
        val favorites = library.getFavorites()
        val history = library.getHistory(60)
        val episodeSeriesIds = if (enabled) {
            catalog.getRecentEpisodeProgress(60).map { it.seriesId }
        } else emptyList()
        val favoriteIds = if (enabled) favorites.map { it.mediaId }.toSet() else emptySet()
        val historyIds = if (enabled) (history.map { it.mediaId } + episodeSeriesIds).toSet() else emptySet()
        val excludedIds = favoriteIds + historyIds

        val seeds = catalog.getItemsByIds((favoriteIds + historyIds).toList())
        val favoriteSeeds = seeds.filter { it.id in favoriteIds }
        val historySeeds = seeds.filter { it.id in historyIds }
        val preferredGenres = weightedValues(favoriteSeeds, historySeeds) { it.genres }
        val preferredLanguages = weightedValues(favoriteSeeds, historySeeds) { listOf(it.language) }
        val preferredCountries = weightedValues(favoriteSeeds, historySeeds) { listOf(it.country) }
        val preferredKinds = weightedValues(favoriteSeeds, historySeeds) { listOf(it.kind.wireValue) }
        val searchTerms = if (enabled) RecommendationProfile.searchTerms(context) else emptySet()
        val hasSignals = preferredGenres.isNotEmpty() || preferredLanguages.isNotEmpty() ||
            preferredCountries.isNotEmpty() || preferredKinds.isNotEmpty() || searchTerms.isNotEmpty()

        val candidates = catalog.search(CatalogFilter(limit = 500))
            .filter { it.id !in excludedIds }
            .mapNotNull { candidate ->
                val reasons = mutableListOf<String>()
                var score = 0
                val genres = candidate.genres.map(::normalize).filter(String::isNotBlank).toSet()
                val genreMatches = genres.filter { it in preferredGenres }
                if (genreMatches.isNotEmpty()) {
                    val points = genreMatches.sumOf { preferredGenres[it] ?: 0 }
                    score += points
                    reasons += "Género: " + genreMatches.take(2).joinToString(", ") { displayValue(candidate.genres, it) }
                }
                val language = normalize(candidate.language)
                if (language.isNotBlank() && (preferredLanguages[language] ?: 0) > 0) {
                    score += preferredLanguages[language] ?: 0
                    reasons += "Idioma que sueles consultar"
                }
                val country = normalize(candidate.country)
                if (country.isNotBlank() && (preferredCountries[country] ?: 0) > 0) {
                    score += preferredCountries[country] ?: 0
                    reasons += "País de títulos de tu biblioteca"
                }
                val kind = candidate.kind.wireValue
                if ((preferredKinds[kind] ?: 0) > 0) {
                    score += preferredKinds[kind] ?: 0
                    reasons += "Tipo de contenido que consultas"
                }
                val searchable = normalize(candidate.title + " " + candidate.synopsis + " " + candidate.genres.joinToString(" "))
                val termMatches = searchTerms.filter { searchable.contains(it) }
                if (termMatches.isNotEmpty()) {
                    score += termMatches.size * 3
                    reasons += "Coincide con tus búsquedas"
                }
                if (candidate.posterUrl != null) score += 1
                if (!hasSignals) reasons += "Descubrimiento general para empezar"
                if (score == 0 && hasSignals) null
                else RecommendationEntry(candidate, reasons.distinct().take(2).joinToString(" · "), score)
            }
            .sortedWith(compareByDescending<RecommendationEntry> { it.score }.thenBy { it.item.title.lowercase(Locale.ROOT) })

        // Avoid a home shelf dominated by a single genre or provider.
        val selected = mutableListOf<RecommendationEntry>()
        val genreCounts = mutableMapOf<String, Int>()
        val providerCounts = mutableMapOf<String, Int>()
        candidates.forEach { entry ->
            if (selected.size >= limit.coerceIn(1, 30)) return@forEach
            val genre = entry.item.genres.firstOrNull()?.let(::normalize).orEmpty()
            val provider = normalize(entry.item.providerId)
            if ((genre.isNotBlank() && (genreCounts[genre] ?: 0) >= 3) ||
                (provider.isNotBlank() && (providerCounts[provider] ?: 0) >= 4)) return@forEach
            selected += entry
            if (genre.isNotBlank()) genreCounts[genre] = (genreCounts[genre] ?: 0) + 1
            if (provider.isNotBlank()) providerCounts[provider] = (providerCounts[provider] ?: 0) + 1
        }
        return selected
    }

    private fun <T> weightedValues(
        favorites: List<CatalogItem>,
        history: List<CatalogItem>,
        values: (CatalogItem) -> List<T>
    ): Map<String, Int> {
        val result = mutableMapOf<String, Int>()
        favorites.forEach { item ->
            values(item).map { normalize(it.toString()) }.filter(String::isNotBlank).distinct()
                .forEach { result[it] = (result[it] ?: 0) + 5 }
        }
        history.forEachIndexed { index, item ->
            val weight = (3 - index / 15).coerceAtLeast(1)
            values(item).map { normalize(it.toString()) }.filter(String::isNotBlank).distinct()
                .forEach { result[it] = (result[it] ?: 0) + weight }
        }
        return result
    }

    private fun normalize(value: String): String =
        java.text.Normalizer.normalize(value.lowercase(Locale.ROOT), java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .trim()

    private fun displayValue(values: List<String>, normalized: String): String =
        values.firstOrNull { normalize(it) == normalized } ?: normalized.replaceFirstChar { it.uppercase() }
}
