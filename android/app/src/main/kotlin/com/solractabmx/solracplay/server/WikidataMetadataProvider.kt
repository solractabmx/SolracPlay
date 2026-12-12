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
 * Optional metadata enrichment through Wikidata.
 *
 * This provider supplies descriptive facts only. It never supplies playback URLs
 * and never changes a source's rights or playable status.
 */
object WikidataMetadataProvider {
    private const val CACHE_TTL_MS = 12L * 60L * 60L * 1000L
    private const val MAX_RESPONSE_CHARS = 2_000_000
    private val cache = ConcurrentHashMap<String, CacheEntry>()
    private val requestMutex = Mutex()
    private var lastRequestAt = 0L

    private data class CacheEntry(val savedAt: Long, val body: String)

    suspend fun search(query: String, requestedLimit: Int): String = withContext(Dispatchers.IO) {
        val term = query.trim().take(100)
        val limit = requestedLimit.coerceIn(1, 8)
        require(term.length >= 2) { "Escribe al menos dos caracteres." }

        val cacheKey = "search:${term.lowercase()}:$limit"
        cached(cacheKey)?.let { return@withContext it }

        val searchUrl = "https://www.wikidata.org/w/api.php?action=wbsearchentities" +
            "&search=${encode(term)}&language=es&uselang=es&type=item&limit=$limit&format=json"
        val searchJson = JSONObject(request(searchUrl))
        val matches = searchJson.optJSONArray("search") ?: JSONArray()
        val candidates = JSONArray()

        for (index in 0 until matches.length()) {
            val match = matches.optJSONObject(index) ?: continue
            val entityId = match.optString("id")
            if (!entityId.matches(Regex("Q[0-9]+"))) continue

            try {
                val details = entity(entityId)
                val candidate = JSONObject()
                    .put("entityId", entityId)
                    .put("label", match.optString("label"))
                    .put("description", match.optString("description"))
                    .put("matchScore", score(term, match.optString("label"), match.optString("description")))
                    .put("metadata", details)
                    .put("sourceName", "Wikidata")
                    .put("sourceUrl", "https://www.wikidata.org/wiki/$entityId")
                    .put("attribution", "Datos de Wikidata; consultar la licencia CC0 1.0")
                candidates.put(candidate)
            } catch (_: Exception) {
                // One incomplete entity must not discard the remaining candidates.
            }
        }

        val response = JSONObject()
            .put("query", term)
            .put("provider", "wikidata")
            .put("license", "CC0 1.0")
            .put("licenseUrl", "https://creativecommons.org/publicdomain/zero/1.0/")
            .put("results", candidates)
            .put("notice", "Metadatos informativos; confirma que la coincidencia corresponde al título antes de incorporarlos.")
            .toString()
        cache[cacheKey] = CacheEntry(System.currentTimeMillis(), response)
        response
    }

    private suspend fun entity(id: String): JSONObject {
        val cacheKey = "entity:$id"
        cached(cacheKey)?.let { return JSONObject(it) }

        val entityUrl = "https://www.wikidata.org/wiki/Special:EntityData/$id.json"
        val root = JSONObject(request(entityUrl))
        val entity = root.optJSONObject("entities")?.optJSONObject(id)
            ?: throw IllegalStateException("Entidad sin datos")
        val claims = entity.optJSONObject("claims") ?: JSONObject()

        val propertyIds = listOf("P136", "P495", "P161", "P57")
        val linkedIds = linkedSetOf<String>()
        for (property in propertyIds) {
            val statements = claims.optJSONArray(property) ?: continue
            val propertyLimit = if (property == "P161") 15 else 12
            for (i in 0 until minOf(statements.length(), propertyLimit)) {
                if (linkedIds.size >= 40) break
                val value = statements.optJSONObject(i)?.optJSONObject("mainsnak")
                    ?.optJSONObject("datavalue")?.optJSONObject("value")
                value?.optString("id")?.takeIf { it.matches(Regex("Q[0-9]+")) }?.let(linkedIds::add)
            }
        }

        val labels = if (linkedIds.isEmpty()) JSONObject() else fetchLabels(linkedIds.toList())
        fun linkedNames(property: String, max: Int): JSONArray {
            val output = JSONArray()
            val statements = claims.optJSONArray(property) ?: return output
            for (i in 0 until minOf(statements.length(), max)) {
                val value = statements.optJSONObject(i)?.optJSONObject("mainsnak")
                    ?.optJSONObject("datavalue")?.optJSONObject("value") ?: continue
                val linkedId = value.optString("id")
                val name = labels.optJSONObject(linkedId)?.optString("label").orEmpty()
                if (name.isNotBlank()) output.put(name)
            }
            return output
        }

        val originalTitle = firstClaimText(claims, "P1476")
        val releaseDate = firstClaimText(claims, "P577")
        val result = JSONObject()
            .put("genres", linkedNames("P136", 12))
            .put("countries", linkedNames("P495", 8))
            .put("cast", linkedNames("P161", 15))
            .put("directors", linkedNames("P57", 5))
            .put("originalTitle", originalTitle)
            .put("releaseDate", releaseDate)
            .put("wikidataId", id)

        val description = entity.optJSONObject("descriptions")
        val esDescription = description?.optJSONObject("es")?.optString("value").orEmpty()
        val enDescription = description?.optJSONObject("en")?.optString("value").orEmpty()
        result.put("entityDescription", esDescription.ifBlank { enDescription })

        val body = result.toString()
        cache[cacheKey] = CacheEntry(System.currentTimeMillis(), body)
        return result
    }

