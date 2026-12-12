package com.solractabmx.solracplay.catalog

enum class MediaKind(val wireValue: String) {
    MOVIE("movie"),
    SERIES("series"),
    DOCUMENTARY("documentary"),
    EPISODE("episode"),
    LIVE("live"),
    COLLECTION("collection");

    companion object {
        fun from(value: String): MediaKind =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: MOVIE
    }
}

enum class RightsStatus(val wireValue: String) {
    VERIFIED_PUBLIC_DOMAIN("VERIFIED_PUBLIC_DOMAIN"),
    VERIFIED_OPEN_LICENSE("VERIFIED_OPEN_LICENSE"),
    AUTHORIZED_PROVIDER("AUTHORIZED_PROVIDER"),
    REVIEW_REQUIRED("REVIEW_REQUIRED"),
    RESTRICTED("RESTRICTED")
}

data class CatalogItem(
    val id: String,
    val title: String,
    val originalTitle: String = "",
    val kind: MediaKind = MediaKind.MOVIE,
    val synopsis: String = "",
    val year: Int? = null,
    val country: String = "",
    val language: String = "",
    val genres: List<String> = emptyList(),
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val durationMinutes: Int? = null,
    val parentSeriesId: String? = null,
    val providerId: String = "",
    val providerPageUrl: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

data class CatalogSeason(
    val id: String,
    val seriesId: String,
    val seasonNumber: Int,
    val title: String = "",
    val synopsis: String = "",
    val year: Int? = null
)

data class CatalogEpisode(
    val id: String,
    val seriesId: String,
    val seasonId: String,
    val episodeNumber: Int,
    val title: String,
    val synopsis: String = "",
    val durationMinutes: Int? = null,
    val releaseDate: String? = null,
    val providerPageUrl: String? = null
)

data class CatalogSource(
    val id: String,
    val mediaId: String,
    val providerName: String,
    val pageUrl: String,
    val streamUrl: String? = null,
    val licenseName: String = "No especificada",
    val licenseUrl: String? = null,
    val attribution: String? = null,
    val rightsStatus: RightsStatus = RightsStatus.REVIEW_REQUIRED,
    val checkedAt: Long? = null,
    val playable: Boolean = false,
    val transportStatus: String = "UNKNOWN"
)

data class CatalogFilter(
    val text: String = "",
    val kind: MediaKind? = null,
    val year: Int? = null,
    val country: String? = null,
    val genre: String? = null,
    val language: String? = null,
    val limit: Int = 100
)

data class CatalogCredit(
    val id: String,
    val mediaId: String,
    val name: String,
    val role: String = "Cast",
    val character: String? = null,
    val sortOrder: Int = 0
)

data class CatalogMetadataProvenance(
    val id: String,
    val mediaId: String,
    val providerName: String,
    val externalId: String,
    val sourceUrl: String,
    val licenseName: String,
    val licenseUrl: String,
    val attribution: String,
    val retrievedAt: Long
)


/**
 * Local playback state for one episode. The episode ID intentionally has no
 * foreign key so a metadata refresh cannot erase viewing progress.
 */
data class EpisodePlaybackProgress(
    val episodeId: String,
    val seriesId: String,
    val positionMs: Long,
    val durationMs: Long,
    val completed: Boolean = false,
    val lastWatchedAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) {
            (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f
}
