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
import coil.compose.AsyncImage
import androidx.compose.runtime.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.solractabmx.solracplay.data.LocalLibraryDatabase
import com.solractabmx.solracplay.catalog.CatalogDatabase
import com.solractabmx.solracplay.catalog.CatalogCredit
import com.solractabmx.solracplay.catalog.CatalogMetadataProvenance
import com.solractabmx.solracplay.catalog.CatalogSeason
import com.solractabmx.solracplay.catalog.CatalogEpisode
import com.solractabmx.solracplay.catalog.CatalogFilter
import com.solractabmx.solracplay.catalog.CatalogItem
import com.solractabmx.solracplay.catalog.CatalogRepository
import com.solractabmx.solracplay.catalog.EpisodePlaybackProgress
import com.solractabmx.solracplay.catalog.MediaKind
import com.solractabmx.solracplay.settings.AppPreferences
import com.solractabmx.solracplay.settings.PreferencesStore
import com.solractabmx.solracplay.recommendations.RecommendationProfile
import com.solractabmx.solracplay.discovery.DiscoveredMedia
import com.solractabmx.solracplay.discovery.DiscoveryRepository
import com.solractabmx.solracplay.discovery.DiscoveryResult
import com.solractabmx.solracplay.playback.Media3Player
import com.solractabmx.solracplay.server.LocalServerManager
import com.solractabmx.solracplay.server.SourceProviderSettings
import com.solractabmx.solracplay.server.SourceProviderDiagnostics
import com.solractabmx.solracplay.sources.ProviderManagerScreen
import com.solractabmx.solracplay.metadata.MetadataCandidate
import com.solractabmx.solracplay.metadata.MetadataRepository
import com.solractabmx.solracplay.series.SeriesRepository
import com.solractabmx.solracplay.series.TvmazeShowCandidate
import com.solractabmx.solracplay.sources.SourceManagerScreen
import com.solractabmx.solracplay.sources.SourceHealthScheduler
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    val rightsVerified: Boolean = false,
    val posterUrl: String? = null,
    val genres: List<String> = emptyList()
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
        SourceProviderSettings.initialize(this)
        SourceProviderDiagnostics.initialize(this)
        LocalServerManager.start()
        SourceHealthScheduler.schedule(this)
        setContent { SolracPlayApp() }
    }
}

