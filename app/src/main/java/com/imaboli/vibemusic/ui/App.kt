@file:OptIn(ExperimentalFoundationApi::class)

package com.imaboli.vibemusic.ui

import android.content.Context
import android.content.Intent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.imaboli.vibemusic.MainViewModel
import com.imaboli.vibemusic.data.Palette
import com.imaboli.vibemusic.data.Song

@Composable
fun VibeApp(model: MainViewModel, onRequestAccess: () -> Unit, hasAccess: () -> Boolean) {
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
        LaunchedEffect(settings.keepScreenOn) {
            val flag = WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            if (settings.keepScreenOn) activity?.window?.addFlags(flag) else activity?.window?.clearFlags(flag)
        }

        var dashboard by rememberSaveable { mutableStateOf(false) }
        var playerOpen by rememberSaveable { mutableStateOf(false) }
        var group by remember { mutableStateOf<Group?>(null) }
        var menu by remember { mutableStateOf<SongMenu?>(null) }
        var sheet by remember { mutableStateOf<Sheet?>(null) }
        val showPlayer = playerOpen && player.current != null

        VibeBackground {
            Box(Modifier.fillMaxSize()) {
                if (showPlayer) {
                    PlayerScreen(model, onClose = { playerOpen = false }, onSheet = { sheet = it })
                } else {
                    Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
                        Box(Modifier.weight(1f)) {
                            when {
                                dashboard -> Dashboard(model, onClose = { dashboard = false })
                                else -> LibraryScreen(
                                    model = model,
                                    group = group,
                                    onGroup = { group = it },
                                    onDashboard = { dashboard = true },
                                    onMenu = { menu = it },
                                    onRequestAccess = onRequestAccess,
                                    hasAccess = hasAccess(),
                                )
                            }
                        }
                        if (player.current != null) MiniPlayer(model, onOpen = { playerOpen = true })
                    }
                }
            }
        }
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
