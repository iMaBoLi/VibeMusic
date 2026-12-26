package com.vibe.music.ui

import androidx.compose.ui.graphics.lerp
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
import androidx.compose.runtime.State
import androidx.compose.ui.graphics.TileMode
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vibe.music.data.PlayerStyle
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.mutableFloatStateOf
import com.vibe.music.data.ButtonSkin
import androidx.compose.ui.graphics.SolidColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal val rainbow = listOf(
    Color(0xFFFF4D6D), Color(0xFFFF9F1C), Color(0xFFFFE14D), Color(0xFF3DDC84), Color(0xFF35C8FF), Color(0xFF9B6BFF), Color(0xFFFF4D6D),
)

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
    PlayerStyle.AURORA -> playerIcons(PlayerStyle.GLASS).copy(
        style = Icons.Rounded.AutoAwesome, liked = Icons.Rounded.Star, notLiked = Icons.Rounded.StarOutline,
        lyrics = Icons.Rounded.MusicNote, sleep = Icons.Rounded.NightsStay,
    )
    PlayerStyle.SYNTHWAVE -> playerIcons(PlayerStyle.VINYL).copy(
        style = Icons.Filled.WbTwilight, previous = Icons.Filled.FastRewind, next = Icons.Filled.FastForward,
        shuffle = Icons.Filled.Shuffle, repeat = Icons.Filled.Repeat,
        liked = Icons.Filled.Whatshot, notLiked = Icons.Outlined.Whatshot,
        lyrics = Icons.Filled.Mic, queue = Icons.Filled.QueueMusic,
    )
    PlayerStyle.OCEAN -> playerIcons(PlayerStyle.GLASS).copy(
        style = Icons.Rounded.Waves, liked = Icons.Rounded.WaterDrop, notLiked = Icons.Outlined.WaterDrop,
        repeat = Icons.Rounded.Autorenew,
    )
    PlayerStyle.SAKURA -> playerIcons(PlayerStyle.GLASS).copy(
        style = Icons.Rounded.Spa, liked = Icons.Rounded.LocalFlorist, notLiked = Icons.Outlined.LocalFlorist,
        previous = Icons.Rounded.FastRewind, next = Icons.Rounded.FastForward,
    )
    PlayerStyle.ROYAL -> playerIcons(PlayerStyle.IMMERSIVE).copy(
        close = Icons.Outlined.KeyboardArrowDown, style = Icons.Outlined.Diamond,
        play = Icons.Outlined.PlayArrow, pause = Icons.Outlined.Pause,
        liked = Icons.Filled.Diamond, notLiked = Icons.Outlined.Diamond,
    )
    PlayerStyle.MATRIX -> playerIcons(PlayerStyle.CASSETTE).copy(
        close = Icons.Sharp.KeyboardArrowDown, style = Icons.Sharp.Terminal,
        previous = Icons.Sharp.SkipPrevious, next = Icons.Sharp.SkipNext,
        liked = Icons.Sharp.Favorite, notLiked = Icons.Sharp.FavoriteBorder, lyrics = Icons.Sharp.Code,
    )
    PlayerStyle.SUNSET -> playerIcons(PlayerStyle.GLASS).copy(
        style = Icons.Rounded.WbTwilight, liked = Icons.Rounded.WbSunny, notLiked = Icons.Outlined.WbSunny,
    )
    PlayerStyle.FOREST -> playerIcons(PlayerStyle.GLASS).copy(
        style = Icons.Rounded.Forest, liked = Icons.Rounded.Eco, notLiked = Icons.Outlined.Eco,
        repeat = Icons.Rounded.Autorenew,
    )
    PlayerStyle.ICE -> playerIcons(PlayerStyle.IMMERSIVE).copy(
        close = Icons.Outlined.KeyboardArrowDown, style = Icons.Outlined.AcUnit,
        play = Icons.Outlined.PlayArrow, pause = Icons.Outlined.Pause,
        liked = Icons.Filled.AcUnit, notLiked = Icons.Outlined.AcUnit,
    )
    PlayerStyle.LAVA -> playerIcons(PlayerStyle.VINYL).copy(
        style = Icons.Filled.Whatshot, liked = Icons.Filled.LocalFireDepartment,
        notLiked = Icons.Outlined.LocalFireDepartment, previous = Icons.Filled.FastRewind,
        next = Icons.Filled.FastForward, shuffle = Icons.Filled.Shuffle, repeat = Icons.Filled.Repeat,
    )
    PlayerStyle.GALAXY -> playerIcons(PlayerStyle.GLASS).copy(
        style = Icons.Rounded.RocketLaunch, liked = Icons.Rounded.Star, notLiked = Icons.Rounded.StarOutline,
        repeat = Icons.Rounded.AllInclusive,
    )
    PlayerStyle.CANDY -> playerIcons(PlayerStyle.GLASS).copy(
        style = Icons.Rounded.Cake, liked = Icons.Rounded.Favorite, notLiked = Icons.Rounded.FavoriteBorder,
        previous = Icons.Rounded.FastRewind, next = Icons.Rounded.FastForward,
    )
    PlayerStyle.PERSIA -> playerIcons(PlayerStyle.GLASS).copy(
        style = Icons.Rounded.Mosque, liked = Icons.Rounded.LocalFlorist, notLiked = Icons.Outlined.LocalFlorist,
    )
    PlayerStyle.CYBERPUNK -> playerIcons(PlayerStyle.CASSETTE).copy(
        close = Icons.Sharp.KeyboardArrowDown, style = Icons.Sharp.Memory,
        previous = Icons.Sharp.SkipPrevious, next = Icons.Sharp.SkipNext,
        liked = Icons.Sharp.Bolt, notLiked = Icons.Sharp.FavoriteBorder,
    )
    PlayerStyle.COFFEE -> playerIcons(PlayerStyle.GLASS).copy(
        style = Icons.Rounded.Coffee, liked = Icons.Rounded.Favorite, lyrics = Icons.Rounded.MenuBook,
    )
    PlayerStyle.MOONLIGHT -> playerIcons(PlayerStyle.IMMERSIVE).copy(
        close = Icons.Outlined.KeyboardArrowDown, style = Icons.Outlined.DarkMode,
        liked = Icons.Filled.Star, notLiked = Icons.Outlined.StarOutline,
    )
    PlayerStyle.RAINBOW -> playerIcons(PlayerStyle.GLASS).copy(
        style = Icons.Rounded.ColorLens, repeat = Icons.Rounded.AllInclusive,
    )
}

