package com.imaboli.vibemusic.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.sharp.*
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.imaboli.vibemusic.data.PlayerStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Every icon on the player screen, so each theme can swap the whole set. */
data class PlayerIcons(
    val close: ImageVector, val style: ImageVector, val play: ImageVector, val pause: ImageVector,
    val previous: ImageVector, val next: ImageVector, val back: ImageVector, val forward: ImageVector,
    val shuffle: ImageVector, val repeat: ImageVector, val repeatOne: ImageVector,
    val liked: ImageVector, val notLiked: ImageVector, val addToList: ImageVector,
    val lyrics: ImageVector, val queue: ImageVector, val sleep: ImageVector, val speed: ImageVector,
)

fun playerIcons(style: PlayerStyle): PlayerIcons = when (style) {
    PlayerStyle.GLASS -> PlayerIcons(
        Icons.Rounded.KeyboardArrowDown, Icons.Rounded.Palette, Icons.Rounded.PlayArrow, Icons.Rounded.Pause,
        Icons.Rounded.SkipPrevious, Icons.Rounded.SkipNext, Icons.Rounded.Replay10, Icons.Rounded.Forward10,
        Icons.Rounded.Shuffle, Icons.Rounded.Repeat, Icons.Rounded.RepeatOne,
        Icons.Rounded.Favorite, Icons.Rounded.FavoriteBorder, Icons.Rounded.PlaylistAdd,
        Icons.Rounded.Lyrics, Icons.Rounded.QueueMusic, Icons.Rounded.Bedtime, Icons.Rounded.Speed,
    )
    PlayerStyle.VINYL -> PlayerIcons(
        Icons.Filled.ExpandMore, Icons.Filled.ColorLens, Icons.Filled.PlayArrow, Icons.Filled.Pause,
        Icons.Filled.SkipPrevious, Icons.Filled.SkipNext, Icons.Filled.Replay10, Icons.Filled.Forward10,
        Icons.Filled.Casino, Icons.Filled.Autorenew, Icons.Filled.RepeatOne,
        Icons.Filled.Star, Icons.Filled.StarBorder, Icons.Filled.LibraryAdd,
        Icons.Filled.MenuBook, Icons.Filled.Album, Icons.Filled.NightsStay, Icons.Filled.Tune,
    )
    PlayerStyle.CASSETTE -> PlayerIcons(
        Icons.Sharp.Eject, Icons.Sharp.Brush, Icons.Sharp.PlayArrow, Icons.Sharp.Pause,
        Icons.Sharp.FastRewind, Icons.Sharp.FastForward, Icons.Sharp.Replay10, Icons.Sharp.Forward10,
        Icons.Sharp.Shuffle, Icons.Sharp.Loop, Icons.Sharp.RepeatOne,
        Icons.Sharp.ThumbUp, Icons.Sharp.ThumbUpOffAlt, Icons.Sharp.AddBox,
        Icons.Sharp.Article, Icons.Sharp.ListAlt, Icons.Sharp.Timer, Icons.Sharp.Speed,
    )
    PlayerStyle.IMMERSIVE -> PlayerIcons(
        Icons.Outlined.Close, Icons.Outlined.AutoAwesome, Icons.Outlined.PlayCircle, Icons.Outlined.PauseCircle,
        Icons.Outlined.SkipPrevious, Icons.Outlined.SkipNext, Icons.Outlined.Replay10, Icons.Outlined.Forward10,
        Icons.Outlined.Shuffle, Icons.Outlined.Repeat, Icons.Outlined.RepeatOne,
        Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder, Icons.Outlined.AddCircleOutline,
        Icons.Outlined.Subtitles, Icons.Outlined.ViewList, Icons.Outlined.Bedtime, Icons.Outlined.SlowMotionVideo,
    )
    PlayerStyle.CIRCLE -> PlayerIcons(
        Icons.Rounded.ExpandCircleDown, Icons.Rounded.Style, Icons.Rounded.PlayArrow, Icons.Rounded.Pause,
        Icons.Rounded.KeyboardDoubleArrowLeft, Icons.Rounded.KeyboardDoubleArrowRight,
        Icons.Rounded.RotateLeft, Icons.Rounded.RotateRight,
        Icons.Rounded.Cyclone, Icons.Rounded.AllInclusive, Icons.Rounded.RepeatOne,
        Icons.Rounded.LocalFireDepartment, Icons.Outlined.LocalFireDepartment, Icons.Rounded.Add,
        Icons.Rounded.Mic, Icons.Rounded.Radar, Icons.Rounded.DarkMode, Icons.Rounded.Bolt,
    )
    PlayerStyle.MINIMAL -> PlayerIcons(
        Icons.Outlined.ArrowDownward, Icons.Outlined.Contrast, Icons.Outlined.PlayArrow, Icons.Outlined.Pause,
        Icons.Outlined.ArrowBack, Icons.Outlined.ArrowForward, Icons.Outlined.FastRewind, Icons.Outlined.FastForward,
        Icons.Outlined.SwapCalls, Icons.Outlined.Sync, Icons.Outlined.RepeatOne,
        Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder, Icons.Outlined.PostAdd,
        Icons.Outlined.Notes, Icons.Outlined.Reorder, Icons.Outlined.Snooze, Icons.Outlined.AvTimer,
    )
}

