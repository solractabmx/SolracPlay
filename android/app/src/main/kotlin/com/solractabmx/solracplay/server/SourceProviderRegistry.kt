package com.solractabmx.solracplay.server

/**
 * Central registry for metadata discovery adapters.
 *
 * Enabling a provider only permits metadata lookup. It never grants streaming,
 * rebroadcast, download, or playback rights to any item returned by it.
 */
enum class ProviderCategory { OPEN_MEDIA, GOVERNMENT_MEDIA, IPTV_DIRECTORY, SERIES_METADATA }

data class SourceProviderDescriptor(
    val id: String,
    val displayName: String,
    val category: ProviderCategory,
    val homepage: String,
    val apiOrCatalogUrl: String,
    val attribution: String,
    val enabledByDefault: Boolean,
    val maxResultsPerSearch: Int,
    val requiresItemRightsReview: Boolean = true
)

object SourceProviderRegistry {
    private val entries = listOf(
        SourceProviderDescriptor(
            id = "internet-archive",
            displayName = "Internet Archive",
            category = ProviderCategory.OPEN_MEDIA,
            homepage = "https://archive.org/details/movies",
            apiOrCatalogUrl = "https://archive.org/advancedsearch.php",
            attribution = "Internet Archive",
            enabledByDefault = true,
            maxResultsPerSearch = 30
        ),
        SourceProviderDescriptor(
            id = "wikimedia-commons",
            displayName = "Wikimedia Commons",
            category = ProviderCategory.OPEN_MEDIA,
            homepage = "https://commons.wikimedia.org/",
            apiOrCatalogUrl = "https://commons.wikimedia.org/w/api.php",
            attribution = "Wikimedia Commons; conservar autor y licencia del archivo",
            enabledByDefault = true,
            maxResultsPerSearch = 30
        ),
        SourceProviderDescriptor(
            id = "nasa-media",
            displayName = "NASA Image and Video Library",
            category = ProviderCategory.GOVERNMENT_MEDIA,
            homepage = "https://images.nasa.gov/",
            apiOrCatalogUrl = "https://images-api.nasa.gov/",
            attribution = "NASA; revisar material de terceros y marcas",
            enabledByDefault = true,
            maxResultsPerSearch = 30
        ),
        SourceProviderDescriptor(
            id = "iptv-org-directory",
            displayName = "IPTV-org (directorio comunitario)",
            category = ProviderCategory.IPTV_DIRECTORY,
            homepage = "https://github.com/iptv-org/iptv",
            apiOrCatalogUrl = "https://iptv-org.github.io/iptv/countries/mx.m3u",
            attribution = "IPTV-org; la licencia del directorio no concede derechos sobre señales",
            enabledByDefault = true,
            maxResultsPerSearch = 20
        ),
        SourceProviderDescriptor(
            id = "tvmaze",
            displayName = "TVmaze",
            category = ProviderCategory.SERIES_METADATA,
            homepage = "https://www.tvmaze.com/",
            apiOrCatalogUrl = "https://api.tvmaze.com/",
            attribution = "TVmaze, datos bajo CC BY-SA 4.0",
            enabledByDefault = true,
            maxResultsPerSearch = 10,
            requiresItemRightsReview = false
        )
    )

    fun all(): List<SourceProviderDescriptor> = entries

    fun enabled(): List<SourceProviderDescriptor> = entries.filter { it.enabledByDefault }

    fun find(id: String): SourceProviderDescriptor? =
        entries.firstOrNull { it.id == id }

    fun isEnabled(id: String): Boolean =
        find(id)?.enabledByDefault == true

    fun limit(id: String, requested: Int): Int =
        requested.coerceIn(1, find(id)?.maxResultsPerSearch ?: 1)
}
