package com.solractabmx.solracplay.catalog

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Normalized offline catalog. Kept separate from the history/favorites database
 * so catalog schema changes cannot erase a user's personal library.
 */
class CatalogDatabase private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "solracplay_catalog.db", null, 5) {

    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE catalog_items (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                original_title TEXT NOT NULL DEFAULT '',
                kind TEXT NOT NULL,
                synopsis TEXT NOT NULL DEFAULT '',
                year INTEGER,
                country TEXT NOT NULL DEFAULT '',
                language TEXT NOT NULL DEFAULT '',
                genres TEXT NOT NULL DEFAULT '',
                poster_url TEXT,
                backdrop_url TEXT,
                duration_minutes INTEGER,
                parent_series_id TEXT,
                provider_id TEXT NOT NULL DEFAULT '',
                provider_page_url TEXT,
                updated_at INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE catalog_seasons (
                id TEXT PRIMARY KEY,
                series_id TEXT NOT NULL,
                season_number INTEGER NOT NULL,
                title TEXT NOT NULL DEFAULT '',
                synopsis TEXT NOT NULL DEFAULT '',
                year INTEGER,
                UNIQUE(series_id, season_number),
                FOREIGN KEY(series_id) REFERENCES catalog_items(id) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE catalog_episodes (
                id TEXT PRIMARY KEY,
                series_id TEXT NOT NULL,
                season_id TEXT NOT NULL,
                episode_number INTEGER NOT NULL,
                title TEXT NOT NULL,
                synopsis TEXT NOT NULL DEFAULT '',
                duration_minutes INTEGER,
                release_date TEXT,
                provider_page_url TEXT,
                UNIQUE(season_id, episode_number),
                FOREIGN KEY(series_id) REFERENCES catalog_items(id) ON DELETE CASCADE,
                FOREIGN KEY(season_id) REFERENCES catalog_seasons(id) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE catalog_sources (
                id TEXT PRIMARY KEY,
                media_id TEXT NOT NULL,
                provider_name TEXT NOT NULL,
                page_url TEXT NOT NULL,
                stream_url TEXT,
                license_name TEXT NOT NULL DEFAULT 'No especificada',
                license_url TEXT,
                attribution TEXT,
                rights_status TEXT NOT NULL DEFAULT 'REVIEW_REQUIRED',
                checked_at INTEGER,
                playable INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY(media_id) REFERENCES catalog_items(id) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE catalog_credits (
                id TEXT PRIMARY KEY,
                media_id TEXT NOT NULL,
                name TEXT NOT NULL,
                role TEXT NOT NULL DEFAULT 'Cast',
                character TEXT,
                sort_order INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY(media_id) REFERENCES catalog_items(id) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX catalog_title_idx ON catalog_items(title COLLATE NOCASE)")
        db.execSQL("CREATE INDEX catalog_kind_year_idx ON catalog_items(kind, year)")
        db.execSQL("CREATE INDEX catalog_series_idx ON catalog_seasons(series_id, season_number)")
        db.execSQL("CREATE INDEX catalog_episode_idx ON catalog_episodes(season_id, episode_number)")
        db.execSQL("CREATE INDEX catalog_source_media_idx ON catalog_sources(media_id)")
        createMetadataProvenanceTable(db)
        createEpisodeProgressTable(db)
        createEpisodeSourcesTable(db)
        addSourceTransportStatus(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) createMetadataProvenanceTable(db)
        if (oldVersion < 3) createEpisodeProgressTable(db)
        if (oldVersion < 4) createEpisodeSourcesTable(db)
        if (oldVersion < 5) addSourceTransportStatus(db)
    }

    private fun addSourceTransportStatus(db: SQLiteDatabase) {
        db.execSQL("ALTER TABLE catalog_sources ADD COLUMN transport_status TEXT NOT NULL DEFAULT 'UNKNOWN'")
        db.execSQL("ALTER TABLE catalog_episode_sources ADD COLUMN transport_status TEXT NOT NULL DEFAULT 'UNKNOWN'")
    }

    private fun createEpisodeSourcesTable(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS catalog_episode_sources (
                id TEXT PRIMARY KEY,
                episode_id TEXT NOT NULL,
                provider_name TEXT NOT NULL,
                page_url TEXT NOT NULL,
                stream_url TEXT,
                license_name TEXT NOT NULL DEFAULT 'No especificada',
                license_url TEXT,
                attribution TEXT,
                rights_status TEXT NOT NULL DEFAULT 'REVIEW_REQUIRED',
                checked_at INTEGER,
                playable INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY(episode_id) REFERENCES catalog_episodes(id) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS catalog_episode_source_idx ON catalog_episode_sources(episode_id)")
    }

    private fun createEpisodeProgressTable(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS episode_playback_progress (
                episode_id TEXT PRIMARY KEY,
                series_id TEXT NOT NULL,
                position_ms INTEGER NOT NULL DEFAULT 0,
                duration_ms INTEGER NOT NULL DEFAULT 0,
                completed INTEGER NOT NULL DEFAULT 0,
                last_watched_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                FOREIGN KEY(series_id) REFERENCES catalog_items(id) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS episode_progress_series_idx ON episode_playback_progress(series_id, last_watched_at DESC)")
        db.execSQL("CREATE INDEX IF NOT EXISTS episode_progress_recent_idx ON episode_playback_progress(last_watched_at DESC)")
    }

    private fun createMetadataProvenanceTable(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS catalog_metadata_provenance (
                id TEXT PRIMARY KEY,
                media_id TEXT NOT NULL,
                provider_name TEXT NOT NULL,
                external_id TEXT NOT NULL,
                source_url TEXT NOT NULL,
                license_name TEXT NOT NULL,
                license_url TEXT NOT NULL,
                attribution TEXT NOT NULL,
                retrieved_at INTEGER NOT NULL,
                FOREIGN KEY(media_id) REFERENCES catalog_items(id) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS catalog_metadata_media_idx ON catalog_metadata_provenance(media_id)")
    }

    fun saveItem(item: CatalogItem) {
        val values = ContentValues().apply {
            put("id", item.id)
            put("title", item.title)
            put("original_title", item.originalTitle)
            put("kind", item.kind.wireValue)
            put("synopsis", item.synopsis)
            putNullable("year", item.year)
            put("country", item.country)
            put("language", item.language)
            put("genres", item.genres.distinct().joinToString("|"))
            putNullable("poster_url", item.posterUrl)
            putNullable("backdrop_url", item.backdropUrl)
            putNullable("duration_minutes", item.durationMinutes)
            putNullable("parent_series_id", item.parentSeriesId)
            put("provider_id", item.providerId)
            putNullable("provider_page_url", item.providerPageUrl)
            put("updated_at", item.updatedAt)
        }
        val db = writableDatabase
        db.insertWithOnConflict("catalog_items", null, values, SQLiteDatabase.CONFLICT_IGNORE)
        db.update("catalog_items", values, "id=?", arrayOf(item.id))
    }

    fun saveSeason(season: CatalogSeason) {
        val values = ContentValues().apply {
            put("id", season.id)
            put("series_id", season.seriesId)
            put("season_number", season.seasonNumber)
            put("title", season.title)
            put("synopsis", season.synopsis)
            putNullable("year", season.year)
        }
        val db = writableDatabase
        db.insertWithOnConflict("catalog_seasons", null, values, SQLiteDatabase.CONFLICT_IGNORE)
        db.update("catalog_seasons", values, "id=?", arrayOf(season.id))
    }

    fun saveEpisode(episode: CatalogEpisode) {
        val values = ContentValues().apply {
            put("id", episode.id)
            put("series_id", episode.seriesId)
            put("season_id", episode.seasonId)
            put("episode_number", episode.episodeNumber)
            put("title", episode.title)
            put("synopsis", episode.synopsis)
            putNullable("duration_minutes", episode.durationMinutes)
            putNullable("release_date", episode.releaseDate)
            putNullable("provider_page_url", episode.providerPageUrl)
        }
        val db = writableDatabase
        // Updating an existing episode in place preserves its child source rows.
        db.insertWithOnConflict("catalog_episodes", null, values, SQLiteDatabase.CONFLICT_IGNORE)
        db.update("catalog_episodes", values, "id=?", arrayOf(episode.id))
    }

    fun saveSource(source: CatalogSource) {
        // A source cannot become playable unless its rights status was explicitly verified.
        val rightsVerified = source.rightsStatus in setOf(
            RightsStatus.VERIFIED_PUBLIC_DOMAIN,
            RightsStatus.VERIFIED_OPEN_LICENSE,
            RightsStatus.AUTHORIZED_PROVIDER
        )
        val secureEvidence = source.pageUrl.startsWith("https://", ignoreCase = true) &&
            source.licenseName.isNotBlank() &&
            source.licenseUrl?.startsWith("https://", ignoreCase = true) == true &&
            source.streamUrl?.startsWith("https://", ignoreCase = true) == true &&
            source.checkedAt != null
        val transportOnline = source.transportStatus == "ONLINE"
        val canPlay = source.playable && rightsVerified && secureEvidence && transportOnline
        val values = ContentValues().apply {
            put("id", source.id)
            put("media_id", source.mediaId)
            put("provider_name", source.providerName)
            put("page_url", source.pageUrl)
            putNullable("stream_url", source.streamUrl)
            put("license_name", source.licenseName)
            putNullable("license_url", source.licenseUrl)
            putNullable("attribution", source.attribution)
            put("rights_status", source.rightsStatus.wireValue)
            putNullable("checked_at", source.checkedAt)
            put("playable", if (canPlay) 1 else 0)
            put("transport_status", source.transportStatus)
        }
        writableDatabase.insertWithOnConflict(
            "catalog_sources", null, values, SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    /**
     * Saves a complete series metadata snapshot atomically. If any row fails,
     * SQLite rolls back the item, seasons, episodes, credits and provenance together.
     */
    fun saveSeriesBundle(
        item: CatalogItem,
        seasons: List<CatalogSeason>,
        episodes: List<CatalogEpisode>,
        credits: List<CatalogCredit>,
        provenance: CatalogMetadataProvenance
    ) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            // Upsert stable TVmaze IDs first so unchanged episode rows and their
            // manually registered source records survive metadata refreshes.
            db.delete(
                "catalog_credits",
                "media_id=? AND id LIKE ?",
                arrayOf(item.id, "${item.id}:tvmaze:%")
            )
            db.delete(
                "catalog_metadata_provenance",
                "media_id=? AND provider_name=?",
                arrayOf(item.id, "TVmaze")
            )
            saveItem(item)
            seasons.forEach(::saveSeason)
            episodes.forEach(::saveEpisode)

            val episodeIds = episodes.map { it.id }.distinct()
            if (episodeIds.isEmpty()) {
                db.delete("catalog_episodes", "series_id=? AND id LIKE 'tvmaze:episode:%'", arrayOf(item.id))
            } else {
                val placeholders = episodeIds.joinToString(",") { "?" }
                val args = arrayOf(item.id) + episodeIds.toTypedArray()
                db.delete(
                    "catalog_episodes",
                    "series_id=? AND id LIKE 'tvmaze:episode:%' AND id NOT IN ($placeholders)",
                    args
                )
            }

            val seasonIds = seasons.map { it.id }.distinct()
            if (seasonIds.isEmpty()) {
                db.delete("catalog_seasons", "series_id=? AND id LIKE 'tvmaze:season:%'", arrayOf(item.id))
            } else {
                val placeholders = seasonIds.joinToString(",") { "?" }
                val args = arrayOf(item.id) + seasonIds.toTypedArray()
                db.delete(
                    "catalog_seasons",
                    "series_id=? AND id LIKE 'tvmaze:season:%' AND id NOT IN ($placeholders)",
                    args
                )
            }

            credits.forEach(::saveCredit)
            saveMetadataProvenance(provenance)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun saveMetadataProvenance(record: CatalogMetadataProvenance) {
        val values = ContentValues().apply {
            put("id", record.id)
            put("media_id", record.mediaId)
            put("provider_name", record.providerName)
            put("external_id", record.externalId)
            put("source_url", record.sourceUrl)
            put("license_name", record.licenseName)
            put("license_url", record.licenseUrl)
            put("attribution", record.attribution)
            put("retrieved_at", record.retrievedAt)
        }
        writableDatabase.insertWithOnConflict(
            "catalog_metadata_provenance", null, values, SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun getMetadataProvenance(mediaId: String): List<CatalogMetadataProvenance> {
        val result = mutableListOf<CatalogMetadataProvenance>()
        readableDatabase.query(
            "catalog_metadata_provenance", null, "media_id=?", arrayOf(mediaId),
            null, null, "retrieved_at DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) result += CatalogMetadataProvenance(
                id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
                mediaId = cursor.getString(cursor.getColumnIndexOrThrow("media_id")),
                providerName = cursor.getString(cursor.getColumnIndexOrThrow("provider_name")),
                externalId = cursor.getString(cursor.getColumnIndexOrThrow("external_id")),
                sourceUrl = cursor.getString(cursor.getColumnIndexOrThrow("source_url")),
                licenseName = cursor.getString(cursor.getColumnIndexOrThrow("license_name")),
                licenseUrl = cursor.getString(cursor.getColumnIndexOrThrow("license_url")),
                attribution = cursor.getString(cursor.getColumnIndexOrThrow("attribution")),
                retrievedAt = cursor.getLong(cursor.getColumnIndexOrThrow("retrieved_at"))
            )
        }
        return result
    }

    fun saveCredit(credit: CatalogCredit) {
        val values = ContentValues().apply {
            put("id", credit.id)
            put("media_id", credit.mediaId)
            put("name", credit.name)
            put("role", credit.role)
            putNullable("character", credit.character)
            put("sort_order", credit.sortOrder)
        }
        writableDatabase.insertWithOnConflict(
            "catalog_credits", null, values, SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun search(filter: CatalogFilter): List<CatalogItem> {
        val clauses = mutableListOf<String>()
        val args = mutableListOf<String>()
        val term = filter.text.trim()
        if (term.isNotEmpty()) {
            clauses += "(title LIKE ? OR original_title LIKE ? OR synopsis LIKE ?)"
            val pattern = "%$term%"
            args += pattern; args += pattern; args += pattern
        }
        filter.kind?.let { clauses += "kind=?"; args += it.wireValue }
        filter.year?.let { clauses += "year=?"; args += it.toString() }
        filter.country?.takeIf { it.isNotBlank() }?.let { clauses += "country LIKE ?"; args += "%$it%" }
        filter.language?.takeIf { it.isNotBlank() }?.let { clauses += "language LIKE ?"; args += "%$it%" }
        filter.genre?.takeIf { it.isNotBlank() }?.let { clauses += "genres LIKE ?"; args += "%$it%" }
        val selection = clauses.takeIf { it.isNotEmpty() }?.joinToString(" AND ")
        val result = mutableListOf<CatalogItem>()
        readableDatabase.query(
            "catalog_items", null, selection, args.toTypedArray(), null, null,
            "updated_at DESC, title COLLATE NOCASE ASC",
            filter.limit.coerceIn(1, 500).toString()
        ).use { cursor ->
            while (cursor.moveToNext()) result += cursor.toCatalogItem()
        }
        return if (term.isBlank()) result else result.sortedWith(
            compareBy<CatalogItem> {
                when {
                    it.title.equals(term, ignoreCase = true) -> 0
                    it.title.startsWith(term, ignoreCase = true) -> 1
                    it.title.contains(term, ignoreCase = true) -> 2
                    it.originalTitle.contains(term, ignoreCase = true) -> 3
                    else -> 4
                }
            }.thenByDescending { it.updatedAt }
        )
    }

    fun getItemsByIds(ids: List<String>): List<CatalogItem> {
        if (ids.isEmpty()) return emptyList()
        val safeIds = ids.distinct().take(200)
        val placeholders = safeIds.joinToString(",") { "?" }
        val result = mutableListOf<CatalogItem>()
        readableDatabase.query(
            "catalog_items", null, "id IN ($placeholders)",
            safeIds.toTypedArray(), null, null, "updated_at DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) result += cursor.toCatalogItem()
        }
        return result
    }

    fun getSeasons(seriesId: String): List<CatalogSeason> {
        val result = mutableListOf<CatalogSeason>()
        readableDatabase.query(
            "catalog_seasons", null, "series_id=?", arrayOf(seriesId),
            null, null, "season_number ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) result += CatalogSeason(
                id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
                seriesId = cursor.getString(cursor.getColumnIndexOrThrow("series_id")),
                seasonNumber = cursor.getInt(cursor.getColumnIndexOrThrow("season_number")),
                title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
                synopsis = cursor.getString(cursor.getColumnIndexOrThrow("synopsis")),
                year = cursor.getNullableInt("year")
            )
        }
        return result
    }

    fun getEpisodes(seasonId: String): List<CatalogEpisode> {
        val result = mutableListOf<CatalogEpisode>()
        readableDatabase.query(
            "catalog_episodes", null, "season_id=?", arrayOf(seasonId),
            null, null, "episode_number ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) result += CatalogEpisode(
                id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
                seriesId = cursor.getString(cursor.getColumnIndexOrThrow("series_id")),
                seasonId = cursor.getString(cursor.getColumnIndexOrThrow("season_id")),
                episodeNumber = cursor.getInt(cursor.getColumnIndexOrThrow("episode_number")),
                title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
                synopsis = cursor.getString(cursor.getColumnIndexOrThrow("synopsis")),
                durationMinutes = cursor.getNullableInt("duration_minutes"),
                releaseDate = cursor.getString(cursor.getColumnIndexOrThrow("release_date")),
                providerPageUrl = cursor.getString(cursor.getColumnIndexOrThrow("provider_page_url"))
            )
        }
        return result
    }

    /**
     * Stores progress for an episode. Episode IDs are stable provider IDs; no
     * episode FK is used so a refreshed metadata snapshot preserves progress.
     */
    fun saveEpisodeProgress(progress: EpisodePlaybackProgress) {
        val now = System.currentTimeMillis()
        val values = ContentValues().apply {
            put("episode_id", progress.episodeId)
            put("series_id", progress.seriesId)
            put("position_ms", progress.positionMs.coerceAtLeast(0L))
            put("duration_ms", progress.durationMs.coerceAtLeast(0L))
            put("completed", if (progress.completed) 1 else 0)
            put("last_watched_at", progress.lastWatchedAt)
            put("updated_at", now)
        }
        writableDatabase.insertWithOnConflict(
            "episode_playback_progress", null, values, SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun getEpisodeProgress(episodeId: String): EpisodePlaybackProgress? {
        readableDatabase.query(
            "episode_playback_progress", null, "episode_id=?", arrayOf(episodeId),
            null, null, null, "1"
        ).use { cursor ->
            if (!cursor.moveToFirst()) return null
            return cursor.toEpisodePlaybackProgress()
        }
    }

    fun getSeriesProgress(seriesId: String): List<EpisodePlaybackProgress> {
        val result = mutableListOf<EpisodePlaybackProgress>()
        readableDatabase.query(
            "episode_playback_progress", null, "series_id=?", arrayOf(seriesId),
            null, null, "last_watched_at DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) result += cursor.toEpisodePlaybackProgress()
        }
        return result
    }

    fun getRecentEpisodeProgress(limit: Int = 8): List<EpisodePlaybackProgress> {
        val result = mutableListOf<EpisodePlaybackProgress>()
        readableDatabase.query(
            "episode_playback_progress", null, null, null,
            null, null, "last_watched_at DESC", limit.coerceIn(1, 50).toString()
        ).use { cursor ->
            while (cursor.moveToNext()) result += cursor.toEpisodePlaybackProgress()
        }
        return result
    }

    fun clearEpisodeProgress(episodeId: String) {
        writableDatabase.delete(
            "episode_playback_progress", "episode_id=?", arrayOf(episodeId)
        )
    }

    fun saveEpisodeSource(source: CatalogSource) {
        val rightsVerified = source.rightsStatus in setOf(
            RightsStatus.VERIFIED_PUBLIC_DOMAIN,
            RightsStatus.VERIFIED_OPEN_LICENSE,
            RightsStatus.AUTHORIZED_PROVIDER
        )
        val secureEvidence = source.pageUrl.startsWith("https://", ignoreCase = true) &&
            source.licenseName.isNotBlank() &&
            source.licenseUrl?.startsWith("https://", ignoreCase = true) == true &&
            source.streamUrl?.startsWith("https://", ignoreCase = true) == true &&
            source.checkedAt != null
        val values = ContentValues().apply {
            put("id", source.id)
            put("episode_id", source.mediaId)
            put("provider_name", source.providerName)
            put("page_url", source.pageUrl)
            putNullable("stream_url", source.streamUrl)
            put("license_name", source.licenseName)
            putNullable("license_url", source.licenseUrl)
            putNullable("attribution", source.attribution)
            put("rights_status", source.rightsStatus.wireValue)
            putNullable("checked_at", source.checkedAt)
            put("playable", if (source.playable && rightsVerified && secureEvidence && source.transportStatus == "ONLINE") 1 else 0)
            put("transport_status", source.transportStatus)
        }
        writableDatabase.insertWithOnConflict(
            "catalog_episode_sources", null, values, SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun getEpisodeSources(episodeId: String): List<CatalogSource> {
        val result = mutableListOf<CatalogSource>()
        readableDatabase.query(
            "catalog_episode_sources", null, "episode_id=?", arrayOf(episodeId),
            null, null, "checked_at DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) result += CatalogSource(
                id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
                mediaId = cursor.getString(cursor.getColumnIndexOrThrow("episode_id")),
                providerName = cursor.getString(cursor.getColumnIndexOrThrow("provider_name")),
                pageUrl = cursor.getString(cursor.getColumnIndexOrThrow("page_url")),
                streamUrl = cursor.getString(cursor.getColumnIndexOrThrow("stream_url")),
                licenseName = cursor.getString(cursor.getColumnIndexOrThrow("license_name")),
                licenseUrl = cursor.getString(cursor.getColumnIndexOrThrow("license_url")),
                attribution = cursor.getString(cursor.getColumnIndexOrThrow("attribution")),
                rightsStatus = runCatching {
                    RightsStatus.valueOf(cursor.getString(cursor.getColumnIndexOrThrow("rights_status")))
                }.getOrDefault(RightsStatus.REVIEW_REQUIRED),
                checkedAt = cursor.getNullableLong("checked_at"),
                playable = cursor.getInt(cursor.getColumnIndexOrThrow("playable")) == 1,
                transportStatus = cursor.getString(cursor.getColumnIndexOrThrow("transport_status"))
            )
        }
        return result
    }

    fun getSources(mediaId: String): List<CatalogSource> {
        val result = mutableListOf<CatalogSource>()
        readableDatabase.query(
            "catalog_sources", null, "media_id=?", arrayOf(mediaId),
            null, null, "checked_at DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) result += CatalogSource(
                id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
                mediaId = cursor.getString(cursor.getColumnIndexOrThrow("media_id")),
                providerName = cursor.getString(cursor.getColumnIndexOrThrow("provider_name")),
                pageUrl = cursor.getString(cursor.getColumnIndexOrThrow("page_url")),
                streamUrl = cursor.getString(cursor.getColumnIndexOrThrow("stream_url")),
                licenseName = cursor.getString(cursor.getColumnIndexOrThrow("license_name")),
                licenseUrl = cursor.getString(cursor.getColumnIndexOrThrow("license_url")),
                attribution = cursor.getString(cursor.getColumnIndexOrThrow("attribution")),
                rightsStatus = runCatching {
                    RightsStatus.valueOf(cursor.getString(cursor.getColumnIndexOrThrow("rights_status")))
                }.getOrDefault(RightsStatus.REVIEW_REQUIRED),
                checkedAt = cursor.getNullableLong("checked_at"),
                playable = cursor.getInt(cursor.getColumnIndexOrThrow("playable")) == 1,
                transportStatus = cursor.getString(cursor.getColumnIndexOrThrow("transport_status"))
            )
        }
        return result
    }

    /**
     * Refreshes transport health without ever granting rights. A failed check
     * disables playback immediately; a successful later check may restore
     * technical eligibility only when explicit rights and legal evidence remain complete.
     */
    fun updateSourceHealth(sourceId: String, episodeSource: Boolean, transportHealthy: Boolean) {
        val current = if (episodeSource) {
            val episodeId = readableDatabase.query(
                "catalog_episode_sources", arrayOf("episode_id"),
                "id=?", arrayOf(sourceId), null, null, null, "1"
            ).use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
            episodeId?.let { getEpisodeSources(it).firstOrNull { source -> source.id == sourceId } }
        } else {
            val mediaId = readableDatabase.query(
                "catalog_sources", arrayOf("media_id"),
                "id=?", arrayOf(sourceId), null, null, null, "1"
            ).use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
            mediaId?.let { getSources(it).firstOrNull { source -> source.id == sourceId } }
        } ?: return

        val rightsVerified = current.rightsStatus in setOf(
            RightsStatus.VERIFIED_PUBLIC_DOMAIN,
            RightsStatus.VERIFIED_OPEN_LICENSE,
            RightsStatus.AUTHORIZED_PROVIDER
        )
        val evidenceComplete = current.pageUrl.startsWith("https://", true) &&
            current.licenseUrl?.startsWith("https://", true) == true &&
            current.streamUrl?.startsWith("https://", true) == true &&
            current.licenseName.isNotBlank()
        val keepPlayable = transportHealthy && rightsVerified && evidenceComplete
        val values = ContentValues().apply {
            put("checked_at", System.currentTimeMillis())
            put("playable", if (keepPlayable) 1 else 0)
            put("transport_status", if (transportHealthy) "ONLINE" else "OFFLINE")
        }
        writableDatabase.update(
            if (episodeSource) "catalog_episode_sources" else "catalog_sources",
            values, "id=?", arrayOf(sourceId)
        )
    }

    /** Returns the locally indexed catalog entries for the source manager. */
    fun getAllItems(): List<CatalogItem> = search(CatalogFilter(limit = 500))

    /** Removes a source without touching the catalog item or episode metadata. */
    fun deleteSource(sourceId: String, episodeSource: Boolean) {
        writableDatabase.delete(
            if (episodeSource) "catalog_episode_sources" else "catalog_sources",
            "id=?",
            arrayOf(sourceId)
        )
    }

    fun getCredits(mediaId: String): List<CatalogCredit> {
        val result = mutableListOf<CatalogCredit>()
        readableDatabase.query(
            "catalog_credits", null, "media_id=?", arrayOf(mediaId),
            null, null, "sort_order ASC, name COLLATE NOCASE ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) result += CatalogCredit(
                id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
                mediaId = cursor.getString(cursor.getColumnIndexOrThrow("media_id")),
                name = cursor.getString(cursor.getColumnIndexOrThrow("name")),
                role = cursor.getString(cursor.getColumnIndexOrThrow("role")),
                character = cursor.getString(cursor.getColumnIndexOrThrow("character")),
                sortOrder = cursor.getInt(cursor.getColumnIndexOrThrow("sort_order"))
            )
        }
        return result
    }

    private fun android.content.ContentValues.putNullable(key: String, value: String?) {
        if (value == null) putNull(key) else put(key, value)
    }
    private fun android.content.ContentValues.putNullable(key: String, value: Int?) {
        if (value == null) putNull(key) else put(key, value)
    }
    private fun android.content.ContentValues.putNullable(key: String, value: Long?) {
        if (value == null) putNull(key) else put(key, value)
    }

    private fun android.database.Cursor.toEpisodePlaybackProgress() = EpisodePlaybackProgress(
        episodeId = getString(getColumnIndexOrThrow("episode_id")),
        seriesId = getString(getColumnIndexOrThrow("series_id")),
        positionMs = getLong(getColumnIndexOrThrow("position_ms")),
        durationMs = getLong(getColumnIndexOrThrow("duration_ms")),
        completed = getInt(getColumnIndexOrThrow("completed")) == 1,
        lastWatchedAt = getLong(getColumnIndexOrThrow("last_watched_at")),
        updatedAt = getLong(getColumnIndexOrThrow("updated_at"))
    )

    private fun android.database.Cursor.getNullableInt(column: String): Int? {
        val index = getColumnIndexOrThrow(column)
        return if (isNull(index)) null else getInt(index)
    }
    private fun android.database.Cursor.getNullableLong(column: String): Long? {
        val index = getColumnIndexOrThrow(column)
        return if (isNull(index)) null else getLong(index)
    }
    private fun android.database.Cursor.toCatalogItem() = CatalogItem(
        id = getString(getColumnIndexOrThrow("id")),
        title = getString(getColumnIndexOrThrow("title")),
        originalTitle = getString(getColumnIndexOrThrow("original_title")),
        kind = MediaKind.from(getString(getColumnIndexOrThrow("kind"))),
        synopsis = getString(getColumnIndexOrThrow("synopsis")),
        year = getNullableInt("year"),
        country = getString(getColumnIndexOrThrow("country")),
        language = getString(getColumnIndexOrThrow("language")),
        genres = getString(getColumnIndexOrThrow("genres")).split("|").filter { it.isNotBlank() },
        posterUrl = getString(getColumnIndexOrThrow("poster_url")),
        backdropUrl = getString(getColumnIndexOrThrow("backdrop_url")),
        durationMinutes = getNullableInt("duration_minutes"),
        parentSeriesId = getString(getColumnIndexOrThrow("parent_series_id")),
        providerId = getString(getColumnIndexOrThrow("provider_id")),
        providerPageUrl = getString(getColumnIndexOrThrow("provider_page_url")),
        updatedAt = getLong(getColumnIndexOrThrow("updated_at"))
    )

    companion object {
        @Volatile private var instance: CatalogDatabase? = null
        fun get(context: Context): CatalogDatabase = instance ?: synchronized(this) {
            instance ?: CatalogDatabase(context).also { instance = it }
        }
    }
}