/** Each player theme brings its own colours; GLASS follows the app palette. */
@Composable
fun PlayerColors(style: PlayerStyle, content: @Composable () -> Unit) {
    val base = MaterialTheme.colorScheme
    fun dark(primary: Color, onPrimary: Color, tertiary: Color, bg: Color, ink: Color, variant: Color): ColorScheme =
        base.copy(
            primary = primary, onPrimary = onPrimary, secondary = tertiary, tertiary = tertiary,
            background = bg, onBackground = ink, surface = bg, onSurface = ink,
            surfaceVariant = variant, onSurfaceVariant = ink.copy(alpha = 0.7f),
            surfaceContainer = variant, surfaceContainerHigh = variant, surfaceContainerHighest = variant,
        )
    val colors = when (style) {
        PlayerStyle.GLASS -> base
        PlayerStyle.VINYL -> dark(Color(0xFFD9A441), Color(0xFF231507), Color(0xFFB5652B), Color(0xFF1C120C), Color(0xFFF5E6CC), Color(0xFF3A2618))
        PlayerStyle.CASSETTE -> dark(Color(0xFFD9481C), Color.White, Color(0xFF1F7A78), Color(0xFFEFE3C6), Color(0xFF2B211A), Color(0xFFD8C7A0))
        PlayerStyle.IMMERSIVE -> dark(Color.White, Color.Black, Color(0xFFBBBBBB), Color.Black, Color.White, Color(0xFF333333))
        PlayerStyle.CIRCLE -> dark(Color(0xFF00F0FF), Color(0xFF001A1C), Color(0xFFFF2BD6), Color(0xFF07061A), Color(0xFFE8F7FF), Color(0xFF1B1840))
        PlayerStyle.MINIMAL ->
            if (LocalVibe.current.dark) dark(Color.White, Color.Black, Color.Gray, Color(0xFF0B0B0B), Color.White, Color(0xFF262626))
            else dark(Color.Black, Color.White, Color.Gray, Color(0xFFF7F6F2), Color.Black, Color(0xFFE2E0DA))
    }
    MaterialTheme(colors, MaterialTheme.shapes, MaterialTheme.typography) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides colors.onBackground,
            content = content,
        )
    }
}

private fun buttonShape(style: PlayerStyle): Shape = when (style) {
    PlayerStyle.GLASS -> RoundedCornerShape(40)
    PlayerStyle.VINYL, PlayerStyle.IMMERSIVE -> CircleShape
    PlayerStyle.CASSETTE -> RoundedCornerShape(6.dp)
    PlayerStyle.CIRCLE -> CutCornerShape(30)
    PlayerStyle.MINIMAL -> RoundedCornerShape(0.dp)
}

/**
 * A player button. When [on] changes it plays the theme's own switching animation.
 * [on] is null for plain buttons; [primary] marks play/pause.
 */
