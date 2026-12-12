package com.solractabmx.solracplay.catalog

import android.content.Context
import com.solractabmx.solracplay.data.LocalLibraryDatabase
import com.solractabmx.solracplay.discovery.DiscoveredMedia
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
