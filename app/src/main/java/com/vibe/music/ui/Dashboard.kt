@file:OptIn(ExperimentalLayoutApi::class)

package com.vibe.music.ui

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
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Palette as PaletteIcon
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.vibe.music.MainViewModel
import com.vibe.music.data.AppStyle
import com.vibe.music.data.Palette
import com.vibe.music.data.PlayerLayout
import com.vibe.music.data.ButtonSkin
import com.vibe.music.data.PlayerStyle
import com.vibe.music.data.Settings
import com.vibe.music.data.ThemeMode
import com.vibe.music.data.VisualizerStyle
import com.vibe.music.playback.AudioEffects
import kotlin.math.roundToInt

private enum class Section(val group: String, val title: String, val icon: ImageVector) {
    LOOK("Appearance", "Theme and look", Icons.Rounded.PaletteIcon),
    HOME("Appearance", "Home page", Icons.Rounded.Home),
    PLAYER("Music", "Player", Icons.Rounded.PlayCircle),
    PLAYBACK("Music", "Playback", Icons.Rounded.Speed),
    LIBRARY("Data", "Library and search", Icons.Rounded.LibraryMusic),
    BACKUP("Data", "Backup and reset", Icons.Rounded.Backup),
    ABOUT("Data", "About", Icons.Rounded.Info),
}

/** What the list shows under each section, so current values are visible without opening it. */
private fun Section.summary(s: Settings): String = when (this) {
    Section.LOOK -> "${playerStyleName(s.playerStyle)} theme, text ${(s.fontScale * 100).roundToInt()}%"
    Section.HOME -> "Opens on ${TabNames[s.startTab]}, app name"
    Section.PLAYER -> "Floating bar, visualizer, gestures"
    Section.PLAYBACK -> english("Speed %.2fx", s.speed) + if (s.rememberQueue) ", resumes queue" else ""
    Section.LIBRARY -> "Hidden folders: ${s.hiddenFolders.size}, rescan"
    Section.BACKUP -> "Save, restore, reset"
    Section.ABOUT -> "Version, developer and links"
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
            Text(section?.title ?: "Settings", style = MaterialTheme.typography.headlineSmall)
        }
        AnimatedContent(section, transitionSpec = { pageTransition(targetState != null) }, label = "section") { shown ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (shown) {
                    null -> Overview(settings) { section = it }
                    Section.LOOK -> Look(model, settings)
                    Section.HOME -> HomeSettings(model, settings)
                    Section.PLAYER -> PlayerSettings(model, settings)
                    Section.PLAYBACK -> Playback(model, settings)
                    Section.LIBRARY -> LibrarySettings(model, settings)
                    Section.BACKUP -> Backup(model)
                    Section.ABOUT -> About()
                }
                Box(Modifier.size(bottomSpace(true)))
            }
        }
    }
}

