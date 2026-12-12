package com.solractabmx.solracplay.sources

import android.content.Intent
import android.net.Uri

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.solractabmx.solracplay.catalog.CatalogDatabase
import com.solractabmx.solracplay.catalog.CatalogSource
import com.solractabmx.solracplay.catalog.RightsStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private data class SourceTarget(val id: String, val label: String, val isEpisode: Boolean)

@Composable
fun SourceManagerScreen(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    val db = remember { CatalogDatabase.get(context) }
    val scope = rememberCoroutineScope()
    val catalogItems = remember { db.getAllItems() }
    val targets = remember(catalogItems) {
        buildList {
            catalogItems.forEach { media ->
                add(SourceTarget(media.id, "${media.title} · ${media.kind.wireValue}", false))
                if (media.kind.wireValue == "series") {
                    db.getSeasons(media.id).forEach { season ->
                        db.getEpisodes(season.id).forEach { episode ->
                            add(SourceTarget(
                                episode.id,
                                "${media.title} · T${season.seasonNumber} E${episode.episodeNumber} · ${episode.title}",
                                true
                            ))
                        }
                    }
                }
            }
        }
    }
    var selectedTargetId by remember(targets) { mutableStateOf(targets.firstOrNull()?.id.orEmpty()) }
    val selectedTarget = targets.firstOrNull { it.id == selectedTargetId }
    var provider by remember { mutableStateOf("") }
    var pageUrl by remember { mutableStateOf("") }
    var streamUrl by remember { mutableStateOf("") }
    var licenseName by remember { mutableStateOf("") }
    var licenseUrl by remember { mutableStateOf("") }
    var attribution by remember { mutableStateOf("") }
    var rightsStatus by remember { mutableStateOf(RightsStatus.REVIEW_REQUIRED) }
    var targetMenu by remember { mutableStateOf(false) }
    var rightsMenu by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var recheckingAll by remember { mutableStateOf(false) }
    var recheckSummary by remember { mutableStateOf<String?>(null) }
    var checkResult by remember { mutableStateOf<StreamCheckResult?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    val savedSources = remember(selectedTargetId, refresh) {
        selectedTarget?.let { if (it.isEpisode) db.getEpisodeSources(it.id) else db.getSources(it.id) }.orEmpty()
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            TextButton(onClick = onBack) { Text("← Volver a Más opciones") }
            Text("ADMINISTRADOR DE FUENTES", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text("Registra fuentes por película, canal o episodio. Las fuentes no verificadas se muestran como enlaces externos y nunca se abren en el reproductor integrado.")
            Button(
                onClick = {
                    recheckingAll = true
                    recheckSummary = null
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            var healthy = 0
                            var failed = 0
                            targets.forEach { target ->
                                val records = if (target.isEpisode) db.getEpisodeSources(target.id) else db.getSources(target.id)
                                records.forEach { source ->
                                    val url = source.streamUrl
                                    if (url.isNullOrBlank()) {
                                        failed++
                                        db.updateSourceHealth(source.id, target.isEpisode, false)
                                    } else {
                                        val check = SourceCompatibilityChecker.check(url)
                                        if (check.success) healthy++ else failed++
                                        db.updateSourceHealth(source.id, target.isEpisode, check.success)
                                    }
                                }
                            }
                            healthy to failed
                        }
                        recheckSummary = "Revisión terminada: ${result.first} enlaces accesibles · ${result.second} fallidos o sin enlace. Ninguna fuente pendiente fue autorizada automáticamente."
                        recheckingAll = false
                        refresh++
                    }
                },
                enabled = !recheckingAll,
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (recheckingAll) "Revisando todas las fuentes…" else "Comprobar todas las fuentes ahora") }
            recheckSummary?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
        if (targets.isEmpty()) {
            item { Text("Todavía no hay contenido guardado. Agrega títulos desde Descubre o Series.") }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Contenido de destino", fontWeight = FontWeight.SemiBold)
                    OutlinedButton(onClick = { targetMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(selectedTarget?.label ?: "Seleccionar contenido")
                    }
                    DropdownMenu(expanded = targetMenu, onDismissRequest = { targetMenu = false }) {
                        targets.forEach { target ->
                            DropdownMenuItem(text = { Text(target.label, maxLines = 2) }, onClick = {
                                selectedTargetId = target.id
                                targetMenu = false
                                checkResult = null
                            })
                        }
                    }
                }
            }
            item {
                OutlinedTextField(provider, { provider = it; checkResult = null },
                    label = { Text("Proveedor / titular de la fuente") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(pageUrl, { pageUrl = it; checkResult = null },
                    label = { Text("Página oficial o de origen (HTTPS)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(streamUrl, { streamUrl = it; checkResult = null },
                    label = { Text("URL directa del stream (HTTPS)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(licenseName, { licenseName = it },
                    label = { Text("Licencia o autorización") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(licenseUrl, { licenseUrl = it },
                    label = { Text("URL de licencia / documento (HTTPS)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(attribution, { attribution = it },
                    label = { Text("Atribución / titular / notas") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                Text("Estado de derechos", fontWeight = FontWeight.SemiBold)
                OutlinedButton(onClick = { rightsMenu = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(rightsStatus.wireValue)
                }
                DropdownMenu(expanded = rightsMenu, onDismissRequest = { rightsMenu = false }) {
                    RightsStatus.entries.forEach { status ->
                        DropdownMenuItem(text = { Text(status.wireValue) }, onClick = {
                            rightsStatus = status
                            rightsMenu = false
                        })
                    }
                }
                Button(
                    onClick = {
                        checking = true
                        checkResult = null
                        scope.launch {
                            val result = withContext(Dispatchers.IO) { SourceCompatibilityChecker.check(streamUrl) }
                            checkResult = result
                            checking = false
                        }
                    },
                    enabled = !checking && streamUrl.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (checking) "Comprobando…" else "Comprobar compatibilidad HTTPS") }
                checkResult?.let { result ->
                    Text(result.message, color = if (result.success) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                }
                val verifiedRights = rightsStatus in setOf(
                    RightsStatus.VERIFIED_PUBLIC_DOMAIN,
                    RightsStatus.VERIFIED_OPEN_LICENSE,
                    RightsStatus.AUTHORIZED_PROVIDER
                )
                Button(
                    onClick = {
                        val target = selectedTarget ?: return@Button
                        val source = CatalogSource(
                            id = "manual:${UUID.randomUUID()}",
                            mediaId = target.id,
                            providerName = provider.trim(),
                            pageUrl = pageUrl.trim(),
                            streamUrl = streamUrl.trim(),
                            licenseName = licenseName.trim(),
                            licenseUrl = licenseUrl.trim(),
                            attribution = attribution.trim().ifBlank { null },
                            rightsStatus = rightsStatus,
                            checkedAt = if (checkResult?.success == true) System.currentTimeMillis() else null,
                            playable = verifiedRights && checkResult?.success == true,
                            transportStatus = if (checkResult?.success == true) "ONLINE" else "UNKNOWN"
                        )
                        scope.launch(Dispatchers.IO) {
                            if (target.isEpisode) db.saveEpisodeSource(source) else db.saveSource(source)
                            withContext(Dispatchers.Main) {
                                refresh++
                                provider = ""; pageUrl = ""; streamUrl = ""; licenseName = ""
                                licenseUrl = ""; attribution = ""
                                rightsStatus = RightsStatus.REVIEW_REQUIRED
                                checkResult = null
                            }
                        }
                    },
                    enabled = selectedTarget != null && provider.isNotBlank() &&
                        pageUrl.startsWith("https://", true) && streamUrl.startsWith("https://", true) &&
                        licenseName.isNotBlank() && licenseUrl.startsWith("https://", true),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Guardar fuente") }
                Text(
                    "Solo se habilita si el enlace responde con MIME audiovisual compatible, hay licencia documentada y seleccionas un estado de derechos verificado. Si hay dudas, usa REVIEW_REQUIRED.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            item { Text("FUENTES DEL ELEMENTO", fontWeight = FontWeight.Bold) }
            if (savedSources.isEmpty()) {
                item { Text("No hay fuentes registradas para este elemento.") }
            } else {
                items(savedSources, key = { it.id }) { source ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(source.providerName, fontWeight = FontWeight.Bold)
                            Text("Derechos: ${source.rightsStatus.wireValue}", style = MaterialTheme.typography.bodySmall)
                            Text("Conectividad: ${source.transportStatus}", style = MaterialTheme.typography.bodySmall)
                            Text(if (source.playable) "Habilitada para reproducción" else "Bloqueada / pendiente",
                                color = if (source.playable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                            Text("Página de origen: ${source.pageUrl}", style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = {
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(source.pageUrl))) }
                            }) { Text("Abrir página de origen ↗") }
                            source.streamUrl?.takeIf { it.startsWith("https://", true) }?.let { link ->
                                Text("Enlace directo: $link", style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link))) }
                                }) { Text("Abrir enlace fuera de SolracPlay ↗") }
                            }
                            TextButton(onClick = {
                                scope.launch(Dispatchers.IO) {
                                    db.deleteSource(source.id, selectedTarget?.isEpisode == true)
                                    withContext(Dispatchers.Main) { refresh++ }
                                }
                            }) { Text("Eliminar fuente") }
                        }
                    }
                }
            }
        }
    }
}
