@file:OptIn(ExperimentalLayoutApi::class)

package com.imaboli.vibemusic.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Palette as PaletteIcon
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.imaboli.vibemusic.MainViewModel
import com.imaboli.vibemusic.data.AppStyle
import com.imaboli.vibemusic.data.Palette
import com.imaboli.vibemusic.data.PlayerStyle
import com.imaboli.vibemusic.data.Settings
import com.imaboli.vibemusic.data.ThemeMode
import com.imaboli.vibemusic.data.VisualizerStyle
import com.imaboli.vibemusic.playback.AudioEffects
import kotlin.math.roundToInt

private enum class Section { LOOK, PLAYER, PLAYBACK, EQUALIZER, LIBRARY, BACKUP, ABOUT }

@Composable
private fun Section.title(): String = when (this) {
    Section.LOOK -> "Look and theme"
    Section.PLAYER -> "Player"
    Section.PLAYBACK -> "Playback"
    Section.EQUALIZER -> "Equalizer"
    Section.LIBRARY -> "Library"
    Section.BACKUP -> "Backup"
    Section.ABOUT -> "About"
}

private fun Section.icon(): ImageVector = when (this) {
    Section.LOOK -> Icons.Rounded.PaletteIcon
    Section.PLAYER -> Icons.Rounded.PlayCircle
    Section.PLAYBACK -> Icons.Rounded.Speed
    Section.EQUALIZER -> Icons.Rounded.Equalizer
    Section.LIBRARY -> Icons.Rounded.LibraryMusic
    Section.BACKUP -> Icons.Rounded.Backup
    Section.ABOUT -> Icons.Rounded.Info
}

@Composable
fun Dashboard(model: MainViewModel, onClose: () -> Unit) {
    var section by rememberSaveable { mutableStateOf<Section?>(null) }
    val settings by model.store.settings.collectAsState()
    BackHandler(enabled = section != null) { section = null }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton({ if (section != null) section = null else onClose() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
            }
            Text(section?.title() ?: "Dashboard", style = MaterialTheme.typography.headlineSmall)
        }
        AnimatedContent(section, transitionSpec = { pageTransition(targetState != null) }, label = "section") { shown ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (shown) {
                    null -> Overview(model) { section = it }
                    Section.LOOK -> Look(model, settings)
                    Section.PLAYER -> PlayerSettings(model, settings)
                    Section.PLAYBACK -> Playback(model, settings)
                    Section.EQUALIZER -> EqualizerSettings(model, settings)
                    Section.LIBRARY -> LibrarySettings(model, settings)
                    Section.BACKUP -> Backup(model)
                    Section.ABOUT -> About()
                }
                Box(Modifier.size(FloatingPlayerSpace))
            }
        }
    }
}

@Composable
private fun Overview(model: MainViewModel, onOpen: (Section) -> Unit) {
    val songs by model.songs.collectAsState()
    val user by model.store.user.collectAsState()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Stat("${songs.size}", "Songs", Modifier.weight(1f))
        Stat("${user.playCounts.values.sum()}", "Plays", Modifier.weight(1f))
        Stat("${user.listenedMs / 60_000}", "Minutes", Modifier.weight(1f))
        Stat("${user.favorites.size}", "Liked", Modifier.weight(1f))
    }
    Section.entries.chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            row.forEach { s ->
                Column(
                    Modifier.weight(1f).appear(s.ordinal * 50).vibeSurface().clickable { onOpen(s) }.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(s.icon(), null, Modifier.size(34.dp), tint = MaterialTheme.colorScheme.primary)
                    Text(s.title())
                }
            }
            if (row.size == 1) Box(Modifier.weight(1f))
        }
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier) {
    Column(modifier.vibeSurface().padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun Card(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().appear().vibeSurface().animateContentSize().padding(16.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

@Composable
private fun <T> Choices(options: List<T>, selected: T, label: @Composable (T) -> String, onPick: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FilterChip(selected = option == selected, onClick = { onPick(option) }, label = { Text(label(option)) })
        }
    }
}

@Composable
private fun Toggle(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f))
        Switch(checked, onChange)
    }
}

@Composable
private fun Range(title: String, value: Float, range: ClosedFloatingPointRange<Float>, shown: String, onChange: (Float) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth()) {
            Text(title, Modifier.weight(1f))
            Text(shown, style = MaterialTheme.typography.labelMedium)
        }
        Slider(value.coerceIn(range), onChange, valueRange = range)
    }
}