@Composable
private fun Overview(settings: Settings, onOpen: (Section) -> Unit) {
    Section.entries.groupBy { it.group }.forEach { (group, sections) ->
        Text(group, Modifier.padding(start = 4.dp, top = 4.dp), color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelLarge)
        Column(Modifier.fillMaxWidth().appear(sections.first().ordinal * 40).vibeSurface()) {
            sections.forEachIndexed { i, s ->
                if (i > 0) HorizontalDivider(Modifier.padding(start = 68.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SectionRow(s, s.summary(settings)) { onOpen(s) }
            }
        }
    }
}

@Composable
private fun SectionRow(section: Section, summary: String, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).clip(buttonShape(LocalVibe.current.theme)).background(c.primaryContainer),
            contentAlignment = Alignment.Center,
        ) { Icon(section.icon, null, Modifier.size(22.dp), tint = c.primary) }
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(section.title, style = MaterialTheme.typography.titleSmall)
            Text(summary, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant, maxLines = 1,
                overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.onSurfaceVariant)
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
private fun Toggle(title: String, checked: Boolean, hint: String? = null, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title)
            if (hint != null) {
                Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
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
    Card("App icon") { AppIconPicker() }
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
private fun HomeSettings(model: MainViewModel, s: Settings) {
    fun edit(change: (Settings) -> Settings) = model.store.edit(change)
    Card("Tabs") {
        Text("Open the app on", style = MaterialTheme.typography.bodySmall)
        Choices(TabNames.indices.toList(), s.startTab, { TabNames[it] }) { v -> edit { it.copy(startTab = v) } }
        Toggle("Tab emojis", s.tabEmojis) { v -> edit { it.copy(tabEmojis = v) } }
        Toggle("Tab names", s.tabNames, "The chosen tab always shows its name") { v -> edit { it.copy(tabNames = v) } }
    }
    Card("Song list") {
        Toggle("Cover art", s.listArtwork) { v -> edit { it.copy(listArtwork = v) } }
        Toggle("Compact list", s.compactList) { v -> edit { it.copy(compactList = v) } }
        Toggle("Play all and Shuffle buttons", s.playButtons) { v -> edit { it.copy(playButtons = v) } }
    }
    Card("App name") { TitleStylesContent(model) }
}

@Composable
private fun PlayerSettings(model: MainViewModel, s: Settings) {
    fun edit(change: (Settings) -> Settings) = model.store.edit(change)
    Card("Floating player") {
        Toggle("Motion while playing", s.playerMotion) { v -> edit { it.copy(playerMotion = v) } }
        Toggle("Progress line", s.miniProgress) { v -> edit { it.copy(miniProgress = v) } }
    }
    Card("Gestures") {
        Toggle("Swipe the cover", s.swipeGestures, "Previous or next song") { v -> edit { it.copy(swipeGestures = v) } }
        Range("Double-tap jump", s.doubleTapSeconds.toFloat(), 5f..30f, "${s.doubleTapSeconds} sec") { v ->
            edit { it.copy(doubleTapSeconds = v.roundToInt()) }
        }
    }
    Card("Player buttons") {
        Text("How the buttons are arranged; the button at the top of the player changes their whole style.", style = MaterialTheme.typography.bodySmall)
        Choices(PlayerLayout.entries, s.playerLayout, { it.label }) { v -> edit { it.copy(playerLayout = v) } }
        Text("Button style", style = MaterialTheme.typography.bodySmall)
        Choices(ButtonSkin.entries, s.buttonSkin, { it.label }) { v -> edit { it.copy(buttonSkin = v, playerLayout = v.layout) } }
    }
    Card("Visualizer") {
        Toggle("Show visualizer", s.visualizer) { v -> edit { it.copy(visualizer = v) } }
        Choices(VisualizerStyle.entries, s.visualizerStyle, {
            when (it) {
                VisualizerStyle.BARS -> "Bars"
                VisualizerStyle.WAVE -> "Wave"
                VisualizerStyle.RADIAL -> "Radial"
            }
        }) { v -> edit { it.copy(visualizerStyle = v) } }
    }
    Card("Screen") {
        Toggle("Keep screen on", s.keepScreenOn) { v -> edit { it.copy(keepScreenOn = v) } }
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
        Toggle("Resume where you left off", s.rememberQueue, "Restores the queue when the app starts") { v ->
            model.store.edit { it.copy(rememberQueue = v) }
        }
        Toggle("Skip silence", s.skipSilence) { v -> model.store.edit { it.copy(skipSilence = v) } }
        Toggle("Pause when headphones unplug", s.pauseOnUnplug) { v ->
            model.store.edit { it.copy(pauseOnUnplug = v) }
        }
    }
}

@Composable
fun EqualizerSettings(model: MainViewModel, s: Settings) {
    val info by AudioEffects.info.collectAsState()
    Card("Equalizer") {
        Toggle("Enabled", s.eqEnabled) { v -> model.store.edit { it.copy(eqEnabled = v) } }
        EqCurve(info.frequencies.size, s.eqLevels, info.min, info.max, s.eqEnabled)
        OutlinedButton({
            model.store.edit { it.copy(eqLevels = List(info.frequencies.size) { 0 }, bassBoost = 0, virtualizer = 0, loudness = 0) }
        }) { Text("Reset") }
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

/** The band levels as bars in the theme colours. */
@Composable
private fun EqCurve(bands: Int, levels: List<Int>, min: Int, max: Int, enabled: Boolean) {
    val c = MaterialTheme.colorScheme
    Canvas(Modifier.fillMaxWidth().height(72.dp)) {
        if (bands == 0 || max <= min) return@Canvas
        val slot = size.width / bands
        val width = slot * 0.45f
        repeat(bands) { i ->
            val part = ((levels.getOrElse(i) { 0 } - min).toFloat() / (max - min)).coerceIn(0.04f, 1f)
            drawRoundRect(
                Brush.verticalGradient(listOf(c.primary, c.tertiary)),
                topLeft = Offset(i * slot + (slot - width) / 2, size.height * (1 - part)),
                size = Size(width, size.height * part),
                cornerRadius = CornerRadius(width / 2),
                alpha = if (enabled) 1f else 0.35f,
            )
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
    Card("Search") {
        Toggle("Save recent searches", s.saveSearches) { v ->
            model.store.edit { it.copy(saveSearches = v) }
            if (!v) model.store.clearSearches()
        }
        OutlinedButton({ model.store.clearSearches() }) { Text("Clear search history") }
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
    Card("Settings") {
        // Two taps, so one stray touch does not wipe every setting.
        var armed by remember { mutableStateOf(false) }
        OutlinedButton({
            if (armed) {
                model.store.edit { Settings() }
                toast(true)
            }
            armed = !armed
        }) { Text(if (armed) "Tap again to reset" else "Reset all settings") }
    }
}
