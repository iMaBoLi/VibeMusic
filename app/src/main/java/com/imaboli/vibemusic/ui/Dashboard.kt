@file:OptIn(ExperimentalLayoutApi::class)

package com.imaboli.vibemusic.ui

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
import com.imaboli.vibemusic.data.Lang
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
    Section.LOOK -> tr("ظاهر و تم", "Look and theme")
    Section.PLAYER -> tr("استایل پلیر", "Player")
    Section.PLAYBACK -> tr("پخش", "Playback")
    Section.EQUALIZER -> tr("اکولایزر", "Equalizer")
    Section.LIBRARY -> tr("کتابخانه", "Library")
    Section.BACKUP -> tr("پشتیبان‌گیری", "Backup")
    Section.ABOUT -> tr("درباره", "About")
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
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("بازگشت", "Back"))
            }
            Text(section?.title() ?: tr("داشبورد", "Dashboard"), style = MaterialTheme.typography.headlineSmall)
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (section) {
                null -> Overview(model) { section = it }
                Section.LOOK -> Look(model, settings)
                Section.PLAYER -> PlayerSettings(model, settings)
                Section.PLAYBACK -> Playback(model, settings)
                Section.EQUALIZER -> EqualizerSettings(model, settings)
                Section.LIBRARY -> LibrarySettings(model, settings)
                Section.BACKUP -> Backup(model)
                Section.ABOUT -> About()
            }
            Box(Modifier.size(16.dp))
        }
    }
}

@Composable
private fun Overview(model: MainViewModel, onOpen: (Section) -> Unit) {
    val songs by model.songs.collectAsState()
    val user by model.store.user.collectAsState()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Stat("${songs.size}", tr("آهنگ", "Songs"), Modifier.weight(1f))
        Stat("${user.playCounts.values.sum()}", tr("پخش", "Plays"), Modifier.weight(1f))
        Stat("${user.listenedMs / 60_000}", tr("دقیقه", "Minutes"), Modifier.weight(1f))
        Stat("${user.favorites.size}", tr("محبوب", "Liked"), Modifier.weight(1f))
    }
    Section.entries.chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            row.forEach { s ->
                Column(
                    Modifier.weight(1f).vibeSurface().clickable { onOpen(s) }.padding(20.dp),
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
    Column(Modifier.fillMaxWidth().vibeSurface().padding(16.dp)) {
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
    Card(tr("زبان", "Language")) {
        Choices(Lang.entries, s.lang, { if (it == Lang.FA) "فارسی" else "English" }) { v -> edit { it.copy(lang = v) } }
    }
    Card(tr("حالت نمایش", "Mode")) {
        Choices(ThemeMode.entries, s.themeMode, {
            when (it) {
                ThemeMode.SYSTEM -> tr("سیستم", "System")
                ThemeMode.LIGHT -> tr("روشن", "Light")
                ThemeMode.DARK -> tr("تیره", "Dark")
            }
        }) { v -> edit { it.copy(themeMode = v) } }
        Toggle(tr("مشکی خالص (AMOLED)", "Pure black (AMOLED)"), s.amoled) { v -> edit { it.copy(amoled = v) } }
    }
    Card(tr("پالت رنگ", "Color palette")) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Palette.entries.forEach { p ->
                val (a, b) = p.colors()
                Box(
                    Modifier.size(46.dp)
                        .border(3.dp, if (p == s.palette) MaterialTheme.colorScheme.onSurface else androidx.compose.ui.graphics.Color.Transparent, CircleShape)
                        .padding(5.dp)
                        .background(Brush.linearGradient(listOf(a, b)), CircleShape)
                        .clickable { edit { it.copy(palette = p) } },
                )
            }
        }
        Text(paletteName(s.palette))
    }
    Card(tr("استایل برنامه", "App style")) {
        Choices(AppStyle.entries, s.appStyle, {
            when (it) {
                AppStyle.GLASS -> tr("شیشه‌ای", "Glass")
                AppStyle.SOLID -> tr("ساده", "Solid")
                AppStyle.NEON -> tr("نئون", "Neon")
                AppStyle.SOFT -> tr("نرم", "Soft")
                AppStyle.MINIMAL -> tr("مینیمال", "Minimal")
            }
        }) { v -> edit { it.copy(appStyle = v) } }
        Range(tr("گردی گوشه‌ها", "Corner radius"), s.cornerRadius.toFloat(), 0f..36f, "${s.cornerRadius}") { v ->
            edit { it.copy(cornerRadius = v.roundToInt()) }
        }
        Range(tr("اندازهٔ متن", "Text size"), s.fontScale, 0.85f..1.3f, "${(s.fontScale * 100).roundToInt()}%") { v ->
            edit { it.copy(fontScale = v) }
        }
        Toggle(tr("فهرست فشرده", "Compact list"), s.compactList) { v -> edit { it.copy(compactList = v) } }
    }
}