/** Each player theme brings its own colours; GLASS follows the app palette. */
fun playerScheme(style: PlayerStyle, base: ColorScheme, appDark: Boolean): ColorScheme {
    fun dark(primary: Color, onPrimary: Color, tertiary: Color, bg: Color, ink: Color, variant: Color): ColorScheme =
        base.copy(
            primary = primary, onPrimary = onPrimary, secondary = tertiary, tertiary = tertiary,
            background = bg, onBackground = ink, surface = bg, onSurface = ink,
            surfaceVariant = variant, onSurfaceVariant = ink.copy(alpha = 0.7f),
            surfaceContainer = variant, surfaceContainerHigh = variant, surfaceContainerHighest = variant,
            surfaceContainerLow = lerp(bg, variant, 0.6f), surfaceContainerLowest = bg,
            primaryContainer = lerp(bg, primary, 0.25f), onPrimaryContainer = ink,
            secondaryContainer = lerp(bg, primary, 0.25f), onSecondaryContainer = ink, onSecondary = onPrimary,
            onTertiary = onPrimary, outline = lerp(bg, ink, 0.4f), outlineVariant = lerp(bg, ink, 0.18f),
            surfaceTint = primary,
        )
    return when (style) {
        PlayerStyle.GLASS -> base
        PlayerStyle.VINYL -> dark(Color(0xFFD9A441), Color(0xFF231507), Color(0xFFB5652B), Color(0xFF1C120C), Color(0xFFF5E6CC), Color(0xFF3A2618))
        PlayerStyle.CASSETTE -> dark(Color(0xFFD9481C), Color.White, Color(0xFF1F7A78), Color(0xFFEFE3C6), Color(0xFF2B211A), Color(0xFFD8C7A0))
        PlayerStyle.IMMERSIVE -> dark(Color.White, Color.Black, Color(0xFFBBBBBB), Color.Black, Color.White, Color(0xFF333333))
        PlayerStyle.CIRCLE -> dark(Color(0xFF00F0FF), Color(0xFF001A1C), Color(0xFFFF2BD6), Color(0xFF07061A), Color(0xFFE8F7FF), Color(0xFF1B1840))
        PlayerStyle.MINIMAL ->
            if (appDark) dark(Color.White, Color.Black, Color.Gray, Color(0xFF0B0B0B), Color.White, Color(0xFF262626))
            else dark(Color.Black, Color.White, Color.Gray, Color(0xFFF7F6F2), Color.Black, Color(0xFFE2E0DA))
        PlayerStyle.AURORA -> dark(Color(0xFF5EF2B5), Color(0xFF04231A), Color(0xFF9B7BFF), Color(0xFF050B18), Color(0xFFE6FFF6), Color(0xFF12233A))
        PlayerStyle.SYNTHWAVE -> dark(Color(0xFFFF8A4C), Color(0xFF2A0B00), Color(0xFFFF3D9A), Color(0xFF1A0B2E), Color(0xFFFFEDE4), Color(0xFF341850))
        PlayerStyle.OCEAN -> dark(Color(0xFF4DE0EE), Color(0xFF00252B), Color(0xFF3D8BFF), Color(0xFF032438), Color(0xFFE3F8FF), Color(0xFF0B3C58))
        PlayerStyle.SAKURA -> dark(Color(0xFFCF4672), Color.White, Color(0xFF6F9A62), Color(0xFFFFF0F4), Color(0xFF4A2431), Color(0xFFFAD6E0))
        PlayerStyle.ROYAL -> dark(Color(0xFFD4AF37), Color(0xFF1A1400), Color(0xFFF3E2A0), Color(0xFF0C0B09), Color(0xFFF6EFD9), Color(0xFF1F1C14))
        PlayerStyle.MATRIX -> dark(Color(0xFF39FF6A), Color(0xFF00230A), Color(0xFF12A83E), Color(0xFF010602), Color(0xFFC8FFD4), Color(0xFF0A1F0F))
        PlayerStyle.SUNSET -> dark(Color(0xFFFFB347), Color(0xFF331500), Color(0xFFFF5E7E), Color(0xFF2A1030), Color(0xFFFFF0E5), Color(0xFF4A2048))
        PlayerStyle.FOREST -> dark(Color(0xFF9FD356), Color(0xFF12240A), Color(0xFF3FA37A), Color(0xFF0C1A10), Color(0xFFE9F5E1), Color(0xFF1D3524))
        PlayerStyle.ICE -> dark(Color(0xFF1677B8), Color.White, Color(0xFF6A7FD8), Color(0xFFEAF6FF), Color(0xFF0F2A44), Color(0xFFD0E8FA))
        PlayerStyle.LAVA -> dark(Color(0xFFFF5A1F), Color(0xFF240500), Color(0xFFFFC21F), Color(0xFF140605), Color(0xFFFFE9E0), Color(0xFF33110C))
        PlayerStyle.GALAXY -> dark(Color(0xFFC08CFF), Color(0xFF1C0638), Color(0xFF5CC8FF), Color(0xFF080518), Color(0xFFF0EAFF), Color(0xFF1D1440))
        PlayerStyle.CANDY -> dark(Color(0xFFE5399E), Color.White, Color(0xFF22B8CF), Color(0xFFFFF6FB), Color(0xFF3D1B4F), Color(0xFFF5DDF5))
        PlayerStyle.PERSIA -> dark(Color(0xFF2FD3C6), Color(0xFF00211E), Color(0xFFE8B84A), Color(0xFF071A33), Color(0xFFF4EEDC), Color(0xFF0F2E52))
        PlayerStyle.CYBERPUNK -> dark(Color(0xFFFCEE0A), Color(0xFF141200), Color(0xFF00E5FF), Color(0xFF0D0B14), Color(0xFFF2F7FF), Color(0xFF221C33))
        PlayerStyle.COFFEE -> dark(Color(0xFF8B5A2B), Color.White, Color(0xFFC08552), Color(0xFFF6EBDD), Color(0xFF3B2416), Color(0xFFE8D5BF))
        PlayerStyle.MOONLIGHT -> dark(Color(0xFFCBD8FF), Color(0xFF101A3A), Color(0xFF7C8CFF), Color(0xFF0A0F24), Color(0xFFEAEFFF), Color(0xFF1A2244))
        PlayerStyle.RAINBOW -> dark(Color(0xFFFF4D8D), Color(0xFF2B0012), Color(0xFF35C8FF), Color(0xFF12101C), Color(0xFFFFF7FB), Color(0xFF282338))
    }
}

