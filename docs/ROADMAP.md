# SolracPlay implementation roadmap

## Milestone 0.3.0 — local foundation
- Embedded Ktor CIO server bound to loopback only.
- Initial metadata connectors for Internet Archive and Wikimedia Commons.
- Local SQLite history and favorites.
- Persistent preferences for appearance, language choice, subtitles, preferred audio, autoplay, resume preference, and safe external navigation.
- Dark, light, and system theme selection.
- Local history and favorites management from the More screen.

## Milestone 0.3.1 — catalog foundation
- Unified Kotlin models for movies, series, documentaries, episodes, live channels, and collections.
- Separate SQLite catalog database with normalized item, season, episode, source, and credit tables.
- Local catalog filtering by title/synopsis, media kind, year, country, genre, and language.
- Source records retain license, attribution, review status, and an explicit playable flag.
- NASA Image and Video Library video metadata connector; results remain review-only.

## Milestone 0.4.0 — first catalog integration
- Search results cached in normalized local SQLite from an IO coroutine.
- Home shelves for continue exploring and locally ranked recommendations.
- Local combined filters for title/synopsis, kind, year, country, language, and genre.
- Poster artwork through Coil Compose.
- Detail screen reads saved credits, seasons, episodes, and per-source rights evidence.
- Exact-title and prefix matches rank ahead of broad substring matches.
- Catalog refresh updates parent rows without deleting related records.

## Milestone 0.5.0 — metadata enrichment foundation
- Added a Wikidata metadata provider to the embedded Android Ktor API.
- New `GET /api/metadata/search` endpoint returns multiple candidate entities rather than silently merging a possible match.
- Extracts original title, publication date, genres, countries, cast and directors when Wikidata has those claims.
- Resolves linked entity labels in Spanish with English fallback.
- Adds in-process 12-hour caching, serialized requests, bounded result counts, timeouts and response-size limits.
- Includes Wikidata entity URL and CC0 1.0 data attribution.
- Android detail screen now calls the local metadata endpoint and displays candidate matches for manual selection.
- Accepted metadata updates original title, year, country and genres; cast/director credits are saved locally.
- SQLite catalog schema v2 stores provider/entity ID, source URL, CC0 license and attribution for accepted metadata.
- Existing catalog databases migrate from v1 by adding the provenance table without replacing the user's catalog.
- The detail screen refreshes saved credits and provenance after applying a candidate.
- Metadata results do not create playback URLs or change source rights/playable state.

## Milestone 0.6.0 — real series catalog
- Added TVmaze as a dedicated series metadata provider through the embedded Ktor API.
- New `GET /api/series/search` endpoint returns multiple show candidates for manual selection.
- New `GET /api/series/details` endpoint retrieves show information, seasons, episodes, cast and crew from explicit TVmaze endpoints.
- The Series catalog search queries TVmaze and caches selected search results in the local catalog; the detail screen then lets the user select the correct TVmaze match before importing full details.
- Saves explicit TVmaze season and episode IDs as stable local IDs; episodes without explicit season/episode numbering are skipped.
- Imports season names, dates, episode names, summaries, runtime, air date, episode page URL, cast and crew.
- Updates the local series metadata and stores TVmaze provenance, source URL, CC BY-SA 4.0 license and attribution.
- Series, seasons, episodes, credits and provenance are saved in a single SQLite transaction; refreshing a TVmaze import replaces only TVmaze-owned rows.
- Uses six-hour in-process caching, serialized requests, response bounds, timeouts and one retry on HTTP 429.
- TVmaze metadata never creates playback URLs or changes rights/playable status.

## Milestone 0.7.0 — episode progress and continue watching
- Catalog SQLite schema v3 adds durable per-episode playback position, duration, completion state and last-watched timestamp.
- Progress is keyed by stable provider episode ID and references the parent series; it intentionally does not cascade when TVmaze refreshes episode metadata.
- Catalog SQLite schema v4 adds episode-specific source records with the same HTTPS, license URL, verified-rights and review-time gate as movie sources.
- Media3 restores saved episode position when the remember-position preference is enabled.
- Media3 checkpoints progress every 15 seconds during active playback and saves on pause, playback error, end and player disposal.
- The series detail screen displays per-episode progress, supports marking an episode watched/pending and resetting its progress.
- Series details show the last watched episode; the home screen adds a Continue Watching shelf for unfinished episodes.
- Only a source explicitly saved as playable after rights verification can expose an episode player. TVmaze metadata alone never creates a stream.

