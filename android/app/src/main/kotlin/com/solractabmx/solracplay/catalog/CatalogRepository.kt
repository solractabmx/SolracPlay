package com.solractabmx.solracplay.catalog

import android.content.Context
import com.solractabmx.solracplay.data.LocalLibraryDatabase
import com.solractabmx.solracplay.discovery.DiscoveredMedia
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext


data class ContinueWatchingEntry(
    val series: CatalogItem,
    val season: CatalogSeason,
    val episode: CatalogEpisode,
    val progress: EpisodePlaybackProgress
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

    fun recommendations(context: Context, limit: Int = 12): List<CatalogItem> {
        val catalog = CatalogDatabase.get(context)
        val library = LocalLibraryDatabase.get(context)
        val seedIds = (library.getFavorites().map { it.mediaId } +
            library.getHistory(30).map { it.mediaId }).distinct()
        val seeds = catalog.getItemsByIds(seedIds)
        val preferredKind = seeds.groupingBy { it.kind }.eachCount()
            .maxByOrNull { it.value }?.key
        val preferredCountry = seeds.map { it.country }.firstOrNull { it.isNotBlank() }
        val candidates = catalog.search(CatalogFilter(limit = 200))
            .filter { it.id !in seedIds }
        val ranked = candidates.sortedByDescending { candidate ->
            (if (preferredKind != null && candidate.kind == preferredKind) 3 else 0) +
                (if (!preferredCountry.isNullOrBlank() && candidate.country.equals(preferredCountry, true)) 2 else 0) +
                (if (candidate.posterUrl != null) 1 else 0)
        }
        return ranked.take(limit)
    }
}
