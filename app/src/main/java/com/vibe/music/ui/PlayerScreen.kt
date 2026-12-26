@file:OptIn(ExperimentalFoundationApi::class)

package com.vibe.music.ui

import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import com.vibe.music.data.ButtonSkin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.unit.Dp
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.Equalizer
import com.vibe.music.MainViewModel
import com.vibe.music.data.PlayerLayout
import com.vibe.music.data.PlayerStyle
import androidx.compose.foundation.layout.offset
import com.vibe.music.playback.PlayerState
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

/** Room lists leave at the bottom so the floating player never hides the last row. */
val FloatingPlayerSpace = 104.dp

/** Room a list leaves at its end for the navigation bar and, while a song is loaded, the floating player. */
@Composable
fun bottomSpace(playing: Boolean): Dp =
    WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + if (playing) FloatingPlayerSpace else 0.dp

@Composable
fun MiniPlayer(model: MainViewModel, onOpen: () -> Unit) {
    val state by model.player.state.collectAsState()
    val settings by model.store.settings.collectAsState()
    val track = state.current ?: return
    val position by rememberPosition(model, track.id)
    val c = MaterialTheme.colorScheme
    val vibe = LocalVibe.current
    val shape = themeShape(vibe.theme, 28)
    // While a song plays the whole bar floats, its cover spins and a light runs around its edge.
    val motion = if (state.playing && settings.playerMotion) {
        val transition = rememberInfiniteTransition(label = "mini")
        val bob by transition.animateFloat(-1f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "bob")
        val sweep by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "sweep")
        bob to sweep
    } else 0f to 0f
    val (bob, sweep) = motion
    val spin = rememberSpin(state.playing, 45f)
    // A deep shade of the accent with white text, so the bar never melts into the page.
    val deep = lerp(c.primary, Color.Black, 0.5f)
    val deeper = lerp(c.tertiary, Color.Black, 0.62f)
    val page = c.background
    CompositionLocalProvider(LocalContentColor provides Color.White) {
    Column(
        // The page fades out behind the bar.
        Modifier.drawBehind { drawRect(Brush.verticalGradient(listOf(Color.Transparent, page.copy(alpha = 0.92f)))) }
            .padding(horizontal = 12.dp, vertical = 10.dp).widthIn(max = 520.dp).fillMaxWidth()
            .graphicsLayer {
                translationY = bob * 4.dp.toPx()
                scaleX = 1f + bob * 0.008f
                scaleY = scaleX
            }
            .shadow(18.dp, shape, ambientColor = c.primary, spotColor = c.primary)
            .clip(shape)
            .background(Brush.linearGradient(listOf(deep, deeper)))
            .drawWithContent {
                drawContent()
                val x = sweep * size.width * 2
                drawOutline(
                    shape.createOutline(size, layoutDirection, this),
                    Brush.linearGradient(
                        listOf(c.primary, Color.White, c.tertiary, c.primary),
                        Offset(x, 0f), Offset(x + size.width, size.height), TileMode.Repeated,
                    ),
                    // Half of the stroke is clipped away.
                    style = Stroke(5.dp.toPx()),
                )
            }
            .clickable(onClick = onOpen),
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Artwork(track.uri, Modifier.size(46.dp).graphicsLayer { rotationZ = spin.value }.clip(CircleShape), size = 128)
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.playing) PlayingBars(true, Modifier.padding(end = 6.dp).size(24.dp).clip(CircleShape))
                    Text(track.title, Modifier.basicMarquee(), maxLines = 1, style = MaterialTheme.typography.titleSmall)
                }
                Text(unknownArtist(track.artist), maxLines = 1, style = MaterialTheme.typography.bodySmall)
            }
            Row {
                IconButton({ model.player.previous() }) { Icon(Icons.Rounded.SkipPrevious, "Previous") }
                IconButton({ model.player.toggle() }, Modifier.background(Color.White, CircleShape)) {
                    Icon(if (state.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Play or pause", tint = deep)
                }
                IconButton({ model.player.next() }) { Icon(Icons.Rounded.SkipNext, "Next") }
            }
        }
        if (settings.miniProgress) {
            LinearProgressIndicator(
                progress = { if (state.duration > 0) position.toFloat() / state.duration else 0f },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 4.dp).height(3.dp),
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.25f),
            )
        }
    }
    }
}

