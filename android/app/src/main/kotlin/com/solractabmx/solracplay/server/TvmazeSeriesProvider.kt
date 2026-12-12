package com.solractabmx.solracplay.server

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

/**
 * TVmaze public API adapter. It returns descriptive metadata only.
 * No stream URLs are read, generated, or authorized here.
 */
object TvmazeSeriesProvider {
    private const val BASE = "https://api.tvmaze.com"
    private const val CACHE_TTL_MS = 6L * 60L * 60L * 1000L
    private const val MAX_BODY_CHARS = 5_000_000
    private val cache = ConcurrentHashMap<String, CacheEntry>()
    private val requestMutex = Mutex()
    private var lastRequestAt = 0L

    private data class CacheEntry(val savedAt: Long, val body: String)

    suspend fun search(query: String, requestedLimit: Int): String = withContext(Dispatchers.IO) {
        val term = query.trim().take(100)
        require(term.length >= 2) { "Escribe al menos dos caracteres." }
        val limit = requestedLimit.coerceIn(1, 10)
        val key = "search:${term.lowercase()}:$limit"
        cached(key)?.let { return@withContext it }

        val url = "$BASE/search/shows?q=${encode(term)}"
        val rows = JSONArray(request(url))
        val results = JSONArray()
        val seen = hashSetOf<Int>()
        for (i in 0 until minOf(rows.length(), limit * 2)) {
            val row = rows.optJSONObject(i) ?: continue
            val show = row.optJSONObject("show") ?: continue
            val id = show.optInt("id", -1)
            if (id <= 0 || !seen.add(id)) continue
            results.put(
                JSONObject()
                    .put("id", id)
                    .put("name", show.optString("name"))
                    .put("summary", clean(show.optString("summary")))
                    .put("premiered", show.optString("premiered"))
                    .put("ended", show.optString("ended"))
                    .put("status", show.optString("status"))
                    .put("language", show.optString("language"))
                    .put("genres", show.optJSONArray("genres") ?: JSONArray())
                    .put("country", country(show))
                    .put("imageUrl", image(show))
                    .put("url", show.optString("url"))
                    .put("score", row.optDouble("score", 0.0))
            )
            if (results.length() >= limit) break
        }

        val response = JSONObject()
            .put("provider", "TVmaze")
            .put("license", "CC BY-SA 4.0")
            .put("licenseUrl", "https://creativecommons.org/licenses/by-sa/4.0/")
            .put("attribution", "Datos de TVmaze, usados bajo CC BY-SA. Consulta tvmaze.com.")
            .put("results", results)
            .toString()
        cache[key] = CacheEntry(System.currentTimeMillis(), response)
        response
    }

