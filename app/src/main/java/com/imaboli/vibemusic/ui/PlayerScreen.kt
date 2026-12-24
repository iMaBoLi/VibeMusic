@file:OptIn(ExperimentalFoundationApi::class)

package com.imaboli.vibemusic.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.imaboli.vibemusic.MainViewModel
import com.imaboli.vibemusic.data.PlayerStyle
import com.imaboli.vibemusic.playback.PlayerState
import androidx.media3.common.Player
import kotlinx.coroutines.delay

@Composable
private fun rememberPosition(model: MainViewModel, trackId: String?): State<Long> {
    val visible by model.visible.collectAsState()
    return produceState(model.player.position, trackId, visible) {
        while (visible) {
            value = model.player.position
            delay(250)
        }
    }
}

@Composable
fun MiniPlayer(model: MainViewModel, onOpen: () -> Unit) {
    val state by model.player.state.collectAsState()
    val track = state.current ?: return
    val position by rememberPosition(model, track.id)
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)
            .vibeSurface()
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
            .clickable(onClick = onOpen),
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Artwork(track.uri, Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)), size = 128)
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(track.title, Modifier.basicMarquee(), maxLines = 1, style = MaterialTheme.typography.titleSmall)
                Text(unknownArtist(track.artist), maxLines = 1, style = MaterialTheme.typography.bodySmall)
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row {
                    IconButton({ model.player.previous() }) { Icon(Icons.Rounded.SkipPrevious, tr("قبلی", "Previous")) }
                    IconButton({ model.player.toggle() }) {
                        Icon(if (state.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, tr("پخش و توقف", "Play or pause"))
                    }
                    IconButton({ model.player.next() }) { Icon(Icons.Rounded.SkipNext, tr("بعدی", "Next")) }
                }
            }
        }
        LinearProgressIndicator(
            progress = { if (state.duration > 0) position.toFloat() / state.duration else 0f },
            modifier = Modifier.fillMaxWidth().height(2.dp),
        )
    }
}

@Composable
fun PlayerScreen(model: MainViewModel, onClose: () -> Unit, onSheet: (Sheet) -> Unit) {
    val state by model.player.state.collectAsState()
    val settings by model.store.settings.collectAsState()
    val user by model.store.user.collectAsState()
    val visible by model.visible.collectAsState()
    val track = state.current ?: return
    val position by rememberPosition(model, track.id)
    val style = settings.playerStyle
    val immersive = style == PlayerStyle.IMMERSIVE

    Box(Modifier.fillMaxSize()) {
        if (immersive) {
            Artwork(track.uri, Modifier.fillMaxSize(), size = 1080)
            val bg = MaterialTheme.colorScheme.background
            Box(
                Modifier.fillMaxSize()
                    .background(Brush.verticalGradient(listOf(bg.copy(alpha = 0.55f), bg.copy(alpha = 0.3f), bg.copy(alpha = 0.97f)))),
            )
        }
        Column(
            Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClose) { Icon(Icons.Rounded.KeyboardArrowDown, tr("بستن", "Close")) }
                Text(
                    "${state.index + 1} / ${state.queue.size}",
                    Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelLarge,
                )
                StyleMenu(model)
            }

            val cover = Modifier.widthIn(max = 360.dp).fillMaxWidth(0.88f).aspectRatio(1f)
                .trackGestures(model)
            Spacer(Modifier.height(12.dp))
            when (style) {
                PlayerStyle.GLASS -> Box(cover.vibeSurface().padding(14.dp)) {
                    Artwork(track.uri, Modifier.fillMaxSize().clip(MaterialTheme.shapes.large), size = 900)
                }
                PlayerStyle.VINYL -> Vinyl(track.uri, state.playing && visible, cover)
                PlayerStyle.CASSETTE -> Cassette(track.uri, state.playing && visible, cover)
                PlayerStyle.IMMERSIVE -> Spacer(cover)
                PlayerStyle.CIRCLE -> CircleCover(
                    track.uri,
                    if (state.duration > 0) position.toFloat() / state.duration else 0f,
                    cover,
                )
                PlayerStyle.MINIMAL -> Box(cover, contentAlignment = Alignment.Center) {
                    Text(
                        track.title,
                        style = MaterialTheme.typography.displaySmall,
                        textAlign = TextAlign.Center,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            if (style != PlayerStyle.MINIMAL) {
                Text(track.title, Modifier.basicMarquee(), maxLines = 1, style = MaterialTheme.typography.titleLarge)
            }
            Text(
                unknownArtist(track.artist),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.error) {
                Text(tr("پخش این فایل ممکن نشد", "This file could not be played"), color = MaterialTheme.colorScheme.error)
            }
            if (settings.visualizer && visible) {
                AudioVisualizer(settings.visualizerStyle, state.playing, Modifier.fillMaxWidth().height(72.dp))
            }

            SeekBar(position, state.duration) { model.player.seekTo(it) }
            Controls(model, state)

            val favorite = track.id in user.favorites
            val song = model.songs.collectAsState().value.firstOrNull { it.id == track.id }
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                IconButton({ model.store.toggleFavorite(track.id) }) {
                    Icon(
                        if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        tr("علاقه‌مندی", "Favorite"),
                        tint = if (favorite) MaterialTheme.colorScheme.primary else androidx.compose.material3.LocalContentColor.current,
                    )
                }
                if (song != null) {
                    IconButton({ onSheet(Sheet.AddToPlaylist(song.id)) }) {
                        Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, tr("افزودن به لیست", "Add to playlist"))
                    }
                }
                IconButton({ onSheet(Sheet.LyricsSheet) }) { Icon(Icons.Rounded.Lyrics, tr("متن آهنگ", "Lyrics")) }
                IconButton({ onSheet(Sheet.Queue) }) { Icon(Icons.AutoMirrored.Rounded.QueueMusic, tr("صف پخش", "Queue")) }
                IconButton({ onSheet(Sheet.Sleep) }) { Icon(Icons.Rounded.Bedtime, tr("تایمر خواب", "Sleep timer")) }
                IconButton({ onSheet(Sheet.Speed) }) { Icon(Icons.Rounded.Speed, tr("سرعت", "Speed")) }
            }
        }
    }
}

