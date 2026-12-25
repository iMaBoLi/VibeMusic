package com.imaboli.vibemusic.ui

import androidx.compose.ui.graphics.drawOutline
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** A moving colour sheen and glowing border around the track that is playing. */
@Composable
fun Modifier.nowPlaying(playing: Boolean, radius: Int): Modifier {
    val c = MaterialTheme.colorScheme
    val theme = LocalVibe.current.theme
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
        val outline = themeShape(theme, radius).createOutline(size, layoutDirection, this)
        drawOutline(outline, brush, alpha = 0.22f)
        drawContent()
        drawOutline(outline, brush, style = Stroke(2.dp.toPx()))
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