@Composable
fun SolracPlayApp() {
    val context = LocalContext.current
    var tab by remember { mutableStateOf("Inicio") }
    var selected by remember { mutableStateOf<MediaItem?>(null) }
    var preferences by remember { mutableStateOf(PreferencesStore.load(context)) }
    val dark = when (preferences.theme) {
        "Claro" -> false
        "Sistema" -> isSystemInDarkTheme()
        else -> true
    }
    val colors = if (dark) darkColorScheme(
        background = Ink, surface = Panel, primary = Accent,
        onBackground = Color.White, onSurface = Color.White
    ) else lightColorScheme(
        background = Color(0xFFF5F6FA), surface = Color.White, primary = Color(0xFF6842C2),
        onBackground = Color(0xFF171522), onSurface = Color(0xFF171522)
    )
    MaterialTheme(colorScheme = colors) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            if (selected != null) {
                DetailScreen(selected!!, preferences = preferences, onBack = { selected = null })
            } else {
                Column {
                    Column(
                        Modifier.fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 20.dp, vertical = 20.dp)
                    ) {
                        Text("SOLRACPLAY", color = MaterialTheme.colorScheme.onSurface, fontSize = 24.sp, fontWeight = FontWeight.Black)
                        Text("Entretenimiento gratuito · fuentes abiertas", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f), fontSize = 12.sp)
                    }
                    Box(Modifier.weight(1f)) {
                        when (tab) {
                            "TV" -> TvScreen()
                            "Series" -> DiscoveryCatalogScreen("Series", "series", preferences.recommendationsEnabled) { media ->
                                LocalLibraryDatabase.get(context).recordHistory(media.id, media.title, media.category, media.year, media.providerPageUrl)
                                selected = media
                            }
                            "Películas" -> DiscoveryCatalogScreen("Películas", "movie", preferences.recommendationsEnabled) { media ->
                                LocalLibraryDatabase.get(context).recordHistory(media.id, media.title, media.category, media.year, media.providerPageUrl)
                                selected = media
                            }
                            "Más" -> MoreScreen(
                                preferences = preferences,
                                onPreferencesChange = { updated ->
                                    preferences = updated
                                    PreferencesStore.save(context, updated)
                                },
                                onOpenMedia = { selected = it }
                            )
                            else -> DiscoveryCatalogScreen("Descubre", null, preferences.recommendationsEnabled) { media ->
                                LocalLibraryDatabase.get(context).recordHistory(media.id, media.title, media.category, media.year, media.providerPageUrl)
                                selected = media
                            }
                        }
                    }
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        listOf("Inicio", "Películas", "Series", "TV", "Más").forEach { label ->
                            NavigationBarItem(
                                selected = tab == label,
                                onClick = { tab = label },
                                icon = { Text(when (label) {
                                    "Inicio" -> "⌂"; "Películas" -> "▶"; "Series" -> "▤"; "TV" -> "▣"; else -> "⚙"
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
private fun MoreScreen(
    preferences: AppPreferences,
    onPreferencesChange: (AppPreferences) -> Unit,
    onOpenMedia: (MediaItem) -> Unit
) {
    val context = LocalContext.current
    val db = remember { LocalLibraryDatabase.get(context) }
    var history by remember { mutableStateOf(db.getHistory(100)) }
    var favorites by remember { mutableStateOf(db.getFavorites()) }
    var showSourceManager by remember { mutableStateOf(false) }
    var showProviderManager by remember { mutableStateOf(false) }
    if (showProviderManager) {
        ProviderManagerScreen(onBack = { showProviderManager = false })
        return
    }
    if (showSourceManager) {
        SourceManagerScreen(onBack = { showSourceManager = false })
        return
    }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 18.dp)
    ) {
        item {
            Text("Más opciones", fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text("Personaliza SolracPlay. Tus preferencias se guardan en este dispositivo.",
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), fontSize = 12.sp)
        }
        item {
            SettingsSection("APARIENCIA") {
                PreferenceDropdown("Tema", preferences.theme, listOf("Oscuro", "Claro", "Sistema")) {
                    onPreferencesChange(preferences.copy(theme = it))
                }
                PreferenceDropdown("Idioma de la aplicación", preferences.language,
                    listOf("Automático", "Español", "English")) {
                    onPreferencesChange(preferences.copy(language = it))
                }
            }
        }
        item {
            SettingsSection("REPRODUCCIÓN") {
                PreferenceDropdown("Subtítulos", preferences.subtitleMode,
                    listOf("Automáticos", "Siempre activados", "Desactivados")) {
                    onPreferencesChange(preferences.copy(subtitleMode = it))
                }
                PreferenceDropdown("Idioma de audio", preferences.preferredAudio,
                    listOf("Idioma del dispositivo", "Español", "English", "Original")) {
                    onPreferencesChange(preferences.copy(preferredAudio = it))
                }
                PreferenceSwitch("Reproducir siguiente episodio", preferences.autoPlayNext) {
                    onPreferencesChange(preferences.copy(autoPlayNext = it))
                }
                PreferenceSwitch("Recordar posición de reproducción", preferences.rememberPosition) {
                    onPreferencesChange(preferences.copy(rememberPosition = it))
                }
            }
        }
        item {
            SettingsSection("FUENTES AUDIOVISUALES") {
                Text("Administra enlaces por película y episodio, revisa licencias y comprueba compatibilidad técnica.")
                Button(onClick = { showSourceManager = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Abrir administrador de fuentes")
                }
            }
        }
        item {
            SettingsSection("CATÁLOGOS Y PROVEEDORES") {
                Text("Activa o pausa conectores de búsqueda, ajusta sus límites y revisa sus atribuciones.")
                Button(onClick = { showProviderManager = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Administrar proveedores")
                }
            }
        }
        item {
            SettingsSection("PRIVACIDAD Y SEGURIDAD") {
                PreferenceSwitch("Recomendaciones personalizadas", preferences.recommendationsEnabled) {
                    onPreferencesChange(preferences.copy(recommendationsEnabled = it))
                }
                Text("Tus señales de favoritos, historial y términos de búsqueda se procesan y guardan solo en este dispositivo.",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), fontSize = 12.sp)
                TextButton(onClick = {
                    RecommendationProfile.clear(context)
                }) { Text("Borrar aprendizaje de búsquedas") }
                PreferenceSwitch("Abrir fuentes externas con validación", preferences.safeExternalLinks) {
                    onPreferencesChange(preferences.copy(safeExternalLinks = it))
                }
                Text("SolracPlay no ejecuta scripts de páginas externas dentro del reproductor. Las fuentes y los enlaces se revisarán antes de habilitar la reproducción.",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), fontSize = 12.sp)
            }
        }
        item {
            SettingsSection("CONTINUAR EXPLORANDO") {
                MetadataRow("Historial", history.size.toString() + " elementos")
                if (history.isEmpty()) Text("Todavía no has abierto ninguna ficha.")
                history.take(10).forEach { entry ->
                    TextButton(
                        onClick = {
                            onOpenMedia(MediaItem(
                                entry.mediaId, entry.title, entry.category, entry.year,
                                "Elemento guardado en tu historial.",
                                "Consulta nuevamente las fuentes para obtener la información disponible.",
                                providerPageUrl = entry.sourceUrl
                            ))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(entry.title + " · " + entry.year, modifier = Modifier.weight(1f))
                        Text("Abrir")
                    }
                }
                if (history.isNotEmpty()) {
                    TextButton(onClick = {
                        db.clearHistory()
                        history = emptyList()
                    }) { Text("Borrar historial") }
                }
            }
        }
        item {
            SettingsSection("MIS FAVORITOS") {
                MetadataRow("Guardados", favorites.size.toString())
                if (favorites.isEmpty()) Text("Guarda títulos desde sus fichas para verlos aquí.")
                favorites.forEach { entry ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        TextButton(
                            onClick = {
                                onOpenMedia(MediaItem(
                                    entry.mediaId, entry.title, entry.category, entry.year,
                                    "Elemento guardado en tus favoritos.",
                                    "Consulta nuevamente las fuentes para obtener la información disponible.",
                                    providerPageUrl = entry.sourceUrl
                                ))
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text(entry.title + " · " + entry.year) }
                        TextButton(onClick = {
                            db.removeFavorite(entry.mediaId)
                            favorites = db.getFavorites()
                        }) { Text("Quitar") }
                    }
                }
            }
        }
        item {
            SettingsSection("ALMACENAMIENTO LOCAL") {
                MetadataRow("Servidor interno", "Ktor · localhost:8787")
                MetadataRow("Base de datos", "SQLite local")
                MetadataRow("Cuenta de usuario", "No requerida")
            }
        }
        item {
            Text("SolracPlay · 0.14.0", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                fontSize = 11.sp, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp))
        }
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, color = Accent, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            content()
        }
    }
}

@Composable
private fun PreferenceDropdown(
    label: String,
    selected: String,
    options: List<String>,
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text(label, fontWeight = FontWeight.Medium, fontSize = 14.sp)
        Box {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                Text(selected, modifier = Modifier.weight(1f))
                Text("⌄")
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { option ->
                    DropdownMenuItem(text = { Text(option) }, onClick = {
                        expanded = false
                        onSelected(option)
                    })
                }
            }
        }
    }
}

@Composable
private fun PreferenceSwitch(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, modifier = Modifier.weight(1f).padding(end = 12.dp), fontSize = 14.sp)
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}

