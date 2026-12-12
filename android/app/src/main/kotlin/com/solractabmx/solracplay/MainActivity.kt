package com.solractabmx.solracplay

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.solractabmx.solracplay.discovery.DiscoveredMedia
import com.solractabmx.solracplay.discovery.DiscoveryRepository
import com.solractabmx.solracplay.discovery.DiscoveryResult
import com.solractabmx.solracplay.playback.Media3Player
import kotlinx.coroutines.launch

private val Ink = Color(0xFF090D18)
private val Panel = Color(0xFF171F31)
private val Accent = Color(0xFF8B5CF6)

data class MediaItem(
    val id: String,
    val title: String,
    val category: String,
    val year: String,
    val description: String,
    val synopsis: String,
    val country: String = "No disponible",
    val providerName: String = "Fuente pendiente",
    val providerPageUrl: String? = null,
    val license: String = "Pendiente de verificar",
    val licenseUrl: String? = null,
    val attribution: String? = null,
    val rightsStatus: String = "REVIEW_REQUIRED",
    val playbackUrl: String? = null,
    val rightsVerified: Boolean = false
)

private val demoItems = listOf(
    MediaItem("big-buck-bunny", "Big Buck Bunny", "Película", "2008",
        "Cortometraje de animación de Blender Foundation.",
        "Un conejo gigante y tranquilo vive en un bosque y decide defender a las pequeñas criaturas del lugar.",
        "Países Bajos", "Catálogo de demostración"),
    MediaItem("sintel", "Sintel", "Película", "2010",
        "Una joven emprende un viaje para encontrar a un pequeño dragón.",
        "Sintel sigue a una joven solitaria que encuentra y cuida a un pequeño dragón. Cuando lo pierde, inicia una búsqueda peligrosa.",
        "Países Bajos", "Catálogo de demostración")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SolracPlayApp() }
    }
}