@Composable
fun PlayerScreen(model: MainViewModel, onClose: () -> Unit, onSheet: (Sheet) -> Unit) {
    val settings by model.store.settings.collectAsState()
    PlayerColors(settings.playerStyle) {
        AnimatedContent(
            settings.playerStyle,
            transitionSpec = { fadeIn(tween(450)) + scaleIn(tween(450), 0.92f) togetherWith fadeOut(tween(250)) },
            label = "theme",
        ) { style ->
            PlayerColors(style) { PlayerBody(model, style, onClose, onSheet) }
        }
    }
}

@Composable
internal fun PlayerBackground(style: PlayerStyle, uri: android.net.Uri?) {
    val c = MaterialTheme.colorScheme
    val drift by rememberInfiniteTransition(label = "bg").animateFloat(
        0f, 1f, infiniteRepeatable(tween(7000), RepeatMode.Reverse), label = "drift",
    )
    // Falling petals, code rain and waves need a clock that only moves forwards.
    val clock = if (style in animatedBackgrounds) {
        rememberInfiniteTransition(label = "clock").animateFloat(
            0f, 1f, infiniteRepeatable(tween(12_000, easing = LinearEasing)), label = "time",
        )
    } else null
    Box(Modifier.fillMaxSize().background(c.background)) {
        if (style == PlayerStyle.IMMERSIVE) {
            Artwork(uri, Modifier.fillMaxSize().graphicsLayer { scaleX = 1.05f + drift * 0.12f; scaleY = scaleX }, size = 1080)
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Black.copy(alpha = 0.2f), Color.Black.copy(alpha = 0.95f))),
                ),
            )
        }
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            when (style) {
                PlayerStyle.GLASS -> {
                    fun blob(color: Color, x: Float, y: Float) = drawCircle(
                        Brush.radialGradient(listOf(color.copy(alpha = 0.55f), Color.Transparent), Offset(x, y), w * 0.7f),
                        w * 0.7f, Offset(x, y),
                    )
                    blob(c.primary, w * drift, h * 0.15f)
                    blob(c.tertiary, w * (1f - drift), h * 0.75f)
                }
                // Wood grain.
                PlayerStyle.VINYL -> for (i in 0..40) drawLine(
                    c.surfaceVariant.copy(alpha = 0.35f), Offset(0f, h * i / 40f), Offset(w, h * i / 40f + (i % 5) * 12f), 3f + i % 4,
                )
                // Retro stripes across the deck.
                PlayerStyle.CASSETTE -> listOf(Color(0xFFD9481C), Color(0xFFE9A23B), Color(0xFF1F7A78)).forEachIndexed { i, color ->
                    drawRect(color, Offset(0f, h * 0.09f + i * 10.dp.toPx()), Size(w, 8.dp.toPx()))
                }
                // Neon perspective grid.
                PlayerStyle.CIRCLE -> {
                    val horizon = h * 0.6f
                    for (i in -8..8) drawLine(c.tertiary.copy(alpha = 0.3f), Offset(w / 2 + i * w / 30, horizon), Offset(w / 2 + i * w / 5, h), 2f)
                    for (i in 0..8) {
                        val f = (i + drift * 3f % 1f) / 9f
                        val y = horizon + (h - horizon) * f * f
                        drawLine(c.primary.copy(alpha = 0.3f), Offset(0f, y), Offset(w, y), 2f)
                    }
                }
                else -> newThemeBackground(style, c, drift, clock?.value ?: 0f)
            }
        }
    }
}

