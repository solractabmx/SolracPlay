package com.solractabmx.solracplay.series

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class TvmazeShowCandidate(
    val id: Int,
    val name: String,
    val summary: String,
    val premiered: String,
    val ended: String,
    val status: String,
    val language: String,
    val genres: List<String>,
    val country: String,
    val imageUrl: String?,
    val pageUrl: String,
    val score: Double
)

data class TvmazeSeason(
    val id: Int,
    val number: Int,
    val name: String,
    val summary: String,
    val premiereDate: String,
    val endDate: String
)

data class TvmazeEpisode(
    val id: Int,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val name: String,
    val summary: String,
    val runtimeMinutes: Int?,
    val airDate: String,
    val pageUrl: String
)

data class TvmazeCredit(
    val name: String,
    val role: String,
    val character: String?
)

data class TvmazeSeriesDetails(
    val show: TvmazeShowCandidate,
    val seasons: List<TvmazeSeason>,
    val episodes: List<TvmazeEpisode>,
    val credits: List<TvmazeCredit>,
    val licenseName: String,
    val licenseUrl: String,
    val attribution: String
)

object SeriesRepository {
    private const val LICENSE_NAME = "CC BY-SA"
    private const val LICENSE_URL = "https://creativecommons.org/licenses/by-sa/4.0/"
    private const val ATTRIBUTION = "Datos de TVmaze, usados bajo CC BY-SA. Consulta tvmaze.com."

    suspend fun search(baseUrl: String, title: String): List<TvmazeShowCandidate> =
        withContext(Dispatchers.IO) {
            val json = JSONObject(getLocal("$baseUrl/api/series/search?q=${encode(title)}&limit=6"))
            val results = json.optJSONArray("results") ?: JSONArray()
            if (results.length() == 0) {
                val warnings = json.optJSONArray("warnings")
                if (warnings != null && warnings.length() > 0) {
                    error(warnings.optString(0))
                }
            }
            buildList {
                for (index in 0 until results.length()) {
                    val item = results.optJSONObject(index) ?: continue
                    val id = item.optInt("id", -1)
                    if (id <= 0) continue
                    add(item.toCandidate(id))
                }
            }
        }

    suspend fun details(baseUrl: String, showId: Int): TvmazeSeriesDetails =
        withContext(Dispatchers.IO) {
            val json = JSONObject(getLocal("$baseUrl/api/series/details?id=$showId"))
            val showJson = json.optJSONObject("show")
                ?: error(json.optJSONArray("warnings")?.optString(0) ?: "No se encontró la serie.")
            if (showJson.optInt("id", -1) != showId) {
                error(json.optJSONArray("warnings")?.optString(0) ?: "TVmaze no devolvió la serie solicitada.")
            }
            val show = showJson.toCandidate(showId)

            val seasonsJson = json.optJSONArray("seasons") ?: JSONArray()
            val seasons = buildList {
                for (index in 0 until seasonsJson.length()) {
                    val item = seasonsJson.optJSONObject(index) ?: continue
                    val id = item.optInt("id", -1)
                    val number = item.optInt("number", -1)
                    if (id <= 0 || number < 0) continue
                    add(
                        TvmazeSeason(
                            id = id,
                            number = number,
                            name = item.optString("name"),
                            summary = item.optString("summary"),
                            premiereDate = item.optString("premiereDate"),
                            endDate = item.optString("endDate")
                        )
                    )
                }
            }

            val episodesJson = json.optJSONArray("episodes") ?: JSONArray()
            val episodes = buildList {
                for (index in 0 until episodesJson.length()) {
                    val item = episodesJson.optJSONObject(index) ?: continue
                    val id = item.optInt("id", -1)
                    val seasonNumber = item.optInt("seasonNumber", -1)
                    val episodeNumber = item.optInt("episodeNumber", -1)
                    if (id <= 0 || seasonNumber < 0 || episodeNumber < 0) continue
                    add(
                        TvmazeEpisode(
                            id = id,
                            seasonNumber = seasonNumber,
                            episodeNumber = episodeNumber,
                            name = item.optString("name").ifBlank { "Episodio $episodeNumber" },
                            summary = item.optString("summary"),
                            runtimeMinutes = item.optInt("runtime", 0).takeIf { it > 0 },
                            airDate = item.optString("airdate"),
                            pageUrl = item.optString("url")
                        )
                    )
                }
            }

            val credits = mutableListOf<TvmazeCredit>()
            val castJson = json.optJSONArray("cast") ?: JSONArray()
            for (index in 0 until castJson.length()) {
                val item = castJson.optJSONObject(index) ?: continue
                val name = item.optString("name")
                if (name.isNotBlank()) credits += TvmazeCredit(
                    name = name,
                    role = "Reparto",
                    character = item.optString("character").takeIf { it.isNotBlank() }
                )
            }
            val crewJson = json.optJSONArray("crew") ?: JSONArray()
            for (index in 0 until crewJson.length()) {
                val item = crewJson.optJSONObject(index) ?: continue
                val name = item.optString("name")
                if (name.isNotBlank()) credits += TvmazeCredit(
                    name = name,
                    role = item.optString("type").ifBlank { "Equipo" },
                    character = null
                )
            }

            TvmazeSeriesDetails(
                show = show,
                seasons = seasons,
                episodes = episodes,
                credits = credits.distinctBy { "${it.role}:${it.name}:${it.character.orEmpty()}" },
                licenseName = json.optString("license", LICENSE_NAME),
                licenseUrl = json.optString("licenseUrl", LICENSE_URL),
                attribution = json.optString("attribution", ATTRIBUTION)
            )
        }

    private fun JSONObject.toCandidate(id: Int) = TvmazeShowCandidate(
        id = id,
        name = optString("name"),
        summary = optString("summary"),
        premiered = optString("premiered"),
        ended = optString("ended"),
        status = optString("status"),
        language = optString("language"),
        genres = readStrings(optJSONArray("genres")),
        country = optString("country"),
        imageUrl = optString("imageUrl").takeIf { it.startsWith("https://") },
        pageUrl = optString("url").takeIf { it.startsWith("https://") }
            ?: "https://www.tvmaze.com/shows/$id",
        score = optDouble("score", 0.0)
    )

    private fun readStrings(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                array.optString(index).takeIf { it.isNotBlank() }?.let(::add)
            }
        }
    }

    private fun getLocal(address: String): String {
        val normalized = address.trim()
        val url = URL(normalized)
        require(
            url.protocol.equals("http", true) &&
                url.host.equals("localhost", true) &&
                (url.port == 8787 || url.port == -1)
        ) { "SolracPlay solo acepta su API Ktor local en este modo." }
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 60_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "SolracPlay-Android/0.6")
        }
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) error("La API local respondió HTTP $status.")
            return body
        } finally {
            connection.disconnect()
        }
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value.trim().take(100), Charsets.UTF_8.name())
}
