# SolracPlay implementation roadmap

## Milestone 0.3.0 — local foundation
- Embedded Ktor CIO server bound to loopback only.
- Initial metadata connectors for Internet Archive and Wikimedia Commons.
- Local SQLite history and favorites.
- Persistent preferences for appearance, language choice, subtitles, preferred audio, autoplay, resume preference, and safe external navigation.
- Dark, light, and system theme selection.
- Local history and favorites management from the More screen.

## Milestone 0.3.1 — catalog foundation added
- Unified Kotlin models for movies, series, documentaries, episodes, live channels, and collections.
- Separate SQLite catalog database with normalized item, season, episode, source, and credit tables.
- Local catalog filtering by title/synopsis, media kind, year, country, genre, and language.
- Source records retain license, attribution, review status, and an explicit playable flag. The database refuses to mark a source playable unless it has a verified rights status and a stream URL.
- NASA Image and Video Library video metadata connector added; its results remain review-only.

## Milestone 0.4.0 — first catalog integration
- Search results are cached in the normalized local SQLite catalog from an IO coroutine.
- Home shows continue-exploring entries from local history and locally ranked recommendations based on saved media type/country.
- Local search supports combined title/synopsis, media kind, year, country, language, and genre filters; provider search remains text-based for now.
- Poster artwork is rendered with Coil Compose.
- Detail screen reads saved credits, seasons, episodes, and per-source rights evidence when available.
- Exact-title and prefix matches are ranked ahead of broad substring matches.
- Catalog refresh updates parent rows without deleting related seasons, episodes, or credits.

## Next milestone — catalog integration and enrichment
1. Enrich provider adapters with real metadata for cast, genres, original titles, country, seasons, and episodes.
2. Add a metadata provider with a clearly documented API/license policy and caching rules.
3. Add provider-level pagination, rate limits, cancellation, and deduplication by provider ID.
4. Add editorial review tools for individual source rights and playback compatibility.
5. Add richer recommendation signals and user-controlled content preferences.
6. Populate season/episode relations only from explicit provider identifiers; never infer them from title similarity.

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
