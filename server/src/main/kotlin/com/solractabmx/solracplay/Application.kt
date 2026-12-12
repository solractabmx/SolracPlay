package com.solractabmx.solracplay

import com.solractabmx.solracplay.sources.SourceRegistry
import com.solractabmx.solracplay.sources.SourceDiscoveryService
import io.ktor.server.application.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.response.*
import io.ktor.server.request.*
import io.ktor.server.routing.*
import io.ktor.http.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class PlaybackSource(
    val id: String,
    val providerName: String,
    val providerPageUrl: String? = null,
    val playbackUrl: String? = null,
    val format: String? = null,
    val language: String? = null,
    val rightsStatus: String = "REVIEW_REQUIRED",
    val playable: Boolean = false
)

@Serializable
data class CatalogItem(
    val id: String,
    val title: String,
    val type: String,
    val year: Int,
    val description: String,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val genres: List<String> = emptyList(),
    val countries: List<String> = emptyList(),
    val languages: List<String> = emptyList(),
    val durationMinutes: Int? = null,
    val seasonCount: Int? = null,
    val licenseName: String,
    val rightsVerified: Boolean = false,
    val playbackAvailable: Boolean = false,
    val synopsis: String = description,
    val tagline: String? = null,
    val originalTitle: String? = null,
    val ageRating: String? = null,
    val releaseDate: String? = null,
    val directors: List<String> = emptyList(),
    val cast: List<String> = emptyList(),
    val productionCompanies: List<String> = emptyList(),
    val audioLanguages: List<String> = languages,
    val subtitleLanguages: List<String> = emptyList(),
    val sourcePageUrl: String? = null,
    val sources: List<PlaybackSource> = emptyList()
)

@Serializable
data class LiveChannel(
    val id: String,
    val name: String,
    val category: String,
    val country: String,
    val language: String,
    val logoUrl: String? = null,
    val streamUrl: String? = null,
    val epgChannelId: String? = null,
    val rightsVerified: Boolean = false
)

@Serializable
data class CategoryDto(val id: String, val name: String, val mediaType: String)

@Serializable
data class HealthResponse(val status: String, val service: String, val version: String)

private val catalog = listOf(
    CatalogItem(
        id = "big-buck-bunny", title = "Big Buck Bunny", type = "movie", year = 2008,
        description = "Un conejo gigante y tranquilo se cruza con tres roedores que disfrutan molestando a los demás.",
        synopsis = "Big Buck Bunny es un cortometraje animado que sigue a un conejo gigante de carácter apacible. Cuando tres roedores comienzan a acosar a pequeñas criaturas del bosque, Bunny decide intervenir y darles una lección.",
        tagline = "Una pequeña historia con un gran conejo.",
        originalTitle = "Big Buck Bunny",
        genres = listOf("Animación", "Comedia", "Cortometraje"),
        countries = listOf("Países Bajos"),
        languages = listOf("Inglés"),
        audioLanguages = listOf("Inglés"),
        durationMinutes = 10,
        directors = listOf("Sacha Goedegebure"),
        productionCompanies = listOf("Blender Foundation"),
        licenseName = "Pendiente de verificación",
        rightsVerified = false,
        playbackAvailable = false
    ),
    CatalogItem(
        id = "sintel", title = "Sintel", type = "movie", year = 2010,
        description = "Una joven emprende un viaje para encontrar al pequeño dragón que considera su amigo.",
        synopsis = "Sintel cuenta la historia de una joven solitaria que encuentra y cuida a un pequeño dragón. Cuando lo pierde, inicia una búsqueda peligrosa que la lleva a enfrentarse con su pasado.",
        tagline = "Una aventura de amistad y búsqueda.",
        originalTitle = "Sintel",
        genres = listOf("Animación", "Fantasía", "Aventura"),
        countries = listOf("Países Bajos"),
        languages = listOf("Inglés"),
        audioLanguages = listOf("Inglés"),
        durationMinutes = 15,
        directors = listOf("Colin Levy"),
        productionCompanies = listOf("Blender Foundation"),
        licenseName = "Pendiente de verificación",
        rightsVerified = false,
        playbackAvailable = false
    )
)

private val categories = listOf(
    CategoryDto("action", "Acción", "movie"),
    CategoryDto("animation", "Animación", "movie"),
    CategoryDto("comedy", "Comedia", "movie"),
    CategoryDto("documentary", "Documental", "movie"),
    CategoryDto("drama", "Drama", "series"),
    CategoryDto("science-fiction", "Ciencia ficción", "movie")
)

private val liveChannels = emptyList<LiveChannel>()

fun Application.module() {
    install(ContentNegotiation) {
        json(Json { prettyPrint = true; ignoreUnknownKeys = true })
    }
    install(CORS) {
        anyHost()
        allowHeader("Content-Type")
        allowMethod(HttpMethod.Get)
        allowMethod(HttpMethod.Options)
    }
    routing {
        get("/") { call.respond(mapOf("name" to "SolracPlay API", "status" to "ok")) }
        get("/api/health") {
            call.respond(HealthResponse("ok", "SolracPlay API", "0.3.0"))
        }
        get("/api/catalog") {
            val type = call.request.queryParameters["type"]
            val query = call.request.queryParameters["q"]
            val genre = call.request.queryParameters["genre"]
            val language = call.request.queryParameters["language"]
            val country = call.request.queryParameters["country"]
            val result = catalog.filter { item ->
                (type.isNullOrBlank() || item.type.equals(type, true)) &&
                (query.isNullOrBlank() || item.title.contains(query, true) ||
                    item.originalTitle?.contains(query, true) == true ||
                    item.synopsis.contains(query, true) ||
                    item.description.contains(query, true)) &&
                (genre.isNullOrBlank() || item.genres.any { it.equals(genre, true) }) &&
                (language.isNullOrBlank() || item.languages.any { it.equals(language, true) }) &&
                (country.isNullOrBlank() || item.countries.any { it.equals(country, true) })
            }
            call.respond(result)
        }
        get("/api/catalog/{id}") {
            val id = call.parameters["id"]
            val item = catalog.firstOrNull { it.id == id }
            if (item == null) call.respond(HttpStatusCode.NotFound)
            else call.respond(item)
        }
        get("/api/categories") { call.respond(categories) }
        get("/api/sources") { call.respond(SourceRegistry.sources) }
        get("/api/discovery/search") {
            val query = call.request.queryParameters["q"].orEmpty()
            val provider = call.request.queryParameters["provider"]
            val limit = call.request.queryParameters["limit"]?.toIntOrNull()?.coerceIn(1, 50) ?: 15
            call.respond(SourceDiscoveryService.search(query, provider, limit))
        }
        get("/api/live") {
            call.respond(liveChannels.filter { it.rightsVerified && !it.streamUrl.isNullOrBlank() })
        }
    }
}