@Composable
fun PlayerColors(style: PlayerStyle, content: @Composable () -> Unit) {
    val colors = playerScheme(style, LocalBaseScheme.current, LocalBaseDark.current)
    MaterialTheme(colors, MaterialTheme.shapes, MaterialTheme.typography) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides colors.onBackground,
            content = content,
        )
    }
}

internal fun buttonShape(style: PlayerStyle): Shape = when (style) {
    PlayerStyle.AURORA, PlayerStyle.SYNTHWAVE, PlayerStyle.GALAXY, PlayerStyle.SUNSET -> CircleShape
    PlayerStyle.FOREST -> RoundedCornerShape(18, 50, 18, 50)
    PlayerStyle.PERSIA -> RoundedCornerShape(50, 50, 16, 16)
    PlayerStyle.CYBERPUNK -> CutCornerShape(topStartPercent = 30, topEndPercent = 0, bottomEndPercent = 30, bottomStartPercent = 0)
    PlayerStyle.COFFEE, PlayerStyle.MOONLIGHT -> CircleShape
    PlayerStyle.RAINBOW -> RoundedCornerShape(34)
    PlayerStyle.ICE -> CutCornerShape(30)
    PlayerStyle.LAVA -> RoundedCornerShape(50, 50, 28, 28)
    PlayerStyle.CANDY -> RoundedCornerShape(36)
    PlayerStyle.OCEAN -> RoundedCornerShape(50, 50, 18, 50)
    PlayerStyle.SAKURA -> RoundedCornerShape(50, 18, 50, 18)
    PlayerStyle.ROYAL -> CutCornerShape(28)
    PlayerStyle.MATRIX -> RoundedCornerShape(2.dp)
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
    /** Raise to replay the switching animation for a button that has no on state. */
    trigger: Int = 0,
    /** Replaces the theme's fill, for buttons that hover over other content. */
    solid: Color? = null,
    /** Wider than [size] for a stretched button. */
    width: Dp = size,
) {
    val c = MaterialTheme.colorScheme
    // A button style chosen for the player replaces the look of the theme.
    val skin = LocalButtonSkin.current
    val look = if (skin == ButtonSkin.THEME) null else skinLook(skin, on, primary)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 0.85f else 1f, spring(Spring.DampingRatioMediumBouncy), label = "press")
    // 0 -> 1 each time the button is switched.
    val burst = remember { Animatable(1f) }
    var previous by remember { mutableStateOf(on) }
    var previousIcon by remember { mutableStateOf(icon) }
    var previousTrigger by remember { mutableStateOf(trigger) }
    LaunchedEffect(on, icon, trigger) {
        if (previous != on || previousIcon != icon || previousTrigger != trigger) {
            previousTrigger = trigger
            previous = on
            previousIcon = icon
            burst.snapTo(0f)
            burst.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
        }
    }
    val active = on == true
    val latched by animateDpAsState(
        when {
            skin == ButtonSkin.ARCADE -> if (pressed || active) 4.dp else 0.dp
            look == null && style == PlayerStyle.CASSETTE && (active || pressed) -> 4.dp
            else -> 0.dp
        },
        label = "latch",
    )
    val shape = look?.shape ?: buttonShape(style)
    val fill = when {
        style == PlayerStyle.CASSETTE -> if (primary) c.primary else c.surfaceVariant
        style == PlayerStyle.MINIMAL -> if (primary) c.primary else Color.Transparent
        primary -> c.primary
        style == PlayerStyle.AURORA || style == PlayerStyle.OCEAN || style == PlayerStyle.SAKURA ||
            style == PlayerStyle.SUNSET || style == PlayerStyle.FOREST || style == PlayerStyle.ICE ||
            style == PlayerStyle.LAVA || style == PlayerStyle.GALAXY || style == PlayerStyle.CANDY || style == PlayerStyle.PERSIA ||
            style == PlayerStyle.COFFEE || style == PlayerStyle.MOONLIGHT || style == PlayerStyle.RAINBOW ->
            c.primary.copy(alpha = if (active) 0.24f else 0.1f)
        (style == PlayerStyle.SYNTHWAVE || style == PlayerStyle.MATRIX || style == PlayerStyle.CYBERPUNK) && active -> c.primary.copy(alpha = 0.18f)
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
        PlayerStyle.SYNTHWAVE -> Modifier.border(2.dp, c.tertiary.copy(alpha = if (active || primary) 1f else 0.45f), shape)
        PlayerStyle.ROYAL -> Modifier.border(1.dp, c.primary.copy(alpha = if (active || primary) 1f else 0.45f), shape)
        PlayerStyle.MATRIX -> Modifier.border(1.dp, c.primary.copy(alpha = if (active || primary) 1f else 0.35f), shape)
        PlayerStyle.SUNSET, PlayerStyle.LAVA, PlayerStyle.GALAXY ->
            Modifier.border(1.5.dp, Brush.verticalGradient(listOf(c.tertiary.copy(alpha = 0.8f), c.primary.copy(alpha = 0.3f))), shape)
        PlayerStyle.FOREST, PlayerStyle.ICE -> Modifier.border(1.dp, c.primary.copy(alpha = if (active || primary) 1f else 0.4f), shape)
        PlayerStyle.CANDY -> Modifier.border(3.dp, Color.White, shape)
        PlayerStyle.AURORA -> Modifier.border(1.dp, Brush.linearGradient(listOf(c.primary.copy(alpha = 0.6f), c.tertiary.copy(alpha = 0.6f))), shape)
        PlayerStyle.PERSIA -> Modifier.border(1.5.dp, c.tertiary.copy(alpha = if (active || primary) 1f else 0.5f), shape)
        PlayerStyle.CYBERPUNK -> Modifier.border(1.5.dp, c.tertiary.copy(alpha = if (active || primary) 1f else 0.5f), shape)
        PlayerStyle.COFFEE, PlayerStyle.MOONLIGHT -> Modifier.border(1.dp, c.primary.copy(alpha = if (active || primary) 1f else 0.35f), shape)
        PlayerStyle.RAINBOW -> Modifier.border(2.dp, Brush.sweepGradient(rainbow), shape)
        else -> Modifier
    }
    Box(
        Modifier.size(width = width, height = size)
            .skinDecor(skin, primary)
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
                    PlayerStyle.AURORA -> {
                        drawCircle(c.primary.copy(alpha = 1f - t), r * (1f + 0.7f * t), style = Stroke(3.dp.toPx()))
                        drawCircle(c.tertiary.copy(alpha = 1f - t), r * (1f + 1.2f * t), style = Stroke(2.dp.toPx()))
                    }
                    PlayerStyle.OCEAN -> for (i in 0..2) {
                        val f = (t * 1.5f - i * 0.25f).coerceIn(0f, 1f)
                        if (f > 0f) drawCircle(c.primary.copy(alpha = 1f - f), r * (1f + f), style = Stroke(1.5.dp.toPx()))
                    }
                    PlayerStyle.SYNTHWAVE -> for (i in 0 until 8) {
                        val a = 2 * PI * i / 8
                        val dir = Offset(cos(a).toFloat(), sin(a).toFloat())
                        drawLine(c.tertiary.copy(alpha = 1f - t), center + dir * (r * (1f + t * 0.6f)), center + dir * (r * (1.3f + t * 0.8f)), 3.dp.toPx(), StrokeCap.Round)
                    }
                    PlayerStyle.SAKURA, PlayerStyle.ROYAL -> for (i in 0 until 6) {
                        val a = 2 * PI * i / 6 + t * 1.5f
                        val at = center + Offset(cos(a).toFloat(), sin(a).toFloat()) * (r * (0.9f + 0.8f * t))
                        drawCircle(c.primary.copy(alpha = 1f - t), (if (style == PlayerStyle.SAKURA) 5.dp else 2.5.dp).toPx() * (1f - t * 0.5f), at)
                    }
                    PlayerStyle.SUNSET -> drawCircle(c.tertiary.copy(alpha = 0.6f * (1f - t)), r * (1f + t))
                    PlayerStyle.LAVA -> for (i in 0 until 9) {
                        val x = center.x + (i - 4) * r * 0.25f
                        drawCircle(if (i % 2 == 0) c.primary else c.tertiary, 4.dp.toPx() * (1f - t), Offset(x, center.y - r * t * (1.2f + (i % 3) * 0.4f)))
                    }
                    PlayerStyle.FOREST, PlayerStyle.CANDY -> for (i in 0 until 8) {
                        val a = 2 * PI * i / 8
                        val at = center + Offset(cos(a).toFloat(), sin(a).toFloat()) * (r * (0.8f + t))
                        drawCircle(if (i % 2 == 0) c.primary else c.tertiary, 5.dp.toPx() * (1f - t), at)
                    }
                    PlayerStyle.ICE, PlayerStyle.GALAXY -> for (i in 0 until 6) {
                        val a = 2 * PI * i / 6
                        val dir = Offset(cos(a).toFloat(), sin(a).toFloat())
                        drawLine(c.primary.copy(alpha = 1f - t), center + dir * (r * (0.8f + t)), center + dir * (r * (1.15f + t)), 2.dp.toPx(), StrokeCap.Round)
                    }
                    PlayerStyle.PERSIA, PlayerStyle.MOONLIGHT -> for (i in 0 until 8) {
                        val a = 2 * PI * i / 8 + t
                        val at = center + Offset(cos(a).toFloat(), sin(a).toFloat()) * (r * (0.9f + 0.7f * t))
                        drawCircle(c.tertiary.copy(alpha = 1f - t), (if (i % 2 == 0) 4.dp else 2.dp).toPx(), at)
                    }
                    PlayerStyle.CYBERPUNK -> for (i in 0 until 4) {
                        val y = center.y + (i - 1.5f) * r * 0.4f
                        val shift = (if (i % 2 == 0) 1 else -1) * r * t
                        drawLine((if (i % 2 == 0) c.primary else c.tertiary).copy(alpha = 1f - t), Offset(center.x - r + shift, y), Offset(center.x + r + shift, y), 2.dp.toPx())
                    }
                    PlayerStyle.COFFEE -> for (i in -1..1) {
                        drawCircle(c.tertiary.copy(alpha = 0.6f * (1f - t)), (3.dp + 4.dp * t).toPx(), center + Offset(i * r * 0.45f, -r * (0.6f + t * (1.1f - 0.2f * i * i))))
                    }
                    PlayerStyle.RAINBOW -> rainbow.dropLast(1).forEachIndexed { i, color ->
                        drawCircle(color.copy(alpha = 1f - t), r * (1f + t * (0.3f + i * 0.18f)), style = Stroke(2.dp.toPx()))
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
                    PlayerStyle.AURORA -> { scaleX *= 1f - 0.15f * wave; scaleY *= 1f - 0.15f * wave }
                    PlayerStyle.SYNTHWAVE -> translationY = -10.dp.toPx() * wave
                    PlayerStyle.OCEAN -> translationY = 6.dp.toPx() * sin(t * 4 * PI).toFloat() * (1f - t)
                    PlayerStyle.SAKURA -> rotationZ = 22f * sin(t * 4 * PI).toFloat() * (1f - t)
                    PlayerStyle.ROYAL -> { rotationX = 360f * t; cameraDistance = 12f * density }
                    // A short glitch shake.
                    PlayerStyle.MATRIX -> translationX = 5.dp.toPx() * sin(t * 12 * PI).toFloat() * (1f - t)
                    PlayerStyle.SUNSET -> translationY = -8.dp.toPx() * wave
                    PlayerStyle.FOREST -> rotationZ = 18f * sin(t * 3 * PI).toFloat() * (1f - t)
                    PlayerStyle.ICE -> rotationZ = 180f * t
                    PlayerStyle.LAVA -> { scaleX *= 1f - 0.1f * wave; scaleY *= 1f + 0.22f * wave }
                    PlayerStyle.GALAXY -> { rotationZ = 360f * t; scaleX *= 1f - 0.25f * wave; scaleY = scaleX }
                    PlayerStyle.CANDY -> {
                        val jelly = sin(t * 5 * PI).toFloat() * (1f - t) * 0.22f
                        scaleX *= 1f + jelly
                        scaleY *= 1f - jelly
                    }
                    PlayerStyle.CASSETTE -> Unit
                    PlayerStyle.PERSIA -> rotationZ = 45f * wave
                    PlayerStyle.CYBERPUNK -> translationX = 6.dp.toPx() * sin(t * 10 * PI).toFloat() * (1f - t)
                    PlayerStyle.COFFEE -> translationY = -6.dp.toPx() * wave
                    PlayerStyle.MOONLIGHT -> rotationZ = -30f * wave
                    PlayerStyle.RAINBOW -> { scaleX *= 1f + 0.2f * wave; scaleY = scaleX }
                }
            }
            .offset(y = latched)
            .shadow(if (look == null && style == PlayerStyle.CASSETTE) 5.dp - latched else 0.dp, shape)
            .clip(shape)
            .background(look?.fill ?: SolidColor(solid ?: fill))
            .then(look?.border ?: border)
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
        ) { Icon(it, label, Modifier.size(size * (look?.iconScale ?: 0.5f)), tint = look?.tint ?: tint) }
        if (look == null && style == PlayerStyle.CASSETTE && on != null) {
            val led by animateFloatAsState(if (active) 1f else 0.15f, tween(400), label = "led")
            Box(Modifier.align(Alignment.TopEnd).offset((-4).dp, 4.dp).size(6.dp).background(c.primary.copy(alpha = led), CircleShape))
        }
        if (look == null && style == PlayerStyle.MINIMAL && on != null) {
            val width by animateDpAsState(if (active) size * 0.5f else 0.dp, tween(350), label = "line")
            Box(Modifier.align(Alignment.BottomCenter).size(width, 2.dp).background(c.primary))
        }
    }
}