@Composable
private fun Look(model: MainViewModel, s: Settings) {
    fun edit(change: (Settings) -> Settings) = model.store.edit(change)
    Card("App theme") {
        ThemeGrid(s.playerStyle) { v -> edit { it.copy(playerStyle = v) } }
    }
    Card("Mode") {
        Text("Used by the Glass and Minimal themes.", style = MaterialTheme.typography.bodySmall)
        Choices(ThemeMode.entries, s.themeMode, {
            when (it) {
                ThemeMode.SYSTEM -> "System"
                ThemeMode.LIGHT -> "Light"
                ThemeMode.DARK -> "Dark"
            }
        }) { v -> edit { it.copy(themeMode = v) } }
        Toggle("Pure black (AMOLED)", s.amoled) { v -> edit { it.copy(amoled = v) } }
    }
    Card("Color palette") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Palette.entries.forEach { p ->
                val (a, b) = p.colors()
                Box(
                    Modifier.size(46.dp)
                        .border(3.dp, if (p == s.palette) MaterialTheme.colorScheme.onSurface else androidx.compose.ui.graphics.Color.Transparent, CircleShape)
                        .padding(5.dp)
                        .background(Brush.linearGradient(listOf(a, b)), CircleShape)
                        // Palettes and app styles belong to the Glass theme, so picking one switches to it.
                        .clickable { edit { it.copy(palette = p, playerStyle = PlayerStyle.GLASS) } },
                )
            }
        }
        Text(paletteName(s.palette))
    }
    Card("App style") {
        Choices(AppStyle.entries, s.appStyle, {
            when (it) {
                AppStyle.GLASS -> "Glass"
                AppStyle.SOLID -> "Solid"
                AppStyle.NEON -> "Neon"
                AppStyle.SOFT -> "Soft"
                AppStyle.MINIMAL -> "Minimal"
            }
        }) { v -> edit { it.copy(appStyle = v, playerStyle = PlayerStyle.GLASS) } }
        Range("Corner radius", s.cornerRadius.toFloat(), 0f..36f, "${s.cornerRadius}") { v ->
            edit { it.copy(cornerRadius = v.roundToInt()) }
        }
        Range("Text size", s.fontScale, 0.85f..1.3f, "${(s.fontScale * 100).roundToInt()}%") { v ->
            edit { it.copy(fontScale = v) }
        }
        Toggle("Compact list", s.compactList) { v -> edit { it.copy(compactList = v) } }
    }
}

@Composable
private fun paletteName(p: Palette): String = when (p) {
    Palette.AURORA -> "Aurora"
    Palette.OCEAN -> "Ocean"
    Palette.SUNSET -> "Sunset"
    Palette.FOREST -> "Forest"
    Palette.ROSE -> "Rose"
    Palette.GOLD -> "Gold"
    Palette.GRAPE -> "Grape"
    Palette.MONO -> "Mono"
    Palette.DYNAMIC -> "System colors (Android 12+)"
    Palette.ARTWORK -> "Album art colors"
}

@Composable
private fun PlayerSettings(model: MainViewModel, s: Settings) {
    Card("Visualizer") {
        Toggle("Show visualizer", s.visualizer) { v -> model.store.edit { it.copy(visualizer = v) } }
        Choices(VisualizerStyle.entries, s.visualizerStyle, {
            when (it) {
                VisualizerStyle.BARS -> "Bars"
                VisualizerStyle.WAVE -> "Wave"
                VisualizerStyle.RADIAL -> "Radial"
            }
        }) { v -> model.store.edit { it.copy(visualizerStyle = v) } }
    }
    Card("Screen") {
        Toggle("Keep screen on", s.keepScreenOn) { v -> model.store.edit { it.copy(keepScreenOn = v) } }
    }
}

@Composable
fun SpeedControls(model: MainViewModel) {
    val s by model.store.settings.collectAsState()
    Range("Speed", s.speed, 0.5f..2f, english("%.2fx", s.speed)) { v ->
        model.store.edit { it.copy(speed = (v * 20).roundToInt() / 20f) }
    }
    Range("Pitch", s.pitch, 0.5f..2f, english("%.2fx", s.pitch)) { v ->
        model.store.edit { it.copy(pitch = (v * 20).roundToInt() / 20f) }
    }
    OutlinedButton({ model.store.edit { it.copy(speed = 1f, pitch = 1f) } }) { Text("Reset") }
}

