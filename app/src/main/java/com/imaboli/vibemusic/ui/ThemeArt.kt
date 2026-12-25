package com.imaboli.vibemusic.ui

import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import androidx.compose.foundation.shape.CircleShape
import com.imaboli.vibemusic.data.PlayerStyle
import kotlin.math.PI
import kotlin.math.sin

/** Themes whose background moves in one direction and so needs a forward-only clock. */
val animatedBackgrounds = setOf(
    PlayerStyle.OCEAN, PlayerStyle.SAKURA, PlayerStyle.MATRIX, PlayerStyle.FOREST, PlayerStyle.ICE,
    PlayerStyle.LAVA, PlayerStyle.GALAXY, PlayerStyle.CANDY,
)

/**
 * Backgrounds of the newer themes. [drift] swings between 0 and 1; [time] runs from 0 to 1 and restarts,
 * so everything driven by it moves a whole number of cycles.
 */
fun DrawScope.newThemeBackground(style: PlayerStyle, c: ColorScheme, drift: Float, time: Float) {
    val w = size.width
    val h = size.height
    val turn = (2 * PI).toFloat()
    when (style) {
        // Northern lights: soft ribbons hanging from the top.
        PlayerStyle.AURORA -> listOf(c.primary, c.tertiary, c.primary).forEachIndexed { i, color ->
            val x = w * (0.15f + i * 0.35f) + (drift - 0.5f) * w * (if (i % 2 == 0) 0.3f else -0.3f)
            rotate(-18f + i * 14f + drift * 8f, Offset(x, h * 0.2f)) {
                drawOval(
                    Brush.verticalGradient(listOf(Color.Transparent, color.copy(alpha = 0.34f), Color.Transparent), 0f, h * 0.65f),
                    Offset(x - w * 0.14f, 0f), Size(w * 0.28f, h * 0.65f),
                )
            }
        }
        // A striped setting sun.
        PlayerStyle.SYNTHWAVE -> {
            val r = w * 0.46f
            val center = Offset(w / 2, h * 0.3f + drift * 8.dp.toPx())
            drawCircle(Brush.verticalGradient(listOf(c.primary, c.tertiary), center.y - r, center.y + r), r, center, alpha = 0.6f)
            for (i in 0..6) drawRect(c.background, Offset(0f, center.y + r * (i * 0.15f)), Size(w, (2 + i * 1.6f).dp.toPx()))
        }
        // Three layers of rolling water.
        PlayerStyle.OCEAN -> for (layer in 0..2) {
            val base = h * (0.62f + layer * 0.1f)
            val path = Path().apply {
                moveTo(0f, h)
                for (i in 0..48) {
                    val x = w * i / 48f
                    lineTo(x, base + sin(x / w * turn * 1.5f + time * turn * (layer + 1) + layer) * 14.dp.toPx())
                }
                lineTo(w, h)
                close()
            }
            drawPath(path, c.tertiary.copy(alpha = 0.16f + layer * 0.06f))
        }
        // Falling petals.
        PlayerStyle.SAKURA -> for (i in 0 until 26) {
            val fall = (time * (1 + i % 2) + i * 0.137f) % 1f
            val x = w * ((i * 0.381f) % 1f) + sin(fall * turn * 2 + i) * 18.dp.toPx()
            val at = Offset(x, fall * (h + 40.dp.toPx()) - 20.dp.toPx())
            val petal = Size((9 + i % 5).dp.toPx(), (6 + i % 3).dp.toPx())
            rotate(fall * 360f + i * 40f, at) {
                drawOval(c.primary.copy(alpha = 0.3f), at - Offset(petal.width / 2, petal.height / 2), petal)
            }
        }
        // Art deco fans in two corners.
        PlayerStyle.ROYAL -> for (i in 1..9) {
            val color = c.primary.copy(alpha = 0.06f + 0.1f * (if (i % 3 == 0) drift else 0.3f))
            drawCircle(color, i * w / 9, Offset(0f, 0f), style = Stroke(1.dp.toPx()))
            drawCircle(color, i * w / 9, Offset(w, h), style = Stroke(1.dp.toPx()))
        }
        // Digital rain.
        PlayerStyle.MATRIX -> {
            val columns = 18
            val cell = w / columns
            for (i in 0 until columns) {
                val head = ((time * (1 + i % 3) + i * 0.618f) % 1f) * h * 1.5f
                for (k in 0 until 14) {
                    val y = head - k * cell * 0.9f
                    if (y in 0f..h) drawRect(
                        c.primary.copy(alpha = 0.3f * (1f - k / 14f)),
                        Offset(i * cell + cell * 0.35f, y), Size(cell * 0.3f, cell * 0.6f),
                    )
                }
            }
        }
        // A low sun over layered hills.
        PlayerStyle.SUNSET -> {
            val sun = Offset(w / 2, h * (0.66f + drift * 0.03f))
            drawCircle(Brush.radialGradient(listOf(c.primary.copy(alpha = 0.6f), Color.Transparent), sun, w * 0.8f), w * 0.8f, sun)
            drawCircle(c.primary.copy(alpha = 0.55f), w * 0.2f, sun)
            for (layer in 0..2) {
                val base = h * (0.72f + layer * 0.08f)
                val path = Path().apply {
                    moveTo(0f, h)
                    for (i in 0..24) {
                        val x = w * i / 24f
                        lineTo(x, base + sin(x / w * turn * (1.2f + layer * 0.4f) + layer * 2f) * 24.dp.toPx())
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(path, c.tertiary.copy(alpha = 0.14f + layer * 0.08f))
            }
        }
        // Pines and fireflies.
        PlayerStyle.FOREST -> {
            for (i in 0 until 11) {
                val x = w * i / 10f
                val height = (90 + (i * 47) % 80).dp.toPx()
                val pine = Path().apply {
                    moveTo(x, h - height)
                    lineTo(x + height * 0.28f, h)
                    lineTo(x - height * 0.28f, h)
                    close()
                }
                drawPath(pine, c.tertiary.copy(alpha = if (i % 2 == 0) 0.22f else 0.14f))
            }
            for (i in 0 until 22) {
                val at = Offset(
                    w * ((i * 0.381f) % 1f) + sin(time * turn + i) * 16.dp.toPx(),
                    h * ((i * 0.617f) % 1f) + sin(time * turn * 2 + i * 2f) * 12.dp.toPx(),
                )
                val glow = 0.5f + 0.5f * sin(time * turn * 3 + i)
                drawCircle(c.primary.copy(alpha = 0.18f * glow), 9.dp.toPx(), at)
                drawCircle(c.primary.copy(alpha = 0.7f * glow), 2.5.dp.toPx(), at)
            }
        }
        // Falling snowflakes.
        PlayerStyle.ICE -> for (i in 0 until 30) {
            val fall = (time * (1 + i % 2) + i * 0.137f) % 1f
            val at = Offset(w * ((i * 0.381f) % 1f) + sin(fall * turn + i) * 14.dp.toPx(), fall * (h + 30.dp.toPx()) - 15.dp.toPx())
            val arm = (3 + i % 5).dp.toPx()
            for (k in 0 until 3) {
                val a = turn * k / 6 + fall * 3f
                val d = Offset(cos(a), sin(a)) * arm
                drawLine(c.primary.copy(alpha = 0.35f), at - d, at + d, 1.5.dp.toPx())
            }
        }
        // A glowing pool with rising embers.
        PlayerStyle.LAVA -> {
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, c.primary.copy(alpha = 0.45f)), h * 0.55f, h))
            for (i in 0 until 34) {
                val rise = (time * (1 + i % 3) + i * 0.291f) % 1f
                val at = Offset(w * ((i * 0.381f) % 1f) + sin(rise * turn * 2 + i) * 12.dp.toPx(), h * (1f - rise))
                drawCircle((if (i % 3 == 0) c.tertiary else c.primary).copy(alpha = 0.7f * (1f - rise)), (2 + i % 4).dp.toPx(), at)
            }
        }
        // Nebula, twinkling stars and a ringed planet.
        PlayerStyle.GALAXY -> {
            for ((color, x, y) in listOf(Triple(c.primary, 0.2f, 0.25f), Triple(c.tertiary, 0.85f, 0.65f))) {
                val at = Offset(w * x, h * y)
                drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.3f), Color.Transparent), at, w * 0.7f), w * 0.7f, at)
            }
            for (i in 0 until 70) {
                val glow = 0.5f + 0.5f * sin(time * turn * (2 + i % 3) + i)
                drawCircle(
                    c.onBackground.copy(alpha = 0.15f + 0.55f * glow), (0.6f + i % 3 * 0.5f).dp.toPx(),
                    Offset(w * ((i * 0.381f) % 1f), h * ((i * 0.617f) % 1f)),
                )
            }
            val planet = Offset(w * 0.82f, h * 0.14f)
            val r = w * 0.09f
            drawCircle(c.primary.copy(alpha = 0.55f), r, planet)
            rotate(-18f, planet) {
                drawOval(c.tertiary.copy(alpha = 0.6f), planet - Offset(r * 1.8f, r * 0.45f), Size(r * 3.6f, r * 0.9f), style = Stroke(2.dp.toPx()))
            }
        }
        // Drifting sweets.
        PlayerStyle.CANDY -> for (i in 0 until 18) {
            val rise = (time + i * 0.173f) % 1f
            val at = Offset(w * ((i * 0.381f) % 1f) + sin(rise * turn + i) * 20.dp.toPx(), h * (1.1f - rise * 1.2f))
            val r = (8 + i % 5 * 4).dp.toPx()
            val color = listOf(c.primary, c.tertiary, Color(0xFFFFC93C))[i % 3]
            drawCircle(color.copy(alpha = 0.22f), r, at)
            drawCircle(color.copy(alpha = 0.35f), r * 0.55f, at, style = Stroke(2.dp.toPx()))
        }
        else -> Unit
    }
}

