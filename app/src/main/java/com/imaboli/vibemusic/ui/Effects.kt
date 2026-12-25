package com.imaboli.vibemusic.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.imaboli.vibemusic.MainViewModel
import com.imaboli.vibemusic.data.Song
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** A moving colour sheen and glowing border around the track that is playing. */
@Composable
fun Modifier.nowPlaying(playing: Boolean, radius: Int): Modifier {
    val c = MaterialTheme.colorScheme
    val shift = if (playing) {
        val value by rememberInfiniteTransition(label = "row").animateFloat(
            0f, 1f, infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "shift",
        )
        value
    } else 0.3f
    return drawWithContent {
        val span = size.width
        val brush = Brush.linearGradient(
            listOf(c.primary, c.tertiary, c.primary),
            start = Offset(shift * span, 0f), end = Offset(shift * span + span, size.height),
            tileMode = TileMode.Repeated,
        )
        val corner = CornerRadius(radius.dp.toPx())
        drawRoundRect(brush, cornerRadius = corner, alpha = 0.22f)
        drawContent()
        drawRoundRect(brush, cornerRadius = corner, style = Stroke(2.dp.toPx()))
    }
}

/** Little equalizer drawn over the cover of the playing track. */
@Composable
fun PlayingBars(playing: Boolean, modifier: Modifier) {
    val phase = if (playing) {
        val value by rememberInfiniteTransition(label = "bars").animateFloat(
            0f, (2 * PI).toFloat(), infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart), label = "phase",
        )
        value
    } else 0.6f
    Canvas(modifier.background(Color.Black.copy(alpha = 0.45f)).padding(8.dp)) {
        val step = size.width / 4
        for (i in 0 until 4) {
            val h = size.height * (0.2f + 0.8f * abs(sin(phase + i * 1.3f)))
            drawRoundRect(
                Color.White, Offset(i * step + step * 0.2f, size.height - h),
                Size(step * 0.6f, h), CornerRadius(step),
            )
        }
    }
}

/** Floating dashboard at the bottom of the main page: a pill that unfolds into stats and shortcuts. */
@Composable
fun FloatingDashboard(
    model: MainViewModel,
    songs: List<Song>,
    onGroup: (Group) -> Unit,
    onFavorites: () -> Unit,
    onDashboard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val user by model.store.user.collectAsState()
    var open by remember { mutableStateOf(false) }
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier.padding(12.dp).widthIn(max = 420.dp).shadow(12.dp, shape).clip(shape)
            .background(c.surfaceContainerHigh).border(1.dp, c.primary.copy(alpha = 0.5f), shape),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedVisibility(open, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
                    listOf(
                        "${songs.size}" to "Songs",
                        "${user.playCounts.values.sum()}" to "Plays",
                        "${user.listenedMs / 60_000}" to "Minutes",
                        "${user.favorites.size}" to "Liked",
                    ).forEachIndexed { i, (value, label) ->
                        Column(Modifier.appear(i * 60), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(value, style = MaterialTheme.typography.titleLarge, color = c.primary)
                            Text(label, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
                    Shortcut(Icons.Rounded.Shuffle, "Shuffle", 0) { model.player.play(songs, 0, shuffle = true) }
                    Shortcut(Icons.Rounded.Favorite, "Favorites", 1) { open = false; onFavorites() }
                    Shortcut(Icons.Rounded.History, "Recent", 2) { onGroup(Group.RecentlyPlayed) }
                    Shortcut(Icons.Rounded.Whatshot, "Top", 3) { onGroup(Group.MostPlayed) }
                    Shortcut(Icons.Rounded.Dashboard, "Settings", 4, onDashboard)
                }
            }
        }
        Row(
            Modifier.clickable { open = !open }.padding(horizontal = 24.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Dashboard, null, tint = c.primary)
            Text("Dashboard", Modifier.padding(horizontal = 10.dp), style = MaterialTheme.typography.titleSmall)
            Icon(if (open) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp, if (open) "Collapse" else "Expand")
        }
    }
}

@Composable
private fun Shortcut(icon: ImageVector, label: String, index: Int, onClick: () -> Unit) {
    Column(
        Modifier.appear(120 + index * 50).clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}
