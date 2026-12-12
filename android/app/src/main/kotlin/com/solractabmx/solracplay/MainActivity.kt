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
    val playbackUrl: String? = null,
    val license: String = "Pendiente de verificar",
    val rightsVerified: Boolean = false
)

private val demoItems = listOf(
    MediaItem("sample-1", "Big Buck Bunny", "Animación", "2008",
        "Cortometraje de animación utilizado como muestra multimedia.",
        null, "Verificar licencia antes de distribución"),
    MediaItem("sample-2", "Sintel", "Animación", "2010",
        "Cortometraje de Blender Foundation.",
        null, "Verificar licencia antes de distribución")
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
        Text("Tu entretenimiento, en un solo lugar", color = Color.LightGray, fontSize = 12.sp)
    }
}

@Composable
private fun CatalogScreen(
    heading: String,
    items: List<MediaItem>,
    onSelect: (MediaItem) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = items.filter { it.title.contains(query, ignoreCase = true) }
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
                placeholder = { Text("Buscar películas y contenido") },
                singleLine = true
            )
            Spacer(Modifier.height(14.dp))
            Text("Contenido de muestra", color = Color.LightGray)
        }
        if (filtered.isEmpty()) {
            item { Text("No hay elementos en esta sección todavía.", color = Color.LightGray) }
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
                    Text("${item.year} · ${item.license}", color = Color.LightGray, fontSize = 11.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(item.description, color = Color(0xFFD0D5E2))
                }
            }
        }
    }
}

@Composable
private fun DetailScreen(item: MediaItem, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("← Volver", modifier = Modifier.clickable { onBack() }, color = Accent)
        Spacer(Modifier.height(20.dp))
        Text(item.title, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Text("${item.category} · ${item.year}", color = Color.LightGray)
        Text(item.description)
        Text("Estado de derechos: ${item.license}", color = Color(0xFFFFD180))
        if (item.rightsVerified && !item.playbackUrl.isNullOrBlank()) {
            Media3Player(
                sourceUrl = item.playbackUrl,
                title = item.title,
                modifier = Modifier.fillMaxWidth().height(240.dp)
            )
        } else {
            Text("La reproducción se habilitará cuando exista una fuente HTTPS y sus derechos estén verificados.")
        }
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
