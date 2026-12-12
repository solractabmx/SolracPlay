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
import com.solractabmx.solracplay.server.SourceProviderDiagnostics
import com.solractabmx.solracplay.server.ProviderDiagnostic
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProviderManagerScreen(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    remember(context) { SourceProviderSettings.initialize(context); true }
    remember(context) { SourceProviderDiagnostics.initialize(context); true }
    var revision by remember { mutableIntStateOf(0) }
    val providers = remember(revision) { SourceProviderRegistry.all() }
    val diagnostics = remember(revision) { SourceProviderDiagnostics.all() }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            TextButton(onClick = onBack) { Text("← Volver a Más opciones") }
            Text("CENTRO DE PROVEEDORES", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Controla qué catálogos puede consultar SolracPlay y cuántos resultados solicita. Los cambios se guardan en este dispositivo.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("DIAGNÓSTICOS DE CONEXIÓN", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                TextButton(onClick = { revision++ }) { Text("Actualizar") }
            }
            Text("Los datos se generan con consultas reales de catálogo. No se realizan pruebas de streams ni se conceden permisos de reproducción.",
                style = MaterialTheme.typography.bodySmall)
            if (diagnostics.isEmpty()) {
                Text("Aún no hay consultas registradas. Busca contenido para comenzar a medir los proveedores.",
                    style = MaterialTheme.typography.bodySmall)
            } else {
                diagnostics.forEach { diagnostic -> DiagnosticSummary(diagnostic) }
                TextButton(onClick = { SourceProviderDiagnostics.clearAll(); revision++ }) { Text("Borrar historial de diagnósticos") }
            }
            Text("POLÍTICA DE DERECHOS", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text("Activar un proveedor no autoriza sus películas, canales ni streams. Cada elemento sigue bloqueado hasta verificar individualmente sus derechos y su fuente.",
                style = MaterialTheme.typography.bodySmall)
        }
        items(providers, key = { it.id }) { provider ->
            val diagnostic = diagnostics.firstOrNull { it.providerId == provider.id }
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
                    Text("Límite de resultados: $limit / ${provider.maxResultsPerSearch}", style = MaterialTheme.typography.bodySmall)
                    Slider(value = limit.toFloat(), onValueChange = {
                        limit = it.toInt().coerceIn(1, provider.maxResultsPerSearch)
                    }, onValueChangeFinished = {
                        SourceProviderSettings.setLimit(provider.id, limit)
                        revision++
                    }, valueRange = 1f..provider.maxResultsPerSearch.toFloat(),
                        steps = (provider.maxResultsPerSearch - 2).coerceAtLeast(0))
                    Text(provider.attribution, style = MaterialTheme.typography.bodySmall)
                    if (diagnostic != null) {
                        Divider()
                        Text("Última consulta: ${diagnostic.statusLabel()} · ${formatDiagnosticTime(diagnostic.checkedAt)}",
                            style = MaterialTheme.typography.bodySmall)
                        Text("Respuesta: ${diagnostic.durationMs} ms · Resultados: ${diagnostic.resultCount}",
                            style = MaterialTheme.typography.bodySmall)
                        Text("Éxito histórico: ${diagnostic.successRate}% · Consultas: ${diagnostic.totalRequests}",
                            style = MaterialTheme.typography.bodySmall)
                        if (diagnostic.lastError.isNotBlank()) {
                            Text("Último error: ${diagnostic.lastError}", color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { SourceProviderDiagnostics.clear(provider.id); revision++ }) {
                            Text("Borrar diagnóstico")
                        }
                    } else {
                        Text("Sin consultas registradas", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("Catálogo: ${provider.apiOrCatalogUrl}", style = MaterialTheme.typography.bodySmall)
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

@Composable
private fun DiagnosticSummary(item: ProviderDiagnostic) {
    val provider = SourceProviderRegistry.find(item.providerId)
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(provider?.displayName ?: item.providerId, fontWeight = FontWeight.SemiBold)
            Text(item.statusLabel(), color = when (item.status) {
                "ONLINE" -> MaterialTheme.colorScheme.primary
                "ERROR" -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }, style = MaterialTheme.typography.labelMedium)
            Text("${item.durationMs} ms · ${item.resultCount} resultados · ${item.successRate}% de éxito",
                style = MaterialTheme.typography.bodySmall)
            Text("Última actividad: ${formatDiagnosticTime(item.checkedAt)}",
                style = MaterialTheme.typography.bodySmall)
        }
    }
}

private fun ProviderDiagnostic.statusLabel(): String = when (status) {
    "ONLINE" -> "RESPUESTA CORRECTA"
    "ERROR" -> "ERROR DE CONSULTA"
    "PAUSED" -> "PROVEEDOR PAUSADO"
    else -> "SIN ESTADO"
}

private fun formatDiagnosticTime(timestamp: Long): String =
    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(timestamp))
