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

## Next milestone — catalog integration and enrichment
1. Connect discovery results to the normalized local catalog and deduplicate by provider ID and canonical title.
2. Add provider adapters with independent timeouts, rate limits, cache, and provider-specific parsing.
3. Improve ranking, exact-title matching, alternate titles, and filters from the UI.
4. Add complete detail views for seasons, episodes, cast, genres, and source evidence.
5. Add locally generated recommendations from favorites and watch history.
6. Do not infer episode relationships from title similarity alone.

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