/** Swipe for previous and next; double tap either half to jump ten seconds. */
private fun Modifier.trackGestures(model: MainViewModel): Modifier = this
    .pointerInput(model) {
        var total = 0f
        detectHorizontalDragGestures(
            onDragStart = { total = 0f },
            onDragEnd = {
                if (total < -120f) model.player.next() else if (total > 120f) model.player.previous()
            },
        ) { _, amount -> total += amount }
    }
    .pointerInput(model) {
        detectTapGestures(onDoubleTap = { model.player.seekBy(if (it.x > size.width / 2) 10_000 else -10_000) })
    }

@Composable
private fun StyleMenu(model: MainViewModel) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton({ open = true }) { Icon(Icons.Rounded.Palette, tr("استایل پلیر", "Player style")) }
        DropdownMenu(open, { open = false }) {
            PlayerStyle.entries.forEach { style ->
                DropdownMenuItem(
                    text = { Text(playerStyleName(style)) },
                    onClick = {
                        model.store.edit { it.copy(playerStyle = style) }
                        open = false
                    },
                )
            }
        }
    }
}

@Composable
fun playerStyleName(style: PlayerStyle): String = when (style) {
    PlayerStyle.GLASS -> tr("شیشه‌ای", "Glass")
    PlayerStyle.VINYL -> tr("صفحهٔ گرامافون", "Vinyl")
    PlayerStyle.CASSETTE -> tr("نوار کاست", "Cassette")
    PlayerStyle.IMMERSIVE -> tr("تمام‌صفحه", "Immersive")
    PlayerStyle.CIRCLE -> tr("دایره‌ای", "Circle")
    PlayerStyle.MINIMAL -> tr("مینیمال", "Minimal")
}

/** Degrees that keep advancing while something plays. Read it only while drawing. */
@Composable
private fun rememberSpin(spinning: Boolean, degreesPerSecond: Float): State<Float> {
    val angle = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(spinning) {
        var last = 0L
        while (spinning) {
            withFrameNanos {
                if (last != 0L) angle.floatValue = (angle.floatValue + (it - last) / 1e9f * degreesPerSecond) % 360f
                last = it
            }
        }
    }
    return angle
}

@Composable
private fun Vinyl(uri: android.net.Uri?, spinning: Boolean, modifier: Modifier) {
    val angle = rememberSpin(spinning, 40f)
    Box(
        modifier.graphicsLayer { rotationZ = angle.value }.shadow(16.dp, CircleShape).background(Color(0xFF101012), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2
            for (i in 0..9) {
                drawCircle(Color.White.copy(alpha = 0.07f), r * (0.55f + i * 0.043f), style = Stroke(1.dp.toPx()))
            }
        }
        Artwork(uri, Modifier.fillMaxSize(0.5f).clip(CircleShape), size = 500)
        Box(Modifier.size(14.dp).background(Color(0xFF101012), CircleShape))
    }
}

