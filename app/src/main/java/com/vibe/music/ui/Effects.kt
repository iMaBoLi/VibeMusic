package com.vibe.music.ui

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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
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

/** A very faint equalizer filling the whole card of the playing track, behind its text. */
@Composable
fun Modifier.playingWave(playing: Boolean, radius: Int): Modifier {
    val c = MaterialTheme.colorScheme
    val theme = LocalVibe.current.theme
    val phase = if (playing) {
        rememberInfiniteTransition(label = "wave").animateFloat(
            0f, (2 * PI).toFloat(), infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart), label = "phase",
        )
    } else null
    return drawBehind {
        // Read while drawing, so the animation does not recompose the row.
        val at = phase?.value ?: 0.6f
        val card = Path().apply { addOutline(themeShape(theme, radius).createOutline(size, layoutDirection, this@drawBehind)) }
        val count = (size.width / 9.dp.toPx()).toInt().coerceAtLeast(1)
        val step = size.width / count
        val brush = Brush.verticalGradient(listOf(c.tertiary.copy(alpha = 0.08f), c.primary.copy(alpha = 0.2f)))
        clipPath(card) {
            for (i in 0 until count) {
                // Whole multiples of the phase keep the loop seamless.
                val level = 0.5f + 0.3f * sin(at + i * 0.55f) + 0.2f * sin(2 * at - i * 1.7f)
                val h = size.height * (0.12f + 0.73f * level)
                drawRoundRect(brush, Offset(i * step + step * 0.2f, size.height - h), Size(step * 0.6f, h), CornerRadius(step))
            }
        }
    }
}

/** Little equalizer shown while the player is playing. */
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
