package com.vibe.music.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vibe.music.data.PlayerStyle

fun playerStyleName(style: PlayerStyle): String = when (style) {
    PlayerStyle.GLASS -> "Glass"
    PlayerStyle.VINYL -> "Vinyl"
    PlayerStyle.CASSETTE -> "Cassette"
    PlayerStyle.IMMERSIVE -> "Immersive"
    PlayerStyle.CIRCLE -> "Neon"
    PlayerStyle.MINIMAL -> "Minimal"
    PlayerStyle.AURORA -> "Aurora"
    PlayerStyle.SYNTHWAVE -> "Synthwave"
    PlayerStyle.OCEAN -> "Ocean"
    PlayerStyle.SAKURA -> "Sakura"
    PlayerStyle.ROYAL -> "Royal Gold"
    PlayerStyle.MATRIX -> "Matrix"
    PlayerStyle.SUNSET -> "Sunset"
    PlayerStyle.FOREST -> "Forest"
    PlayerStyle.ICE -> "Ice"
    PlayerStyle.LAVA -> "Lava"
    PlayerStyle.GALAXY -> "Galaxy"
    PlayerStyle.CANDY -> "Candy"
    PlayerStyle.PERSIA -> "Persia"
    PlayerStyle.CYBERPUNK -> "Cyberpunk"
    PlayerStyle.COFFEE -> "Coffee"
    PlayerStyle.MOONLIGHT -> "Moonlight"
    PlayerStyle.RAINBOW -> "Rainbow"
}

fun playerStyleEmoji(style: PlayerStyle): String = when (style) {
    PlayerStyle.GLASS -> "💎"
    PlayerStyle.VINYL -> "💿"
    PlayerStyle.CASSETTE -> "📼"
    PlayerStyle.IMMERSIVE -> "🖼️"
    PlayerStyle.CIRCLE -> "⚡"
    PlayerStyle.MINIMAL -> "⚪"
    PlayerStyle.AURORA -> "🌌"
    PlayerStyle.SYNTHWAVE -> "🌇"
    PlayerStyle.OCEAN -> "🌊"
    PlayerStyle.SAKURA -> "🌸"
    PlayerStyle.ROYAL -> "👑"
    PlayerStyle.MATRIX -> "💻"
    PlayerStyle.SUNSET -> "🌅"
    PlayerStyle.FOREST -> "🌲"
    PlayerStyle.ICE -> "❄️"
    PlayerStyle.LAVA -> "🌋"
    PlayerStyle.GALAXY -> "🪐"
    PlayerStyle.CANDY -> "🍭"
    PlayerStyle.PERSIA -> "🕌"
    PlayerStyle.CYBERPUNK -> "🤖"
    PlayerStyle.COFFEE -> "☕"
    PlayerStyle.MOONLIGHT -> "🌙"
    PlayerStyle.RAINBOW -> "🌈"
}

