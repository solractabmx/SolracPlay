package com.solractabmx.solracplay.server

import io.ktor.http.ContentType
import io.ktor.server.application.call
import io.ktor.server.cio.CIO
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.http.parseQueryString
import org.json.JSONArray
import org.json.JSONObject

/** Private loopback-only API; it is not exposed to the local network. */
object LocalServerManager {
    const val BASE_URL = "http://localhost:8787"
    private var engine: EmbeddedServer<*, *>? = null

    @Synchronized
    fun start() {
        if (engine != null) return
        engine = embeddedServer(CIO, host = "127.0.0.1", port = 8787) {
            routing {
                get("/") {
                    call.respondText(
                        """{"name":"SolracPlay Local API","status":"ok"}""",
                        ContentType.Application.Json
                    )
                }
                get("/api/health") {
                    call.respondText(
                        """{"status":"ok","service":"SolracPlay Local API","version":"0.17.2"}""",
                        ContentType.Application.Json
                    )
                }
                get("/api/discovery/providers") {
                    val providers = JSONArray()
                    SourceProviderRegistry.all().forEach { provider ->
                        providers.put(
                            JSONObject()
                                .put("id", provider.id)
                                .put("name", provider.displayName)
                                .put("category", provider.category.name)
                                .put("homepage", provider.homepage)
                                .put("catalogUrl", provider.apiOrCatalogUrl)
                                .put("attribution", provider.attribution)
                                .put("enabled", SourceProviderSettings.isEnabled(provider.id))
                                .put("defaultEnabled", provider.enabledByDefault)
                                .put("maxResultsPerSearch", SourceProviderSettings.limit(provider.id))
                                .put("maxAllowedResults", provider.maxResultsPerSearch)
                                .put("requiresItemRightsReview", provider.requiresItemRightsReview)
                        )
                    }
                    call.respondText(
                        JSONObject().put("providers", providers)
                            .put("policy", "Metadata discovery only; no provider enables playback.")
                            .put("settingsStorage", "local-device")
                            .toString(),
                        ContentType.Application.Json
                    )
                }
                get("/api/discovery/diagnostics") {
                    val diagnostics = JSONArray()
                    SourceProviderDiagnostics.all().forEach { item ->
                        diagnostics.put(
                            JSONObject()
                                .put("providerId", item.providerId)
                                .put("status", item.status)
                                .put("checkedAt", item.checkedAt)
                                .put("durationMs", item.durationMs)
                                .put("resultCount", item.resultCount)
                                .put("totalRequests", item.totalRequests)
                                .put("successfulRequests", item.successfulRequests)
                                .put("successRate", item.successRate)
                                .put("lastError", item.lastError)
                        )
                    }
                    call.respondText(
                        JSONObject().put("diagnostics", diagnostics)
                            .put("scope", "metadata-discovery-only")
                            .toString(),
                        ContentType.Application.Json
                    )
                }
                get("/api/discovery/search") {
                    val query = parseQueryString(call.request.uri.substringAfter("?", "")).get("q").orEmpty()
                    val limit = parseQueryString(call.request.uri.substringAfter("?", "")).get("limit")?.toIntOrNull() ?: 20
                    call.respondText(
                        LocalDiscoveryService.search(query, limit),
                        ContentType.Application.Json
                    )
                }
                get("/api/metadata/search") {
                    val query = parseQueryString(call.request.uri.substringAfter("?", "")).get("q").orEmpty()
                    val limit = parseQueryString(call.request.uri.substringAfter("?", "")).get("limit")?.toIntOrNull() ?: 5
                    val response = runCatching {
                        WikidataMetadataProvider.search(query, limit)
                    }.getOrElse { error ->
                        JSONObject()
                            .put("query", query.take(100))
                            .put("provider", "wikidata")
                            .put("results", JSONArray())
                            .put("warnings", JSONArray().put(
                                error.message ?: "No se pudieron consultar los metadatos."
                            ))
                            .toString()
                    }
                    call.respondText(response, ContentType.Application.Json)
                }
                get("/api/series/search") {
                    val query = parseQueryString(call.request.uri.substringAfter("?", "")).get("q").orEmpty()
                    val requested = parseQueryString(call.request.uri.substringAfter("?", "")).get("limit")?.toIntOrNull() ?: 5
                    val diagnosticStarted = android.os.SystemClock.elapsedRealtime()
                    val response = if (!SourceProviderSettings.isEnabled("tvmaze")) {
                        JSONObject().put("provider", "TVmaze").put("results", JSONArray())
                            .put("warnings", JSONArray().put("TVmaze está pausado en el Centro de proveedores."))
                            .toString()
                    } else runCatching {
                        TvmazeSeriesProvider.search(query, minOf(requested.coerceAtLeast(1), SourceProviderSettings.limit("tvmaze")))
                    }.getOrElse { error ->
                        JSONObject().put("provider", "TVmaze").put("results", JSONArray())
                            .put("warnings", JSONArray().put(error.message ?: "No se pudieron buscar series."))
                            .toString()
                    }
                    val parsedCount = runCatching { JSONObject(response).optJSONArray("results")?.length() ?: 0 }.getOrDefault(0)
                    val warningCount = runCatching { JSONObject(response).optJSONArray("warnings")?.length() ?: 0 }.getOrDefault(0)
                    if (!SourceProviderSettings.isEnabled("tvmaze")) {
                        SourceProviderDiagnostics.recordSkipped("tvmaze", android.os.SystemClock.elapsedRealtime() - diagnosticStarted, "Proveedor desactivado por el usuario.")
                    } else if (warningCount > 0) {
                        SourceProviderDiagnostics.recordFailure("tvmaze", android.os.SystemClock.elapsedRealtime() - diagnosticStarted, "TVmaze devolvió advertencias durante la búsqueda.")
                    } else {
                        SourceProviderDiagnostics.recordSuccess("tvmaze", android.os.SystemClock.elapsedRealtime() - diagnosticStarted, parsedCount)
                    }
                    call.respondText(response, ContentType.Application.Json)
                }
                get("/api/series/details") {
                    val id = call.request.queryParameters["id"]?.toIntOrNull() ?: -1
                    val diagnosticStarted = android.os.SystemClock.elapsedRealtime()
                    val response = if (!SourceProviderSettings.isEnabled("tvmaze")) {
                        JSONObject().put("provider", "TVmaze").put("show", JSONObject.NULL)
                            .put("seasons", JSONArray()).put("episodes", JSONArray())
                            .put("cast", JSONArray()).put("crew", JSONArray())
                            .put("warnings", JSONArray().put("TVmaze está pausado en el Centro de proveedores."))
                            .toString()
                    } else runCatching {
                        TvmazeSeriesProvider.details(id)
                    }.getOrElse { error ->
                        JSONObject().put("provider", "TVmaze").put("show", JSONObject.NULL)
                            .put("seasons", JSONArray()).put("episodes", JSONArray())
                            .put("cast", JSONArray()).put("crew", JSONArray())
                            .put("warnings", JSONArray().put(error.message ?: "No se pudieron cargar temporadas y episodios."))
                            .toString()
                    }
                    val episodeCount = runCatching { JSONObject(response).optJSONArray("episodes")?.length() ?: 0 }.getOrDefault(0)
                    val warningCount = runCatching { JSONObject(response).optJSONArray("warnings")?.length() ?: 0 }.getOrDefault(0)
                    if (!SourceProviderSettings.isEnabled("tvmaze")) {
                        SourceProviderDiagnostics.recordSkipped("tvmaze", android.os.SystemClock.elapsedRealtime() - diagnosticStarted, "Proveedor desactivado por el usuario.")
                    } else if (warningCount > 0) {
                        SourceProviderDiagnostics.recordFailure("tvmaze", android.os.SystemClock.elapsedRealtime() - diagnosticStarted, "TVmaze devolvió advertencias al cargar detalles.")
                    } else {
                        SourceProviderDiagnostics.recordSuccess("tvmaze", android.os.SystemClock.elapsedRealtime() - diagnosticStarted, episodeCount)
                    }
                    call.respondText(response, ContentType.Application.Json)
                }
            }
        }.start(wait = false)
    }

    @Synchronized
    fun stop() {
        engine?.stop(500, 1_000)
        engine = null
    }

    @Synchronized
    fun isRunning(): Boolean = engine != null
}