@Composable
fun ThemedButton(
    style: PlayerStyle,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    size: Dp = 48.dp,
    on: Boolean? = null,
    primary: Boolean = false,
) {
    val c = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 0.85f else 1f, spring(Spring.DampingRatioMediumBouncy), label = "press")
    // 0 -> 1 each time the button is switched.
    val burst = remember { Animatable(1f) }
    var previous by remember { mutableStateOf(on) }
    var previousIcon by remember { mutableStateOf(icon) }
    LaunchedEffect(on, icon) {
        if (previous != on || previousIcon != icon) {
            previous = on
            previousIcon = icon
            burst.snapTo(0f)
            burst.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
        }
    }
    val active = on == true
    val latched by animateDpAsState(
        if (style == PlayerStyle.CASSETTE && (active || pressed)) 4.dp else 0.dp, label = "latch",
    )
    val shape = buttonShape(style)
    val fill = when {
        style == PlayerStyle.CASSETTE -> if (primary) c.primary else c.surfaceVariant
        style == PlayerStyle.MINIMAL -> if (primary) c.primary else Color.Transparent
        primary -> c.primary
        style == PlayerStyle.GLASS -> c.onBackground.copy(alpha = if (active) 0.2f else 0.07f)
        style == PlayerStyle.CIRCLE && active -> c.primary.copy(alpha = 0.18f)
        else -> Color.Transparent
    }
    val tint = when {
        primary -> c.onPrimary
        active -> c.primary
        on == false -> c.onSurfaceVariant
        else -> c.onBackground
    }
    val border = when (style) {
        PlayerStyle.GLASS -> Modifier.border(1.dp, c.onBackground.copy(alpha = 0.18f), shape)
        PlayerStyle.VINYL -> Modifier.border(if (primary) 3.dp else 1.dp, c.primary.copy(alpha = if (active || primary) 1f else 0.3f), shape)
        PlayerStyle.CASSETTE -> Modifier.border(1.5.dp, c.onBackground, shape)
        PlayerStyle.CIRCLE -> Modifier.border(1.5.dp, Brush.linearGradient(listOf(c.primary, c.tertiary)), shape)
        else -> Modifier
    }
    Box(
        Modifier.size(size)
            .drawBehind {
                val t = burst.value
                if (t >= 1f) return@drawBehind
                val r = this.size.minDimension / 2
                when (style) {
                    PlayerStyle.GLASS -> drawCircle(c.primary.copy(alpha = 1f - t), r * (1f + t), style = Stroke(4.dp.toPx() * (1f - t)))
                    PlayerStyle.IMMERSIVE -> drawCircle(
                        Brush.radialGradient(listOf(c.primary.copy(alpha = 0.7f * (1f - t)), Color.Transparent), radius = r * (1.2f + t)),
                        r * (1.2f + t),
                    )
                    PlayerStyle.CIRCLE -> for (i in 0 until 10) {
                        val a = 2 * PI * i / 10
                        val at = center + Offset(cos(a).toFloat(), sin(a).toFloat()) * (r * (0.8f + t))
                        drawCircle(if (i % 2 == 0) c.primary else c.tertiary, 4.dp.toPx() * (1f - t), at)
                    }
                    else -> Unit
                }
            }
            .graphicsLayer {
                val t = burst.value
                val wave = sin(t * PI).toFloat()
                scaleX = press
                scaleY = press
                when (style) {
                    PlayerStyle.GLASS -> { scaleX *= 1f + 0.18f * wave; scaleY *= 1f - 0.1f * wave }
                    PlayerStyle.VINYL -> rotationZ = 360f * t
                    PlayerStyle.IMMERSIVE -> { scaleX *= 1f + 0.3f * wave; scaleY *= 1f + 0.3f * wave }
                    PlayerStyle.CIRCLE -> rotationZ = 90f * wave
                    PlayerStyle.MINIMAL -> { rotationY = 360f * t; cameraDistance = 12f * density }
                    PlayerStyle.CASSETTE -> Unit
                }
            }
            .offset(y = latched)
            .shadow(if (style == PlayerStyle.CASSETTE) 5.dp - latched else 0.dp, shape)
            .clip(shape)
            .background(fill)
            .then(border)
            .clickable(interaction, indication = null, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            icon,
            transitionSpec = {
                if (style == PlayerStyle.CASSETTE || style == PlayerStyle.MINIMAL) {
                    slideInVertically { it } + fadeIn() togetherWith slideOutVertically { -it } + fadeOut()
                } else {
                    scaleIn(spring(Spring.DampingRatioMediumBouncy)) + fadeIn() togetherWith scaleOut() + fadeOut()
                }
            },
            label = "icon",
        ) { Icon(it, label, Modifier.size(size * 0.5f), tint = tint) }
        if (style == PlayerStyle.CASSETTE && on != null) {
            val led by animateFloatAsState(if (active) 1f else 0.15f, tween(400), label = "led")
            Box(Modifier.align(Alignment.TopEnd).offset((-4).dp, 4.dp).size(6.dp).background(c.primary.copy(alpha = led), CircleShape))
        }
        if (style == PlayerStyle.MINIMAL && on != null) {
            val width by animateDpAsState(if (active) size * 0.5f else 0.dp, tween(350), label = "line")
            Box(Modifier.align(Alignment.BottomCenter).size(width, 2.dp).background(c.primary))
        }
    }
}