@Composable
private fun Cassette(uri: android.net.Uri?, spinning: Boolean, modifier: Modifier) {
    val angle = rememberSpin(spinning, 120f)
    val c = MaterialTheme.colorScheme
    Box(modifier, contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1.55f).shadow(12.dp, RoundedCornerShape(18.dp))
                .background(Color(0xFF26262B), RoundedCornerShape(18.dp)).padding(14.dp),
        ) {
            Artwork(uri, Modifier.fillMaxWidth().aspectRatio(1.75f).clip(RoundedCornerShape(10.dp)), size = 700)
            Canvas(Modifier.fillMaxSize()) {
                val window = Size(size.width * 0.72f, size.height * 0.36f)
                drawRoundRect(
                    Color(0xE6101012),
                    topLeft = Offset((size.width - window.width) / 2, (size.height - window.height) / 2),
                    size = window,
                    cornerRadius = CornerRadius(window.height / 2),
                )
                val reel = window.height * 0.36f
                for (x in listOf(size.width * 0.3f, size.width * 0.7f)) {
                    val at = Offset(x, size.height / 2)
                    drawCircle(Color.White, reel, at)
                    drawCircle(Color(0xFF101012), reel * 0.55f, at)
                    rotate(angle.value, at) {
                        for (i in 0 until 3) rotate(i * 60f, at) {
                            drawLine(Color.White, at - Offset(reel * 0.6f, 0f), at + Offset(reel * 0.6f, 0f), 4.dp.toPx())
                        }
                    }
                }
                drawRect(c.primary, Offset(0f, size.height - 8.dp.toPx()), Size(size.width, 8.dp.toPx()))
            }
        }
    }
}

@Composable
private fun CircleCover(uri: android.net.Uri?, progress: Float, modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(6.dp)) {
            val stroke = Stroke(7.dp.toPx(), cap = StrokeCap.Round)
            drawArc(c.surfaceVariant, -90f, 360f, false, style = stroke)
            drawArc(c.primary, -90f, 360f * progress.coerceIn(0f, 1f), false, style = stroke)
        }
        Artwork(uri, Modifier.fillMaxSize(0.86f).clip(CircleShape), size = 800)
    }
}

@Composable
private fun SeekBar(position: Long, duration: Long, onSeek: (Long) -> Unit) {
    var dragging by remember { mutableStateOf<Float?>(null) }
    val max = duration.coerceAtLeast(1).toFloat()
    val value = dragging ?: position.toFloat().coerceIn(0f, max)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(Modifier.fillMaxWidth()) {
            Slider(
                value = value,
                onValueChange = { dragging = it },
                onValueChangeFinished = {
                    dragging?.let { onSeek(it.toLong()) }
                    dragging = null
                },
                valueRange = 0f..max,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(value.toLong()), style = MaterialTheme.typography.labelMedium)
                Text(formatTime(duration), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun Controls(model: MainViewModel, state: PlayerState) {
    val c = MaterialTheme.colorScheme
    val idle = c.onSurfaceVariant
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
                IconButton({ model.player.toggleShuffle() }) {
                    Icon(Icons.Rounded.Shuffle, tr("تصادفی", "Shuffle"), tint = if (state.shuffle) c.primary else idle)
                }
                IconButton({ model.player.previous() }) {
                    Icon(Icons.Rounded.SkipPrevious, tr("قبلی", "Previous"), Modifier.size(36.dp))
                }
                FilledIconButton({ model.player.toggle() }, Modifier.size(72.dp)) {
                    Icon(
                        if (state.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        tr("پخش و توقف", "Play or pause"),
                        Modifier.size(40.dp),
                    )
                }
                IconButton({ model.player.next() }) {
                    Icon(Icons.Rounded.SkipNext, tr("بعدی", "Next"), Modifier.size(36.dp))
                }
                IconButton({ model.player.cycleRepeat() }) {
                    Icon(
                        if (state.repeat == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        tr("تکرار", "Repeat"),
                        tint = if (state.repeat == Player.REPEAT_MODE_OFF) idle else c.primary,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(48.dp)) {
                IconButton({ model.player.seekBy(-10_000) }) { Icon(Icons.Rounded.Replay10, tr("۱۰ ثانیه عقب", "Back 10s")) }
                IconButton({ model.player.seekBy(10_000) }) { Icon(Icons.Rounded.Forward10, tr("۱۰ ثانیه جلو", "Forward 10s")) }
            }
        }
    }
}
