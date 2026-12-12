package com.solractabmx.solracplay.playback

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import com.solractabmx.solracplay.catalog.CatalogDatabase
import com.solractabmx.solracplay.catalog.EpisodePlaybackProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    onPlaybackError: ((String) -> Unit)? = null,
    progressSeriesId: String? = null,
    progressEpisodeId: String? = null,
    rememberPosition: Boolean = true,
    startPlayback: Boolean = false,
    onProgressSaved: ((EpisodePlaybackProgress) -> Unit)? = null,
    onEpisodeEnded: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val persistenceScope = rememberCoroutineScope()
    val currentOnProgressSaved by rememberUpdatedState(onProgressSaved)
    val currentOnEpisodeEnded by rememberUpdatedState(onEpisodeEnded)
    var errorMessage by remember(sourceUrl) { mutableStateOf<String?>(null) }

    val parsedUri = remember(sourceUrl) { runCatching { Uri.parse(sourceUrl) }.getOrNull() }
    val validHttps = parsedUri?.scheme.equals("https", ignoreCase = true) &&
        !parsedUri?.host.isNullOrBlank()

    val player = remember(sourceUrl, progressSeriesId, progressEpisodeId, rememberPosition) {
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
    val shouldAutoStart = remember(player) { startPlayback }

    DisposableEffect(player) {
        if (player == null) {
            errorMessage = "La fuente debe ser una URL HTTPS válida."
            onDispose { }
        } else {
            fun persistProgress(completed: Boolean = false, waitForIo: Boolean = false) {
                val episodeId = progressEpisodeId
                val seriesId = progressSeriesId
                if (episodeId.isNullOrBlank() || seriesId.isNullOrBlank() || !rememberPosition) return
                val duration = player.duration.takeIf { it > 0L } ?: 0L
                val position = if (completed && duration > 0L) duration else player.currentPosition.coerceAtLeast(0L)
                if (position <= 0L && !completed) return
                val snapshot = EpisodePlaybackProgress(
                    episodeId = episodeId,
                    seriesId = seriesId,
                    positionMs = position,
                    durationMs = duration,
                    completed = completed,
                    lastWatchedAt = System.currentTimeMillis()
                )
                if (waitForIo) {
                    CatalogDatabase.get(context).saveEpisodeProgress(snapshot)
                    currentOnProgressSaved?.invoke(snapshot)
                } else {
                    persistenceScope.launch(Dispatchers.IO) {
                        CatalogDatabase.get(context).saveEpisodeProgress(snapshot)
                        withContext(Dispatchers.Main) { currentOnProgressSaved?.invoke(snapshot) }
                    }
                }
            }

            val listener = object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    val message = error.errorCodeName.ifBlank { "Error de reproducción" }
                    errorMessage = message
                    onPlaybackError?.invoke(message)
                    persistProgress()
                }

                override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                    if (!playWhenReady) persistProgress()
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        persistProgress(completed = true)
                        currentOnEpisodeEnded?.invoke()
                    }
                }
            }
            player.addListener(listener)
            onDispose {
                runCatching {
                    persistProgress(
                        completed = player.playbackState == Player.STATE_ENDED,
                        waitForIo = true
                    )
                }
                player.removeListener(listener)
                player.release()
            }
        }
    }

    LaunchedEffect(player, progressEpisodeId, progressSeriesId, rememberPosition) {
        errorMessage = if (player == null) "Fuente no válida o insegura." else null
        if (player != null) {
            val canRememberEpisode = rememberPosition &&
                !progressEpisodeId.isNullOrBlank() && !progressSeriesId.isNullOrBlank()
            if (canRememberEpisode) {
                val saved = withContext(Dispatchers.IO) {
                    CatalogDatabase.get(context).getEpisodeProgress(progressEpisodeId!!)
                }
                if (saved != null && !saved.completed && saved.positionMs > 0L) {
                    player.seekTo(saved.positionMs)
                }
            }
            if (shouldAutoStart) player.play()
            if (canRememberEpisode) {
                while (isActive && player.playbackState != Player.STATE_ENDED) {
                    delay(15_000L)
                    if (player.isPlaying && player.duration > 0L) {
                        val snapshot = EpisodePlaybackProgress(
                            episodeId = progressEpisodeId!!,
                            seriesId = progressSeriesId!!,
                            positionMs = player.currentPosition.coerceAtLeast(0L),
                            durationMs = player.duration.coerceAtLeast(0L),
                            completed = false,
                            lastWatchedAt = System.currentTimeMillis()
                        )
                        withContext(Dispatchers.IO) {
                            CatalogDatabase.get(context).saveEpisodeProgress(snapshot)
                        }
                        currentOnProgressSaved?.invoke(snapshot)
                    }
                }
            }
        }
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
