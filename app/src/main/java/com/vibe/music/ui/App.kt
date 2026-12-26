@file:OptIn(ExperimentalFoundationApi::class)

package com.vibe.music.ui

import kotlin.math.sin
import kotlin.math.PI
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import android.content.Context
import android.content.Intent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.vibe.music.MainViewModel
import com.vibe.music.data.Palette
import com.vibe.music.data.Song
import com.vibe.music.widget.Widgets

@Composable
fun VibeApp(model: MainViewModel, onRequestAccess: () -> Unit) {
    val settings by model.store.settings.collectAsState()
    val player by model.player.state.collectAsState()
    val context = LocalContext.current
    val artUri = player.current?.uri
    val artColor by produceState<Color?>(null, artUri, settings.palette) {
        value = if (settings.palette == Palette.ARTWORK && artUri != null) {
            ArtworkCache.load(context, artUri, 160)?.let { ArtworkCache.accent(it) }
        } else null
    }

    VibeTheme(settings, artColor) {
        val dark = LocalVibe.current.dark
        val activity = context as? ComponentActivity
        LaunchedEffect(dark) {
            val bar = if (dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
            activity?.enableEdgeToEdge(statusBarStyle = bar, navigationBarStyle = bar)
        }
        // The playback service may not be running, so theme changes redraw the widgets from here too.
        LaunchedEffect(settings.playerStyle, settings.palette, settings.themeMode) { Widgets.refresh(context) }
        LaunchedEffect(settings.keepScreenOn) {
            val flag = WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            if (settings.keepScreenOn) activity?.window?.addFlags(flag) else activity?.window?.clearFlags(flag)
        }

        var dashboard by rememberSaveable { mutableStateOf(false) }
        var playerOpen by rememberSaveable { mutableStateOf(false) }
        var group by remember { mutableStateOf<Group?>(null) }
        var menu by remember { mutableStateOf<SongMenu?>(null) }
        var sheet by remember { mutableStateOf<Sheet?>(null) }
        // Only on a fresh start, not when the activity is recreated.
        var splash by rememberSaveable { mutableStateOf(true) }
        val showPlayer = playerOpen && player.current != null

        var miniBounds by remember { mutableStateOf(Rect.Zero) }
        val reveal by animateFloatAsState(
            if (showPlayer) 1f else 0f,
            spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow, visibilityThreshold = 0.001f),
            label = "player",
        )
        val ring = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)

        VibeBackground(player.current?.uri, decorate = !showPlayer) {
            Box(Modifier.fillMaxSize()) {
                // The page stays composed under the player, so it keeps its scroll position and tab.
                // The playing song floats over the page, so lists scroll underneath it.
                Box(
                    Modifier.fillMaxSize()
                        // No bottom padding: pages run under the navigation bar and the floating player.
                        .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                        .imePadding(),
                ) {
                    AnimatedContent(dashboard, transitionSpec = { pageTransition(targetState) }, label = "page") { inDashboard ->
                        if (inDashboard) Dashboard(model, onClose = { dashboard = false })
                        else LibraryScreen(
                            model = model,
                            group = group,
                            onGroup = { group = it },
                            onDashboard = { dashboard = true },
                            onMenu = { menu = it },
                            onRequestAccess = onRequestAccess,
                            onSheet = { sheet = it },
                        )
                    }
                    androidx.compose.animation.AnimatedVisibility(
                        player.current != null,
                        Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
                        enter = slideInVertically { it } + fadeIn(),
                        exit = slideOutVertically { it } + fadeOut(),
                    ) {
                            Box(Modifier.onGloballyPositioned { miniBounds = it.boundsInRoot() }) {
                                MiniPlayer(model, onOpen = { playerOpen = true })
                            }
                        }
                }
                if (showPlayer || reveal > 0.001f) {
                    Box(Modifier.fillMaxSize().growFrom(miniBounds, { reveal }, ring)) {
                        PlayerScreen(model, onClose = { playerOpen = false }, onSheet = { sheet = it })
                    }
                }
            }
        }
        if (splash) PlayerColors(settings.playerStyle) { Splash(settings.playerStyle, settings.titleStyle) { splash = false } }
        BackHandler(enabled = showPlayer) { playerOpen = false }
        BackHandler(enabled = !showPlayer && dashboard) { dashboard = false }
        BackHandler(enabled = !showPlayer && !dashboard && group != null) { group = null }

        menu?.let { SongMenuSheet(model, it, onDismiss = { menu = null }, onSheet = { s -> sheet = s }) }
        sheet?.let { SheetHost(model, it, onDismiss = { sheet = null }) }
    }
}

fun shareSong(context: Context, song: Song) {
    val send = Intent(Intent.ACTION_SEND)
        .setType("audio/*")
        .putExtra(Intent.EXTRA_STREAM, song.uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    runCatching { context.startActivity(Intent.createChooser(send, song.title)) }
}

/**
 * Grows the player out of the floating bar: a rounded window widens from [from] to the whole screen
 * with a glowing edge, while the content rises and settles inside it.
 */
private fun Modifier.growFrom(from: Rect, progress: () -> Float, ring: List<Color>): Modifier = this
    // Touches must not fall through to the page underneath.
    .pointerInput(Unit) { detectTapGestures { } }
    .drawWithContent {
        val p = progress().coerceIn(0f, 1f)
        if (p >= 0.999f) {
            drawContent()
            return@drawWithContent
        }
        val start = if (from.isEmpty) Rect(0f, size.height * 0.85f, size.width, size.height)
        else Rect(from.left + 12.dp.toPx(), from.top + 10.dp.toPx(), from.right - 12.dp.toPx(), from.bottom - 10.dp.toPx())
        val window = lerp(start, Rect(Offset.Zero, size), p)
        val corner = CornerRadius(28.dp.toPx() * (1f - p) + 48.dp.toPx() * sin(p * PI).toFloat())
        val outline = Path().apply { addRoundRect(RoundRect(window, corner)) }
        clipPath(outline) {
            translate(top = (window.top) * 0.6f) { this@drawWithContent.drawContent() }
        }
        drawPath(outline, Brush.linearGradient(ring, window.topLeft, window.bottomRight), alpha = 1f - p, style = Stroke(3.dp.toPx()))
    }
    .graphicsLayer { alpha = (progress() * 4f).coerceIn(0f, 1f) }
