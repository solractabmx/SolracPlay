package com.solractabmx.solracplay.sources

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.solractabmx.solracplay.catalog.CatalogDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Periodically rechecks transport/MIME health for stored sources.
 * It can disable a previously playable source when it fails, but can never
 * grant playback rights or promote a review-only source.
 */
class SourceHealthWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val db = CatalogDatabase.get(applicationContext)
            db.getAllItems().forEach { item ->
                db.getSources(item.id).forEach { source ->
                    val stream = source.streamUrl
                    val healthy = !stream.isNullOrBlank() &&
                        SourceCompatibilityChecker.check(stream).success
                    db.updateSourceHealth(source.id, episodeSource = false, transportHealthy = healthy)
                }
                if (item.kind.wireValue == "series") {
                    db.getSeasons(item.id).forEach { season ->
                        db.getEpisodes(season.id).forEach { episode ->
                            db.getEpisodeSources(episode.id).forEach { source ->
                                val stream = source.streamUrl
                                val healthy = !stream.isNullOrBlank() &&
                                    SourceCompatibilityChecker.check(stream).success
                                db.updateSourceHealth(source.id, episodeSource = true, transportHealthy = healthy)
                            }
                        }
                    }
                }
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
