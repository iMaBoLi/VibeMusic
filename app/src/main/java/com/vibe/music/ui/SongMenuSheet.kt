@file:OptIn(ExperimentalMaterial3Api::class)

package com.vibe.music.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RemoveCircle
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vibe.music.MainViewModel

/** The menu of one track: its cover, four large shortcuts and the other actions, all in the theme. */
@Composable
fun SongMenuSheet(model: MainViewModel, menu: SongMenu, onDismiss: () -> Unit, onSheet: (Sheet) -> Unit) {
    val context = LocalContext.current
    val user by model.store.user.collectAsState()
    val c = MaterialTheme.colorScheme
    val theme = LocalVibe.current.theme
    val emojis = tabEmojis(theme)
    val song = menu.song
    val favorite = song.id in user.favorites
    fun done(action: () -> Unit) {
        action()
        onDismiss()
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = themeShape(theme, 36),
        containerColor = c.surfaceContainer.compositeOver(c.background).copy(alpha = 1f),
        contentColor = c.onSurface,
        dragHandle = {
            Text(
                "${emojis[0]}  ━━━━  ${emojis[1]}",
                Modifier.padding(top = 12.dp, bottom = 8.dp),
                color = c.primary,
                style = MaterialTheme.typography.labelLarge,
            )
        },
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val card = themeShape(theme, 26)
            Row(
                Modifier.fillMaxWidth().appear().clip(card)
                    .background(Brush.linearGradient(listOf(c.primary.copy(alpha = 0.35f), c.tertiary.copy(alpha = 0.12f))))
                    .border(1.5.dp, Brush.linearGradient(listOf(c.primary, c.tertiary.copy(alpha = 0.3f))), card)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val cover = themeShape(theme, 22)
                Artwork(song.uri, Modifier.size(76.dp).clip(cover).border(2.dp, c.primary, cover), size = 256)
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(
                        song.title,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        fontFamily = themeFont(theme),
                    )
                    Text(
                        unknownArtist(song.artist),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.onSurfaceVariant,
                    )
                    Text(
                        "${formatTime(song.duration)}  •  ${unknownAlbum(song.album)}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall,
                        color = c.primary,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tile(Icons.Rounded.SkipNext, "Play next", Modifier.weight(1f), 40) { done { model.player.playNext(song) } }
                Tile(Icons.AutoMirrored.Rounded.QueueMusic, "Queue", Modifier.weight(1f), 80) { done { model.player.enqueue(song) } }
                Tile(
                    if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    if (favorite) "Unfavorite" else "Favorite",
                    Modifier.weight(1f), 120,
                ) { done { model.store.toggleFavorite(song.id) } }
                Tile(Icons.AutoMirrored.Rounded.PlaylistAdd, "Playlist", Modifier.weight(1f), 160) {
                    done { onSheet(Sheet.AddToPlaylist(song.id)) }
                }
            }
            menu.playlistId?.let { id ->
                Line(Icons.Rounded.RemoveCircle, "Remove from this playlist", 180) {
                    done { model.store.removeFromPlaylist(id, song.id) }
                }
            }
            Line(Icons.Rounded.Edit, "Edit tags", 200) { done { onSheet(Sheet.EditTags(song)) } }
            Line(Icons.Rounded.Share, "Share", 230) { done { shareSong(context, song) } }
            Line(Icons.Rounded.Info, "Details", 260) { done { onSheet(Sheet.Details(song)) } }
        }
    }
}

/** A round gradient badge holding the icon of an action. */
@Composable
private fun Badge(icon: ImageVector, size: Int) {
    val c = MaterialTheme.colorScheme
    Box(
        Modifier.size(size.dp).clip(themeShape(LocalVibe.current.theme, 16))
            .background(Brush.linearGradient(listOf(c.primary, c.tertiary))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, Modifier.size((size * 0.55f).dp), tint = c.onPrimary)
    }
}

@Composable
private fun Tile(icon: ImageVector, label: String, modifier: Modifier, delay: Int, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val shape = themeShape(LocalVibe.current.theme, 22)
    Column(
        modifier.appear(delay).clip(shape)
            .background(c.primary.copy(alpha = 0.12f))
            .border(1.dp, c.primary.copy(alpha = 0.35f), shape)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Badge(icon, 44)
        Text(label, maxLines = 1, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun Line(icon: ImageVector, label: String, delay: Int, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val shape = themeShape(LocalVibe.current.theme, 20)
    Row(
        Modifier.fillMaxWidth().appear(delay).clip(shape)
            .background(Brush.horizontalGradient(listOf(c.primary.copy(alpha = 0.14f), Color.Transparent)))
            .border(1.dp, c.primary.copy(alpha = 0.2f), shape)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Badge(icon, 34)
        Text(label, Modifier.weight(1f).padding(horizontal = 14.dp), style = MaterialTheme.typography.titleSmall)
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.primary.copy(alpha = 0.7f))
    }
}
