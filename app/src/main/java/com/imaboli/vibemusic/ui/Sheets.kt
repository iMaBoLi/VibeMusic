@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.imaboli.vibemusic.ui

import androidx.compose.animation.animateContentSize
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.RemoveCircle
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imaboli.vibemusic.MainViewModel
import com.imaboli.vibemusic.data.Lyrics
import com.imaboli.vibemusic.data.Song
import com.imaboli.vibemusic.playback.SleepTimer
import kotlinx.coroutines.delay

sealed interface Sheet {
    data object Queue : Sheet
    data object Themes : Sheet
    data object TitleStyles : Sheet
    data object TitleEmoji : Sheet
    data object Sleep : Sheet
    data object Speed : Sheet
    data object LyricsSheet : Sheet
    data class AddToPlaylist(val songId: String) : Sheet
    data class Details(val song: Song) : Sheet
    data class EditTags(val song: Song) : Sheet
}

@Composable
private fun Action(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().appear().clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null)
        Text(label, Modifier.padding(horizontal = 16.dp))
    }
}

@Composable
fun SongMenuSheet(model: MainViewModel, menu: SongMenu, onDismiss: () -> Unit, onSheet: (Sheet) -> Unit) {
    val context = LocalContext.current
    val user by model.store.user.collectAsState()
    val song = menu.song
    fun done(action: () -> Unit) {
        action()
        onDismiss()
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(song.title, Modifier.padding(horizontal = 24.dp), style = MaterialTheme.typography.titleMedium)
        Action(Icons.Rounded.SkipNext, "Play next") { done { model.player.playNext(song) } }
        Action(Icons.AutoMirrored.Rounded.QueueMusic, "Add to queue") { done { model.player.enqueue(song) } }
        Action(
            Icons.Rounded.Favorite,
            if (song.id in user.favorites) "Remove from favorites"
            else "Add to favorites",
        ) { done { model.store.toggleFavorite(song.id) } }
        Action(Icons.AutoMirrored.Rounded.PlaylistAdd, "Add to playlist") {
            done { onSheet(Sheet.AddToPlaylist(song.id)) }
        }
        menu.playlistId?.let { id ->
            Action(Icons.Rounded.RemoveCircle, "Remove from this playlist") {
                done { model.store.removeFromPlaylist(id, song.id) }
            }
        }
        Action(Icons.Rounded.Edit, "Edit tags") { done { onSheet(Sheet.EditTags(song)) } }
        Action(Icons.Rounded.Share, "Share") { done { shareSong(context, song) } }
        Action(Icons.Rounded.Info, "Details") { done { onSheet(Sheet.Details(song)) } }
    }
}

@Composable
fun SheetHost(model: MainViewModel, sheet: Sheet, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().animateContentSize().appear(80).padding(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
            when (sheet) {
                Sheet.Queue -> QueueContent(model)
                Sheet.Themes -> ThemesContent(model)
                Sheet.TitleStyles -> TitleStylesContent(model)
                Sheet.TitleEmoji -> TitleEmojiContent(model)
                Sheet.Sleep -> SleepContent()
                Sheet.Speed -> SpeedControls(model)
                Sheet.LyricsSheet -> LyricsContent(model)
                is Sheet.AddToPlaylist -> AddContent(model, sheet.songId, onDismiss)
                is Sheet.Details -> DetailsContent(sheet.song)
                is Sheet.EditTags -> TagContent(model, sheet.song, onDismiss)
            }
        }
    }
}

@Composable
private fun Title(text: String) {
    Text(text, Modifier.padding(bottom = 8.dp), style = MaterialTheme.typography.titleLarge)
}

@Composable
private fun QueueContent(model: MainViewModel) {
    val state by model.player.state.collectAsState()
    val list = rememberLazyListState(state.index.coerceAtLeast(0))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Queue", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
        TextButton({ model.clearQueue() }) { Text("Clear") }
    }
    LazyColumn(Modifier.heightIn(max = 420.dp), state = list) {
        itemsIndexed(state.queue) { i, item ->
            Row(Modifier.fillMaxWidth().clickable { model.player.jumpTo(i) }, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    item.title,
                    Modifier.weight(1f).padding(vertical = 12.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (i == state.index) MaterialTheme.colorScheme.primary else Color.Unspecified,
                )
                IconButton({ model.player.move(i, i - 1) }, enabled = i > 0) {
                    Icon(Icons.Rounded.KeyboardArrowUp, "Up")
                }
                IconButton({ model.player.move(i, i + 1) }, enabled = i < state.queue.lastIndex) {
                    Icon(Icons.Rounded.KeyboardArrowDown, "Down")
                }
                IconButton({ model.player.remove(i) }) { Icon(Icons.Rounded.Close, "Remove") }
            }
        }
    }
}