/** Every player theme as a small live preview in its own colours. */
@Composable
fun ThemeGrid(selected: PlayerStyle, onPick: (PlayerStyle) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PlayerStyle.entries.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { style -> ThemeCard(style, style == selected, Modifier.weight(1f)) { onPick(style) } }
                repeat(3 - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ThemeCard(style: PlayerStyle, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val app = MaterialTheme.colorScheme
    val c = playerScheme(style, LocalBaseScheme.current, LocalBaseDark.current)
    val scale by animateFloatAsState(if (selected) 1f else 0.94f, spring(Spring.DampingRatioMediumBouncy), label = "card")
    val shape = RoundedCornerShape(22.dp)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(0.68f)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .border(if (selected) 3.dp else 1.dp, if (selected) app.primary else app.onSurface.copy(alpha = 0.12f), shape)
                .clip(shape)
                .background(
                    Brush.verticalGradient(listOf(lerp(c.background, c.primary, 0.28f), c.background, lerp(c.background, c.tertiary, 0.22f))),
                )
                .selectable(selected, role = Role.RadioButton, onClick = onClick),
        ) {
            ThemePreview(style, c.primary, c.tertiary, c.onBackground, Modifier.fillMaxSize())
            if (selected) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding(8.dp).size(22.dp).background(app.primary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Check, null, Modifier.size(16.dp), tint = app.onPrimary) }
            }
        }
        Text(
            "${playerStyleEmoji(style)} ${playerStyleName(style)}",
            Modifier.padding(top = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) app.primary else app.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A tiny sketch of the player: cover, title, seek bar and buttons. */
@Composable
private fun ThemePreview(style: PlayerStyle, primary: Color, tertiary: Color, ink: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val side = w * 0.62f
        val left = (w - side) / 2
        val top = h * 0.12f
        val middle = Offset(w / 2, top + side / 2)
        val art = Brush.linearGradient(listOf(primary, tertiary), Offset(left, top), Offset(left + side, top + side))
        fun cover(radius: Float) = drawRoundRect(art, Offset(left, top), Size(side, side), CornerRadius(radius))
        when (style) {
            PlayerStyle.VINYL -> {
                drawCircle(Color(0xFF101012), side / 2, middle)
                drawCircle(art, side / 4, middle)
                drawCircle(Color(0xFF101012), side / 20, middle)
            }
            PlayerStyle.CASSETTE -> {
                drawRoundRect(art, Offset(left, top + side * 0.18f), Size(side, side * 0.64f), CornerRadius(side * 0.08f))
                for (x in listOf(0.3f, 0.7f)) drawCircle(Color(0xFF101012), side * 0.11f, Offset(left + side * x, middle.y))
            }
            PlayerStyle.CIRCLE -> drawCircle(art, side / 2, middle)
            PlayerStyle.IMMERSIVE -> Unit
            PlayerStyle.MINIMAL -> for (i in 0..2) drawRoundRect(
                ink, Offset(left, top + side * (0.2f + i * 0.24f)), Size(side * (1f - i * 0.22f), side * 0.13f), CornerRadius(4f),
            )
            PlayerStyle.SYNTHWAVE -> {
                drawArc(art, 180f, 180f, true, Offset(left, top), Size(side, side))
                drawRect(art, Offset(left, middle.y), Size(side, side / 2))
            }
            PlayerStyle.ROYAL -> {
                cover(0f)
                drawRect(primary, Offset(left - 6f, top - 6f), Size(side + 12f, side + 12f), style = Stroke2)
            }
            PlayerStyle.MATRIX -> for (x in 0..5) for (y in 0..5) drawRect(
                primary.copy(alpha = 0.25f + ((x * 7 + y * 3) % 6) / 8f),
                Offset(left + x * side / 6, top + y * side / 6), Size(side / 9, side / 9),
            )
            PlayerStyle.SAKURA, PlayerStyle.OCEAN -> drawCircle(art, side / 2, middle)
            PlayerStyle.GLASS, PlayerStyle.AURORA -> cover(side * 0.2f)
            PlayerStyle.SUNSET, PlayerStyle.LAVA -> cover(side * 0.12f)
            PlayerStyle.FOREST, PlayerStyle.CANDY -> cover(side * 0.34f)
            PlayerStyle.ICE -> {
                cover(0f)
                for (x in listOf(left, left + side)) for (y in listOf(top, top + side)) drawCircle(ink, side / 16, Offset(x, y))
            }
            PlayerStyle.GALAXY -> {
                drawCircle(art, side * 0.36f, middle)
                drawOval(primary, Offset(left, middle.y - side * 0.16f), Size(side, side * 0.32f), style = Stroke2)
            }
            // An eight-pointed star: two squares, one turned.
            PlayerStyle.PERSIA -> {
                drawRect(art, Offset(left + side * 0.12f, top + side * 0.12f), Size(side * 0.76f, side * 0.76f))
                rotate(45f, middle) { drawRect(art, Offset(left + side * 0.12f, top + side * 0.12f), Size(side * 0.76f, side * 0.76f)) }
            }
            PlayerStyle.CYBERPUNK -> {
                cover(0f)
                drawRect(tertiary, Offset(left - 6f, top + side * 0.7f), Size(side * 0.5f, side * 0.08f))
            }
            PlayerStyle.COFFEE -> drawCircle(art, side / 2, middle)
            PlayerStyle.MOONLIGHT -> drawCircle(art, side * 0.45f, middle)
            PlayerStyle.RAINBOW -> cover(side * 0.26f)
        }
        val textY = h * 0.66f
        drawRoundRect(ink, Offset(w * 0.24f, textY), Size(w * 0.52f, h * 0.028f), CornerRadius(8f))
        drawRoundRect(ink.copy(alpha = 0.5f), Offset(w * 0.34f, textY + h * 0.052f), Size(w * 0.32f, h * 0.02f), CornerRadius(8f))
        val barY = h * 0.79f
        drawRoundRect(ink.copy(alpha = 0.25f), Offset(w * 0.14f, barY), Size(w * 0.72f, h * 0.016f), CornerRadius(8f))
        drawRoundRect(primary, Offset(w * 0.14f, barY), Size(w * 0.42f, h * 0.016f), CornerRadius(8f))
        val buttonsY = h * 0.89f
        drawCircle(primary, w * 0.085f, Offset(w / 2, buttonsY))
        for (x in listOf(0.27f, 0.73f)) drawCircle(ink.copy(alpha = 0.6f), w * 0.04f, Offset(w * x, buttonsY))
    }
}

private val Stroke2 = androidx.compose.ui.graphics.drawscope.Stroke(3f)