/** A seek bar drawn in the language of the theme. Tap or drag anywhere on it. */
@Composable
fun ThemedSeekTrack(style: PlayerStyle, fraction: Float, onDrag: (Float) -> Unit, onDone: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val drag by rememberUpdatedState(onDrag)
    val done by rememberUpdatedState(onDone)
    Canvas(
        Modifier.fillMaxWidth().height(36.dp).pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown()
                drag((down.position.x / size.width).coerceIn(0f, 1f))
                down.consume()
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) break
                    drag((change.position.x / size.width).coerceIn(0f, 1f))
                    change.consume()
                }
                done()
            }
        },
    ) {
        val w = size.width
        val mid = size.height / 2
        val x = w * fraction.coerceIn(0f, 1f)
        fun line(color: Color, end: Float, width: Dp) =
            drawLine(color, Offset(0f, mid), Offset(end, mid), width.toPx(), StrokeCap.Round)
        val rest = c.onBackground.copy(alpha = 0.2f)
        when (style) {
            PlayerStyle.GLASS -> {
                line(rest, w, 10.dp)
                if (x > 0) line(c.primary, x, 10.dp)
                drawCircle(Color.White, 9.dp.toPx(), Offset(x, mid))
            }
            PlayerStyle.VINYL -> {
                for (i in -1..1) drawLine(rest, Offset(0f, mid + i * 4.dp.toPx()), Offset(w, mid + i * 4.dp.toPx()), 1.dp.toPx())
                line(c.primary, x, 3.dp)
                drawCircle(c.primary, 10.dp.toPx(), Offset(x, mid))
                drawCircle(c.background, 3.dp.toPx(), Offset(x, mid))
            }
            PlayerStyle.CASSETTE -> {
                val step = w / 30
                for (i in 0 until 30) drawRect(
                    if (i * step < x) c.primary else rest,
                    Offset(i * step, mid - 8.dp.toPx()), Size(step * 0.7f, 16.dp.toPx()),
                )
            }
            PlayerStyle.IMMERSIVE -> {
                line(rest, w, 3.dp)
                line(c.primary, x, 3.dp)
                drawCircle(c.primary.copy(alpha = 0.3f), 12.dp.toPx(), Offset(x, mid))
                drawCircle(c.primary, 5.dp.toPx(), Offset(x, mid))
            }
            PlayerStyle.CIRCLE -> {
                val path = Path().apply {
                    moveTo(0f, mid)
                    var at = 0f
                    while (at <= x) {
                        lineTo(at, mid + sin(at / 9.dp.toPx()) * 7.dp.toPx())
                        at += 3f
                    }
                }
                drawLine(rest, Offset(x, mid), Offset(w, mid), 2.dp.toPx())
                drawPath(path, Brush.horizontalGradient(listOf(c.tertiary, c.primary)), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
                drawRoundRect(c.primary, Offset(x - 3.dp.toPx(), mid - 12.dp.toPx()), Size(6.dp.toPx(), 24.dp.toPx()), CornerRadius(8f))
            }
            PlayerStyle.MINIMAL -> {
                drawLine(rest, Offset(0f, mid), Offset(w, mid), 1.dp.toPx())
                drawLine(c.primary, Offset(0f, mid), Offset(x, mid), 2.dp.toPx())
                drawLine(c.primary, Offset(x, mid - 9.dp.toPx()), Offset(x, mid + 9.dp.toPx()), 2.dp.toPx())
            }
        }
    }
}