/** Covers of the newer themes. The caller passes the size. */
@Composable
fun ThemeCover(style: PlayerStyle, uri: Uri?, playing: Boolean, modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    val scale by animateFloatAsState(if (playing) 1f else 0.88f, spring(dampingRatio = 0.5f), label = "cover")
    val float by rememberInfiniteTransition(label = "float").animateFloat(
        -1f, 1f, infiniteRepeatable(tween(2600), RepeatMode.Reverse), label = "bob",
    )
    val gradient = Brush.linearGradient(listOf(c.primary, c.tertiary))
    Box(
        modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            if (playing && (style == PlayerStyle.OCEAN || style == PlayerStyle.SAKURA)) translationY = float * 7.dp.toPx()
        }.padding(10.dp),
        contentAlignment = Alignment.Center,
    ) {
        val full = Modifier.fillMaxSize()
        when (style) {
            PlayerStyle.AURORA -> {
                val shape = RoundedCornerShape(44.dp)
                Box(full.shadow(24.dp, shape, spotColor = c.primary).border(3.dp, gradient, shape).padding(9.dp)) {
                    Artwork(uri, full.clip(RoundedCornerShape(36.dp)), size = 900)
                }
            }
            // An arch, like a window on the sunset.
            PlayerStyle.SYNTHWAVE -> {
                val shape = RoundedCornerShape(topStartPercent = 50, topEndPercent = 50, bottomStartPercent = 6, bottomEndPercent = 6)
                Box(full.border(3.dp, gradient, shape).padding(8.dp)) { Artwork(uri, full.clip(shape), size = 900) }
            }
            PlayerStyle.OCEAN -> {
                val shape = RoundedCornerShape(50, 50, 16, 50)
                Box(full.shadow(20.dp, shape, spotColor = c.primary).border(4.dp, c.primary.copy(alpha = 0.7f), shape).padding(10.dp)) {
                    Artwork(uri, full.clip(shape), size = 900)
                }
            }
            PlayerStyle.SAKURA -> {
                val shape = RoundedCornerShape(50, 14, 50, 14)
                Box(full.shadow(14.dp, shape, spotColor = c.primary).border(8.dp, Color.White, shape).padding(8.dp)) {
                    Artwork(uri, full.clip(shape), size = 900)
                }
            }
            // A double gold picture frame.
            PlayerStyle.ROYAL -> {
                val shape = CutCornerShape(22.dp)
                Box(full.border(2.dp, c.primary, shape).padding(7.dp).border(1.dp, c.primary.copy(alpha = 0.55f), shape).padding(7.dp)) {
                    Artwork(uri, full.clip(shape), size = 900)
                }
            }
            // A terminal viewfinder with corner brackets and scan lines.
            PlayerStyle.MATRIX -> Box(full) {
                Artwork(uri, full.padding(12.dp), size = 900)
                Canvas(full) {
                    val inset = 12.dp.toPx()
                    clipRect(inset, inset, size.width - inset, size.height - inset) {
                        var y = inset
                        while (y < size.height) {
                            drawRect(Color.Black.copy(alpha = 0.3f), Offset(0f, y), Size(size.width, 2.dp.toPx()))
                            y += 5.dp.toPx()
                        }
                        drawRect(c.primary.copy(alpha = 0.12f))
                    }
                    val arm = 34.dp.toPx()
                    val stroke = 3.dp.toPx()
                    for (x in listOf(0f, size.width)) for (y in listOf(0f, size.height)) {
                        drawLine(c.primary, Offset(x, y), Offset(if (x == 0f) arm else x - arm, y), stroke)
                        drawLine(c.primary, Offset(x, y), Offset(x, if (y == 0f) arm else y - arm), stroke)
                    }
                }
            }
            PlayerStyle.SUNSET -> {
                val shape = RoundedCornerShape(topStartPercent = 45, topEndPercent = 45, bottomStartPercent = 10, bottomEndPercent = 10)
                Box(full.shadow(20.dp, shape, spotColor = c.tertiary).border(4.dp, gradient, shape).padding(8.dp)) {
                    Artwork(uri, full.clip(shape), size = 900)
                }
            }
            PlayerStyle.FOREST -> {
                val shape = RoundedCornerShape(14, 46, 14, 46)
                Box(full.border(3.dp, c.primary, shape).padding(8.dp).border(1.dp, c.tertiary, shape).padding(6.dp)) {
                    Artwork(uri, full.clip(shape), size = 900)
                }
            }
            PlayerStyle.ICE -> {
                val shape = CutCornerShape(18)
                Box(full.shadow(16.dp, shape, spotColor = c.primary).border(10.dp, Color.White.copy(alpha = 0.85f), shape).padding(10.dp)) {
                    Artwork(uri, full.clip(shape), size = 900)
                }
            }
            PlayerStyle.LAVA -> {
                val shape = RoundedCornerShape(42, 42, 22, 22)
                Box(full.shadow(28.dp, shape, ambientColor = c.primary, spotColor = c.primary).border(3.dp, gradient, shape).padding(6.dp)) {
                    Artwork(uri, full.clip(shape), size = 900)
                }
            }
            // A planet with a ring.
            PlayerStyle.GALAXY -> Box(full, contentAlignment = Alignment.Center) {
                Artwork(uri, Modifier.fillMaxSize(0.78f).shadow(24.dp, CircleShape, spotColor = c.primary).clip(CircleShape), size = 900)
                Canvas(full) {
                    rotate(-16f + float * 4f) {
                        val ring = Size(size.width, size.height * 0.34f)
                        drawArc(gradient, -12f, 204f, false, Offset(0f, (size.height - ring.height) / 2), ring, style = Stroke(4.dp.toPx()))
                    }
                }
            }
            PlayerStyle.CANDY -> {
                val shape = RoundedCornerShape(34)
                Box(full.shadow(18.dp, shape, spotColor = c.primary).border(9.dp, gradient, shape).padding(9.dp).border(4.dp, Color.White, shape)) {
                    Artwork(uri, full.clip(shape), size = 900)
                }
            }
            else -> Artwork(uri, full, size = 900)
        }
    }
}