@Composable
private fun paletteName(p: Palette): String = when (p) {
    Palette.AURORA -> tr("شفق", "Aurora")
    Palette.OCEAN -> tr("اقیانوس", "Ocean")
    Palette.SUNSET -> tr("غروب", "Sunset")
    Palette.FOREST -> tr("جنگل", "Forest")
    Palette.ROSE -> tr("رز", "Rose")
    Palette.GOLD -> tr("طلایی", "Gold")
    Palette.GRAPE -> tr("انگوری", "Grape")
    Palette.MONO -> tr("تک‌رنگ", "Mono")
    Palette.DYNAMIC -> tr("رنگ سیستم (اندروید ۱۲+)", "System colors (Android 12+)")
    Palette.ARTWORK -> tr("رنگ کاور آهنگ", "Album art colors")
}

@Composable
private fun PlayerSettings(model: MainViewModel, s: Settings) {
    Card(tr("استایل پلیر", "Player style")) {
        Choices(PlayerStyle.entries, s.playerStyle, { playerStyleName(it) }) { v -> model.store.edit { it.copy(playerStyle = v) } }
    }
    Card(tr("موج صدا", "Visualizer")) {
        Toggle(tr("نمایش موج صدا", "Show visualizer"), s.visualizer) { v -> model.store.edit { it.copy(visualizer = v) } }
        Choices(VisualizerStyle.entries, s.visualizerStyle, {
            when (it) {
                VisualizerStyle.BARS -> tr("میله‌ای", "Bars")
                VisualizerStyle.WAVE -> tr("موجی", "Wave")
                VisualizerStyle.RADIAL -> tr("دایره‌ای", "Radial")
            }
        }) { v -> model.store.edit { it.copy(visualizerStyle = v) } }
    }
    Card(tr("صفحه", "Screen")) {
        Toggle(tr("صفحه روشن بماند", "Keep screen on"), s.keepScreenOn) { v -> model.store.edit { it.copy(keepScreenOn = v) } }
    }
}

@Composable
fun SpeedControls(model: MainViewModel) {
    val s by model.store.settings.collectAsState()
    Range(tr("سرعت پخش", "Speed"), s.speed, 0.5f..2f, "%.2fx".format(s.speed)) { v ->
        model.store.edit { it.copy(speed = (v * 20).roundToInt() / 20f) }
    }
    Range(tr("زیر و بمی صدا", "Pitch"), s.pitch, 0.5f..2f, "%.2fx".format(s.pitch)) { v ->
        model.store.edit { it.copy(pitch = (v * 20).roundToInt() / 20f) }
    }
    OutlinedButton({ model.store.edit { it.copy(speed = 1f, pitch = 1f) } }) { Text(tr("بازنشانی", "Reset")) }
}

@Composable
private fun Playback(model: MainViewModel, s: Settings) {
    Card(tr("سرعت و زیر و بمی", "Speed and pitch")) { SpeedControls(model) }
    Card(tr("رفتار پخش", "Behavior")) {
        Toggle(tr("رد کردن سکوت", "Skip silence"), s.skipSilence) { v -> model.store.edit { it.copy(skipSilence = v) } }
        Toggle(tr("توقف هنگام جدا شدن هدفون", "Pause when headphones unplug"), s.pauseOnUnplug) { v ->
            model.store.edit { it.copy(pauseOnUnplug = v) }
        }
    }
}

