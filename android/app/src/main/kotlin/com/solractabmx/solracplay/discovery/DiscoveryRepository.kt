package com.solractabmx.solracplay.discovery

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class DiscoveredMedia(
    val id: String,
    val providerName: String,
    val title: String,
    val mediaType: String,
    val synopsis: String,
    val year: String,
    val language: String,
    val country: String,
    val posterUrl: String?,
    val sourcePageUrl: String?,
    val licenseName: String,
    val licenseUrl: String?,
    val attribution: String?,
    val rightsStatus: String,
    val playable: Boolean,
    val relevanceScore: Int = 0,
    val rankingReason: String = ""
)

data class DiscoveryResult(
    val results: List<DiscoveredMedia>,
    val providersSearched: List<String>,
    val warnings: List<String>,
    val cacheStatus: String = "NETWORK"
)

object DiscoveryRepository {
    suspend fun searchSeries(context: Context, baseUrl: String, query: String, forceRefresh: Boolean = false): DiscoveryResult = withContext(Dispatchers.IO) {
        val normalizedBase = baseUrl.trim().trimEnd('/')
        val localApi = URL(normalizedBase)
        require(
            localApi.protocol.equals("http", true) &&
                localApi.host.equals("localhost", true) &&
                (localApi.port == 8787 || localApi.port == -1)
        ) { "SolracPlay solo acepta su API Ktor local en este modo." }
        require(query.trim().length >= 2) { "Escribe al menos dos caracteres." }
        val cacheKey = "series:" + query.trim().lowercase()
        if (!forceRefresh) DiscoveryCache.get(context, cacheKey, allowStale = false)?.let { cached ->
            return@withContext cached.copy(
                results = DiscoveryMatcher.rank(query, cached.results),
                cacheStatus = "CACHE"
            )
        }

        val encoded = URLEncoder.encode(query.trim(), Charsets.UTF_8.name())
        val connection = (URL("$normalizedBase/api/series/search?q=$encoded&limit=8")
            .openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 35_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "SolracPlay-Android/0.6")
        }
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) error("La búsqueda de series respondió HTTP $status.")
            val json = JSONObject(body)
            val array = json.optJSONArray("results") ?: JSONArray()
            val items = buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val externalId = item.optInt("id", -1)
                    if (externalId <= 0) continue
                    val page = item.optString("url").takeIf { it.startsWith("https://") }
                        ?: "https://www.tvmaze.com/shows/$externalId"
                    add(
                        DiscoveredMedia(
                            id = "tvmaze:show:$externalId",
                            providerName = "TVmaze",
                            title = item.optString("name").ifBlank { "Serie sin título" },
                            mediaType = "series",
                            synopsis = item.optString("summary"),
                            year = item.optString("premiered").take(4),
                            language = item.optString("language"),
                            country = item.optString("country"),
                            posterUrl = safeHttps(item.optString("imageUrl")),
                            sourcePageUrl = safeHttps(page),
                            licenseName = "CC BY-SA 4.0",
                            licenseUrl = "https://creativecommons.org/licenses/by-sa/4.0/",
                            attribution = "Datos de TVmaze. Usados bajo CC BY-SA 4.0.",
                            rightsStatus = "REVIEW_REQUIRED",
                            playable = false
                        )
                    )
                }
            }
            val result = DiscoveryResult(
                results = DiscoveryMatcher.rank(query, items),
                providersSearched = listOf("tvmaze"),
                warnings = json.optStringArray("warnings")
            )
            DiscoveryCache.put(context, cacheKey, result)
            result
        } catch (error: Exception) {
            val stale = DiscoveryCache.get(context, cacheKey, allowStale = true)
            stale?.copy(
                results = DiscoveryMatcher.rank(query, stale.results),
                warnings = stale.warnings + ("Red no disponible; se muestran metadatos guardados: " + (error.message ?: "error de conexión")),
                cacheStatus = "STALE"
            ) ?: throw error
        } finally {
            connection.disconnect()
        }
    }

    suspend fun search(context: Context, baseUrl: String, query: String, forceRefresh: Boolean = false): DiscoveryResult = withContext(Dispatchers.IO) {
        val normalizedBase = baseUrl.trim().trimEnd('/')
        val localApi = URL(normalizedBase)
        require(
            localApi.protocol.equals("http", ignoreCase = true) &&
                localApi.host.equals("localhost", ignoreCase = true) &&
                (localApi.port == 8787 || localApi.port == -1)
        ) {
            "SolracPlay solo acepta su API Ktor local en este modo."
        }
        require(query.trim().length >= 2) { "Escribe al menos dos caracteres." }
        val cacheKey = "discovery:" + query.trim().lowercase()
        if (!forceRefresh) DiscoveryCache.get(context, cacheKey, allowStale = false)?.let {
            return@withContext it.copy(cacheStatus = "CACHE")
        }

        val encodedQuery = URLEncoder.encode(query.trim(), Charsets.UTF_8.name())
        val connection = (URL("$normalizedBase/api/discovery/search?q=$encodedQuery&limit=20")
            .openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 25_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "SolracPlay-Android/0.2")
        }

        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val message = runCatching { JSONObject(body).optString("message") }.getOrNull()
                throw IllegalStateException(message?.takeIf { it.isNotBlank() }
                    ?: "El servidor respondió HTTP $status.")
            }

            val json = JSONObject(body)
            val resultsJson = json.optJSONArray("results")
            val results = buildList {
                if (resultsJson != null) {
                    for (index in 0 until resultsJson.length()) {
                        val item = resultsJson.optJSONObject(index) ?: continue
                        add(
                            DiscoveredMedia(
                                id = item.optString("id"),
                                providerName = item.optString("providerName", "Fuente externa"),
                                title = item.optString("title", "Sin título"),
                                mediaType = item.optString("mediaType", "video"),
                                synopsis = item.optString("synopsis"),
                                year = item.optString("year"),
                                language = item.optString("language"),
                                country = item.optString("country"),
                                posterUrl = item.optNullableString("posterUrl"),
                                sourcePageUrl = item.optNullableString("sourcePageUrl"),
                                licenseName = item.optString("licenseName", "No especificada"),
                                licenseUrl = item.optNullableString("licenseUrl"),
                                attribution = item.optNullableString("attribution"),
                                rightsStatus = "REVIEW_REQUIRED",
                                playable = false
                            )
                        )
                    }
                }
            }
            val result = DiscoveryResult(
                results = DiscoveryMatcher.rank(query, results),
                providersSearched = json.optStringArray("providersSearched"),
                warnings = json.optStringArray("warnings")
            )
            DiscoveryCache.put(context, cacheKey, result)
            result
        } catch (error: Exception) {
            val stale = DiscoveryCache.get(context, cacheKey, allowStale = true)
            stale?.copy(
                results = DiscoveryMatcher.rank(query, stale.results),
                warnings = stale.warnings + ("Sin conexión; se muestran metadatos guardados: " + (error.message ?: "error de conexión")),
                cacheStatus = "STALE"
            ) ?: throw error
        } finally {
            connection.disconnect()
        }
    }

    private fun safeHttps(value: String?): String? = value?.trim()?.takeIf {
        runCatching { URL(it).let { url -> url.protocol.equals("https", true) && url.host.isNotBlank() && url.userInfo == null } }.getOrDefault(false)
    }

    private fun JSONObject.optNullableString(key: String): String? =
        safeHttps(optString(key).takeIf { it.isNotBlank() && it != "null" })

    private fun JSONObject.optStringArray(key: String): List<String> {
        val array = optJSONArray(key) ?: return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                array.optString(index).takeIf { it.isNotBlank() }?.let(::add)
            }
        }
    }
}
