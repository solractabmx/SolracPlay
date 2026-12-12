package com.solractabmx.solracplay.sources

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.time.Duration

@Serializable
data class DiscoveredMedia(
    val id: String,
    val providerId: String,
    val providerName: String,
    val providerItemId: String,
    val title: String,
    val mediaType: String,
    val synopsis: String = "",
    val year: Int? = null,
    val language: String? = null,
    val country: String? = null,
    val posterUrl: String? = null,
    val sourcePageUrl: String,
    val licenseName: String? = null,
    val licenseUrl: String? = null,
    val attribution: String? = null,
    val rightsStatus: String = "REVIEW_REQUIRED",
    val streamUrlCandidate: String? = null,
    val playable: Boolean = false
)

@Serializable
data class DiscoveryResponse(
    val query: String,
    val results: List<DiscoveredMedia>,
    val providersSearched: List<String>,
    val warnings: List<String>
)

/**
 * Discovery is deliberately metadata-only. A public URL or a repository's
 * software license does not establish rights to retransmit the linked video.
 */
object SourceDiscoveryService {
    private val http = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(8))
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build()

    private fun get(url: String): String {
        val request = HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(15))
            .header("User-Agent", "SolracPlay/0.3 (open media discovery)")
            .header("Accept", "application/json,text/plain,*/*")
            .GET()
            .build()
        val response = http.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() !in 200..299) {
            throw IllegalStateException("Proveedor respondió HTTP ${response.statusCode()}")
        }
        return response.body().take(8_000_000)
    }

    private fun encode(value: String) =
        URLEncoder.encode(value, StandardCharsets.UTF_8)

    private fun clean(value: String?): String =
        value.orEmpty().replace(Regex("<[^>]*>"), " ")
            .replace("&nbsp;", " ").replace("&amp;", "&")
            .replace(Regex("\\s+"), " ").trim()

    private fun json(url: String): JsonObject =
        Json.parseToJsonElement(get(url)).jsonObject

    private fun JsonObject.str(key: String): String? =
        this[key]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() && it != "null" }

    private fun JsonObject.listStrings(key: String): List<String> {
        val value = this[key] ?: return emptyList()
        return when (value) {
            is JsonArray -> value.mapNotNull { it.jsonPrimitive.contentOrNull }
            is JsonPrimitive -> value.content.split(";").map { it.trim() }.filter { it.isNotEmpty() }
            else -> emptyList()
        }
    }

    private fun searchInternetArchive(query: String, limit: Int): List<DiscoveredMedia> {
        val safeQuery = query.replace(Regex("[^\\p{L}\\p{N} ._-]"), " ").trim()
        val q = "mediatype:movies AND title:(${safeQuery})"
        val fields = listOf("identifier", "title", "description", "year", "licenseurl", "creator", "language", "subject")
            .joinToString("&") { "fl[]=${encode(it)}" }
        val url = "https://archive.org/advancedsearch.php?q=${encode(q)}&$fields&rows=${limit.coerceIn(1, 25)}&page=1&output=json"
        val docs = json(url)["response"]?.jsonObject?.get("docs")?.jsonArray ?: return emptyList()
        return docs.mapNotNull { element ->
            val item = element.jsonObject
            val identifier = item.str("identifier") ?: return@mapNotNull null
            val title = clean(item.str("title")).ifBlank { identifier }
            val description = clean(item.str("description"))
            val licenseUrl = item.str("licenseurl")
            DiscoveredMedia(
                id = "ia:$identifier",
                providerId = "internet-archive",
                providerName = "Internet Archive",
                providerItemId = identifier,
                title = title,
                mediaType = "movie",
                synopsis = description,
                year = item.str("year")?.take(4)?.toIntOrNull(),
                language = item.listStrings("language").firstOrNull(),
                posterUrl = "https://archive.org/services/img/$identifier",
                sourcePageUrl = "https://archive.org/details/$identifier",
                licenseName = licenseUrl?.substringAfterLast("/") ?: "Licencia no declarada",
                licenseUrl = licenseUrl,
                attribution = item.listStrings("creator").joinToString().ifBlank { null },
                rightsStatus = "REVIEW_REQUIRED",
                playable = false
            )
        }
    }

    private fun searchWikimedia(query: String, limit: Int): List<DiscoveredMedia> {
        val search = "filemime:video ${query.replace(Regex("[^\\p{L}\\p{N} ._-]"), " ").trim()}"
        val url = "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrsearch=${encode(search)}&gsrnamespace=6&gsrlimit=${limit.coerceIn(1, 20)}&prop=imageinfo&iiprop=url%7Cextmetadata&iiurlwidth=480&format=json&origin=*"
        val pages = json(url)["query"]?.jsonObject?.get("pages")?.jsonObject ?: return emptyList()
        return pages.values.mapNotNull { element ->
            val page = element.jsonObject
            val title = page.str("title") ?: return@mapNotNull null
            val info = page["imageinfo"]?.jsonArray?.firstOrNull()?.jsonObject ?: return@mapNotNull null
            val metadata = info["extmetadata"]?.jsonObject ?: JsonObject(emptyMap())
            val license = clean(metadata["LicenseShortName"]?.jsonObject?.get("value")?.jsonPrimitive?.contentOrNull)
            val licenseUrl = clean(metadata["LicenseUrl"]?.jsonObject?.get("value")?.jsonPrimitive?.contentOrNull)
            val artist = clean(metadata["Artist"]?.jsonObject?.get("value")?.jsonPrimitive?.contentOrNull)
            val description = clean(metadata["ImageDescription"]?.jsonObject?.get("value")?.jsonPrimitive?.contentOrNull)
            val pageUrl = "https://commons.wikimedia.org/wiki/${title.replace(" ", "_")}"
            val fileUrl = info.str("url")
            val idPart = title.removePrefix("File:").replace(" ", "_")
            DiscoveredMedia(
                id = "commons:$idPart",
                providerId = "wikimedia-commons",
                providerName = "Wikimedia Commons",
                providerItemId = title,
                title = title.removePrefix("File:"),
                mediaType = "video",
                synopsis = description,
                posterUrl = info.str("thumburl"),
                sourcePageUrl = pageUrl,
                licenseName = license?.ifBlank { null } ?: "Licencia no identificada",
                licenseUrl = licenseUrl?.ifBlank { null },
                attribution = artist?.ifBlank { null },
                rightsStatus = "REVIEW_REQUIRED",
                streamUrlCandidate = fileUrl,
                playable = false
            )
        }
    }

    private fun searchIptv(query: String, limit: Int): List<DiscoveredMedia> {
        // Mexico country playlist only for this first connector. Importing the
        // playlist is discovery, not approval of the broadcaster's stream.
        val body = get("https://iptv-org.github.io/iptv/countries/mx.m3u")
        val lines = body.lineSequence()
        val results = mutableListOf<DiscoveredMedia>()
        var extInf: String? = null
        for (line in lines) {
            val value = line.trim()
            if (value.startsWith("#EXTINF", true)) {
                extInf = value
                continue
            }
            if (value.isBlank() || value.startsWith("#") || extInf == null) continue
            val header = extInf!!
            val title = header.substringAfterLast(",").trim().ifBlank { "Canal sin nombre" }
            if (title.contains(query, ignoreCase = true)) {
                val id = Regex("tvg-id=\"([^\"]+)\"").find(header)?.groupValues?.get(1)
                    ?: title.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
                val logo = Regex("tvg-logo=\"([^\"]+)\"").find(header)?.groupValues?.get(1)
                val group = Regex("group-title=\"([^\"]+)\"").find(header)?.groupValues?.get(1)
                results += DiscoveredMedia(
                    id = "iptv:$id",
                    providerId = "iptv-org-directory",
                    providerName = "IPTV-org (lista comunitaria)",
                    providerItemId = id,
                    title = title,
                    mediaType = "live",
                    synopsis = "Canal listado en el directorio comunitario IPTV-org. La emisora, titularidad y permiso de retransmisión deben verificarse por separado.",
                    language = null,
                    country = "México (lista consultada)",
                    posterUrl = logo,
                    sourcePageUrl = "https://github.com/iptv-org/iptv",
                    licenseName = "La licencia del repositorio no concede derechos sobre la señal",
                    licenseUrl = "https://github.com/iptv-org/iptv/blob/master/LICENSE",
                    attribution = group,
                    rightsStatus = "REVIEW_REQUIRED",
                    streamUrlCandidate = value,
                    playable = false
                )
            }
            extInf = null
            if (results.size >= limit.coerceIn(1, 25)) break
        }
        return results
    }

    fun search(query: String, provider: String? = null, limit: Int = 15): DiscoveryResponse {
        val normalized = query.trim().take(120)
        if (normalized.length < 2) {
            return DiscoveryResponse(normalized, emptyList(), emptyList(), listOf("Escribe al menos 2 caracteres para buscar."))
        }
        val selected = provider?.lowercase()
        val results = mutableListOf<DiscoveredMedia>()
        val searched = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        fun run(id: String, action: () -> List<DiscoveredMedia>) {
            if (selected != null && selected != id) return
            try {
                results += action()
                searched += id
            } catch (error: Exception) {
                warnings += "$id: ${error.message ?: "No se pudo consultar el proveedor"}"
            }
        }

        run("internet-archive") { searchInternetArchive(normalized, limit) }
        run("wikimedia-commons") { searchWikimedia(normalized, limit) }
        run("iptv-org-directory") { searchIptv(normalized, limit) }

        return DiscoveryResponse(
            query = normalized,
            results = results.distinctBy { it.id }.take(limit.coerceIn(1, 50)),
            providersSearched = searched,
            warnings = warnings
        )
    }
}
