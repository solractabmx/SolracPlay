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
- Metadata results do not create playback URLs or change source rights/playable state.

## Next implementation
1. Add an Android repository/model for the metadata endpoint and connect it to the detail screen.
2. Validate candidate identity using title, year and source context before applying metadata.
3. Persist accepted metadata and provider provenance in SQLite, with cache expiry and refresh.
4. Add provider-level pagination, cancellation and deduplication by provider ID.
5. Populate season/episode relations only from explicit provider identifiers; never infer them from title similarity.
6. Add editorial review tools for individual source rights and playback compatibility.
7. Improve recommendations with user-controlled signals and richer verified catalog data.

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