@Composable
fun SolracPlayApp() {
    var tab by remember { mutableStateOf("Inicio") }
    var selected by remember { mutableStateOf<MediaItem?>(null) }
    MaterialTheme(colorScheme = darkColorScheme(
        background = Ink, surface = Panel, primary = Accent,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Surface(Modifier.fillMaxSize(), color = Ink) {
            if (selected != null) {
                DetailScreen(selected!!, onBack = { selected = null })
            } else {
                Column {
                    Column(
                        Modifier.fillMaxWidth()
                            .background(Brush.horizontalGradient(listOf(Color(0xFF251747), Ink)))
                            .padding(horizontal = 20.dp, vertical = 20.dp)
                    ) {
                        Text("SOLRACPLAY", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
                        Text("Entretenimiento gratuito · fuentes abiertas", color = Color.LightGray, fontSize = 12.sp)
                    }
                    Box(Modifier.weight(1f)) {
                        when (tab) {
                            "TV" -> TvScreen()
                            "Series" -> DiscoveryCatalogScreen("Series", "series") { selected = it }
                            "Películas" -> DiscoveryCatalogScreen("Películas", "movie") { selected = it }
                            else -> DiscoveryCatalogScreen("Descubre", null) { selected = it }
                        }
                    }
                    NavigationBar(containerColor = Panel) {
                        listOf("Inicio", "Películas", "Series", "TV").forEach { label ->
                            NavigationBarItem(
                                selected = tab == label,
                                onClick = { tab = label },
                                icon = { Text(when (label) {
                                    "Inicio" -> "⌂"; "Películas" -> "▶"; "Series" -> "▤"; else -> "▣"
                                }) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscoveryCatalogScreen(
    heading: String,
    categoryFilter: String?,
    onSelect: (MediaItem) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("solracplay_settings", 0) }
    var serverUrl by remember { mutableStateOf(prefs.getString("api_base_url", "") ?: "") }
    var query by remember { mutableStateOf("") }
    var response by remember { mutableStateOf<DiscoveryResult?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val found = response?.results.orEmpty().filter { media ->
        categoryFilter == null ||
            (categoryFilter == "movie" && media.mediaType.lowercase() in listOf("movie", "movies", "film", "video")) ||
            (categoryFilter == "series" && media.mediaType.lowercase() in listOf("series", "tv", "show"))
    }.map { it.toMediaItem() }
    val displayed = if (response == null && heading != "Series") demoItems else found

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 18.dp)
    ) {
        item {
            Text(heading, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Text("Servidor API (URL HTTPS)", color = Color.LightGray, fontSize = 12.sp)
            OutlinedTextField(
                value = serverUrl, onValueChange = { serverUrl = it },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("https://tu-servidor.com") }
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("Buscar película, serie o contenido") }
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    prefs.edit().putString("api_base_url", serverUrl.trim().trimEnd('/')).apply()
                    loading = true
                    response = null
                    error = null
                    scope.launch {
                        try {
                            response = DiscoveryRepository.search(serverUrl, query)
                        } catch (e: Exception) {
                            error = e.message ?: "No se pudo consultar el servidor."
                        } finally {
                            loading = false
                        }
                    }
                },
                enabled = !loading && query.trim().length >= 2 && serverUrl.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (loading) "Buscando..." else "Buscar en fuentes abiertas") }
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            response?.let {
                Text(it.results.size.toString() + " resultados · " +
                    it.providersSearched.size + " fuentes consultadas",
                    color = Color.LightGray, fontSize = 12.sp)
                it.warnings.forEach { warning ->
                    Text("Aviso: " + warning, color = Color(0xFFFFC66D), fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                if (response == null)
                    "Configura la URL HTTPS de tu servidor para buscar en Internet Archive, Wikimedia Commons y el directorio IPTV."
                else "Selecciona un resultado para consultar su ficha, procedencia y licencia.",
                color = Color.LightGray, fontSize = 12.sp
            )
        }
        if (displayed.isEmpty()) {
            item { Text("No se encontraron resultados en esta categoría.", color = Color.LightGray) }
        }
        items(displayed, key = { it.id }) { media ->
            Card(
                Modifier.fillMaxWidth().clickable { onSelect(media) },
                colors = CardDefaults.cardColors(containerColor = Panel),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(media.category.uppercase(), color = Accent, fontSize = 11.sp)
                    Text(media.title, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(media.year + " · " + media.country + " · " + media.providerName,
                        color = Color.LightGray, fontSize = 11.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(media.description, color = Color(0xFFD0D5E2))
                    Spacer(Modifier.height(8.dp))
                    Text("Consultar ficha y derechos →", color = Accent, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private fun DiscoveredMedia.toMediaItem(): MediaItem {
    val type = mediaType.lowercase()
    val category = if (type in listOf("series", "tv", "show")) "Serie" else "Película / Video"
    return MediaItem(
        id = id, title = title, category = category,
        year = year.ifBlank { "Año no disponible" },
        description = synopsis.ifBlank { "Resultado encontrado en " + providerName + "." },
        synopsis = synopsis.ifBlank { "La fuente no proporcionó una sinopsis." },
        country = country.ifBlank { "No disponible" },
        providerName = providerName, providerPageUrl = sourcePageUrl,
        license = licenseName, licenseUrl = licenseUrl,
        attribution = attribution, rightsStatus = rightsStatus,
        rightsVerified = false, playbackUrl = null
    )
}

@Composable
private fun DetailScreen(media: MediaItem, onBack: () -> Unit) {
    val context = LocalContext.current
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 20.dp)
    ) {
        item {
            Text("← Volver al catálogo", Modifier.clickable { onBack() }, color = Accent)
            Spacer(Modifier.height(14.dp))
            Text(media.title, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Text(media.year + " · " + media.country, color = Color.LightGray)
        }
        item {
            Text("SINOPSIS", color = Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text(media.synopsis, color = Color(0xFFE0E4EF))
        }
        item {
            Text("DETALLES Y PROCEDENCIA", color = Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            MetadataRow("Fuente", media.providerName)
            MetadataRow("Licencia declarada", media.license)
            MetadataRow("Estado de derechos", media.rightsStatus)
            media.attribution?.let { MetadataRow("Atribución", it) }
            media.licenseUrl?.let { url ->
                Text("Consultar licencia ↗", color = Accent, modifier = Modifier.clickable {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                })
            }
            media.providerPageUrl?.let { url ->
                Text("Abrir página original ↗", color = Accent, modifier = Modifier.clickable {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                })
            }
        }
        item {
            Text("REPRODUCCIÓN", color = Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            if (media.rightsVerified && !media.playbackUrl.isNullOrBlank()) {
                Media3Player(media.playbackUrl, media.title, Modifier.fillMaxWidth().height(240.dp))
            } else {
                Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                    Text(
                        "Reproducción deshabilitada: esta fuente requiere revisión individual de derechos y autorización.",
                        Modifier.padding(16.dp), color = Color.LightGray
                    )
                }
            }
        }
    }
}

@Composable
private fun MetadataRow(label: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Text(label, color = Color.LightGray, fontSize = 11.sp)
        Text(value, color = Color.White, fontSize = 14.sp)
    }
}

@Composable
private fun TvScreen() {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Televisión en vivo", fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text("Aquí aparecerán canales gratuitos autorizados y su guía de programación.")
        Text("Los enlaces IPTV encontrados también requieren revisión de derechos antes de reproducirse.",
            color = Color.LightGray)
    }
}