    suspend fun details(requestedId: Int): String = withContext(Dispatchers.IO) {
        require(requestedId > 0) { "Identificador de serie no válido." }
        val key = "details:$requestedId"
        cached(key)?.let { return@withContext it }

        val show = JSONObject(request("$BASE/shows/$requestedId"))
        val canonicalId = show.optInt("id", -1)
        require(canonicalId == requestedId) { "TVmaze devolvió una serie distinta." }

        val seasons = JSONArray(request("$BASE/shows/$requestedId/seasons"))
        val episodes = JSONArray(request("$BASE/shows/$requestedId/episodes?specials=1"))
        val cast = JSONArray(request("$BASE/shows/$requestedId/cast"))
        val crew = JSONArray(request("$BASE/shows/$requestedId/crew"))

        val normalizedSeasons = JSONArray()
        for (i in 0 until seasons.length()) {
            val season = seasons.optJSONObject(i) ?: continue
            normalizedSeasons.put(
                JSONObject()
                    .put("id", season.optInt("id"))
                    .put("number", season.optInt("number"))
                    .put("name", season.optString("name"))
                    .put("summary", clean(season.optString("summary")))
                    .put("premiereDate", season.optString("premiereDate"))
                    .put("endDate", season.optString("endDate"))
            )
        }

        val normalizedEpisodes = JSONArray()
        for (i in 0 until episodes.length()) {
            val episode = episodes.optJSONObject(i) ?: continue
            val seasonNumber = episode.optInt("season", -1)
            val episodeNumber = episode.optInt("number", -1)
            if (seasonNumber < 0 || episodeNumber < 0) continue
            normalizedEpisodes.put(
                JSONObject()
                    .put("id", episode.optInt("id"))
                    .put("seasonNumber", seasonNumber)
                    .put("episodeNumber", episodeNumber)
                    .put("name", episode.optString("name"))
                    .put("summary", clean(episode.optString("summary")))
                    .put("runtime", episode.optInt("runtime", 0))
                    .put("airdate", episode.optString("airdate"))
                    .put("url", episode.optString("url"))
            )
        }

        val normalizedCast = JSONArray()
        for (i in 0 until minOf(cast.length(), 80)) {
            val row = cast.optJSONObject(i) ?: continue
            val person = row.optJSONObject("person") ?: continue
            val character = row.optJSONObject("character")
            val name = person.optString("name")
            if (name.isBlank()) continue
            normalizedCast.put(
                JSONObject().put("name", name)
                    .put("character", character?.optString("name").orEmpty())
                    .put("personId", person.optInt("id", -1))
            )
        }

        val normalizedCrew = JSONArray()
        for (i in 0 until minOf(crew.length(), 80)) {
            val row = crew.optJSONObject(i) ?: continue
            val person = row.optJSONObject("person") ?: continue
            val type = row.optString("type")
            val name = person.optString("name")
            if (name.isBlank()) continue
            normalizedCrew.put(JSONObject().put("name", name).put("type", type))
        }

        val result = JSONObject()
            .put("provider", "TVmaze")
            .put("license", "CC BY-SA 4.0")
            .put("licenseUrl", "https://creativecommons.org/licenses/by-sa/4.0/")
            .put("attribution", "Datos de TVmaze, usados bajo CC BY-SA. Consulta tvmaze.com.")
            .put("show", JSONObject()
                .put("id", canonicalId)
                .put("name", show.optString("name"))
                .put("summary", clean(show.optString("summary")))
                .put("premiered", show.optString("premiered"))
                .put("ended", show.optString("ended"))
                .put("status", show.optString("status"))
                .put("language", show.optString("language"))
                .put("genres", show.optJSONArray("genres") ?: JSONArray())
                .put("country", country(show))
                .put("imageUrl", image(show))
                .put("url", show.optString("url")))
            .put("seasons", normalizedSeasons)
            .put("episodes", normalizedEpisodes)
            .put("cast", normalizedCast)
            .put("crew", normalizedCrew)
            .put("notice", "Información de programación y créditos; no incluye derechos de reproducción.")
            .toString()
        cache[key] = CacheEntry(System.currentTimeMillis(), result)
        result
    }

    private suspend fun request(address: String): String = requestMutex.withLock {
        val wait = (650L - (System.currentTimeMillis() - lastRequestAt)).coerceAtLeast(0L)
        if (wait > 0) delay(wait)
        val result = withContext(Dispatchers.IO) { httpGet(address) }
        lastRequestAt = System.currentTimeMillis()
        result
    }

    private fun httpGet(address: String): String {
        val url = URL(address)
        require(url.protocol == "https" && url.host == "api.tvmaze.com") {
            "Host de TVmaze no permitido."
        }
        var attempt = 0
        while (true) {
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 18_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "SolracPlay-Android/0.6 (https://github.com/solractabmx/SolracPlay)")
                setRequestProperty("Accept", "application/json")
            }
            try {
                val status = connection.responseCode
                if (status == 429 && attempt++ == 0) {
                    connection.disconnect()
                    Thread.sleep(2_500)
                    continue
                }
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                if (status !in 200..299) {
                    val errorBody = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText().take(1_000) }.orEmpty()
                    error("TVmaze respondió HTTP $status. ${errorBody.take(300)}")
                }
                val body = stream?.bufferedReader(Charsets.UTF_8)?.use { reader ->
                    val output = StringBuilder()
                    val buffer = CharArray(8_192)
                    var total = 0
                    while (true) {
                        val count = reader.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > MAX_BODY_CHARS) error("Respuesta de TVmaze demasiado grande.")
                        output.append(buffer, 0, count)
                    }
                    output.toString()
                }.orEmpty()
                return body
            } finally {
                connection.disconnect()
            }
        }
    }

    private fun country(show: JSONObject): String {
        val network = show.optJSONObject("network")?.optJSONObject("country")
        val webChannel = show.optJSONObject("webChannel")?.optJSONObject("country")
        return (network ?: webChannel)?.optString("name").orEmpty()
    }

    private fun image(show: JSONObject): String {
        val images = show.optJSONObject("image") ?: return ""
        return images.optString("medium").ifBlank { images.optString("original") }
    }

    private fun clean(value: String): String {
        if (value.isBlank() || value == "null") return ""
        return value.replace(Regex("<[^>]*>"), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&#39;", "'")
            .replace("&quot;", "\"")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, Charsets.UTF_8.name())

    private fun cached(key: String): String? {
        val entry = cache[key] ?: return null
        if (System.currentTimeMillis() - entry.savedAt > CACHE_TTL_MS) {
            cache.remove(key)
            return null
        }
        return entry.body
    }
}
