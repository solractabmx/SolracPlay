package com.solractabmx.solracplay

import io.ktor.server.application.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.response.*
import io.ktor.server.request.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class CatalogItem(
    val id: String,
    val title: String,
    val type: String,
    val year: Int,
    val description: String,
    val posterUrl: String? = null,
    val playbackUrl: String? = null,
    val licenseName: String,
    val rightsVerified: Boolean = false
)

@Serializable
data class HealthResponse(val status: String, val service: String, val version: String)

private val catalog = listOf(
    CatalogItem("big-buck-bunny", "Big Buck Bunny", "movie", 2008,
        "Cortometraje de animación de Blender Foundation.", licenseName = "Pendiente de verificación"),
    CatalogItem("sintel", "Sintel", "movie", 2010,
        "Cortometraje de animación de Blender Foundation.", licenseName = "Pendiente de verificación")
)

fun Application.module() {
    install(ContentNegotiation) { json(Json { prettyPrint = true; ignoreUnknownKeys = true }) }
    install(CORS) {
        anyHost()
        allowHeader("Content-Type")
        allowMethod(io.ktor.http.HttpMethod.Get)
        allowMethod(io.ktor.http.HttpMethod.Options)
    }
    routing {
        get("/") { call.respond(mapOf("name" to "SolracPlay API", "status" to "ok")) }
        get("/api/health") { call.respond(HealthResponse("ok", "SolracPlay API", "0.1.0")) }
        get("/api/catalog") {
            val type = call.request.queryParameters["type"]
            val query = call.request.queryParameters["q"]
            call.respond(catalog.filter { item ->
                (type.isNullOrBlank() || item.type.equals(type, true)) &&
                (query.isNullOrBlank() || item.title.contains(query, true))
            })
        }
        get("/api/catalog/{id}") {
            val id = call.parameters["id"]
            val item = catalog.firstOrNull { it.id == id }
            if (item == null) call.respond(io.ktor.http.HttpStatusCode.NotFound)
            else call.respond(item)
        }
    }
}