@Composable
private fun PlayerBody(
    model: MainViewModel,
    style: PlayerStyle,
    onClose: () -> Unit,
    onSheet: (Sheet) -> Unit,
) {
    val state by model.player.state.collectAsState()
    val settings by model.store.settings.collectAsState()
    val user by model.store.user.collectAsState()
    val visible by model.visible.collectAsState()
    val songs by model.songs.collectAsState()
    val track = state.current ?: return
    val position by rememberPosition(model, track.id)
    val icons = playerIcons(style)
    val song = songs.firstOrNull { it.id == track.id }

    val skin = settings.buttonSkin
    CompositionLocalProvider(LocalButtonSkin provides skin) {
    Box(Modifier.fillMaxSize()) {
        PlayerBackground(style, track.uri)
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ThemedButton(style, icons.close, "Close", onClose, 44.dp)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    AppTitle(settings.titleStyle)
                }
                ThemedButton(
                    style, icons.style, "Button style", { onSheet(Sheet.ButtonStyles) }, 44.dp,
                    trigger = skin.ordinal,
                )
            }

            // The cover takes whatever height is left, so the controls always reach the bottom.
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                val side = minOf(maxWidth, maxHeight, 420.dp)
                AnimatedContent(
                    Triple(track.id, track.uri, state.forward),
                    transitionSpec = {
                        // Next comes in from the right and leaves to the left; previous is the mirror of it.
                        val way = if (targetState.third) 1 else -1
                        slideInHorizontally { way * it } + fadeIn() + scaleIn(initialScale = 0.8f) togetherWith
                            slideOutHorizontally { -way * it } + fadeOut() + scaleOut(targetScale = 0.8f)
                    },
                    contentKey = { it.first },
                    label = "cover",
                ) { (_, uri, _) ->
                    val cover = Modifier.size(side).trackGestures(model, settings.swipeGestures, settings.doubleTapSeconds)
                    val spinning = state.playing && visible
                    when (style) {
                        PlayerStyle.GLASS -> {
                            val scale by animateFloatAsState(if (state.playing) 1f else 0.85f, spring(Spring.DampingRatioMediumBouncy), label = "glass")
                            Box(cover.graphicsLayer { scaleX = scale; scaleY = scale }.vibeSurface(36).padding(14.dp)) {
                                Artwork(uri, Modifier.fillMaxSize().clip(RoundedCornerShape(26.dp)), size = 900)
                            }
                        }
                        PlayerStyle.VINYL -> Vinyl(uri, spinning, cover)
                        PlayerStyle.CASSETTE -> Cassette(uri, spinning, cover)
                        PlayerStyle.IMMERSIVE -> Spacer(cover)
                        PlayerStyle.CIRCLE -> CircleCover(
                            uri,
                            if (state.duration > 0) position.toFloat() / state.duration else 0f,
                            cover,
                        )
                        PlayerStyle.AURORA, PlayerStyle.SYNTHWAVE, PlayerStyle.OCEAN,
                        PlayerStyle.SAKURA, PlayerStyle.ROYAL, PlayerStyle.MATRIX, PlayerStyle.SUNSET, PlayerStyle.FOREST,
                        PlayerStyle.ICE, PlayerStyle.LAVA, PlayerStyle.GALAXY, PlayerStyle.CANDY, PlayerStyle.PERSIA,
                        PlayerStyle.CYBERPUNK, PlayerStyle.COFFEE, PlayerStyle.MOONLIGHT, PlayerStyle.RAINBOW,
                        -> ThemeCover(style, uri, state.playing && visible, cover)
                        PlayerStyle.MINIMAL -> Box(cover, contentAlignment = Alignment.CenterStart) {
                            Text(
                                track.title,
                                style = MaterialTheme.typography.displayMedium,
                                maxLines = 5,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            val align = if (style == PlayerStyle.MINIMAL) TextAlign.Start else TextAlign.Center
            if (style != PlayerStyle.MINIMAL) {
                Text(
                    track.title,
                    Modifier.basicMarquee(),
                    maxLines = 1,
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = themeFont(style),
                )
            }
            Text(
                unknownArtist(track.artist),
                Modifier.fillMaxWidth(),
                textAlign = align,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontFamily = themeFont(style),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.error) {
                Text("This file could not be played", color = MaterialTheme.colorScheme.error)
            }
            if (settings.visualizer && visible) {
                AudioVisualizer(settings.visualizerStyle, state.playing, Modifier.fillMaxWidth().height(56.dp))
            }

            Spacer(Modifier.height(8.dp))
            SeekBar(style, position, state.duration, state.playing && visible) { model.player.seekTo(it) }
            Spacer(Modifier.height(12.dp))
            AnimatedContent(
                settings.playerLayout to skin,
                transitionSpec = { fadeIn(tween(300)) + scaleIn(tween(300), 0.9f) togetherWith fadeOut(tween(150)) },
                label = "layout",
            ) { (layout, shown) ->
                CompositionLocalProvider(LocalButtonSkin provides shown) {
                    Box(Modifier.fillMaxWidth().skinDeck(shown)) { Controls(model, state, style, layout) }
                }
            }
            Spacer(Modifier.height(16.dp))

            val favorite = track.id in user.favorites
            val bar = if (skin != ButtonSkin.THEME) Modifier.skinBar(skin) else when (style) {
                PlayerStyle.GLASS -> Modifier.vibeSurface(32)
                PlayerStyle.VINYL -> Modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(50))
                PlayerStyle.CIRCLE -> Modifier.border(1.dp, MaterialTheme.colorScheme.tertiary, CutCornerShape(14.dp))
                PlayerStyle.AURORA, PlayerStyle.OCEAN, PlayerStyle.SAKURA, PlayerStyle.SUNSET, PlayerStyle.FOREST,
                PlayerStyle.ICE, PlayerStyle.LAVA, PlayerStyle.GALAXY, PlayerStyle.CANDY, PlayerStyle.PERSIA,
                PlayerStyle.COFFEE, PlayerStyle.MOONLIGHT, PlayerStyle.RAINBOW,
                -> Modifier.background(
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f), RoundedCornerShape(50),
                )
                PlayerStyle.SYNTHWAVE -> Modifier.border(
                    1.dp,
                    Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)),
                    RoundedCornerShape(50),
                )
                PlayerStyle.ROYAL -> Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), CutCornerShape(16.dp))
                PlayerStyle.MATRIX -> Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                PlayerStyle.CYBERPUNK -> Modifier.border(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f), CutCornerShape(topStart = 16.dp, bottomEnd = 16.dp))
                else -> Modifier
            }
            // Honeycomb cells sit alternately high and low.
            fun cell(i: Int) = if (skin == ButtonSkin.HONEYCOMB) Modifier.offset(y = if (i % 2 == 0) (-5).dp else 7.dp) else Modifier
            Row(Modifier.fillMaxWidth().then(bar).padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                Box(cell(0)) {
                    ThemedButton(
                        style, if (favorite) icons.liked else icons.notLiked, "Favorite",
                        { model.store.toggleFavorite(track.id) }, 44.dp, on = favorite,
                    )
                }
                if (song != null) {
                    Box(cell(1)) { ThemedButton(style, icons.addToList, "Add to playlist", { onSheet(Sheet.AddToPlaylist(song.id)) }, 44.dp) }
                }
                Box(cell(2)) { ThemedButton(style, icons.lyrics, "Lyrics", { onSheet(Sheet.LyricsSheet) }, 44.dp) }
                Box(cell(3)) { ThemedButton(style, icons.queue, "Queue", { onSheet(Sheet.Queue) }, 44.dp) }
                Box(cell(4)) { ThemedButton(style, icons.sleep, "Sleep timer", { onSheet(Sheet.Sleep) }, 44.dp) }
                Box(cell(5)) { ThemedButton(style, icons.speed, "Speed", { onSheet(Sheet.Speed) }, 44.dp) }
                Box(cell(6)) {
                    ThemedButton(style, Icons.Rounded.Equalizer, "Equalizer", { onSheet(Sheet.Equalizer) }, 44.dp, on = settings.eqEnabled)
                }
            }
        }
    }
    }
}