@Composable
private fun EqualizerSettings(model: MainViewModel, s: Settings) {
    val info by AudioEffects.info.collectAsState()
    Card(tr("اکولایزر", "Equalizer")) {
        Toggle(tr("فعال", "Enabled"), s.eqEnabled) { v -> model.store.edit { it.copy(eqEnabled = v) } }
        if (info.frequencies.isEmpty()) {
            Text(tr("این دستگاه اکولایزر ندارد یا پخش‌کننده هنوز آماده نیست.", "No equalizer on this device, or the player is not ready yet."))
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
                    "%+.1f dB".format(level / 100f),
                ) { v ->
                    model.store.edit { old ->
                        old.copy(eqLevels = List(info.frequencies.size) { if (it == band) v.roundToInt() else old.eqLevels.getOrElse(it) { 0 } })
                    }
                }
            }
        }
    }
    Card(tr("جلوه‌ها", "Effects")) {
        Text(tr("با روشن بودن اکولایزر اعمال می‌شوند.", "Applied while the equalizer is enabled."), style = MaterialTheme.typography.bodySmall)
        Range(tr("تقویت باس", "Bass boost"), s.bassBoost.toFloat(), 0f..1000f, "${s.bassBoost / 10}%") { v ->
            model.store.edit { it.copy(bassBoost = v.roundToInt()) }
        }
        Range(tr("صدای فراگیر", "Virtualizer"), s.virtualizer.toFloat(), 0f..1000f, "${s.virtualizer / 10}%") { v ->
            model.store.edit { it.copy(virtualizer = v.roundToInt()) }
        }
        Range(tr("افزایش بلندی", "Loudness"), s.loudness.toFloat(), 0f..1500f, "%.1f dB".format(s.loudness / 100f)) { v ->
            model.store.edit { it.copy(loudness = v.roundToInt()) }
        }
    }
}

@Composable
private fun LibrarySettings(model: MainViewModel, s: Settings) {
    val songs by model.songs.collectAsState()
    Card(tr("فیلتر", "Filter")) {
        Range(tr("حداقل مدت آهنگ", "Minimum duration"), s.minDurationSec.toFloat(), 0f..120f, "${s.minDurationSec} ${tr("ثانیه", "sec")}") { v ->
            model.store.edit { it.copy(minDurationSec = v.roundToInt()) }
        }
        Button({ model.scan() }) { Text(tr("اسکن دوبارهٔ کتابخانه", "Rescan library")) }
    }
    Card(tr("پوشه‌ها", "Folders")) {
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
    val done = tr("انجام شد", "Done")
    val failed = tr("ناموفق بود", "Failed")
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
    Card(tr("تنظیمات، علاقه‌مندی‌ها و لیست‌ها", "Settings, favorites and playlists")) {
        Button({ export.launch("vibe-music-backup.json") }) { Text(tr("ذخیرهٔ فایل پشتیبان", "Save a backup file")) }
        OutlinedButton({ restore.launch(arrayOf("*/*")) }) { Text(tr("بازیابی از فایل", "Restore from a file")) }
    }
    Card(tr("آمار", "Statistics")) {
        OutlinedButton({
            model.store.resetStats()
            toast(true)
        }) { Text(tr("صفر کردن آمار پخش", "Reset listening statistics")) }
    }
}

@Composable
private fun About() {
    val context = LocalContext.current
    val version = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
    Card("Vibe Music") {
        Text(tr("نسخه ", "Version ") + version)
        Text(tr("پخش‌کنندهٔ موسیقی آفلاین، بدون تبلیغ و بدون اینترنت.", "Offline music player with no ads and no internet access."))
        Text(tr("فونت وزیرمتن، مجوز SIL OFL 1.1", "Vazirmatn font, SIL OFL 1.1"), style = MaterialTheme.typography.bodySmall)
    }
}
