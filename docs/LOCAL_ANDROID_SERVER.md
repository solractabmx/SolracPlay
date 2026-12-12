# Android local server architecture

## Runtime
- Android starts the embedded Ktor CIO server from `MainActivity.onCreate`.
- Ktor binds only to `127.0.0.1:8787`; it is not exposed to Wi-Fi or the public Internet.
- The Android client uses `http://localhost:8787`.
- Android Network Security Config permits cleartext only for the `localhost` host; all other cleartext traffic remains blocked.
- No user account, hosted API, VPS, or third-party backend is required.

## Initial endpoints
- `GET /`: service status.
- `GET /api/health`: health check.
- `GET /api/discovery/search?q=...`: metadata discovery.

## Discovery providers
The first local discovery implementation queries Internet Archive and Wikimedia Commons. Provider failures are returned as warnings so one unavailable source does not stop the other.

Discovery is metadata-only. Results carry `REVIEW_REQUIRED` and `playable=false`. A public URL, an open repository license, or a provider listing is not proof that the individual video may be streamed. Playback must remain disabled until item-level rights and stream compatibility are verified.

## Video playback
Media3 should play an approved HTTPS stream directly. Ktor is not a video proxy and should not download or relay the entire media file. This avoids unnecessary battery, memory, bandwidth, and latency costs.

## Lifecycle and limitations
The server currently runs in the app process while Android keeps that process alive. It is not a permanent background server and can stop if Android terminates the app process. A future optional foreground-service mode may be added for local-network sharing, with an explicit user toggle and notification.

## Next implementation stages
1. Room/SQLite repositories for favorites, history, preferences, and cached metadata.
2. Unified media model with movies, series, seasons, episodes, documentaries, and live channels.
3. Item-level rights review and safe source validation.
4. In-app Media3 playback, subtitle/audio preferences, resume position, and next episode.
5. Search filters, home recommendations, and configurable theme/language.