## Milestone 0.8.0 — next episode and autoplay
- The series detail screen resolves the ordered episode sequence from saved season and episode numbers.
- Manual next-episode navigation skips episodes without an individually verified playable source.
- Media3 reports the end-of-item event to the series detail screen.
- The existing `autoPlayNext` preference now controls whether the player automatically advances when the current episode ends.
- When autoplay is disabled, the current player remains ended and the user can still choose the visible next-episode action.
- Selecting the next episode manually starts that episode immediately; automatic transitions also start playback.
- No playback URL is derived from TVmaze metadata and no rights state is inferred from episode order.

## Milestone 0.9.0 — audiovisual source manager
- Added a local source-management screen under More → Audiovisual sources.
- Register a source against a movie/catalog item or an individual TV episode.
- Store provider, source page, direct stream URL, license name and URL, attribution, rights status and technical check timestamp.
- Add bounded HTTPS compatibility check using HEAD, with a one-byte range GET fallback only when HEAD is unsupported.
- Reject redirects and non-audiovisual MIME responses; never execute external HTML pages.
- A technical pass does not establish rights. Playback remains disabled unless rights status is manually marked as verified and all HTTPS evidence fields are present.
- Existing SQLite schema v4 already contains separate source tables for movies/catalog items and episodes; no destructive migration was needed.
- Source records can be removed from the local manager.
- No build or device tests have been run; compilation remains deferred as requested.

## Milestone 0.10.0 — source health monitoring and link-only review
- Added a WorkManager periodic check every 24 hours with a connected-network constraint and a manual scan in the source manager.
- Rechecks HTTPS response and audiovisual MIME without following redirects.
- SQLite schema v5 stores transport status (UNKNOWN/ONLINE/OFFLINE) separately from rights status.
- A failed technical recheck disables a previously playable source; a successful recheck never grants rights or promotes a review-only source.
- Unverified/review-required sources expose only external origin/direct links. They are never passed to Media3.
- No app compilation or device tests have been run; build validation remains deferred as requested.

## Next implementation
1. Add candidate validation that compares title and year before recommending a match; keep manual confirmation.
2. Persist a durable metadata response cache with expiry and explicit refresh.
3. Add provider-level pagination, cancellation and deduplication by provider ID.
4. Populate season/episode relations only from explicit provider identifiers; never infer them from title similarity.
5. Add editorial review tools for individual source rights and playback compatibility.
6. Improve recommendations with user-controlled signals and richer verified catalog data.

## Playback milestone
- Only enable playback for an individually reviewed and compatible source.
- Prefer direct HTTPS playback through Media3; do not proxy the full video through Ktor.
- Resume position for series episodes is implemented in 0.7.0; next-episode navigation and preference-controlled autoplay are implemented in 0.8.0. Add audio/subtitle selection, playback speed, and richer error recovery.
- Treat external HTML pages as links, not as trusted video streams. Do not execute page scripts or pop-ups inside the player.

## Experience milestone
- Localized Android string resources for Spanish and English, with device-language fallback.
- Home recommendations from locally saved preferences and verified catalog data.
- Documentaries, animation, classics, live TV, and other categories.
- Search filters, sorting, watch history, favorites, and continue-watching shelves.

## Validation
The user requested to defer compilation until the project has a fuller feature set. Continue implementation in coherent milestones, keep documentation current, and do not claim the app builds until a later explicit build/test pass.


### 0.11.0 — Relevancia y límites de confianza en descubrimiento
- Ordenar resultados por coincidencia de título y sinopsis, de forma determinista.
- Evitar IDs repetidos dentro de una búsqueda.
- Tratar la puntuación como relevancia textual únicamente; nunca como verificación de derechos.
- Forzar en el cliente `REVIEW_REQUIRED` y `playable=false` para resultados provenientes del servicio de descubrimiento.
- Admitir URLs externas de página y póster solo bajo HTTPS y sin credenciales embebidas.
- Pendiente: enriquecer cada candidato con identificadores externos y evidencia de licencia a nivel de elemento; mantener la revisión manual.


### 0.12.0 — Registro unificado de proveedores
- Registro Android central con ID, categoría, endpoints, atribución, límites y habilitación por proveedor.
- Endpoint local `GET /api/discovery/providers` para inspeccionar el inventario.
- Consultas de Internet Archive, Wikimedia Commons y NASA sujetas al registro.
- Adaptador de descubrimiento IPTV-org México, sin entregar URLs de stream al reproductor.
- TVmaze queda declarado como proveedor separado de metadatos de series.
- Pendiente: pantalla de administración de proveedores con preferencias persistentes por dispositivo, validación de atribución por asset y pruebas automatizadas de adaptadores.

