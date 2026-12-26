# Vibe Music

An offline music player for Android, built with Kotlin, Jetpack Compose and Media3.
No ads, no account and no internet permission.

**Version:** 1.8.1 (versionCode 17) · **Minimum Android:** 6.0 (API 23) · **Application ID:** `com.vibe.music`

## Features

### Library
- Scans the music on your device and browses it by song, album, artist and folder
- Modern song cards with a large cover and chips for duration and album
- Search from the button at the top left, by title, artist or album, with filters, highlighted matches, recent searches and top artists and albums, styled by the theme
- Sort by title, artist, album, date added or duration, ascending or descending
- Hide folders and very short files
- Favorites and playlists (create, rename, delete)
- Smart lists: recently added, most played, recently played
- Floating "Play all" and "Shuffle" buttons, stacked, over every song list
- A solid floating now-playing bar that moves while music plays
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
- Equalizer with presets, live band bars, bass boost, virtualizer and loudness, opened from the player (depending on the device)

### Player
- The player follows the app theme, with its own cover, seek bar, icons and button animations
- Five button layouts: classic, arc, one row, big buttons, one hand
- An animated seek bar in every theme
- Live visualizer in three modes: bars, wave, radial
- Swipe the cover for previous or next, double tap to jump 10 seconds
- Lyrics: edit, import LRC files, line-by-line sync and tap to seek

### Appearance
- Twenty-three themes for the whole app, player and widgets: Glass, Vinyl, Cassette, Immersive, Neon, Minimal, Aurora, Synthwave, Ocean, Sakura, Royal Gold, Matrix, Sunset, Forest, Ice, Lava, Galaxy, Candy, Persia, Cyberpunk, Coffee, Moonlight, Rainbow
- Every theme has its own animated tab emojis
- Twenty-seven styles for the app name, shown on the home page and in the player; tap it on the home page to change it
- Glass theme: ten color palettes, including system colors (Android 12+) and album art colors
- Glass theme: five app styles: Glass, Solid, Neon, Soft, Minimal
- Light, dark, system and pure black AMOLED modes
- Adjustable corner radius, text size and compact list

- Eight app icons to choose from

### Widgets
| Widget | Size | Controls |
|---|---|---|
| Mini button | 1×1 | Play or pause |
| Cover | 2×2 | Previous, play, next |
| Slim bar | 4×1 | Cover, title, previous, play, next |
| Player | 4×2 | Favorite, previous, play, next |
| Big player | 4×4 | Shuffle, previous, play, next, repeat, favorite |

Widgets take the colors and shape of the chosen theme.

### Settings
- Statistics: songs, plays, minutes listened and favorites
- All settings in one list, with the current value under each section
- Home page: start tab, tab emojis and names, cover art, play buttons, app name
- Floating player motion and progress line; cover gestures and double-tap jump
- Resume on start and search history switches; reset all settings
- Backup and restore of settings, favorites and playlists

## Permissions
| Permission | Why |
|---|---|
| Audio files | Read your music |
| Notifications | Playback controls in the notification |
| Record audio | Visualizer only; nothing is stored |

## Build the APK
On a fresh Ubuntu machine (x86_64, about 8 GB of free disk), one command installs everything, builds the APK and prints its path:

```bash
curl -fsSL https://raw.githubusercontent.com/iMaBoLi/VibeMusic/main/build-apk.sh | bash
```

Inside a clone of this repository, run `bash build-apk.sh`.

To update, run the same command again: it pulls the new source and rebuilds. Tools that are already installed are not downloaded again.

### On the phone (Termux)
Install [Termux from F-Droid](https://f-droid.org/packages/com.termux/) (the Play Store build is different), then run the command below. It needs a 64-bit phone and about 5 GB of free storage. The APK is copied to Downloads. Run it again to update.

```bash
pkg install -y curl && curl -fsSL https://raw.githubusercontent.com/iMaBoLi/VibeMusic/main/build-apk-termux.sh | bash
```

### On Windows
On a 64-bit Windows 10 or 11 with about 6 GB of free disk, open PowerShell and run the command below. No administrator rights are needed: Java 17, Git (if missing), the Android SDK and Gradle are downloaded into one folder (`%USERPROFILE%\.vibemusic-build`). The APK is copied to Downloads. Run it again to update.

```powershell
irm https://raw.githubusercontent.com/iMaBoLi/VibeMusic/main/build-apk.ps1 | iex
```

The app is always built from a clean copy of `main` in `.vibemusic-build\source`. Java 17-21, an Android SDK and Gradle 8.9+ that are already installed are reused. Set `PROJECT_DIR` to build your own folder instead.

Inside a clone of this repository, run `powershell -ExecutionPolicy Bypass -File build-apk.ps1`.

### With your own tools
With the tools already installed (JDK 17, Android SDK 35 and Gradle 8.9):

```bash
gradle assembleRelease
```

Output: `app/build/outputs/apk/release/VibeMusic-v1.8.1-release.apk`

### Release signing
Without your own key, the APK is signed with the debug key. That key differs between machines, so a new build will not install over an older one.
For releases, set `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`.

Create a key:

```bash
keytool -genkeypair -v -keystore vibe.jks -alias vibe -keyalg RSA -keysize 2048 -validity 10000
```

## Credits
The headphone in the app icon is from [Fluent Emoji](https://github.com/microsoft/fluentui-emoji) by Microsoft (MIT).
