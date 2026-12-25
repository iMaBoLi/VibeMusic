# Vibe Music

An offline music player for Android, built with Kotlin, Jetpack Compose and Media3.
No ads, no account and no internet permission.

**Version:** 2.0.0 (versionCode 6) · **Minimum Android:** 6.0 (API 23) · **Application ID:** `com.imaboli.vibemusic`

## Features

### Library
- Scans the music on your device and browses it by song, album, artist and folder
- Search by title, artist or album
- Sort by title, artist, album, date added or duration, ascending or descending
- Hide folders and very short files
- Favorites and playlists (create, rename, delete)
- Smart lists: recently added, most played, recently played
- Share a file and view its details
- Open audio files from other apps

### Playback
- Background playback with notification and lock screen controls
- Shuffle, repeat (off, all, one), 10 seconds forward and back
- Queue with reorder and remove, "Play next" and "Add to queue"
- Resumes where you left off
- Sleep timer (minutes or end of track)
- Speed and pitch control, skip silence
- Pause when headphones are unplugged
- Equalizer, bass boost, virtualizer and loudness (depending on the device)

### Player
- Twelve themes: Glass, Vinyl, Cassette, Immersive, Neon, Minimal, Aurora, Synthwave, Ocean, Sakura, Royal Gold, Matrix, picked from a preview grid
- Live visualizer in three modes: bars, wave, radial
- Swipe the cover for previous or next, double tap to jump 10 seconds
- Lyrics: edit, import LRC files, line-by-line sync and tap to seek

### Appearance
- Ten color palettes, including system colors (Android 12+) and album art colors
- Five app styles: Glass, Solid, Neon, Soft, Minimal
- Light, dark, system and pure black AMOLED modes
- Adjustable corner radius, text size and compact list

### Dashboard
- Statistics: songs, plays, minutes listened and favorites
- All settings grouped into sections
- Backup and restore of settings, favorites and playlists

## Permissions
| Permission | Why |
|---|---|
| Audio files | Read your music |
| Notifications | Playback controls in the notification |
| Record audio | Visualizer only; nothing is stored |

## Build the APK
Requires JDK 17, Android SDK 35 and Gradle 8.9.

```bash
gradle assembleRelease
```

Output: `app/build/outputs/apk/release/VibeMusic-v2.0.0-release.apk`

### Release signing
Without your own key, the APK is signed with the debug key. That key differs between machines, so a new build will not install over an older one.
For releases, set `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`.

Create a key:

```bash
keytool -genkeypair -v -keystore vibe.jks -alias vibe -keyalg RSA -keysize 2048 -validity 10000
```

On GitHub, add these secrets: `KEYSTORE_BASE64` (the output of `base64 -w0 vibe.jks`), `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.

### Publish a version
1. Raise `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Create and push a tag:
   ```bash
   git tag v2.0.0 && git push origin v2.0.0
   ```
   GitHub Actions builds the APK and publishes it under Releases.
