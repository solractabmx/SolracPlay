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
- Add audio/subtitle selection, resume position, playback speed, next episode, and error recovery.
- Treat external HTML pages as links, not as trusted video streams. Do not execute page scripts or pop-ups inside the player.

## Experience milestone
- Localized Android string resources for Spanish and English, with device-language fallback.
- Home recommendations from locally saved preferences and verified catalog data.
- Documentaries, animation, classics, live TV, and other categories.
- Search filters, sorting, watch history, favorites, and continue-watching shelves.

## Validation
The user requested to defer compilation until the project has a fuller feature set. Continue implementation in coherent milestones, keep documentation current, and do not claim the app builds until a later explicit build/test pass.