@Composable
private fun ThemesContent(model: MainViewModel) {
    val settings by model.store.settings.collectAsState()
    Title("🎨 App theme")
    Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
        ThemeGrid(settings.playerStyle) { style -> model.store.edit { it.copy(playerStyle = style) } }
    }
}

@Composable
private fun SleepContent() {
    val sleep by SleepTimer.state.collectAsState()
    val remaining by produceState(sleep.remaining(), sleep) {
        while (true) {
            value = sleep.remaining()
            delay(1000)
        }
    }
    Title("Sleep timer")
    Text(
        when {
            sleep.afterTrack -> "Stops after this track"
            sleep.endsAt != null -> "Time left: " + formatTime(remaining)
            else -> "Off"
        },
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(5, 10, 15, 30, 45, 60, 90).forEach { m ->
            AssistChip({ SleepTimer.minutes(m) }, { Text("$m min") })
        }
        AssistChip({ SleepTimer.afterTrack() }, { Text("End of track") })
        if (sleep.active) AssistChip({ SleepTimer.cancel() }, { Text("Cancel") })
    }
}

@Composable
private fun LyricsContent(model: MainViewModel) {
    val context = LocalContext.current
    val state by model.player.state.collectAsState()
    val id = state.current?.id ?: return
    // Files opened from other apps have a URI as their id, which is not a usable file name.
    if (!id.all { it.isDigit() }) {
        Text("Lyrics are available for library songs only.")
        return
    }
    var raw by remember(id) { mutableStateOf(Lyrics.load(context, id).orEmpty()) }
    var editing by remember(id) { mutableStateOf(false) }
    var draft by remember(id) { mutableStateOf(raw) }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull() ?: return@rememberLauncherForActivityResult
        Lyrics.save(context, id, text)
        raw = text
        draft = text
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Lyrics", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
        TextButton({ importer.launch(arrayOf("*/*")) }) { Text("Import LRC") }
        TextButton({
            if (editing) {
                Lyrics.save(context, id, draft)
                raw = draft
            } else draft = raw
            editing = !editing
        }) { Text(if (editing) "Save" else "Edit") }
    }
    if (editing) {
        OutlinedTextField(
            draft,
            { draft = it },
            Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 360.dp),
            placeholder = { Text("[00:12.00] …") },
        )
        return
    }
    val lines = remember(raw) { Lyrics.parse(raw) }
    if (lines.isEmpty()) {
        Text("No lyrics yet.")
        return
    }
    val position by produceState(model.player.position, id) {
        while (true) {
            value = model.player.position
            delay(300)
        }
    }
    val active = lines.indexOfLast { it.timeMs >= 0 && it.timeMs <= position }
    val list = rememberLazyListState()
    LaunchedEffect(active) { if (active >= 0) list.animateScrollToItem((active - 3).coerceAtLeast(0)) }
    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp), state = list) {
        itemsIndexed(lines) { i, line ->
            Text(
                line.text,
                Modifier.fillMaxWidth()
                    .clickable(enabled = line.timeMs >= 0) { model.player.seekTo(line.timeMs) }
                    .padding(vertical = 8.dp),
                textAlign = TextAlign.Center,
                style = if (i == active) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
                color = if (i == active) MaterialTheme.colorScheme.primary else Color.Unspecified,
            )
        }
    }
}

@Composable
private fun AddContent(model: MainViewModel, songId: String, onDismiss: () -> Unit) {
    val user by model.store.user.collectAsState()
    var creating by remember { mutableStateOf(false) }
    Title("Add to playlist")
    TextButton({ creating = true }) { Text("+ New playlist") }
    LazyColumn(Modifier.heightIn(max = 360.dp)) {
        itemsIndexed(user.playlists) { _, p ->
            Action(Icons.AutoMirrored.Rounded.QueueMusic, p.name) {
                model.store.addToPlaylist(p.id, songId)
                onDismiss()
            }
        }
    }
    if (creating) {
        NameDialog("New playlist", "", { creating = false }) {
            model.store.createPlaylist(it, listOf(songId))
            creating = false
            onDismiss()
        }
    }
}

@Composable
private fun DetailsContent(song: Song) {
    Title("Details")
    listOf(
        "Title" to song.title,
        "Artist" to unknownArtist(song.artist),
        "Album" to unknownAlbum(song.album),
        "Folder" to song.folder,
        "Duration" to formatTime(song.duration),
        "Year" to if (song.year > 0) song.year.toString() else "—",
        "Size" to english("%.1f MB", song.size / 1_048_576.0),
    ).forEach { (label, value) ->
        Column(Modifier.padding(vertical = 4.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value)
        }
    }
}
