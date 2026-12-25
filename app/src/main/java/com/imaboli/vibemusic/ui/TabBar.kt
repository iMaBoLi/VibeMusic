package com.imaboli.vibemusic.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.imaboli.vibemusic.data.Settings

val TabNames = listOf("Songs", "Favorites", "Playlists", "Albums", "Artists", "Folders")

/** The home tabs as pills. The chosen one lifts, fills with the theme colours and its emoji does a little dance. */
@Composable
fun TabBar(settings: Settings, selected: Int, onSelect: (Int) -> Unit) {
    val emojis = tabEmojis(settings.playerStyle)
    val list = rememberLazyListState()
    // Keeps the neighbour before the chosen tab in view, so both directions stay reachable.
    LaunchedEffect(selected) { list.animateScrollToItem((selected - 1).coerceAtLeast(0)) }
    LazyRow(
        Modifier.fillMaxWidth(),
        state = list,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(TabNames.size) { i ->
            val chosen = i == selected
            // With both switched off there would be nothing to show, so the name stays.
            val showName = settings.tabNames || !settings.tabEmojis
            TabPill(emojis[i].takeIf { settings.tabEmojis }, TabNames[i].takeIf { showName || chosen }, chosen) { onSelect(i) }
        }
    }
}

@Composable
private fun TabPill(emoji: String?, name: String?, selected: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val shape = buttonShape(LocalVibe.current.theme)
    val bouncy = spring<Float>(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)
    val scale by animateFloatAsState(if (selected) 1.06f else 1f, bouncy, label = "scale")
    val start by animateColorAsState(if (selected) c.primary else c.surfaceContainerHigh, label = "start")
    val end by animateColorAsState(if (selected) c.tertiary else c.surfaceContainerHigh, label = "end")
    val ink by animateColorAsState(if (selected) c.onPrimary else c.onSurfaceVariant, label = "ink")
    val wiggle = remember { Animatable(0f) }
    LaunchedEffect(selected) {
        if (selected) {
            wiggle.snapTo(-28f)
            wiggle.animateTo(0f, spring(Spring.DampingRatioHighBouncy, Spring.StiffnessLow))
        } else wiggle.snapTo(0f)
    }
    Row(
        Modifier.graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(Brush.linearGradient(listOf(start, end)))
            .border(1.dp, if (selected) Color.Transparent else c.outlineVariant, shape)
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .animateContentSize(spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMediumLow))
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (emoji != null) {
            Text(emoji, Modifier.graphicsLayer { rotationZ = wiggle.value }, color = ink)
        }
        if (name != null) {
            Text(
                name,
                color = ink,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}
