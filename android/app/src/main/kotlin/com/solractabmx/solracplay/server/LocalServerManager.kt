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

/** Private loopback-only API; it is not exposed to the local network. */
object LocalServerManager {
    const val BASE_URL = "http://127.0.0.1:8787"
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
                        """{"status":"ok","service":"SolracPlay Local API","version":"0.2.0"}""",
                        ContentType.Application.Json
                    )
                }
                get("/api/discovery/search") {
                    val query = call.request.queryParameters["q"].orEmpty()
                    val limit = call.request.queryParameters["limit"]?.toIntOrNull() ?: 20
                    call.respondText(LocalDiscoveryService.search(query, limit), ContentType.Application.Json)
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
