package com.solractabmx.solracplay.sources

object SourceRegistry {
    val sources = listOf(
        SourceDescriptor(
            id = "iptv-org-directory",
            name = "IPTV-org public channel directory",
            kind = SourceKind.IPTV_PLAYLIST,
            homepage = "https://github.com/iptv-org/iptv",
            catalogUrl = "https://iptv-org.github.io/iptv/index.m3u",
            description = "Directorio comunitario de enlaces IPTV públicos. Cada canal requiere revisión individual de derechos y disponibilidad.",
            enabled = false
        ),
        SourceDescriptor(
            id = "internet-archive",
            name = "Internet Archive - Moving Images",
            kind = SourceKind.OPEN_MEDIA_CATALOG,
            homepage = "https://archive.org/details/movies",
            catalogUrl = "https://archive.org/advancedsearch.php",
            description = "Colección de películas, cortos y material histórico. La licencia y permisos se verifican por elemento.",
            enabled = false
        ),
        SourceDescriptor(
            id = "wikimedia-commons",
            name = "Wikimedia Commons",
            kind = SourceKind.OPEN_MEDIA_CATALOG,
            homepage = "https://commons.wikimedia.org/",
            catalogUrl = "https://commons.wikimedia.org/w/api.php",
            description = "Archivos audiovisuales con licencias y condiciones que deben conservarse y mostrarse por archivo.",
            enabled = false
        ),
        SourceDescriptor(
            id = "nasa-media",
            name = "NASA Image and Video Library",
            kind = SourceKind.GOVERNMENT_MEDIA,
            homepage = "https://images.nasa.gov/",
            catalogUrl = "https://images-api.nasa.gov/",
            description = "Material científico y espacial. Revisar avisos de derechos de terceros, marcas y restricciones de cada recurso.",
            enabled = false
        )
    )
}
