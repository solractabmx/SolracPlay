# SolracPlay implementation roadmap

## Milestone 0.3.0 — local foundation
- Embedded Ktor CIO server bound to loopback only.
- Initial metadata connectors for Internet Archive and Wikimedia Commons.
- Local SQLite history and favorites.
- Persistent preferences for appearance, language choice, subtitles, preferred audio, autoplay, resume preference, and safe external navigation.
- Dark, light, and system theme selection.
- Local history and favorites management from the More screen.

## Next milestone — unified catalog
1. Define one normalized media model for movies, series, seasons, episodes, documentaries, live channels, and collections.
2. Add local catalog tables and migrations without requiring an account.
3. Add provider adapters with independent timeouts, rate limits, cache, and provider-specific parsing.
4. Improve search ranking, exact-title matching, alternate titles, year filters, country, genre, language, and media type.
5. Keep source page, attribution, license evidence, and rights review attached to every individual source.
6. Build dedicated detail views for seasons and episodes; do not infer episode relationships from title similarity alone.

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
