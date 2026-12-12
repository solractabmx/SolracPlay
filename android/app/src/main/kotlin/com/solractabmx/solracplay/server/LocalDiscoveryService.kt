package com.solractabmx.solracplay.server

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Metadata discovery only. Public URLs do not prove playback rights. */
object LocalDiscoveryService {
    suspend fun search(query: String, requestedLimit: Int): String = withContext(Dispatchers.IO) {
        val term = query.trim().take(120)
        val limit = requestedLimit.coerceIn(1, 30)
        val results = JSONArray()
        val searched = JSONArray()
        val warnings = JSONArray()

        if (term.length < 2) {
            return@withContext JSONObject().put("query", term).put("results", results)
                .put("providersSearched", searched)
                .put("warnings", JSONArray().put("Escribe al menos dos caracteres.")).toString()
        }

        try {
            val encoded = URLEncoder.encode("mediatype:movies AND title:($term)", "UTF-8")
            val fields = listOf("identifier", "title", "description", "year", "licenseurl", "creator", "language")
                .joinToString("&") { "fl[]=" + URLEncoder.encode(it, "UTF-8") }
            val url = "https://archive.org/advancedsearch.php?q=$encoded&$fields&rows=$limit&page=1&output=json"
            val docs = JSONObject(httpGet(url)).optJSONObject("response")?.optJSONArray("docs") ?: JSONArray()
            for (i in 0 until docs.length()) {
                val item = docs.optJSONObject(i) ?: continue
                val identifier = item.optString("identifier").takeIf { it.isNotBlank() } ?: continue
                val title = clean(item.opt("title")).ifBlank { identifier }
                val licenseUrl = clean(item.opt("licenseurl"))
                val result = JSONObject()
                    .put("id", "ia:$identifier")
                    .put("providerName", "Internet Archive")
                    .put("title", title)
                    .put("mediaType", "movie")
                    .put("synopsis", clean(item.opt("description")))
                    .put("year", clean(item.opt("year")).take(4))
                    .put("language", clean(item.opt("language")))
                    .put("country", "")
                    .put("posterUrl", "https://archive.org/services/img/$identifier")
                    .put("sourcePageUrl", "https://archive.org/details/$identifier")
                    .put("licenseName", licenseUrl.substringAfterLast('/').ifBlank { "Licencia no declarada" })
                    .put("rightsStatus", "REVIEW_REQUIRED")
                    .put("playable", false)
                if (licenseUrl.isNotBlank()) result.put("licenseUrl", licenseUrl)
                val creator = clean(item.opt("creator"))
                if (creator.isNotBlank()) result.put("attribution", creator)
                results.put(result)
            }
            searched.put("internet-archive")
        } catch (error: Exception) {
            warnings.put("Internet Archive: " + (error.message ?: "No se pudo consultar la fuente."))
        }

        try {
            val encoded = URLEncoder.encode("filemime:video $term", "UTF-8")
            val url = "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrsearch=$encoded&gsrnamespace=6&gsrlimit=$limit&prop=imageinfo&iiprop=url%7Cextmetadata&iiurlwidth=480&format=json"
            val pages = JSONObject(httpGet(url)).optJSONObject("query")?.optJSONObject("pages")
            if (pages != null) {
                val keys = pages.keys()
                while (keys.hasNext()) {
                    val page = pages.optJSONObject(keys.next()) ?: continue
                    val pageTitle = page.optString("title")
                    val info = page.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                    val metadata = info.optJSONObject("extmetadata") ?: JSONObject()
                    val license = metadata.optJSONObject("LicenseShortName")?.optString("value").orEmpty()
                    val licenseUrl = metadata.optJSONObject("LicenseUrl")?.optString("value").orEmpty()
                    val result = JSONObject()
                        .put("id", "commons:" + pageTitle.replace(" ", "_"))
                        .put("providerName", "Wikimedia Commons")
                        .put("title", pageTitle.removePrefix("File:"))
                        .put("mediaType", "video")
                        .put("synopsis", clean(metadata.optJSONObject("ImageDescription")?.opt("value")))
                        .put("year", "")
                        .put("language", "")
                        .put("country", "")
                        .put("sourcePageUrl", "https://commons.wikimedia.org/wiki/" + pageTitle.replace(" ", "_"))
                        .put("licenseName", license.ifBlank { "Licencia no identificada" })
                        .put("rightsStatus", "REVIEW_REQUIRED")
                        .put("playable", false)
                    info.optString("thumburl").takeIf { it.isNotBlank() }?.let { result.put("posterUrl", it) }
                    licenseUrl.takeIf { it.isNotBlank() }?.let { result.put("licenseUrl", it) }
                    val artist = clean(metadata.optJSONObject("Artist")?.opt("value"))
                    artist.takeIf { it.isNotBlank() }?.let { result.put("attribution", it) }
                    results.put(result)
                }
            }
            searched.put("wikimedia-commons")
        } catch (error: Exception) {
            warnings.put("Wikimedia Commons: " + (error.message ?: "No se pudo consultar la fuente."))
        }

        try {
            val encoded = URLEncoder.encode(term, "UTF-8")
            val url = "https://images-api.nasa.gov/search?q=$encoded&media_type=video&page_size=$limit"
            val collection = JSONObject(httpGet(url)).optJSONObject("collection") ?: JSONObject()
            val items = collection.optJSONArray("items") ?: JSONArray()
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                val data = item.optJSONArray("data")?.optJSONObject(0) ?: continue
                val nasaId = data.optString("nasa_id").takeIf { it.isNotBlank() } ?: continue
                val title = clean(data.opt("title")).ifBlank { nasaId }
                val description = clean(data.opt("description"))
                val created = data.optString("date_created")
                val links = item.optJSONArray("links")
                val thumbnail = links?.let { array ->
                    (0 until array.length()).asSequence()
                        .mapNotNull { array.optJSONObject(it)?.optString("href") }
                        .firstOrNull { it.startsWith("https://") }
                }
                val result = JSONObject()
                    .put("id", "nasa:$nasaId")
                    .put("providerName", "NASA Image and Video Library")
                    .put("title", title)
                    .put("mediaType", "documentary")
                    .put("synopsis", description)
                    .put("year", created.take(4))
                    .put("language", "en")
                    .put("country", "Estados Unidos")
                    .put("sourcePageUrl", "https://images.nasa.gov/details/$nasaId")
                    .put("licenseName", "Consultar aviso de uso de NASA y derechos de terceros")
                    .put("rightsStatus", "REVIEW_REQUIRED")
                    .put("playable", false)
                thumbnail?.let { result.put("posterUrl", it) }
                results.put(result)
            }
            searched.put("nasa-media-library")
        } catch (error: Exception) {
            warnings.put("NASA Media Library: " + (error.message ?: "No se pudo consultar la fuente."))
        }

        JSONObject().put("query", term).put("results", results)
            .put("providersSearched", searched).put("warnings", warnings).toString()
    }

    private fun httpGet(address: String): String {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 15_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "SolracPlay-Android/0.2 (metadata discovery)")
            setRequestProperty("Accept", "application/json")
        }
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) error("HTTP $status")
            return body.take(8_000_000)
        } finally {
            connection.disconnect()
        }
    }

    private fun clean(value: Any?): String {
        if (value == null || value == JSONObject.NULL) return ""
        val raw = if (value is JSONArray) {
            (0 until value.length()).joinToString(" ") { value.optString(it) }
        } else value.toString()
        return raw.replace(Regex("<[^>]*>"), " ").replace("&nbsp;", " ")
            .replace("&amp;", "&").replace(Regex("\\s+"), " ").trim()
    }
}
