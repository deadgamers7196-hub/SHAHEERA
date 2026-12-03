# SHAHEERA — Feel Every Beat.

Audio-only Android release candidate v0.9.0, Android 7+, Java 17, native Android views and Media3. No account, advertising SDK or subscription. Source code MIT; recordings and lyrics are separately licensed.

## Install
GitHub Actions > Build SHAHEERA APK > successful run > SHAHEERA-Android-APK artifact. Extract app-debug.apk and install. Debug signing may differ between CI runners: uninstalling deletes app data, so export or back up personal files first.

## Provider setup
Audius public catalog and Wikimedia Commons search are built in. For Jamendo, obtain a personal non-commercial developer Client ID from https://devportal.jamendo.com/ and paste in Profile > Music sources. Never commit a secret. Jamendo attribution and direct backlinks are in Track details; no provider audio downloads. The API may impose limits or change terms. Public upload metadata does not prove copyright ownership; report questionable tracks to the source. No arbitrary streaming endpoints, video extraction, or gated audio.

## Features
Compact home, real local playlists and recent plays, local artist-based recommendations, search history, parallel ranked catalog search, native full-screen decorative motion, mini-player and progress, queue, repeat modes, shuffle, background playback, audio focus, noisy-output pause, sleep timer in service, track sharing, local lyrics import (track menu > Import authorized lyrics; LRC or plain text), playlist create/edit and import. Profile has source settings and privacy. No fabricated catalog.

## Build
JDK 17, Android SDK 35 and Gradle 8.9. Run gradle :app:assembleDebug :app:lintDebug. Release: gradle :app:assembleRelease :app:bundleRelease; configure your own signing keys outside Git, sign APK with apksigner and use a signed bundle for Play. Do not distribute debug artifacts as a production release.
Termux: pkg install git; git clone https://github.com/deadgamers7196-hub/SHAHEERA.git; cd SHAHEERA; edit files, commit and push to trigger CI. Android SDK desktop host binaries are not generally compatible with Termux, so CI builds are preferred.

## Verification and limits
CI runs pure Java policy/LRC tests, compilation and lint. Real-device playback, media controls, permissions, network recovery, navigation, and credentialed provider tests are not verified by compilation. See TESTING.md. No automatic alternate-recording substitution; reliable recording identifiers and independent rights checks are needed first. Full commercial catalog, Compose/Room migration, true FFT visualization, crossfade, equalizer, provider streaming quality controls, lyrics licensing service, voice search, profile picture import and offline online-track downloads are not implemented. Not production-certified.

## Privacy
No analytics SDK. Search queries and network requests go to enabled sources; Jamendo client ID stored in private preferences. Local audio, lyrics, playlists and search history stay on device. No API secrets should be entered or committed.

## 0.9.1 playback repair
Queue submission now uses an app-only MediaSession command with an explicit result; the service validates the queue and sets, prepares and plays it in one operation. Unsupported entries are filtered before submission. UI uses selected track metadata if session metadata is temporarily blank, displays buffering and error state, and allows retry. No stream is claimed to play successfully until the real player starts. Device and provider testing remains necessary.