## Milestone 0.13.0 — provider control center
- Added a Compose provider manager screen under More options.
- Provider enabled/disabled state and result limits persist locally with SharedPreferences.
- Per-provider limits are enforced by Internet Archive, Wikimedia Commons, NASA Media Library and IPTV-org discovery adapters.
- Local provider inventory endpoint reports effective settings, defaults and maximum allowed limits.
- Reset controls restore each provider's declared defaults.
- Provider toggles only affect metadata discovery; they never change item rights or playback eligibility.
- Build and runtime validation intentionally deferred until the planned integration pass.

## Milestone 0.14.0 — provider diagnostics
- Added persistent local diagnostic records for each registered provider.
- Real discovery requests record latency, result count, last status, request count, success count and latest error.
- Added `GET /api/discovery/diagnostics` to the loopback API.
- Provider manager displays per-provider status, timestamp, latency, results, success rate and last error.
- Users can refresh the displayed snapshot or clear diagnostic history per provider or globally.
- Disabled TVmaze requests are marked PAUSED, not as connectivity failures.
- Diagnostics describe metadata catalog requests only; they do not probe playback streams or change rights.
- Compilation and runtime validation remain deferred to the planned final integration pass.


## Milestone 0.15.0 — intelligent source selection
- Combine text relevance with a conservative provider-quality signal derived from real catalog diagnostics.
- Require at least three recorded requests before provider history influences ranking; unknown/new providers keep a neutral score.
- Use success rate and observed response duration as a limited 15% ranking component; text relevance remains 85%.
- Deduplicate cross-provider candidates by normalized title, four-digit year and media type. When year is absent, retain provider IDs to avoid collapsing remakes or unrelated editions.
- Expose a short `rankingReason` explanation on each candidate.
- Force `REVIEW_REQUIRED` and `playable=false` after ranking; provider performance never establishes rights or stream compatibility.
- Android versionCode 9 / versionName 0.15.0. Compilation and device validation remain deferred.


## Milestone 0.16.0 — local metadata cache
- Add a bounded private SharedPreferences cache for discovery metadata, keyed by discovery type and normalized query.
- Fresh cache lifetime: 6 hours. Stale fallback lifetime: up to 7 days. Retain at most 40 recent query entries.
- Normal search reads fresh cache first; the explicit Refresh action bypasses it and requests the network.
- If refresh/network fails, return a stale cached result with a visible warning when one exists.
- Cache only catalogue metadata and provenance fields; never store stream URLs or playback authorization.
- Force cached records to REVIEW_REQUIRED and playable=false.
- Android versionCode 10 / versionName 0.16.0. Compilation and device validation remain deferred.


## Milestone 0.17.0 — local personalized recommendations
- Learn from favorites, recent history, episode viewing progress, and normalized search terms without a hosted profile or paid AI service.
- Give favorites stronger weight than browsing history; use genre, language, country, and media kind only when catalog metadata exists.
- Explain each recommendation and cap repeated genres/providers to improve variety.
- Exclude items already in favorites/history; cold start uses general discovery rather than fabricated preferences.
- Add local opt-out and a control to clear learned search terms. Existing favorites/history are never deleted by this action.
- Recommendation ranking never changes rights status, license evidence, source health, or playback eligibility.
- Android versionCode 11 / versionName 0.17.0. Compilation and device validation remain deferred.


## 0.17.1 — revisión de reproducción y rendimiento
- Move catalogue search, recommendation ranking, and home history shelves off the Compose UI thread.
- Enforce ONLINE transport status in both movie and episode playback eligibility.
- Allow transport recovery to restore technical eligibility only when explicit rights status and HTTPS evidence remain complete.
- Connect verified saved movie sources to Media3 playback; series continue to use per-episode sources.
- No compilation or device validation performed yet.

- Android versionCode 12 / versionName 0.17.1 after the source eligibility and UI-thread review.


## 0.17.2 — privacy and metadata persistence fixes
- Honor recommendation opt-out across all search tabs and stop collecting search terms while disabled.
- Clearing learned search terms no longer changes the enabled/disabled preference.
- Upsert episode metadata in place and reconcile removed TVmaze records without deleting source links for unchanged episodes.
- Android versionCode 13 / versionName 0.17.2. Compilation and device validation remain pending.
