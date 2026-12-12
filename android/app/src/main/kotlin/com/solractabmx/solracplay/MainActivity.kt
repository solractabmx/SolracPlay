package com.solractabmx.solracplay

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.solractabmx.solracplay.playback.Media3Player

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
    val originalTitle: String = title,
    val genres: List<String> = emptyList(),
    val country: String = "No disponible",
    val duration: String = "No disponible",
    val director: String = "No disponible",
    val cast: List<String> = emptyList(),
    val studio: String = "No disponible",
    val audioLanguages: List<String> = emptyList(),
    val subtitleLanguages: List<String> = emptyList(),
    val playbackUrl: String? = null,
    val license: String = "Pendiente de verificar",
    val rightsVerified: Boolean = false,
    val providerName: String = "Fuente pendiente de verificar",
    val providerPageUrl: String? = null
)

private val demoItems = listOf(
    MediaItem(
        id = "big-buck-bunny",
        title = "Big Buck Bunny",
        category = "Película",
        year = "2008",
        description = "Cortometraje de animación de Blender Foundation.",
        synopsis = "Un conejo gigante y tranquilo vive en un bosque. Cuando tres roedores comienzan a molestar a las pequeñas criaturas del lugar, Bunny decide intervenir y darles una lección.",
        genres = listOf("Animación", "Comedia", "Cortometraje"),
        country = "Países Bajos",
        duration = "10 minutos",
        director = "Sacha Goedegebure",
        studio = "Blender Foundation",
        audioLanguages = listOf("Inglés"),
        license = "Pendiente de verificación"
    ),
    MediaItem(
        id = "sintel",
        title = "Sintel",
        category = "Película",
        year = "2010",
        description = "Una joven emprende un viaje para encontrar al pequeño dragón que considera su amigo.",
        synopsis = "Sintel sigue a una joven solitaria que encuentra y cuida a un pequeño dragón. Cuando lo pierde, inicia una búsqueda peligrosa que la lleva a descubrir verdades inesperadas.",
        genres = listOf("Animación", "Fantasía", "Aventura"),
        country = "Países Bajos",
        duration = "15 minutos",
        director = "Colin Levy",
        studio = "Blender Foundation",
        audioLanguages = listOf("Inglés"),
        license = "Pendiente de verificación"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SolracPlayApp() }
    }
}

@Composable
fun SolracPlayApp() {
    var selectedTab by remember { mutableStateOf("Inicio") }
    var selectedItem by remember { mutableStateOf<MediaItem?>(null) }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Ink, surface = Panel, primary = Accent,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Surface(Modifier.fillMaxSize(), color = Ink) {
            if (selectedItem != null) {
                DetailScreen(selectedItem!!, onBack = { selectedItem = null })
            } else {
                Column {
                    Header()
                    Box(Modifier.weight(1f)) {
                        when (selectedTab) {
                            "TV" -> TvScreen()
                            "Series" -> CatalogScreen("Series", emptyList()) { selectedItem = it }
                            else -> CatalogScreen(
                                if (selectedTab == "Películas") "Películas" else "Descubre",
                                demoItems
                            ) { selectedItem = it }
                        }
                    }
                    NavigationBar(containerColor = Panel) {
                        listOf("Inicio", "Películas", "Series", "TV").forEach { tab ->
                            NavigationBarItem(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                icon = { Text(when(tab) {
                                    "Inicio" -> "⌂"; "Películas" -> "▶"
                                    "Series" -> "▤"; else -> "▣"
                                }) },
                                label = { Text(tab) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header() {
    Column(
        Modifier.fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(Color(0xFF251747), Ink)))
            .padding(horizontal = 20.dp, vertical = 22.dp)
    ) {
        Text("SOLRACPLAY", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
        Text("Entretenimiento gratuito para ver en línea", color = Color.LightGray, fontSize = 12.sp)
    }
}

@Composable
private fun CatalogScreen(
    heading: String,
    items: List<MediaItem>,
    onSelect: (MediaItem) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = items.filter {
        it.title.contains(query, ignoreCase = true) ||
            it.synopsis.contains(query, ignoreCase = true) ||
            it.genres.any { genre -> genre.contains(query, ignoreCase = true) }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 18.dp)
    ) {
        item {
            Text(heading, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Buscar título, sinopsis o género") },
                singleLine = true
            )
            Spacer(Modifier.height(14.dp))
            Text("Selecciona un título para consultar su ficha", color = Color.LightGray)
        }
        if (filtered.isEmpty()) {
            item { Text("No hay resultados en esta sección todavía.", color = Color.LightGray) }
        }
        items(filtered) { item ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onSelect(item) },
                colors = CardDefaults.cardColors(containerColor = Panel),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(item.category.uppercase(), color = Accent, fontSize = 11.sp)
                    Text(item.title, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("${item.year} · ${item.genres.joinToString(" · ")}", color = Color.LightGray, fontSize = 11.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(item.description, color = Color(0xFFD0D5E2))
                    Spacer(Modifier.height(8.dp))
                    Text("Ver sinopsis y metadatos →", color = Accent, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun DetailScreen(item: MediaItem, onBack: () -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 20.dp)
    ) {
        item {
            Text("← Volver al catálogo", modifier = Modifier.clickable { onBack() }, color = Accent)
            Spacer(Modifier.height(14.dp))
            Text(item.title, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Text(item.genres.joinToString(" · "), color = Accent)
            Text("${item.year} · ${item.duration} · ${item.country}", color = Color.LightGray)
        }
        item {
            Text("SINOPSIS", color = Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text(item.synopsis, color = Color(0xFFE0E4EF), lineHeight = 22.sp)
        }
        item {
            Text("DETALLES", color = Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            MetadataRow("Título original", item.originalTitle)
            MetadataRow("Dirección", item.director)
            MetadataRow("Reparto", item.cast.joinToString().ifBlank { "No disponible" })
            MetadataRow("Productora", item.studio)
            MetadataRow("Audio", item.audioLanguages.joinToString().ifBlank { "No disponible" })
            MetadataRow("Subtítulos", item.subtitleLanguages.joinToString().ifBlank { "No especificados" })
            MetadataRow("Fuente", item.providerName)
            MetadataRow("Licencia", item.license)
        }
        item {
            Text("REPRODUCCIÓN", color = Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            if (item.rightsVerified && !item.playbackUrl.isNullOrBlank()) {
                Media3Player(
                    sourceUrl = item.playbackUrl,
                    title = item.title,
                    modifier = Modifier.fillMaxWidth().height(240.dp)
                )
            } else {
                Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                    Text(
                        "Todavía no hay una fuente autorizada y verificada para reproducir este contenido. La ficha informativa sí está disponible.",
                        modifier = Modifier.padding(16.dp),
                        color = Color.LightGray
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
        Text("Todavía no hay canales verificados.", color = Color.LightGray)
    }
}
