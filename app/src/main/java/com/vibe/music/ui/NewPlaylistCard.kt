package com.vibe.music.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** The card that starts a new playlist: a glowing plus and a slowly moving dashed edge in the theme's shape. */
@Composable
fun NewPlaylistCard(onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val theme = LocalVibe.current.theme
    val shape = themeShape(theme, LocalVibe.current.radius.coerceAtMost(28))
    val tile = themeShape(theme, 18)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, label = "press")
    val march by rememberInfiniteTransition(label = "playlist").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1200, easing = LinearEasing)), label = "march",
    )
    Row(
        Modifier.fillMaxWidth()
            .appear()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(Brush.linearGradient(listOf(c.primary.copy(alpha = 0.3f), c.tertiary.copy(alpha = 0.12f))))
            .drawWithContent {
                drawContent()
                val dash = 9.dp.toPx()
                val gap = 6.dp.toPx()
                drawOutline(
                    shape.createOutline(size, layoutDirection, this),
                    c.primary.copy(alpha = 0.8f),
                    // Twice the width, as the outer half is clipped away.
                    style = Stroke(3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, gap), march * (dash + gap))),
                )
            }
            .clickable(interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(52.dp).clip(tile).background(Brush.linearGradient(listOf(c.primary, c.tertiary))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Add, null, Modifier.size(30.dp), tint = c.onPrimary)
        }
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(
                "New playlist",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                fontFamily = themeFont(theme),
                color = c.primary,
            )
            Text("Build your own mix", style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
        }
        // The playlist emoji of the theme.
        Text(tabEmojis(theme)[2], style = MaterialTheme.typography.headlineSmall, color = c.primary)
    }
}
