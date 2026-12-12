package com.solractabmx.solracplay.playback

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

/**
 * Reproductor reutilizable. Solo acepta URLs HTTPS para evitar fuentes inseguras.
 * La pantalla que lo invoque debe comprobar previamente los derechos del contenido.
 */
@OptIn(UnstableApi::class)
@Composable
fun Media3Player(
    sourceUrl: String,
    title: String,
    modifier: Modifier = Modifier,
    onPlaybackError: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    var errorMessage by remember(sourceUrl) { mutableStateOf<String?>(null) }

    val parsedUri = remember(sourceUrl) { runCatching { Uri.parse(sourceUrl) }.getOrNull() }
    val validHttps = parsedUri?.scheme.equals("https", ignoreCase = true) &&
        !parsedUri?.host.isNullOrBlank()

    val player = remember(sourceUrl) {
        if (!validHttps) null else ExoPlayer.Builder(context).build().apply {
            val mediaItemBuilder = MediaItem.Builder().setUri(sourceUrl)
            if (sourceUrl.substringBefore('?').endsWith(".m3u8", ignoreCase = true)) {
                mediaItemBuilder.setMimeType("application/x-mpegURL")
            }
            setMediaItem(mediaItemBuilder.build())
            playWhenReady = false
            prepare()
        }
    }

    DisposableEffect(player) {
        if (player == null) {
            errorMessage = "La fuente debe ser una URL HTTPS válida."
            onDispose { }
        } else {
            val listener = object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    val message = error.errorCodeName.ifBlank { "Error de reproducción" }
                    errorMessage = message
                    onPlaybackError?.invoke(message)
                }
            }
            player.addListener(listener)
            onDispose {
                player.removeListener(listener)
                player.release()
            }
        }
    }

    LaunchedEffect(player) {
        errorMessage = if (player == null) "Fuente no válida o insegura." else null
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (player != null) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { viewContext ->
                    PlayerView(viewContext).apply {
                        this.player = player
                        this.useController = true
                        this.keepScreenOn = true
                        this.contentDescription = title
                    }
                },
                update = { it.player = player }
            )
        } else {
            Text(errorMessage ?: "No se puede reproducir esta fuente.", color = MaterialTheme.colorScheme.error)
        }
        if (errorMessage != null && player != null) {
            Text(errorMessage!!, color = MaterialTheme.colorScheme.error)
        }
    }
}
