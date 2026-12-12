package com.solractabmx.solracplay.server

import io.ktor.http.ContentType
import io.ktor.server.application.call
import io.ktor.server.cio.CIO
import io.ktor.server.engine.ApplicationEngine
import io.ktor.server.engine.embeddedServer
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.server.request.queryParameters
import org.json.JSONArray
import org.json.JSONObject

/** Private loopback-only API; it is not exposed to the local network. */
object LocalServerManager {
    const val BASE_URL = "http://localhost:8787"
    private var engine: ApplicationEngine? = null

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
                        """{"status":"ok","service":"SolracPlay Local API","version":"0.13.0"}""",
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
                get("/api/discovery/search") {
                    val query = call.request.queryParameters["q"].orEmpty()
                    val limit = call.request.queryParameters["limit"]?.toIntOrNull() ?: 20
                    call.respondText(
                        LocalDiscoveryService.search(query, limit),
                        ContentType.Application.Json
                    )
                }
                get("/api/metadata/search") {
                    val query = call.request.queryParameters["q"].orEmpty()
                    val limit = call.request.queryParameters["limit"]?.toIntOrNull() ?: 5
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
                    val query = call.request.queryParameters["q"].orEmpty()
                    val requested = call.request.queryParameters["limit"]?.toIntOrNull() ?: 5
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
                    call.respondText(response, ContentType.Application.Json)
                }
                get("/api/series/details") {
                    val id = call.request.queryParameters["id"]?.toIntOrNull() ?: -1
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