    private suspend fun fetchLabels(ids: List<String>): JSONObject {
        val output = JSONObject()
        ids.chunked(40).forEach { batch ->
            val url = "https://www.wikidata.org/w/api.php?action=wbgetentities" +
                "&ids=${encode(batch.joinToString("|"))}&props=labels&languages=es|en&format=json"
            val entities = JSONObject(request(url)).optJSONObject("entities") ?: return@forEach
            val keys = entities.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val labels = entities.optJSONObject(id)?.optJSONObject("labels") ?: continue
                val label = labels.optJSONObject("es")?.optString("value")
                    ?.takeIf { it.isNotBlank() }
                    ?: labels.optJSONObject("en")?.optString("value").orEmpty()
                if (label.isNotBlank()) output.put(id, JSONObject().put("label", label))
            }
        }
        return output
    }

    private fun firstClaimText(claims: JSONObject, property: String): String {
        val statement = claims.optJSONArray(property)?.optJSONObject(0) ?: return ""
        val value = statement.optJSONObject("mainsnak")?.optJSONObject("datavalue")?.opt("value")
            ?: return ""
        return when (value) {
            is JSONObject -> value.optString("text").ifBlank { value.optString("time") }
                .removePrefix("+").take(10)
            else -> value.toString().take(120)
        }
    }

    private suspend fun request(address: String): String = requestMutex.withLock {
        val wait = (1_100L - (System.currentTimeMillis() - lastRequestAt)).coerceAtLeast(0L)
        if (wait > 0) delay(wait)
        val body = withContext(Dispatchers.IO) { httpGet(address) }
        lastRequestAt = System.currentTimeMillis()
        body
    }

    private fun httpGet(address: String): String {
        val url = URL(address)
        require(url.protocol == "https" && url.host in setOf("www.wikidata.org")) {
            "Host de metadatos no permitido."
        }
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 12_000
            instanceFollowRedirects = false
            setRequestProperty("User-Agent", "SolracPlay/0.5 (Android metadata; contact: project repository)")
            setRequestProperty("Accept", "application/json")
        }
        try {
            val status = connection.responseCode
            if (status !in 200..299) error("Wikidata respondió HTTP $status")
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            if (body.length > MAX_RESPONSE_CHARS) error("Respuesta de metadatos demasiado grande.")
            return body
        } finally {
            connection.disconnect()
        }
    }

    private fun cached(key: String): String? {
        val entry = cache[key] ?: return null
        if (System.currentTimeMillis() - entry.savedAt > CACHE_TTL_MS) {
            cache.remove(key)
            return null
        }
        return entry.body
    }

    private fun encode(value: String): String = URLEncoder.encode(value, Charsets.UTF_8.name())

    private fun score(query: String, label: String, description: String): Int {
        val q = query.trim().lowercase()
        val l = label.trim().lowercase()
        return when {
            q == l -> 100
            l.startsWith(q) -> 85
            l.contains(q) -> 70
            description.lowercase().contains(q) -> 45
            else -> 20
        }
    }
}