/**
 * A seek bar drawn and animated in the language of the theme. Tap or drag anywhere on it.
 * [phase] turns from 0 to 360 once a second while music plays. A finger on the bar keeps the
 * animation going, winds it with the movement and lets the theme's emojis rise from the knob.
 */
@Composable
fun ThemedSeekTrack(style: PlayerStyle, fraction: Float, phase: State<Float>, onDrag: (Float) -> Unit, onDone: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val drag by rememberUpdatedState(onDrag)
    val done by rememberUpdatedState(onDone)
    var held by remember { mutableStateOf(false) }
    // Extra turns from the finger, as a fraction of one turn.
    val wound = remember { mutableFloatStateOf(0f) }
    fun wind(turns: Float) {
        wound.floatValue = ((wound.floatValue + turns) % 1f + 1f) % 1f
    }
    // Holding still keeps the animation alive, also while paused.
    LaunchedEffect(held) {
        var last = 0L
        while (held) {
            withFrameNanos {
                if (last != 0L) wind((it - last) / 1e9f)
                last = it
            }
        }
    }
    val swell = animateFloatAsState(if (held) 1f else 0f, tween(250), label = "held")
    val emojis = tabEmojis(style)
    val paint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { textAlign = android.graphics.Paint.Align.CENTER }
    }
    Canvas(
        Modifier.fillMaxWidth().height(36.dp).pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown()
                var at = (down.position.x / size.width).coerceIn(0f, 1f)
                held = true
                drag(at)
                down.consume()
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) break
                    val to = (change.position.x / size.width).coerceIn(0f, 1f)
                    // The whole bar is four turns, backwards when moving back.
                    wind((to - at) * 4f)
                    at = to
                    drag(to)
                    change.consume()
                }
                held = false
                done()
            }
        },
    ) {
        val w = size.width
        val mid = size.height / 2
        val x = w * fraction.coerceIn(0f, 1f)
        val knob = Offset(x, mid)
        // f runs 0..1 and p runs 0..2π each second.
        val f = (phase.value / 360f + wound.floatValue) % 1f
        val p = f * 2f * PI.toFloat()
        val beat = (sin(p) + 1f) / 2f
        fun line(color: Color, end: Float, width: Dp) =
            drawLine(color, Offset(0f, mid), Offset(end, mid), width.toPx(), StrokeCap.Round)
        fun polar(angle: Float, radius: Float) = Offset(cos(angle), sin(angle)) * radius
        /** A colour band that flows along the played part. */
        fun flow(colors: List<Color>, width: Dp) {
            if (x <= 0) return
            val span = 120.dp.toPx()
            drawLine(
                Brush.horizontalGradient(colors, f * span, f * span + span, TileMode.Repeated),
                Offset(0f, mid), knob, width.toPx(), StrokeCap.Round,
            )
        }
        /** Dots that leave the knob and fade, going up (-1) or down (1). */
        fun rise(color: Color, count: Int, radius: Dp, direction: Float) {
            for (i in 0 until count) {
                val t = (f + i.toFloat() / count) % 1f
                val drift = sin(t * 6f + i * 2f) * 7.dp.toPx()
                drawCircle(color.copy(alpha = 1f - t), radius.toPx() * (1f - t * 0.5f), Offset(x + drift, mid + direction * t * 26.dp.toPx()))
            }
        }
        val rest = c.onBackground.copy(alpha = 0.2f)
        when (style) {
            PlayerStyle.PERSIA -> {
                line(rest, w, 3.dp)
                line(c.primary, x, 4.dp)
                var at = 16.dp.toPx()
                var i = 0
                while (at < x - 14.dp.toPx()) {
                    val r = (2f + 2f * (sin(p - i * 0.8f) + 1f) / 2f).dp.toPx()
                    rotate(45f, Offset(at, mid)) { drawRect(c.tertiary, Offset(at - r, mid - r), Size(r * 2, r * 2)) }
                    at += 24.dp.toPx()
                    i++
                }
                val d = 9.dp.toPx()
                // Two squares make an eight-pointed star that turns slowly.
                for (turn in listOf(0f, 45f)) rotate(turn + f * 90f, knob) {
                    drawRect(c.tertiary, Offset(x - d * 0.8f, mid - d * 0.8f), Size(d * 1.6f, d * 1.6f))
                }
                drawCircle(c.primary, (3f + beat * 2f).dp.toPx(), knob)
            }
            PlayerStyle.CYBERPUNK -> {
                // A glitch jumps twice a second.
                val glitch = if ((f * 8).toInt() % 4 == 0) 4.dp.toPx() else 0f
                drawRect(rest, Offset(0f, mid - 3.dp.toPx()), Size(w, 6.dp.toPx()))
                drawRect(c.primary, Offset(0f, mid - 5.dp.toPx()), Size(x, 10.dp.toPx()))
                drawRect(c.tertiary, Offset(glitch, mid + 8.dp.toPx()), Size(x, 2.dp.toPx()))
                drawRect(Color.White.copy(alpha = 0.7f), Offset((x - 16.dp.toPx()).coerceAtLeast(0f) * f, mid - 5.dp.toPx()), Size(14.dp.toPx().coerceAtMost(x), 10.dp.toPx()))
                drawRect(c.tertiary, Offset(x - 3.dp.toPx() - glitch, mid - 12.dp.toPx()), Size(6.dp.toPx(), 24.dp.toPx()))
                if (glitch > 0f) drawRect(c.primary, Offset(x + glitch, mid - 8.dp.toPx()), Size(4.dp.toPx(), 8.dp.toPx()))
            }
            // A coffee bean on a warm line, with steam.
            PlayerStyle.COFFEE -> {
                line(rest, w, 6.dp)
                line(c.primary, x, 6.dp)
                drawOval(c.primary, Offset(x - 8.dp.toPx(), mid - 11.dp.toPx()), Size(16.dp.toPx(), 22.dp.toPx()))
                drawLine(c.background, Offset(x + 2.dp.toPx(), mid - 8.dp.toPx()), Offset(x - 2.dp.toPx(), mid + 8.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
                rise(c.tertiary, 4, 3.5.dp, -1f)
            }
            // A crescent moon that breathes among twinkling stars.
            PlayerStyle.MOONLIGHT -> {
                for (i in 0 until 12) drawCircle(
                    c.onBackground.copy(alpha = (sin(p + i * 1.7f) + 1f) / 2f),
                    (1f + i % 2).dp.toPx(), Offset(w * (i + 0.5f) / 12f, mid + (if (i % 2 == 0) -11 else 11).dp.toPx()),
                )
                line(rest, w, 2.dp)
                line(c.primary, x, 3.dp)
                drawCircle(c.primary.copy(alpha = 0.25f), (13f + beat * 5f).dp.toPx(), knob)
                drawCircle(c.primary, 9.dp.toPx(), knob)
                drawCircle(c.background, 7.dp.toPx(), Offset(x + 4.dp.toPx(), mid - 3.dp.toPx()))
            }
            PlayerStyle.RAINBOW -> {
                line(rest, w, 8.dp)
                flow(rainbow, 8.dp)
                val color = rainbow[(f * (rainbow.size - 1)).toInt().coerceIn(0, rainbow.size - 2)]
                drawCircle(color.copy(alpha = 0.4f), (12f + beat * 5f).dp.toPx(), knob)
                drawCircle(Color.White, 9.dp.toPx(), knob)
            }
            // A light sweeps over the glass and the knob sends out a ring.
            PlayerStyle.GLASS -> {
                line(rest, w, 10.dp)
                if (x > 0) {
                    line(c.primary, x, 10.dp)
                    val shine = f * x
                    drawLine(
                        Color.White.copy(alpha = 0.55f * sin(f * PI.toFloat())),
                        Offset((shine - 18.dp.toPx()).coerceAtLeast(0f), mid), Offset(shine, mid), 6.dp.toPx(), StrokeCap.Round,
                    )
                }
                drawCircle(Color.White.copy(alpha = 1f - f), (9f + f * 9f).dp.toPx(), knob, style = Stroke(2.dp.toPx()))
                drawCircle(Color.White, 9.dp.toPx(), knob)
            }
            // The knob is a small record that spins.
            PlayerStyle.VINYL -> {
                for (i in -1..1) drawLine(rest, Offset(0f, mid + i * 4.dp.toPx()), Offset(w, mid + i * 4.dp.toPx()), 1.dp.toPx())
                line(c.primary, x, 3.dp)
                drawCircle(Color(0xFF101012), 13.dp.toPx(), knob)
                drawCircle(c.primary, 13.dp.toPx(), knob, style = Stroke(1.5.dp.toPx()))
                drawCircle(c.primary, 5.dp.toPx(), knob)
                for (i in 0 until 2) drawLine(
                    Color.White.copy(alpha = 0.6f), knob + polar(p + i * PI.toFloat(), 7.dp.toPx()),
                    knob + polar(p + i * PI.toFloat(), 11.dp.toPx()), 2.dp.toPx(), StrokeCap.Round,
                )
                drawCircle(c.background, 1.5.dp.toPx(), knob)
            }
            // The tape blocks jump like a level meter.
            PlayerStyle.CASSETTE -> {
                val step = w / 30
                for (i in 0 until 30) {
                    val played = i * step < x
                    val h = if (played) (12f + 10f * (sin(p * 2 + i * 0.9f) + 1f) / 2f).dp.toPx() else 16.dp.toPx()
                    drawRect(if (played) c.primary else rest, Offset(i * step, mid - h / 2), Size(step * 0.7f, h))
                }
            }
            // Ripples spread from the knob.
            PlayerStyle.IMMERSIVE -> {
                line(rest, w, 3.dp)
                line(c.primary, x, 3.dp)
                for (i in 0 until 3) {
                    val t = (f + i / 3f) % 1f
                    drawCircle(c.primary.copy(alpha = 1f - t), (5f + 15f * t).dp.toPx(), knob, style = Stroke(1.5.dp.toPx()))
                }
                drawCircle(c.primary, 5.dp.toPx(), knob)
            }
            // A travelling neon wave.
            PlayerStyle.CIRCLE -> {
                val path = Path().apply {
                    moveTo(0f, mid + sin(-p) * 7.dp.toPx())
                    var at = 0f
                    while (at <= x) {
                        lineTo(at, mid + sin(at / 9.dp.toPx() - p) * 7.dp.toPx())
                        at += 3f
                    }
                }
                drawLine(rest, knob, Offset(w, mid), 2.dp.toPx())
                drawPath(path, Brush.horizontalGradient(listOf(c.tertiary, c.primary)), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
                drawRoundRect(c.primary.copy(alpha = 0.3f * beat), Offset(x - 7.dp.toPx(), mid - 16.dp.toPx()), Size(14.dp.toPx(), 32.dp.toPx()), CornerRadius(16f))
                drawRoundRect(c.primary, Offset(x - 3.dp.toPx(), mid - 12.dp.toPx()), Size(6.dp.toPx(), 24.dp.toPx()), CornerRadius(8f))
            }
            // A single dot runs along the played line.
            PlayerStyle.MINIMAL -> {
                drawLine(rest, Offset(0f, mid), Offset(w, mid), 1.dp.toPx())
                drawLine(c.primary, Offset(0f, mid), knob, 2.dp.toPx())
                drawCircle(c.primary, 3.dp.toPx(), Offset(f * x, mid))
                val h = (6f + 6f * beat).dp.toPx()
                drawLine(c.primary, Offset(x, mid - h), Offset(x, mid + h), 2.dp.toPx())
            }
            // A turning snowflake that sheds snow.
            PlayerStyle.ICE -> {
                line(rest, w, 4.dp)
                line(c.primary, x, 4.dp)
                for (i in 0 until 3) {
                    val arm = polar(PI.toFloat() * i / 3 + p / 6, 12.dp.toPx())
                    drawLine(c.primary, knob - arm, knob + arm, 3.dp.toPx(), StrokeCap.Round)
                }
                rise(c.primary, 4, 2.5.dp, 1f)
            }
            // Bubbles boil off the molten bar.
            PlayerStyle.LAVA -> {
                line(rest, w, 8.dp)
                flow(listOf(c.primary, c.tertiary, c.primary), 8.dp)
                for (i in 0 until 9) {
                    val t = (f + i * 0.37f) % 1f
                    drawCircle(c.tertiary.copy(alpha = 1f - t), (3f * (1f - t) + 1f).dp.toPx(), Offset(x * (i + 0.5f) / 9f, mid - t * 16.dp.toPx()))
                }
                drawCircle(c.primary.copy(alpha = 0.35f), (13f + beat * 5f).dp.toPx(), knob)
                drawCircle(c.tertiary, 8.dp.toPx(), knob)
            }
            // A sun with turning rays.
            PlayerStyle.SUNSET -> {
                line(rest, w, 8.dp)
                flow(listOf(c.tertiary, c.primary, c.tertiary), 8.dp)
                for (i in 0 until 8) {
                    val a = PI.toFloat() / 4 * i + p / 8
                    drawLine(c.primary, knob + polar(a, 11.dp.toPx()), knob + polar(a, (14f + 3f * beat).dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
                }
                drawCircle(c.tertiary, 8.dp.toPx(), knob)
            }
            // Leaves sway on the vine.
            PlayerStyle.FOREST -> {
                line(rest, w, 3.dp)
                line(c.primary, x, 5.dp)
                var at = 14.dp.toPx()
                var up = true
                var i = 0
                while (at < x) {
                    rotate(sin(p + i) * 28f, Offset(at, mid)) {
                        drawOval(c.tertiary, Offset(at - 3.dp.toPx(), mid + if (up) -11.dp.toPx() else 1.dp.toPx()), Size(6.dp.toPx(), 10.dp.toPx()))
                    }
                    up = !up
                    i++
                    at += 22.dp.toPx()
                }
                drawCircle(c.primary.copy(alpha = 1f - f), (9f + f * 8f).dp.toPx(), knob, style = Stroke(1.5.dp.toPx()))
                drawCircle(c.primary, 9.dp.toPx(), knob)
            }
            // Twinkling stars and a planet with a moon in orbit.
            PlayerStyle.GALAXY -> {
                for (i in 0..30) drawCircle(
                    c.onBackground.copy(alpha = 0.1f + 0.5f * (sin(p + i * 2.3f) + 1f) / 2f),
                    (1 + i % 3).dp.toPx(), Offset(w * i / 30f, mid + ((i * 7) % 5 - 2).dp.toPx()),
                )
                line(c.primary, x, 3.dp)
                drawCircle(c.tertiary, 8.dp.toPx(), knob)
                drawOval(c.primary, Offset(x - 15.dp.toPx(), mid - 4.dp.toPx()), Size(30.dp.toPx(), 8.dp.toPx()), style = Stroke(1.5.dp.toPx()))
                drawCircle(Color.White, 3.dp.toPx(), knob + Offset(cos(p) * 15.dp.toPx(), sin(p) * 4.dp.toPx()))
            }
            // Scrolling candy stripes and a bouncing sweet.
            PlayerStyle.CANDY -> {
                line(rest, w, 14.dp)
                if (x > 0) line(c.primary, x, 14.dp)
                var at = 8.dp.toPx() + f * 14.dp.toPx()
                while (at < x) {
                    drawLine(Color.White.copy(alpha = 0.6f), Offset(at, mid - 6.dp.toPx()), Offset(at - 6.dp.toPx(), mid + 6.dp.toPx()), 3.dp.toPx())
                    at += 14.dp.toPx()
                }
                val hop = Offset(x, mid - kotlin.math.abs(sin(p)) * 6.dp.toPx())
                drawCircle(Color.White, 12.dp.toPx(), hop)
                drawCircle(c.tertiary, 7.dp.toPx(), hop)
            }
            PlayerStyle.AURORA -> {
                line(rest, w, 6.dp)
                if (x > 0) line(c.primary.copy(alpha = 0.15f + 0.25f * beat), x, 16.dp)
                flow(listOf(c.tertiary, c.primary, c.tertiary), 6.dp)
                drawCircle(c.primary.copy(alpha = 0.3f), (11f + beat * 7f).dp.toPx(), knob)
                drawCircle(Color.White, 7.dp.toPx(), knob)
            }
            // Retro slats rush along a neon bar.
            PlayerStyle.SYNTHWAVE -> {
                line(rest, w, 12.dp)
                flow(listOf(c.tertiary, c.primary, c.tertiary), 12.dp)
                var at = f * 12.dp.toPx()
                while (at < x) {
                    drawLine(c.background, Offset(at, mid - 6.dp.toPx()), Offset(at, mid + 6.dp.toPx()), 2.dp.toPx())
                    at += 12.dp.toPx()
                }
                drawCircle(c.tertiary.copy(alpha = 1f - f), (7f + f * 12f).dp.toPx(), knob, style = Stroke(2.dp.toPx()))
                drawCircle(Color.White, 7.dp.toPx(), knob)
            }
            // The played part is moving water with bubbles.
            PlayerStyle.OCEAN -> {
                val path = Path().apply {
                    moveTo(0f, mid + sin(x / 14.dp.toPx() - p) * 5.dp.toPx())
                    var at = 0f
                    while (at <= x) {
                        lineTo(at, mid + sin((x - at) / 14.dp.toPx() - p) * 5.dp.toPx())
                        at += 3f
                    }
                }
                drawLine(rest, knob, Offset(w, mid), 4.dp.toPx(), StrokeCap.Round)
                drawPath(path, c.primary, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
                rise(c.primary, 3, 3.dp, -1f)
                drawCircle(c.primary, 9.dp.toPx(), knob)
                drawCircle(Color.White, 3.dp.toPx(), Offset(x - 2.dp.toPx(), mid - 2.dp.toPx()))
            }
            // A spinning blossom that drops petals.
            PlayerStyle.SAKURA -> {
                val step = w / 40
                for (i in 0..40) drawCircle(if (i * step <= x) c.primary else rest, 2.5.dp.toPx(), Offset(i * step, mid))
                rise(c.primary, 4, 4.dp, 1f)
                for (i in 0 until 5) {
                    val a = 2 * PI.toFloat() * i / 5 - PI.toFloat() / 2 + p / 5
                    drawCircle(c.primary, 6.dp.toPx(), knob + polar(a, 7.dp.toPx()))
                }
                drawCircle(Color(0xFFFFD45C), 4.dp.toPx(), knob)
            }
            // A jewel with glints circling it.
            PlayerStyle.ROYAL -> {
                line(rest, w, 1.dp)
                line(c.primary, x, 3.dp)
                if (x > 0) drawCircle(c.tertiary.copy(alpha = sin(f * PI.toFloat())), 3.dp.toPx(), Offset(f * x, mid))
                val d = (8f + 2f * beat).dp.toPx()
                drawPath(
                    Path().apply { moveTo(x, mid - d); lineTo(x + d, mid); lineTo(x, mid + d); lineTo(x - d, mid); close() },
                    c.primary,
                )
                for (i in 0 until 4) drawCircle(c.tertiary, 1.8.dp.toPx(), knob + polar(p / 2 + PI.toFloat() / 2 * i, 15.dp.toPx()))
            }
            // Code flickers in the cells and drips from the cursor.
            PlayerStyle.MATRIX -> {
                val step = w / 48
                for (i in 0 until 48) {
                    val glow = 0.45f + 0.55f * (sin(p * 2 + i * 2.6f) + 1f) / 2f
                    drawRect(
                        if (i * step < x) c.primary.copy(alpha = glow) else rest,
                        Offset(i * step, mid - 6.dp.toPx()), Size(step * 0.5f, 12.dp.toPx()),
                    )
                }
                for (i in 0 until 3) {
                    val t = (f + i / 3f) % 1f
                    drawRect(c.primary.copy(alpha = 1f - t), Offset(x - 2.dp.toPx(), mid + 10.dp.toPx() + t * 16.dp.toPx()), Size(4.dp.toPx(), 5.dp.toPx()))
                }
                drawRect(c.onBackground.copy(alpha = if (f < 0.6f) 1f else 0.3f), Offset(x - 2.dp.toPx(), mid - 11.dp.toPx()), Size(5.dp.toPx(), 22.dp.toPx()))
            }
        }
        val touch = swell.value
        if (touch > 0f) {
            drawCircle(
                Brush.radialGradient(listOf(c.primary.copy(alpha = 0.45f * touch), Color.Transparent), knob, 30.dp.toPx()),
                30.dp.toPx(), knob,
            )
            paint.color = c.primary.toArgb()
            drawIntoCanvas { canvas ->
                for (i in 0 until 4) {
                    val t = (f * 2f + i / 4f) % 1f
                    paint.textSize = (18f - 8f * t).sp.toPx()
                    paint.alpha = (255 * touch * (1f - t)).toInt()
                    canvas.nativeCanvas.drawText(
                        emojis[i % 3], x + sin(t * 6f + i * 2f) * 14.dp.toPx(), mid - 18.dp.toPx() - t * 34.dp.toPx(), paint,
                    )
                }
            }
        }
    }
}