@Composable
private fun Playback(model: MainViewModel, s: Settings) {
    Card("Speed and pitch") { SpeedControls(model) }
    Card("Behavior") {
        Toggle("Skip silence", s.skipSilence) { v -> model.store.edit { it.copy(skipSilence = v) } }
        Toggle("Pause when headphones unplug", s.pauseOnUnplug) { v ->
            model.store.edit { it.copy(pauseOnUnplug = v) }
        }
    }
}

@Composable
private fun EqualizerSettings(model: MainViewModel, s: Settings) {
    val info by AudioEffects.info.collectAsState()
    Card("Equalizer") {
        Toggle("Enabled", s.eqEnabled) { v -> model.store.edit { it.copy(eqEnabled = v) } }
        if (info.frequencies.isEmpty()) {
            Text("No equalizer on this device, or the player is not ready yet.")
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                info.presets.forEach { (name, levels) ->
                    FilterChip(
                        selected = s.eqLevels == levels,
                        onClick = { model.store.edit { it.copy(eqLevels = levels, eqEnabled = true) } },
                        label = { Text(name) },
                    )
                }
            }
            info.frequencies.forEachIndexed { band, hz ->
                val level = s.eqLevels.getOrElse(band) { 0 }
                Range(
                    if (hz >= 1000) "${hz / 1000f} kHz" else "$hz Hz",
                    level.toFloat(),
                    info.min.toFloat()..info.max.toFloat(),
                    english("%+.1f dB", level / 100f),
                ) { v ->
                    model.store.edit { old ->
                        old.copy(eqLevels = List(info.frequencies.size) { if (it == band) v.roundToInt() else old.eqLevels.getOrElse(it) { 0 } })
                    }
                }
            }
        }
    }
    Card("Effects") {
        Text("Applied while the equalizer is enabled.", style = MaterialTheme.typography.bodySmall)
        Range("Bass boost", s.bassBoost.toFloat(), 0f..1000f, "${s.bassBoost / 10}%") { v ->
            model.store.edit { it.copy(bassBoost = v.roundToInt()) }
        }
        Range("Virtualizer", s.virtualizer.toFloat(), 0f..1000f, "${s.virtualizer / 10}%") { v ->
            model.store.edit { it.copy(virtualizer = v.roundToInt()) }
        }
        Range("Loudness", s.loudness.toFloat(), 0f..1500f, english("%.1f dB", s.loudness / 100f)) { v ->
            model.store.edit { it.copy(loudness = v.roundToInt()) }
        }
    }
}

@Composable
private fun LibrarySettings(model: MainViewModel, s: Settings) {
    val songs by model.songs.collectAsState()
    Card("Filter") {
        Range("Minimum duration", s.minDurationSec.toFloat(), 0f..120f, "${s.minDurationSec} sec") { v ->
            model.store.edit { it.copy(minDurationSec = v.roundToInt()) }
        }
        Button({ model.scan() }) { Text("Rescan library") }
    }
    Card("Folders") {
        songs.map { it.folder }.distinct().sorted().forEach { folder ->
            Toggle(folder, folder !in s.hiddenFolders) { show ->
                model.store.edit { it.copy(hiddenFolders = if (show) it.hiddenFolders - folder else it.hiddenFolders + folder) }
            }
        }
    }
}

@Composable
private fun Backup(model: MainViewModel) {
    val context = LocalContext.current
    val done = "Done"
    val failed = "Failed"
    fun toast(ok: Boolean) = Toast.makeText(context, if (ok) done else failed, Toast.LENGTH_SHORT).show()
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        toast(
            runCatching {
                context.contentResolver.openOutputStream(uri, "wt")!!.bufferedWriter().use { it.write(model.store.exportBackup()) }
            }.isSuccess,
        )
    }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
        toast(text != null && model.store.importBackup(text))
    }
    Card("Settings, favorites and playlists") {
        Button({ export.launch("vibe-music-backup.json") }) { Text("Save a backup file") }
        OutlinedButton({ restore.launch(arrayOf("*/*")) }) { Text("Restore from a file") }
    }
    Card("Statistics") {
        OutlinedButton({
            model.store.resetStats()
            toast(true)
        }) { Text("Reset listening statistics") }
    }
}

@Composable
private fun About() {
    val context = LocalContext.current
    val version = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
    Card("Vibe Music") {
        Text("Version $version")
        Text("Offline music player with no ads and no internet access.")
    }
}