/** Swipe for previous and next; double tap either half to jump ten seconds. */
private fun Modifier.trackGestures(model: MainViewModel, swipe: Boolean, seconds: Int): Modifier = this
    .pointerInput(model, swipe) {
        if (!swipe) return@pointerInput
        var total = 0f
        detectHorizontalDragGestures(
            onDragStart = { total = 0f },
            onDragEnd = {
                if (total < -120f) model.player.next() else if (total > 120f) model.player.previous()
            },
        ) { _, amount -> total += amount }
    }
    .pointerInput(model, seconds) {
        detectTapGestures(onDoubleTap = { model.player.seekBy(if (it.x > size.width / 2) seconds * 1000L else -seconds * 1000L) })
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
private fun SeekBar(style: PlayerStyle, position: Long, duration: Long, playing: Boolean, onSeek: (Long) -> Unit) {
    // One turn a second; the track reads it only while drawing.
    val phase = rememberSpin(playing, 360f)
    var dragging by remember { mutableStateOf<Float?>(null) }
    val max = duration.coerceAtLeast(1).toFloat()
    val value = dragging ?: position.toFloat().coerceIn(0f, max)
    Column(Modifier.fillMaxWidth()) {
        ThemedSeekTrack(
            style, value / max, phase,
            onDrag = { dragging = it * max },
            onDone = {
                dragging?.let { onSeek(it.toLong()) }
                dragging = null
            },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTime(value.toLong()), style = MaterialTheme.typography.labelMedium, fontFamily = themeFont(style))
            Text(formatTime(duration), style = MaterialTheme.typography.labelMedium, fontFamily = themeFont(style))
        }
    }
}

