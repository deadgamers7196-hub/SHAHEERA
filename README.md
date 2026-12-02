# SHAHEERA Music — Android v0.1.0

Native Android starter (Java + AndroidX Media3), dark violet interface, Android 7.0+ (API 24). No paid backend or API key.

## Features
- Online search and streaming from Wikimedia Commons. Filters public-domain, CC0, CC BY and CC BY-SA license labels, with source and attribution links. Commercial song availability is not guaranteed.
- Offline playback of user-selected audio files with persistent access, saved favourites, and local library.
- Media3 notification and lock-screen playback controls, queue, seek, next/previous and repeat.
- No ads, sign-in or payments. Online downloads, lyrics, equalizer, custom playlists and premium plans are not implemented.

## Build an APK
Open Actions, select Build SHAHEERA APK and run the workflow on main. A push to main also triggers it. Download SHAHEERA-Android-APK from the successful run's Artifacts and unzip to get app-debug.apk. This is a debug APK, not a Play Store release.

Local build: JDK 17, Android SDK 35, Gradle 8.9; run gradle :app:assembleDebug.

## Verification
Compilation and real-device playback need testing. Test import, search, seek, favourites, notification playback and screen-off playback before publishing.

## References
- https://developer.android.com/media/media3/session/background-playback
- https://commons.wikimedia.org/wiki/Commons:API
