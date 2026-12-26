package com.vibe.music.data

import android.net.Uri

data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val folder: String,
    val duration: Long,
    val dateAdded: Long,
    val track: Int,
    val year: Int,
    val size: Long,
    val uri: Uri,
)

enum class SortBy { TITLE, ARTIST, ALBUM, DATE, DURATION }
enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class Palette { AURORA, OCEAN, SUNSET, FOREST, ROSE, GOLD, GRAPE, MONO, DYNAMIC, ARTWORK }
enum class AppStyle { GLASS, SOLID, NEON, SOFT, MINIMAL }
enum class PlayerStyle {
    GLASS, VINYL, CASSETTE, IMMERSIVE, CIRCLE, MINIMAL, AURORA, SYNTHWAVE, OCEAN, SAKURA, ROYAL, MATRIX, SUNSET, FOREST, ICE, LAVA, GALAXY, CANDY,
    PERSIA, CYBERPUNK, COFFEE, MOONLIGHT, RAINBOW,
}
enum class VisualizerStyle { BARS, WAVE, RADIAL }
/** How the playback buttons are arranged on the player screen. */
enum class PlayerLayout(val label: String) { CLASSIC("Classic"), ARC("Arc"), ONE_ROW("One row"), STACKED("Big buttons"), ONE_HAND("One hand"), WIDE("Wide play") }
/** A complete look for every button of the player, with the arrangement that suits it. */
enum class ButtonSkin(val label: String, val layout: PlayerLayout) {
    THEME("Theme", PlayerLayout.CLASSIC),
    NEON("Neon halo", PlayerLayout.ARC),
    ORBS("Color orbs", PlayerLayout.CLASSIC),
    CRYSTAL("Crystal", PlayerLayout.ONE_ROW),
    ARCADE("3D arcade", PlayerLayout.STACKED),
    HONEYCOMB("Honeycomb", PlayerLayout.ARC),
    CAPSULE("Capsule", PlayerLayout.WIDE),
    BOLD("Bare & bold", PlayerLayout.ONE_HAND),
}
/** How the app name at the top of the home page is drawn. */
enum class TitleStyle { GRADIENT, NEON, OUTLINE, BADGE, RETRO, TYPEWRITER, WAVE, SPACED, CAPSULE, AURORA, SHIMMER, GLITCH, EXTRUDED, BOUNCE, EQUALIZER, STACKED, DUO, SUNSET, FIRE, ICE, GOLD, CHROME, CANDY, VINYL, CYBER, SIGNATURE, GALAXY }

data class Settings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val palette: Palette = Palette.AURORA,
    val appStyle: AppStyle = AppStyle.GLASS,
    /** The theme of the whole app and the player. */
    val playerStyle: PlayerStyle = PlayerStyle.GLASS,
    val titleStyle: TitleStyle = TitleStyle.GRADIENT,
    val playerLayout: PlayerLayout = PlayerLayout.CLASSIC,
    val buttonSkin: ButtonSkin = ButtonSkin.THEME,
    val amoled: Boolean = false,
    val cornerRadius: Int = 22,
    val fontScale: Float = 1f,
    val compactList: Boolean = false,
    val visualizer: Boolean = false,
    val visualizerStyle: VisualizerStyle = VisualizerStyle.BARS,
    val keepScreenOn: Boolean = false,
    val speed: Float = 1f,
    val pitch: Float = 1f,
    val skipSilence: Boolean = false,
    val pauseOnUnplug: Boolean = true,
    val eqEnabled: Boolean = false,
    val eqLevels: List<Int> = emptyList(),
    val bassBoost: Int = 0,
    val virtualizer: Int = 0,
    val loudness: Int = 0,
    val minDurationSec: Int = 15,
    val hiddenFolders: Set<String> = emptySet(),
    val sortBy: SortBy = SortBy.TITLE,
    val sortDescending: Boolean = false,
    val playerMotion: Boolean = true,
    val miniProgress: Boolean = true,
    val playButtons: Boolean = true,
    val tabEmojis: Boolean = true,
    val tabNames: Boolean = true,
    val startTab: Int = 0,
    val listArtwork: Boolean = true,
    val swipeGestures: Boolean = true,
    val doubleTapSeconds: Int = 10,
    val rememberQueue: Boolean = true,
    val saveSearches: Boolean = true,
)

data class Playlist(val id: Long, val name: String, val songIds: List<String>)

data class UserData(
    val favorites: Set<String> = emptySet(),
    val playlists: List<Playlist> = emptyList(),
    val playCounts: Map<String, Int> = emptyMap(),
    val recent: List<String> = emptyList(),
    val listenedMs: Long = 0,
    val searches: List<String> = emptyList(),
)

data class SavedQueue(val ids: List<String> = emptyList(), val index: Int = 0, val position: Long = 0)
