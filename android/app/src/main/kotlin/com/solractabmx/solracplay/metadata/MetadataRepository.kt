package com.solractabmx.solracplay.metadata

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class MetadataCandidate(
    val entityId: String,
    val label: String,
    val description: String,
    val matchScore: Int,
    val originalTitle: String,
    val releaseDate: String,
    val genres: List<String>,
    val countries: List<String>,
    val cast: List<String>,
    val directors: List<String>,
    val sourceUrl: String,
    val licenseName: String,
    val licenseUrl: String,
    val attribution: String
)

data class MetadataSearchResult(
    val candidates: List<MetadataCandidate>,
    val warnings: List<String>
)

object MetadataRepository {
    suspend fun search(baseUrl: String, title: String): MetadataSearchResult =
        withContext(Dispatchers.IO) {
            val normalizedBase = baseUrl.trim().trimEnd('/')
            val localApi = URL(normalizedBase)
            require(
                localApi.protocol.equals("http", true) &&
                    localApi.host.equals("localhost", true) &&
                    (localApi.port == 8787 || localApi.port == -1)
            ) { "SolracPlay solo acepta su API Ktor local en este modo." }
            require(title.trim().length >= 2) { "El título debe tener al menos dos caracteres." }

            val encoded = URLEncoder.encode(title.trim().take(100), Charsets.UTF_8.name())
            val connection = (URL("$normalizedBase/api/metadata/search?q=$encoded&limit=5")
                .openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 45_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "SolracPlay-Android/0.5")
            }
            try {
                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                if (status !in 200..299) error("El servidor respondió HTTP $status.")
                val json = JSONObject(body)
                val array = json.optJSONArray("results") ?: JSONArray()
                val candidates = buildList {
                    for (index in 0 until array.length()) {
                        val item = array.optJSONObject(index) ?: continue
                        val metadata = item.optJSONObject("metadata") ?: JSONObject()
                        add(
                            MetadataCandidate(
                                entityId = item.optString("entityId"),
                                label = item.optString("label"),
                                description = item.optString("description"),
                                matchScore = item.optInt("matchScore"),
                                originalTitle = metadata.optString("originalTitle"),
                                releaseDate = metadata.optString("releaseDate"),
                                genres = metadata.readStringArray("genres"),
                                countries = metadata.readStringArray("countries"),
                                cast = metadata.readStringArray("cast"),
                                directors = metadata.readStringArray("directors"),
                                sourceUrl = item.optString("sourceUrl"),
                                licenseName = json.optString("license", "CC0 1.0"),
                                licenseUrl = json.optString("licenseUrl", "https://creativecommons.org/publicdomain/zero/1.0/"),
                                attribution = item.optString("attribution")
                            )
                        )
                    }
                }
                MetadataSearchResult(candidates, json.readStringArray("warnings"))
            } finally {
                connection.disconnect()
            }
        }

    private fun JSONObject.readStringArray(key: String): List<String> {
        val array = optJSONArray(key) ?: return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                array.optString(index).takeIf { it.isNotBlank() }?.let(::add)
            }
        }
    }
}
