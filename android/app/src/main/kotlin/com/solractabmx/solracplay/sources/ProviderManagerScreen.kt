package com.solractabmx.solracplay.sources

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.solractabmx.solracplay.server.ProviderCategory
import com.solractabmx.solracplay.server.SourceProviderRegistry
import com.solractabmx.solracplay.server.SourceProviderSettings

@Composable
fun ProviderManagerScreen(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    remember(context) { SourceProviderSettings.initialize(context); true }
    var revision by remember { mutableIntStateOf(0) }
    val providers = remember(revision) { SourceProviderRegistry.all() }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            TextButton(onClick = onBack) { Text("← Volver a Más opciones") }
            Text("CENTRO DE PROVEEDORES", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Controla qué catálogos puede consultar SolracPlay y cuántos resultados solicita. Los cambios se guardan en este dispositivo.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("POLÍTICA DE DERECHOS", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text("Activar un proveedor no autoriza sus películas, canales ni streams. Cada elemento sigue bloqueado hasta verificar individualmente sus derechos y su fuente.",
                style = MaterialTheme.typography.bodySmall)
        }
        items(providers, key = { it.id }) { provider ->
            var enabled by remember(revision, provider.id) { mutableStateOf(SourceProviderSettings.isEnabled(provider.id)) }
            var limit by remember(revision, provider.id) { mutableIntStateOf(SourceProviderSettings.limit(provider.id)) }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(provider.displayName, fontWeight = FontWeight.Bold)
                            Text(categoryLabel(provider.category), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Switch(checked = enabled, onCheckedChange = {
                            enabled = it
                            SourceProviderSettings.setEnabled(provider.id, it)
                            revision++
                        })
                    }
                    Text("Límite de resultados: $limit / \${provider.maxResultsPerSearch}", style = MaterialTheme.typography.bodySmall)
                    Slider(value = limit.toFloat(), onValueChange = {
                        limit = it.toInt().coerceIn(1, provider.maxResultsPerSearch)
                    }, onValueChangeFinished = {
                        SourceProviderSettings.setLimit(provider.id, limit)
                        revision++
                    }, valueRange = 1f..provider.maxResultsPerSearch.toFloat(),
                        steps = (provider.maxResultsPerSearch - 2).coerceAtLeast(0))
                    Text(provider.attribution, style = MaterialTheme.typography.bodySmall)
                    Text("Catálogo: \${provider.apiOrCatalogUrl}", style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = {
                        SourceProviderSettings.reset(provider.id)
                        enabled = provider.enabledByDefault
                        limit = provider.maxResultsPerSearch
                        revision++
                    }) { Text("Restablecer valores predeterminados") }
                }
            }
        }
        item { Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Listo") } }
    }
}
private fun categoryLabel(category: ProviderCategory): String = when (category) {
    ProviderCategory.OPEN_MEDIA -> "MEDIOS ABIERTOS · REVISIÓN POR ELEMENTO"
    ProviderCategory.GOVERNMENT_MEDIA -> "CATÁLOGO GUBERNAMENTAL · REVISIÓN POR ELEMENTO"
    ProviderCategory.IPTV_DIRECTORY -> "DIRECTORIO IPTV · NO AUTORIZA SEÑALES"
    ProviderCategory.SERIES_METADATA -> "METADATOS DE SERIES · NO PROVEE VIDEO"
}