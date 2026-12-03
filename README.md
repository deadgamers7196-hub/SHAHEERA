# SHAHEERA Music v0.4 — Personal Audio Edition

Native Android, Java + AndroidX Media3. Android 7+. No advertisements, embedded video provider, API key, sign-in, analytics or paid server in the app.

## Search and playback
Import legally obtained audio files in Library. Search by title, artist and album (where embedded metadata exists). Local matches appear as you type. Press Search to query the available Wikimedia Commons open-license audio catalog. Exact title and artist matches are ranked higher; all query tokens must match a title, artist or album word (or a prefix of at least three characters). No unrelated filler results. Online audio is limited to permitted open-license recordings with attribution. Commercial music is not provided unless it is already in your lawful personal collection. No guarantee of all songs or cross-script transliteration.

Tap a matching audio track to start playback and open the animated native player. Album art from local files, audio playlists, playback history and background controls remain. Data Saver reduces the online search result count. There is no online audio download feature.

## Build
GitHub Actions: Build SHAHEERA APK. Download SHAHEERA-Android-APK from the successful run's Artifacts and unzip app-debug.apk. Debug builds are for testing. Local build: JDK 17, Gradle 8.9, Android SDK 35; gradle :app:assembleDebug. Real-device playback and network results need testing.

## v0.5 — Multiple free sources
Native search also uses the official Audius public read API (app_name SHAHEERA); only publicly streamable, non-gated tracks are eligible. Both providers are queried independently, and a failure does not disable the other. Credits link to Audius and its Open Music License or the Commons source. API limits and catalog availability apply. No gated or paid track bypass. https://docs.audius.co/api/ — https://openaudiofoundation.org/open-music-license.pdf

## v0.6 — Branded hybrid player
SHAHEERA home, native audio search, library and native player retain SHAHEERA identity. Audio attribution remains in track details. More music videos opens optional in-app YouTube music search and an unobstructed official embedded player. User consent and API key are required; existing app key preferences may be reused. YouTube results and video player identify their source, retain branding and ads, and stop on leaving the video screen. No audio extraction or background YouTube playback. Native playback remains ad-free in SHAHEERA. See https://developers.google.com/youtube/terms/developer-policies and branding guidelines. Real-device testing required.

## v0.7 — Immersive reference-based UI
Compact cover tiles, playlist shelves, browse cards, library grid/list and sort, four-tab native navigation, full-screen album-art canvas with decorative motion, shuffle/repeat/queue, and mini-player progress. No copied assets. Browse cards submit search terms rather than promise curated catalogs. Lyrics and song-specific licensed motion videos are not implemented. Optional official video player remains separate.

## v0.8 — Additional authorized music provider
Optional Jamendo Client ID in Settings > Music sources. Uses official personal non-commercial tracks endpoint with license checks, source credits and track backlinks. Search runs independently against Audius, Wikimedia Commons and configured Jamendo. The API can fail or enforce limits; no universal commercial catalog or automatic substitution of different recordings. No downloads or offline caching of Jamendo content. https://developer.jamendo.com/v3.0/tracks — https://devportal.jamendo.com/api_terms_of_use