@Composable
private fun DiscoveryCatalogScreen(
    heading: String,
    categoryFilter: String?,
    recommendationsEnabled: Boolean = true,
    onSelect: (MediaItem) -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var yearFilter by remember { mutableStateOf("") }
    var countryFilter by remember { mutableStateOf("") }
    var genreFilter by remember { mutableStateOf("") }
    var response by remember { mutableStateOf<DiscoveryResult?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val catalog = remember { CatalogDatabase.get(context) }

    fun executeSearch(forceRefresh: Boolean) {
        loading = true
        response = null
        error = null
        scope.launch {
            try {
                if (recommendationsEnabled) RecommendationProfile.recordSearch(context, query)
                val searchResult = if (categoryFilter == "series") {
                    DiscoveryRepository.searchSeries(context, LocalServerManager.BASE_URL, query, forceRefresh)
                } else {
                    DiscoveryRepository.search(context, LocalServerManager.BASE_URL, query, forceRefresh)
                }
                CatalogRepository.cacheDiscovery(context, searchResult.results)
                response = searchResult
            } catch (e: Exception) {
                error = e.message ?: "No se pudo consultar el servidor."
            } finally {
                loading = false
            }
        }
    }

    val found = response?.results.orEmpty().filter { media ->
        val typeMatches = categoryFilter == null ||
            (categoryFilter == "movie" && media.mediaType.lowercase() in listOf("movie", "movies", "film", "video", "documentary")) ||
            (categoryFilter == "series" && media.mediaType.lowercase() in listOf("series", "tv", "show"))
        val yearMatches = yearFilter.isBlank() || media.year.startsWith(yearFilter.trim())
        val countryMatches = countryFilter.isBlank() || media.country.contains(countryFilter.trim(), ignoreCase = true)
        typeMatches && yearMatches && countryMatches
    }.map { it.toMediaItem() }

    val localKind = if (categoryFilter == "series") MediaKind.SERIES else null
    var localFound by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    LaunchedEffect(query, categoryFilter, yearFilter, countryFilter, genreFilter, response) {
        localFound = emptyList()
        localFound = withContext(kotlinx.coroutines.Dispatchers.IO) {
            catalog.search(
                CatalogFilter(
                    text = query,
                    kind = localKind,
                    year = yearFilter.toIntOrNull(),
                    country = countryFilter,
                    genre = genreFilter,
                    limit = 120
                )
            ).filter { item ->
                categoryFilter != "movie" || item.kind in setOf(MediaKind.MOVIE, MediaKind.DOCUMENTARY)
            }.map { it.toMediaItem() }
        }
    }

    var recommendationEntries by remember { mutableStateOf<List<com.solractabmx.solracplay.catalog.RecommendationEntry>>(emptyList()) }
    LaunchedEffect(response, query, recommendationsEnabled, heading) {
        recommendationEntries = emptyList()
        if (heading == "Descubre" && query.isBlank() && response == null) {
            recommendationEntries = withContext(kotlinx.coroutines.Dispatchers.IO) {
                CatalogRepository.recommendations(context, 12, recommendationsEnabled)
            }
        }
    }
    val recommendationReasons = remember(recommendationEntries) {
        recommendationEntries.associate { it.item.id to it.reason }
    }
    val recommendations = recommendationEntries.map { it.item.toMediaItem() }
    var continueItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var watchProgressItems by remember {
        mutableStateOf<List<com.solractabmx.solracplay.catalog.ContinueWatchingEntry>>(emptyList())
    }
    LaunchedEffect(response, query, heading) {
        continueItems = emptyList()
        watchProgressItems = emptyList()
        if (heading == "Descubre" && query.isBlank() && response == null) {
            val shelves = withContext(kotlinx.coroutines.Dispatchers.IO) {
                CatalogRepository.continueExploring(context, 8).map { it.toMediaItem() } to
                    CatalogRepository.continueWatching(context, 8)
            }
            continueItems = shelves.first
            watchProgressItems = shelves.second
        }
    }
    val displayed = if (heading == "Descubre" && query.isBlank() && response == null) {
        recommendations.distinctBy { it.id }.take(12)
    } else {
        (found + localFound).distinctBy { it.id }.take(100)
    }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 18.dp)
    ) {
        item {
            Text(heading, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Text("Servidor Ktor integrado · ${if (LocalServerManager.isRunning()) "Activo" else "Iniciando"}", color = Color(0xFF86EFAC), fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("Título, sinopsis o palabra clave") }
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = yearFilter, onValueChange = { yearFilter = it.filter(Char::isDigit).take(4) },
                    modifier = Modifier.weight(0.8f), singleLine = true,
                    label = { Text("Año") }
                )
                OutlinedTextField(
                    value = countryFilter, onValueChange = { countryFilter = it },
                    modifier = Modifier.weight(1.2f), singleLine = true,
                    label = { Text("País") }
                )
            }
            OutlinedTextField(
                value = genreFilter, onValueChange = { genreFilter = it },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("Género (catálogo guardado)") }
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { executeSearch(false) },
                    enabled = !loading && query.trim().length >= 2,
                    modifier = Modifier.weight(1f)
                ) { Text(if (loading) "Buscando..." else "Buscar") }
                OutlinedButton(
                    onClick = { executeSearch(true) },
                    enabled = !loading && query.trim().length >= 2
                ) { Text("Actualizar") }
                OutlinedButton(onClick = {
                    query = ""
                    yearFilter = ""
                    countryFilter = ""
                    genreFilter = ""
                    response = null
                    error = null
                }) { Text("Limpiar") }
            }
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            response?.let {
                Text(it.results.size.toString() + " resultados · " +
                    it.providersSearched.size + " fuentes consultadas",
                    color = Color.LightGray, fontSize = 12.sp)
                if (it.cacheStatus != "NETWORK") {
                    Text(
                        when (it.cacheStatus) {
                            "CACHE" -> "Metadatos guardados · consulta local rápida"
                            "STALE" -> "Copia local antigua · sin conexión"
                            else -> "Consulta completada"
                        },
                        color = Color(0xFF86EFAC),
                        fontSize = 11.sp
                    )
                }
                it.results.take(3).forEach { candidate ->
                    if (candidate.rankingReason.isNotBlank()) {
                        Text(
                            "Selección inteligente · " + candidate.title + ": " + candidate.rankingReason,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                            fontSize = 10.sp
                        )
                    }
                }
                it.warnings.forEach { warning ->
                    Text("Aviso: " + warning, color = Color(0xFFFFC66D), fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                if (heading == "Descubre" && query.isBlank())
                    "Recomendaciones locales basadas en tu biblioteca, más títulos que ya descubriste en este dispositivo."
                else if (response == null)
                    "Busca en catálogos externos. Los resultados se guardan en tu catálogo local para consultarlos después."
                else "Selecciona un resultado para consultar su ficha, procedencia y licencia.",
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), fontSize = 12.sp
            )
        }
        if (watchProgressItems.isNotEmpty()) {
            item {
                Text("CONTINUAR VIENDO", color = Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            items(watchProgressItems, key = { "watch-${it.episode.id}" }) { entry ->
                val percent = (entry.progress.progressFraction * 100f).toInt()
                TextButton(
                    onClick = { onSelect(entry.series.toMediaItem()) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(entry.series.title, maxLines = 1, fontWeight = FontWeight.SemiBold)
                        Text(
                            "T${entry.season.seasonNumber} · E${entry.episode.episodeNumber}: ${entry.episode.title}",
                            maxLines = 1,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                            fontSize = 11.sp
                        )
                    }
                    Text(percent.toString() + "% · Retomar", color = Accent, fontSize = 11.sp)
                }
            }
        }
        if (continueItems.isNotEmpty()) {
            item {
                Text("CONTINUAR EXPLORANDO", color = Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            items(continueItems, key = { "continue-${it.id}" }) { media ->
                TextButton(onClick = { onSelect(media) }, modifier = Modifier.fillMaxWidth()) {
                    Text(media.title, modifier = Modifier.weight(1f), maxLines = 1)
                    Text(media.year, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            }
        }
        if (heading == "Descubre" && query.isBlank() && displayed.isNotEmpty()) {
            item {
                Text(if (recommendationsEnabled) "RECOMENDADO PARA TI" else "DESCUBRIMIENTO GENERAL",
                    color = Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
        if (displayed.isEmpty()) {
            item {
                Text(
                    if (query.isBlank()) "Todavía no hay títulos guardados. Busca contenido para empezar a crear tu catálogo."
                    else "No hay coincidencias con esos filtros. Prueba otro título, año, país o género.",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
            }
        }
        items(displayed, key = { it.id }) { media ->
            Card(
                Modifier.fillMaxWidth().clickable { onSelect(media) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (!media.posterUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = media.posterUrl,
                            contentDescription = "Imagen de ${media.title}",
                            modifier = Modifier.width(92.dp).height(132.dp)
                        )
                    } else {
                        Box(
                            Modifier.width(92.dp).height(132.dp)
                                .background(MaterialTheme.colorScheme.background, RoundedCornerShape(10.dp)),
                            contentAlignment = androidx.compose.ui.Alignment.Center
                        ) { Text("SP", color = Accent, fontWeight = FontWeight.Black, fontSize = 24.sp) }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(media.category.uppercase(), color = Accent, fontSize = 11.sp)
                        Text(media.title, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(media.year + " · " + media.country,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f), fontSize = 11.sp)
                        Text(media.description, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f), maxLines = 4)
                        recommendationReasons[media.id]?.takeIf { it.isNotBlank() }?.let { reason ->
                            Text("Porque te puede interesar: $reason", color = Accent, fontSize = 11.sp, maxLines = 2)
                        }
                        Text("Ficha y fuentes →", color = Accent, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

private fun DiscoveredMedia.toMediaItem(): MediaItem {
    val type = mediaType.lowercase()
    val category = when {
        type in listOf("series", "tv", "show") -> "Serie"
        type in listOf("documentary", "documentaries") -> "Documental"
        type in listOf("live", "channel") -> "Televisión"
        else -> "Película / Video"
    }
    return MediaItem(
        id = id, title = title, category = category,
        year = year.ifBlank { "Año no disponible" },
        description = synopsis.ifBlank { "Resultado encontrado en " + providerName + "." },
        synopsis = synopsis.ifBlank { "La fuente no proporcionó una sinopsis." },
        country = country.ifBlank { "No disponible" },
        providerName = providerName, providerPageUrl = sourcePageUrl,
        license = licenseName, licenseUrl = licenseUrl,
        attribution = attribution, rightsStatus = rightsStatus,
        rightsVerified = false, playbackUrl = null,
        posterUrl = posterUrl
    )
}

private fun CatalogItem.toMediaItem(): MediaItem {
    val category = when (kind) {
        MediaKind.SERIES -> "Serie"
        MediaKind.DOCUMENTARY -> "Documental"
        MediaKind.EPISODE -> "Episodio"
        MediaKind.LIVE -> "Televisión"
        MediaKind.COLLECTION -> "Colección"
        else -> "Película"
    }
    return MediaItem(
        id = id,
        title = title,
        category = category,
        year = year?.toString() ?: "Año no disponible",
        description = synopsis.ifBlank { "Guardado en el catálogo local." },
        synopsis = synopsis.ifBlank { "La fuente no proporcionó una sinopsis." },
        country = country.ifBlank { "No disponible" },
        providerName = providerId.ifBlank { "Catálogo local" },
        providerPageUrl = providerPageUrl,
        rightsStatus = "REVIEW_REQUIRED",
        rightsVerified = false,
        posterUrl = posterUrl,
        genres = genres
    )
}

@Composable
private fun DetailScreen(media: MediaItem, preferences: AppPreferences, onBack: () -> Unit) {
    val context = LocalContext.current
    val library = remember { LocalLibraryDatabase.get(context) }
    var favorite by remember(media.id) { mutableStateOf(library.isFavorite(media.id)) }
    val catalog = remember { CatalogDatabase.get(context) }
    val catalogEntry = remember(media.id) { catalog.getItemsByIds(listOf(media.id)).firstOrNull() }
    var seasons by remember(media.id) { mutableStateOf(catalogEntry?.let { catalog.getSeasons(it.id) }.orEmpty()) }
    var credits by remember(media.id) { mutableStateOf(catalog.getCredits(media.id)) }
    val sources = remember(media.id) { catalog.getSources(media.id) }
    val playableMovieSource = remember(sources) {
        sources.firstOrNull { source ->
            source.playable &&
                source.transportStatus == "ONLINE" &&
                source.rightsStatus in setOf(
                    com.solractabmx.solracplay.catalog.RightsStatus.VERIFIED_PUBLIC_DOMAIN,
                    com.solractabmx.solracplay.catalog.RightsStatus.VERIFIED_OPEN_LICENSE,
                    com.solractabmx.solracplay.catalog.RightsStatus.AUTHORIZED_PROVIDER
                ) &&
                source.pageUrl.startsWith("https://", true) &&
                source.licenseName.isNotBlank() &&
                source.licenseUrl?.startsWith("https://", true) == true &&
                source.streamUrl?.startsWith("https://", true) == true &&
                source.checkedAt != null
        }
    }
    var metadataSources by remember(media.id) { mutableStateOf(catalog.getMetadataProvenance(media.id)) }
    val scope = rememberCoroutineScope()
    var metadataCandidates by remember(media.id) { mutableStateOf<List<MetadataCandidate>>(emptyList()) }
    var selectedMetadata by remember(media.id) { mutableStateOf<MetadataCandidate?>(null) }
    var metadataLoading by remember(media.id) { mutableStateOf(false) }
    var metadataError by remember(media.id) { mutableStateOf<String?>(null) }
    val isSeries = catalogEntry?.kind == MediaKind.SERIES ||
        media.category.contains("serie", ignoreCase = true) ||
        media.category.contains("series", ignoreCase = true)
    var seriesCandidates by remember(media.id) { mutableStateOf<List<TvmazeShowCandidate>>(emptyList()) }
    var seriesLoading by remember(media.id) { mutableStateOf(false) }
    var seriesImportingId by remember(media.id) { mutableStateOf<Int?>(null) }
    var seriesError by remember(media.id) { mutableStateOf<String?>(null) }
    var seriesImportMessage by remember(media.id) { mutableStateOf<String?>(null) }
    var episodeProgress by remember(media.id) {
        mutableStateOf(catalog.getSeriesProgress(media.id).associateBy { it.episodeId })
    }
    val rememberPlaybackPosition = preferences.rememberPosition
    var activeEpisodeId by remember(media.id) { mutableStateOf<String?>(null) }
    var autoStartEpisodeId by remember(media.id) { mutableStateOf<String?>(null) }
    val orderedEpisodes = remember(media.id, seasons) {
        seasons.flatMap { catalog.getEpisodes(it.id) }
    }
    val verifiedPlayableEpisodeIds = remember(orderedEpisodes) {
        orderedEpisodes.filter { episode ->
            catalog.getEpisodeSources(episode.id).any { source ->
                source.playable &&
                    source.transportStatus == "ONLINE" &&
                    source.rightsStatus in setOf(
                        com.solractabmx.solracplay.catalog.RightsStatus.VERIFIED_PUBLIC_DOMAIN,
                        com.solractabmx.solracplay.catalog.RightsStatus.VERIFIED_OPEN_LICENSE,
                        com.solractabmx.solracplay.catalog.RightsStatus.AUTHORIZED_PROVIDER
                    ) &&
                    source.pageUrl.startsWith("https://", ignoreCase = true) &&
                    source.licenseUrl?.startsWith("https://", ignoreCase = true) == true &&
                    source.streamUrl?.startsWith("https://", ignoreCase = true) == true &&
                    source.checkedAt != null
            }
        }.map { it.id }.toSet()
    }
    LaunchedEffect(activeEpisodeId, autoStartEpisodeId) {
        if (activeEpisodeId != null && autoStartEpisodeId == activeEpisodeId) {
            autoStartEpisodeId = null
        }
    }
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 20.dp)
    ) {
        item {
            Text("← Volver al catálogo", Modifier.clickable { onBack() }, color = Accent)
            Spacer(Modifier.height(14.dp))
            if (!media.posterUrl.isNullOrBlank()) {
                AsyncImage(
                    model = media.posterUrl,
                    contentDescription = "Póster de ${media.title}",
                    modifier = Modifier.fillMaxWidth().height(220.dp)
                )
            }
            Text(media.title, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Text(media.year + " · " + media.country, color = Color.LightGray)
            OutlinedButton(onClick = {
                favorite = library.toggleFavorite(
                    media.id, media.title, media.category, media.year, media.providerPageUrl
                )
            }) {
                Text(if (favorite) "★ Guardado en favoritos" else "☆ Añadir a favoritos")
            }
        }
        item {
            Text("SINOPSIS", color = Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text(media.synopsis, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f))
        }
        if (media.genres.isNotEmpty()) {
            item {
                Text("GÉNEROS", color = Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(media.genres.joinToString(" · "))
            }
        }
        if (isSeries) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("SERIES · TEMPORADAS Y EPISODIOS", color = Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(
                        "Consulta temporadas, episodios y créditos reales en TVmaze. Selecciona la serie correcta antes de importar.",
                        color = Color.LightGray,
                        fontSize = 12.sp
                    )
                    Button(
                        enabled = !seriesLoading && seriesImportingId == null,
                        onClick = {
                            seriesLoading = true
                            seriesError = null
                            seriesImportMessage = null
                            scope.launch {
                                try {
                                    seriesCandidates = SeriesRepository.search(
                                        LocalServerManager.BASE_URL,
                                        media.title
                                    )
                                    if (seriesCandidates.isEmpty()) {
                                        seriesError = "TVmaze no encontró coincidencias para esta serie."
                                    }
                                } catch (error: Exception) {
                                    seriesError = error.message ?: "No se pudieron buscar series."
                                } finally {
                                    seriesLoading = false
                                }
                            }
                        }
                    ) {
                        Text(if (seriesLoading) "Buscando series…" else "Buscar serie en TVmaze")
                    }
                    seriesError?.let { Text(it, color = Color(0xFFFBBF24), fontSize = 12.sp) }
                    seriesCandidates.forEach { candidate ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(
                                Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (!candidate.imageUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = candidate.imageUrl,
                                        contentDescription = "Póster de ${candidate.name}",
                                        modifier = Modifier.fillMaxWidth().height(150.dp)
                                    )
                                }
                                Text(candidate.name, fontWeight = FontWeight.Bold)
                                MetadataRow("Estreno", candidate.premiered.ifBlank { "No disponible" })
                                MetadataRow("Estado", candidate.status.ifBlank { "No disponible" })
                                MetadataRow("País / idioma", listOf(candidate.country, candidate.language)
                                    .filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "No disponible" })
                                if (candidate.genres.isNotEmpty()) {
                                    MetadataRow("Géneros", candidate.genres.joinToString(" · "))
                                }
                                if (candidate.summary.isNotBlank()) Text(candidate.summary, fontSize = 12.sp)
                                OutlinedButton(
                                    enabled = seriesImportingId == null,
                                    onClick = {
                                        seriesImportingId = candidate.id
                                        seriesError = null
                                        seriesImportMessage = null
                                        scope.launch {
                                            try {
                                                val details = SeriesRepository.details(
                                                    LocalServerManager.BASE_URL,
                                                    candidate.id
                                                )
                                                val saved = withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                    val base = catalogEntry ?: CatalogItem(
                                                        id = media.id,
                                                        title = media.title,
                                                        kind = MediaKind.SERIES,
                                                        synopsis = media.synopsis,
                                                        year = media.year.toIntOrNull(),
                                                        country = media.country,
                                                        posterUrl = media.posterUrl,
                                                        providerId = media.providerName,
                                                        providerPageUrl = media.providerPageUrl
                                                    )
                                                    val updatedItem = base.copy(
                                                        kind = MediaKind.SERIES,
                                                        synopsis = details.show.summary.ifBlank { base.synopsis },
                                                        year = details.show.premiered.take(4).toIntOrNull() ?: base.year,
                                                        country = details.show.country.ifBlank { base.country },
                                                        language = details.show.language.ifBlank { base.language },
                                                        genres = details.show.genres.ifEmpty { base.genres },
                                                        posterUrl = details.show.imageUrl ?: base.posterUrl
                                                    )
                                                    val seasonIds = linkedMapOf<Int, String>()
                                                    val seasonRows = details.seasons.map { season ->
                                                        val seasonId = "tvmaze:season:${season.id}"
                                                        seasonIds[season.number] = seasonId
                                                        CatalogSeason(
                                                            id = seasonId,
                                                            seriesId = media.id,
                                                            seasonNumber = season.number,
                                                            title = season.name,
                                                            synopsis = season.summary,
                                                            year = season.premiereDate.take(4).toIntOrNull()
                                                        )
                                                    }.toMutableList()
                                                    if (details.episodes.any {
                                                            it.seasonNumber == 0 && 0 !in seasonIds
                                                        }
                                                    ) {
                                                        val specialId = "tvmaze:season:specials:${candidate.id}"
                                                        seasonIds[0] = specialId
                                                        seasonRows += CatalogSeason(
                                                            id = specialId,
                                                            seriesId = media.id,
                                                            seasonNumber = 0,
                                                            title = "Especiales"
                                                        )
                                                    }
                                                    val episodeRows = details.episodes.mapNotNull { episode ->
                                                        val seasonId = seasonIds[episode.seasonNumber]
                                                            ?: return@mapNotNull null
                                                        CatalogEpisode(
                                                            id = "tvmaze:episode:${episode.id}",
                                                            seriesId = media.id,
                                                            seasonId = seasonId,
                                                            episodeNumber = episode.episodeNumber,
                                                            title = episode.name,
                                                            synopsis = episode.summary,
                                                            durationMinutes = episode.runtimeMinutes,
                                                            releaseDate = episode.airDate,
                                                            providerPageUrl = episode.pageUrl
                                                        )
                                                    }
                                                    val creditRows = details.credits.mapIndexed { index, credit ->
                                                        CatalogCredit(
                                                            id = "${media.id}:tvmaze:${candidate.id}:$index",
                                                            mediaId = media.id,
                                                            name = credit.name,
                                                            role = credit.role,
                                                            character = credit.character,
                                                            sortOrder = index
                                                        )
                                                    }
                                                    val provenance = CatalogMetadataProvenance(
                                                        id = "${media.id}:tvmaze:${candidate.id}",
                                                        mediaId = media.id,
                                                        providerName = "TVmaze",
                                                        externalId = candidate.id.toString(),
                                                        sourceUrl = details.show.pageUrl,
                                                        licenseName = details.licenseName,
                                                        licenseUrl = details.licenseUrl,
                                                        attribution = details.attribution,
                                                        retrievedAt = System.currentTimeMillis()
                                                    )
                                                    catalog.saveSeriesBundle(
                                                        updatedItem,
                                                        seasonRows,
                                                        episodeRows,
                                                        creditRows,
                                                        provenance
                                                    )
                                                    Pair(seasonRows.size, episodeRows.size)
                                                }
                                                seasons = withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                    catalog.getSeasons(media.id)
                                                }
                                                credits = withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                    catalog.getCredits(media.id)
                                                }
                                                metadataSources = withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                    catalog.getMetadataProvenance(media.id)
                                                }
                                                seriesCandidates = emptyList()
                                                seriesImportMessage =
                                                    "Catálogo actualizado: ${saved.first} temporadas y ${saved.second} episodios guardados."
                                            } catch (error: Exception) {
                                                seriesError = error.message ?: "No se pudo importar la serie."
                                            } finally {
                                                seriesImportingId = null
                                            }
                                        }
                                    }
                                ) {
                                    Text(
                                        if (seriesImportingId == candidate.id) "Importando…" else "Importar temporadas y episodios"
                                    )
                                }
                                Text(
                                    "Fuente: TVmaze · CC BY-SA",
                                    color = Color.LightGray,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                    seriesImportMessage?.let { Text(it, color = Color(0xFF4ADE80), fontSize = 12.sp) }
                    if (seasons.isNotEmpty()) {
                        Text("Temporadas guardadas: ${seasons.size}", color = Color.LightGray, fontSize = 12.sp)
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ENRIQUECER FICHA", color = Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(
                    "Busca datos complementarios en Wikidata. Revisa la coincidencia antes de guardarla.",
                    color = Color.LightGray,
                    fontSize = 12.sp
                )
                Button(
                    enabled = !metadataLoading,
                    onClick = {
                        metadataLoading = true
                        metadataError = null
                        scope.launch {
                            try {
                                metadataCandidates = MetadataRepository.search(
                                    LocalServerManager.BASE_URL,
                                    media.title
                                ).candidates
                                if (metadataCandidates.isEmpty()) {
                                    metadataError = "No se encontraron coincidencias con datos útiles."
                                }
                            } catch (error: Exception) {
                                metadataError = error.message ?: "No se pudieron consultar los metadatos."
                            } finally {
                                metadataLoading = false
                            }
                        }
                    }
                ) {
                    Text(if (metadataLoading) "Buscando metadatos…" else "Buscar metadatos")
                }
                metadataError?.let { Text(it, color = Color(0xFFFBBF24), fontSize = 12.sp) }
                metadataCandidates.forEach { candidate ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(
                            Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(candidate.label, fontWeight = FontWeight.Bold)
                            if (candidate.description.isNotBlank()) {
                                Text(candidate.description, color = Color.LightGray, fontSize = 12.sp)
                            }
                            MetadataRow("Coincidencia", "${candidate.matchScore}/100 · ${candidate.entityId}")
                            if (candidate.originalTitle.isNotBlank()) MetadataRow("Título original", candidate.originalTitle)
                            if (candidate.releaseDate.isNotBlank()) MetadataRow("Fecha", candidate.releaseDate)
                            if (candidate.genres.isNotEmpty()) MetadataRow("Géneros", candidate.genres.joinToString(" · "))
                            if (candidate.countries.isNotEmpty()) MetadataRow("Países", candidate.countries.joinToString(" · "))
                            if (candidate.directors.isNotEmpty()) MetadataRow("Dirección", candidate.directors.joinToString(" · "))
                            if (candidate.cast.isNotEmpty()) MetadataRow("Reparto", candidate.cast.take(8).joinToString(" · "))
                            OutlinedButton(onClick = {
                                val base = catalogEntry ?: CatalogItem(
                                    id = media.id,
                                    title = media.title,
                                    kind = when (media.category.lowercase()) {
                                        "serie", "series" -> MediaKind.SERIES
                                        "documental", "documentary" -> MediaKind.DOCUMENTARY
                                        else -> MediaKind.MOVIE
                                    },
                                    synopsis = media.synopsis,
                                    year = media.year.toIntOrNull(),
                                    country = media.country,
                                    genres = media.genres,
                                    posterUrl = media.posterUrl,
                                    providerId = media.providerName,
                                    providerPageUrl = media.providerPageUrl
                                )
                                scope.launch {
                                    withContext(kotlinx.coroutines.Dispatchers.IO) {
                                        catalog.saveItem(
                                            base.copy(
                                                originalTitle = candidate.originalTitle.ifBlank { base.originalTitle },
                                                year = candidate.releaseDate.take(4).toIntOrNull() ?: base.year,
                                                country = candidate.countries.firstOrNull().orEmpty().ifBlank { base.country },
                                                genres = candidate.genres.ifEmpty { base.genres }
                                            )
                                        )
                                        candidate.cast.forEachIndexed { index, name ->
                                            catalog.saveCredit(
                                                CatalogCredit(
                                                    id = "${media.id}:wikidata:cast:$index",
                                                    mediaId = media.id,
                                                    name = name,
                                                    role = "Reparto",
                                                    sortOrder = index
                                                )
                                            )
                                        }
                                        candidate.directors.forEachIndexed { index, name ->
                                            catalog.saveCredit(
                                                CatalogCredit(
                                                    id = "${media.id}:wikidata:director:$index",
                                                    mediaId = media.id,
                                                    name = name,
                                                    role = "Dirección",
                                                    sortOrder = index
                                                )
                                            )
                                        }
                                        catalog.saveMetadataProvenance(
                                            CatalogMetadataProvenance(
                                                id = "${media.id}:wikidata:${candidate.entityId}",
                                                mediaId = media.id,
                                                providerName = "Wikidata",
                                                externalId = candidate.entityId,
                                                sourceUrl = candidate.sourceUrl,
                                                licenseName = candidate.licenseName,
                                                licenseUrl = candidate.licenseUrl,
                                                attribution = candidate.attribution,
                                                retrievedAt = System.currentTimeMillis()
                                            )
                                        )
                                    }
                                    credits = withContext(kotlinx.coroutines.Dispatchers.IO) {
                                        catalog.getCredits(media.id)
                                    }
                                    metadataSources = withContext(kotlinx.coroutines.Dispatchers.IO) {
                                        catalog.getMetadataProvenance(media.id)
                                    }
                                    selectedMetadata = candidate
                                }
                                metadataCandidates = emptyList()
                                metadataError = null
                            }) {
                                Text("Usar estos metadatos")
                            }
                        }
                    }
                }
                selectedMetadata?.let { selected ->
                    Text(
                        "Metadatos guardados desde Wikidata · ${selected.entityId}",
                        color = Color(0xFF4ADE80),
                        fontSize = 12.sp
                    )
                    Text(
                        "Licencia de datos: ${selected.licenseName} · ${selected.attribution}",
                        color = Color.LightGray,
                        fontSize = 11.sp
                    )
                    Text(
                        "Abrir registro de ${record.providerName} ↗",
                        color = Accent,
                        modifier = Modifier.clickable {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(selected.sourceUrl)))
                            }
                        }
                    )
                    Text(
                        "Los datos descriptivos no modifican los permisos ni habilitan la reproducción.",
                        color = Color.LightGray,
                        fontSize = 11.sp
                    )
                }
            }
        }
        if (credits.isNotEmpty()) {
            item {
                Text("REPARTO Y CRÉDITOS", color = Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                credits.forEach { credit ->
                    MetadataRow(credit.role, credit.name + (credit.character?.let { " · $it" } ?: ""))
                }
            }
        }
        if (seasons.isNotEmpty()) {
            item {
                val lastWatched = episodeProgress.values.maxByOrNull { it.lastWatchedAt }
                if (lastWatched != null) {
                    val lastEpisode = seasons.asSequence().mapNotNull { season ->
                        catalog.getEpisodes(season.id)
                            .firstOrNull { it.id == lastWatched.episodeId }
                            ?.let { season to it }
                    }.firstOrNull()
                    if (lastEpisode != null) {
                        val status = if (lastWatched.completed) "Completado" else
                            "${(lastWatched.progressFraction * 100f).toInt()}% visto"
                        Text(
                            "ÚLTIMO EPISODIO VISTO · T${lastEpisode.first.seasonNumber} E${lastEpisode.second.episodeNumber} · $status",
                            color = Accent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
                Text("TEMPORADAS Y EPISODIOS", color = Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                seasons.forEach { season ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp)) {
                            Text(season.title.ifBlank { "Temporada ${season.seasonNumber}" }, fontWeight = FontWeight.Bold)
                            catalog.getEpisodes(season.id).forEach { episode ->
                                val savedProgress = episodeProgress[episode.id]
                                val nextPlayableEpisode = orderedEpisodes
                                    .dropWhile { it.id != episode.id }
                                    .drop(1)
                                    .firstOrNull { it.id in verifiedPlayableEpisodeIds }
                                val episodeSources = catalog.getEpisodeSources(episode.id)
                                val playableEpisodeSource = episodeSources.firstOrNull { source ->
                                    source.playable &&
                                        source.transportStatus == "ONLINE" &&
                                        source.rightsStatus in setOf(
                                            com.solractabmx.solracplay.catalog.RightsStatus.VERIFIED_PUBLIC_DOMAIN,
                                            com.solractabmx.solracplay.catalog.RightsStatus.VERIFIED_OPEN_LICENSE,
                                            com.solractabmx.solracplay.catalog.RightsStatus.AUTHORIZED_PROVIDER
                                        ) &&
                                        source.pageUrl.startsWith("https://", ignoreCase = true) &&
                                        source.licenseUrl?.startsWith("https://", ignoreCase = true) == true &&
                                        source.streamUrl?.startsWith("https://", ignoreCase = true) == true &&
                                        source.checkedAt != null
                                }
                                Text(
                                    "${episode.episodeNumber}. ${episode.title}",
                                    Modifier.fillMaxWidth().padding(vertical = 5.dp),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                                val episodeFacts = listOfNotNull(
                                    episode.releaseDate.takeIf { !it.isNullOrBlank() },
                                    episode.durationMinutes?.let { "$it min" }
                                ).joinToString(" · ")
                                if (episodeFacts.isNotBlank()) {
                                    Text(episodeFacts, fontSize = 11.sp, color = Color.LightGray)
                                }
                                if (episode.synopsis.isNotBlank()) {
                                    Text(episode.synopsis, fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
                                }
                                if (savedProgress != null) {
                                    val percent = (savedProgress.progressFraction * 100f).toInt()
                                    Text(
                                        if (savedProgress.completed) "Visto · 100%"
                                        else "Progreso guardado · $percent%",
                                        color = if (savedProgress.completed) Color(0xFF4ADE80) else Accent,
                                        fontSize = 11.sp
                                    )
                                } else {
                                    Text("Sin progreso registrado", color = Color.LightGray, fontSize = 11.sp)
                                }
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TextButton(onClick = {
                                        val duration = (episode.durationMinutes?.toLong() ?: 0L) * 60_000L
                                        val completed = savedProgress?.completed != true
                                        val updated = EpisodePlaybackProgress(
                                            episodeId = episode.id,
                                            seriesId = media.id,
                                            positionMs = if (completed && duration > 0L) duration else 0L,
                                            durationMs = duration,
                                            completed = completed
                                        )
                                        scope.launch {
                                            withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                catalog.saveEpisodeProgress(updated)
                                            }
                                            episodeProgress = episodeProgress + (episode.id to updated)
                                        }
                                    }) {
                                        Text(if (savedProgress?.completed == true) "Marcar pendiente" else "Marcar visto")
                                    }
                                    if (savedProgress != null) {
                                        TextButton(onClick = {
                                            scope.launch {
                                                withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                    catalog.clearEpisodeProgress(episode.id)
                                                }
                                                episodeProgress = episodeProgress - episode.id
                                            }
                                        }) { Text("Reiniciar") }
                                    }
                                }
                                if (playableEpisodeSource != null) {
                                    OutlinedButton(
                                        onClick = {
                                            if (activeEpisodeId == episode.id) {
                                                activeEpisodeId = null
                                                autoStartEpisodeId = null
                                            } else {
                                                activeEpisodeId = episode.id
                                                autoStartEpisodeId = null
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(if (activeEpisodeId == episode.id) "Cerrar reproductor" else "Reproducir episodio")
                                    }
                                    if (activeEpisodeId == episode.id) {
                                        Media3Player(
                                            sourceUrl = playableEpisodeSource.streamUrl!!,
                                            title = episode.title,
                                            modifier = Modifier.fillMaxWidth().height(210.dp),
                                            progressSeriesId = media.id,
                                            progressEpisodeId = episode.id,
                                            rememberPosition = rememberPlaybackPosition,
                                            startPlayback = autoStartEpisodeId == episode.id,
                                            onProgressSaved = { updated ->
                                                episodeProgress = episodeProgress + (episode.id to updated)
                                            },
                                            onEpisodeEnded = {
                                                if (preferences.autoPlayNext && nextPlayableEpisode != null) {
                                                    activeEpisodeId = nextPlayableEpisode.id
                                                    autoStartEpisodeId = nextPlayableEpisode.id
                                                } else {
                                                    autoStartEpisodeId = null
                                                }
                                            }
                                        )
                                    }
                                    if (activeEpisodeId == episode.id && nextPlayableEpisode != null) {
                                        TextButton(
                                            onClick = {
                                                activeEpisodeId = nextPlayableEpisode.id
                                                autoStartEpisodeId = nextPlayableEpisode.id
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Siguiente episodio · ${nextPlayableEpisode.title}")
                                        }
                                    }
                                } else {
                                    Text(
                                        "Este episodio no tiene una fuente verificada. Solo puedes consultar sus enlaces externos; el reproductor permanece bloqueado.",
                                        color = Color.LightGray,
                                        fontSize = 11.sp
                                    )
                                    episodeSources.forEach { pendingSource ->
                                        Text("Fuente: ${pendingSource.providerName} · ${pendingSource.rightsStatus.wireValue}",
                                            color = Color(0xFFFBBF24), fontSize = 11.sp)
                                        Text(
                                            "Abrir página de origen ↗",
                                            color = Accent,
                                            modifier = Modifier.clickable {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(pendingSource.pageUrl)))
                                                }
                                            }
                                        )
                                        pendingSource.streamUrl?.takeIf { it.startsWith("https://", true) }?.let { externalStream ->
                                            Text(
                                                "Enlace directo (solo externo): $externalStream",
                                                color = Accent,
                                                fontSize = 11.sp,
                                                modifier = Modifier.clickable {
                                                    runCatching {
                                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(externalStream)))
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                                episode.providerPageUrl?.takeIf { it.startsWith("https://") }?.let { episodeUrl ->
                                    Text(
                                        "Ver ficha del episodio ↗",
                                        color = Accent,
                                        fontSize = 11.sp,
                                        modifier = Modifier.clickable {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(episodeUrl)))
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (metadataSources.isNotEmpty()) {
            item {
                Text("PROCEDENCIA DE METADATOS", color = Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                metadataSources.forEach { record ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp)) {
                            MetadataRow("Proveedor", record.providerName)
                            MetadataRow("Entidad", record.externalId)
                            MetadataRow("Licencia de datos", record.licenseName)
                            MetadataRow("Atribución", record.attribution)
                            Text(
                                "Abrir registro de ${record.providerName} ↗",
                                color = Accent,
                                modifier = Modifier.clickable {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(record.sourceUrl)))
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
        if (sources.isNotEmpty()) {
            item {
                Text("FUENTES REGISTRADAS", color = Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                sources.forEach { source ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp)) {
                            Text(source.providerName, fontWeight = FontWeight.Bold)
                            MetadataRow("Licencia", source.licenseName)
                            MetadataRow("Estado", source.rightsStatus.wireValue)
                            source.attribution?.let { MetadataRow("Atribución", it) }
                            Text(
                                if (source.playable && source.transportStatus == "ONLINE") "Fuente autorizada y en línea"
                                else "Reproducción pendiente o fuente fuera de línea",
                                color = if (source.playable && source.transportStatus == "ONLINE") Color(0xFF4ADE80) else Color(0xFFFBBF24),
                                fontSize = 12.sp
                            )
                            Text(
                                "Abrir página de origen ↗",
                                color = Accent,
                                modifier = Modifier.clickable {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(source.pageUrl))) }
                                }
                            )
                            if (!source.playable) {
                                source.streamUrl?.takeIf { it.startsWith("https://", true) }?.let { externalStream ->
                                    Text(
                                        "Enlace directo (no se reproduce en la app): $externalStream",
                                        color = Accent,
                                        fontSize = 11.sp,
                                        modifier = Modifier.clickable {
                                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(externalStream))) }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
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
            val authorizedUrl = playableMovieSource?.streamUrl
                ?: media.playbackUrl?.takeIf { media.rightsVerified && it.startsWith("https://", true) }
            if (!isSeries && !authorizedUrl.isNullOrBlank()) {
                Media3Player(authorizedUrl, media.title, Modifier.fillMaxWidth().height(240.dp))
            } else if (isSeries) {
                Text(
                    "Los episodios se reproducen desde sus propias fuentes verificadas en la sección de temporadas.",
                    Modifier.padding(12.dp), color = Color.LightGray
                )
            } else {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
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
        Text(value, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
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