@Composable
private fun Controls(model: MainViewModel, state: PlayerState, style: PlayerStyle, layout: PlayerLayout) {
    val icons = playerIcons(style)

    @Composable
    fun shuffle(size: Dp = 48.dp) =
        ThemedButton(style, icons.shuffle, "Shuffle", { model.player.toggleShuffle() }, size, on = state.shuffle)

    @Composable
    fun repeat(size: Dp = 48.dp) = ThemedButton(
        style,
        if (state.repeat == Player.REPEAT_MODE_ONE) icons.repeatOne else icons.repeat,
        "Repeat",
        { model.player.cycleRepeat() },
        size,
        on = state.repeat != Player.REPEAT_MODE_OFF,
    )

    @Composable
    fun previous(size: Dp = 60.dp) = ThemedButton(style, icons.previous, "Previous", { model.player.previous() }, size)

    @Composable
    fun next(size: Dp = 60.dp) = ThemedButton(style, icons.next, "Next", { model.player.next() }, size)

    @Composable
    fun play(size: Dp = 84.dp) = ThemedButton(
        style, if (state.playing) icons.pause else icons.play, "Play or pause",
        { model.player.toggle() }, size, on = state.playing, primary = true,
    )

    @Composable
    fun back(size: Dp = 48.dp) = ThemedButton(style, icons.back, "Back 10s", { model.player.seekBy(-10_000) }, size)

    @Composable
    fun forward(size: Dp = 48.dp) = ThemedButton(style, icons.forward, "Forward 10s", { model.player.seekBy(10_000) }, size)

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Smaller buttons on narrow screens, so a full row always fits.
        val k = (maxWidth / 320.dp).coerceAtMost(1f)
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            when (layout) {
                PlayerLayout.CLASSIC -> {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        shuffle(); previous(); play(); next(); repeat()
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(72.dp)) { back(); forward() }
                }
                // A smile: the outer buttons sit higher than play.
                PlayerLayout.ARC -> {
                    Row(Modifier.fillMaxWidth().padding(top = 28.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Box(Modifier.offset(y = (-28).dp)) { shuffle() }
                        Box(Modifier.offset(y = (-6).dp)) { previous() }
                        Box(Modifier.offset(y = 12.dp)) { play() }
                        Box(Modifier.offset(y = (-6).dp)) { next() }
                        Box(Modifier.offset(y = (-28).dp)) { repeat() }
                    }
                    Spacer(Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(150.dp * k)) { back(); forward() }
                }
                PlayerLayout.ONE_ROW -> Row(
                    Modifier.fillMaxWidth().padding(vertical = 12.dp), Arrangement.SpaceBetween, Alignment.CenterVertically,
                ) {
                    shuffle(38.dp * k); back(38.dp * k); previous(48.dp * k); play(68.dp * k)
                    next(48.dp * k); forward(38.dp * k); repeat(38.dp * k)
                }
                // The extras on top, three large buttons under the thumb.
                PlayerLayout.STACKED -> {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) { shuffle(44.dp); back(44.dp); forward(44.dp); repeat(44.dp) }
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
                        previous(72.dp * k); play(104.dp * k); next(72.dp * k)
                    }
                }
                // A long play button between the two skips.
                PlayerLayout.WIDE -> {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        previous(64.dp * k)
                        ThemedButton(
                            style, if (state.playing) icons.pause else icons.play, "Play or pause",
                            { model.player.toggle() }, 76.dp * k, on = state.playing, primary = true, width = 156.dp * k,
                        )
                        next(64.dp * k)
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) { shuffle(44.dp); back(44.dp); forward(44.dp); repeat(44.dp) }
                }
                // Play sits at the right edge, within reach of one thumb.
                PlayerLayout.ONE_HAND -> {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { shuffle(); repeat(); back(); forward() }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        Modifier.fillMaxWidth(), Arrangement.spacedBy(20.dp * k, Alignment.End), Alignment.CenterVertically,
                    ) {
                        previous(60.dp * k); next(60.dp * k); play(96.dp * k)
                    }
                }
            }
        }
    }
}
