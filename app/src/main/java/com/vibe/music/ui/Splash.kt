package com.vibe.music.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vibe.music.data.PlayerStyle
import com.vibe.music.data.TitleStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** How the theme's emojis move around the logo. */
private enum class Drift { RISE, FALL, ORBIT, BURST }

private fun drift(style: PlayerStyle): Drift = when (style) {
    PlayerStyle.OCEAN, PlayerStyle.LAVA, PlayerStyle.COFFEE, PlayerStyle.AURORA, PlayerStyle.IMMERSIVE -> Drift.RISE
    PlayerStyle.SAKURA, PlayerStyle.ICE, PlayerStyle.FOREST, PlayerStyle.MATRIX, PlayerStyle.CASSETTE -> Drift.FALL
    PlayerStyle.VINYL, PlayerStyle.GALAXY, PlayerStyle.MOONLIGHT, PlayerStyle.PERSIA, PlayerStyle.CIRCLE -> Drift.ORBIT
    else -> Drift.BURST
}

/**
 * The opening of the app: the chosen logo arrives in the manner of the theme over its background,
 * then the whole screen lifts away. A tap skips it.
 */
@Composable
fun Splash(style: PlayerStyle, title: TitleStyle, onDone: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val done by rememberUpdatedState(onDone)
    val enter = remember { Animatable(0f) }
    val leave = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enter.animateTo(1f, tween(1500, easing = LinearEasing))
        leave.animateTo(0f, tween(700))
        leave.animateTo(1f, tween(380))
        done()
    }
    // One turn every two seconds, for everything that keeps moving.
    val clock = rememberInfiniteTransition(label = "splash").animateFloat(
        0f, 1f, infiniteRepeatable(tween(2000, easing = LinearEasing)), label = "clock",
    )
    val emojis = tabEmojis(style)
    val paint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { textAlign = android.graphics.Paint.Align.CENTER }
    }
    Box(
        Modifier.fillMaxSize()
            .graphicsLayer {
                alpha = 1f - leave.value
                scaleX = 1f + leave.value * 0.25f
                scaleY = scaleX
            }
            .pointerInput(Unit) { detectTapGestures { done() } },
        contentAlignment = Alignment.Center,
    ) {
        PlayerBackground(style, null)
        // The scenery of the theme around the logo.
        Canvas(Modifier.fillMaxSize()) {
            val t = enter.value
            val f = clock.value
            scenery(style, t, f, c.primary, c.tertiary, c.onBackground)
            paint.color = c.primary.toArgb()
            drawIntoCanvas { canvas ->
                for (i in 0 until 18) {
                    val seed = (i * 0.618f) % 1f
                    val at = when (drift(style)) {
                        Drift.RISE -> Offset(
                            size.width * seed + sin(f * 2 * PI.toFloat() + i) * 14.dp.toPx(),
                            size.height * (1.05f - ((t * 0.7f + seed * 3f) % 1.1f)),
                        )
                        Drift.FALL -> Offset(
                            size.width * seed + sin(f * 2 * PI.toFloat() + i) * 22.dp.toPx(),
                            size.height * (((t * 0.7f + seed * 3f) % 1.1f) - 0.05f),
                        )
                        Drift.ORBIT -> {
                            val a = 2 * PI.toFloat() * i / 18 + f * PI.toFloat() + t * 3f
                            val r = (110f + (i % 3) * 34f).dp.toPx() * (2f - easeOut(t))
                            center + Offset(cos(a) * r, sin(a) * r)
                        }
                        Drift.BURST -> {
                            val a = 2 * PI.toFloat() * i / 18
                            val r = (40f + easeOut(t) * (100f + (i % 3) * 45f)).dp.toPx()
                            center + Offset(cos(a) * r, sin(a) * r + sin(f * 2 * PI.toFloat() + i) * 6.dp.toPx())
                        }
                    }
                    paint.textSize = (14 + i % 4 * 4).sp.toPx()
                    paint.alpha = (220 * (t * 3f).coerceAtMost(1f)).toInt()
                    canvas.nativeCanvas.drawText(emojis[i % emojis.size], at.x, at.y, paint)
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(28.dp)) {
            val round = style == PlayerStyle.VINYL || style == PlayerStyle.MOONLIGHT || style == PlayerStyle.GALAXY
            AppLogo(
                Modifier.size(148.dp)
                    .graphicsLayer { enterAs(style, enter.value, clock.value) }
                    .clip(themeShape(style, if (round) 74 else 36)),
            )
            Box(
                Modifier.graphicsLayer {
                    val t = ((enter.value - 0.45f) / 0.45f).coerceIn(0f, 1f)
                    alpha = t
                    translationY = (1f - easeOut(t)) * 40.dp.toPx()
                    scaleX = 1.3f
                    scaleY = 1.3f
                },
            ) { AppTitle(title) }
        }
    }
}

private fun easeOut(t: Float): Float = 1f - (1f - t) * (1f - t) * (1f - t)

/** Runs past the end and settles back. */
private fun overshoot(t: Float): Float {
    val u = t - 1f
    return 1f + u * u * (2.7f * u + 1.7f)
}

/** The entrance of the logo, one for each theme. [t] runs once from 0 to 1, [f] keeps looping. */
private fun androidx.compose.ui.graphics.GraphicsLayerScope.enterAs(style: PlayerStyle, t: Float, f: Float) {
    val e = easeOut(t)
    val o = overshoot(t)
    val wave = sin(f * 2 * PI.toFloat())
    fun scale(x: Float, y: Float = x) {
        scaleX = x
        scaleY = y
    }
    alpha = (t * 4f).coerceAtMost(1f)
    cameraDistance = 14f * density
    when (style) {
        // Comes into focus from far too close.
        PlayerStyle.GLASS -> scale(2.2f - 1.2f * e)
        // Rolls in like a record and keeps turning.
        PlayerStyle.VINYL -> {
            translationX = -320.dp.toPx() * (1f - e)
            rotationZ = -720f * (1f - e) + f * 360f * t
        }
        // Drops into the deck and clicks in place.
        PlayerStyle.CASSETTE -> {
            translationY = -360.dp.toPx() * (1f - o)
            if (t > 0.75f) scale(1f, 1f - 0.12f * sin((t - 0.75f) * 4f * PI.toFloat()))
        }
        PlayerStyle.IMMERSIVE -> {
            scale(0.3f + 0.7f * e)
            alpha = t
        }
        PlayerStyle.CIRCLE -> {
            rotationZ = 180f * (1f - o)
            scale(o)
        }
        // Unfolds from a thin line.
        PlayerStyle.MINIMAL -> scale((t * 2f).coerceAtMost(1f), 0.02f + 0.98f * ((t - 0.5f) * 2f).coerceIn(0f, 1f))
        PlayerStyle.AURORA -> {
            translationY = 140.dp.toPx() * (1f - e) + wave * 6.dp.toPx()
            rotationZ = sin(t * 3f * PI.toFloat()) * 10f * (1f - t)
        }
        // Rises like the sun over the grid.
        PlayerStyle.SYNTHWAVE -> {
            translationY = 260.dp.toPx() * (1f - e)
            scale(0.6f + 0.4f * e)
        }
        PlayerStyle.OCEAN -> {
            translationY = 300.dp.toPx() * (1f - e) + wave * 10.dp.toPx()
            rotationZ = wave * 6f
        }
        // Drifts down, swaying like a petal.
        PlayerStyle.SAKURA -> {
            translationY = -300.dp.toPx() * (1f - e)
            translationX = sin(t * 4f * PI.toFloat()) * 60.dp.toPx() * (1f - t)
            rotationZ = sin(t * 4f * PI.toFloat()) * 25f * (1f - t)
        }
        PlayerStyle.ROYAL -> {
            rotationY = 540f * (1f - e)
            scale(0.4f + 0.6f * o)
        }
        // Glitches into being.
        PlayerStyle.MATRIX -> {
            alpha = if (t > 0.7f || (t * 24).toInt() % 3 != 0) t else 0f
            translationX = sin(t * 90f) * 14.dp.toPx() * (1f - t)
        }
        PlayerStyle.SUNSET -> {
            translationY = 220.dp.toPx() * (1f - o)
            rotationZ = -40f * (1f - e)
        }
        // Grows up from the ground.
        PlayerStyle.FOREST -> {
            scale(o, o * o)
            translationY = 74.dp.toPx() * (1f - (o * o).coerceAtMost(1f))
            rotationZ = wave * 3f
        }
        PlayerStyle.ICE -> {
            rotationZ = 240f * (1f - e)
            rotationX = 80f * (1f - e)
            scale(1.8f - 0.8f * e)
        }
        // Erupts from below and shakes.
        PlayerStyle.LAVA -> {
            translationY = 400.dp.toPx() * (1f - o)
            translationX = sin(t * 60f) * 8.dp.toPx() * (1f - t)
            scale(1f + 0.05f * wave)
        }
        // Spirals out of the distance.
        PlayerStyle.GALAXY -> {
            val a = 5f * PI.toFloat() * (1f - e)
            translationX = cos(a) * 180.dp.toPx() * (1f - e)
            translationY = sin(a) * 180.dp.toPx() * (1f - e)
            rotationZ = 720f * (1f - e)
            scale(e)
        }
        PlayerStyle.CANDY -> {
            val jelly = sin(t * 6f * PI.toFloat()) * 0.3f * (1f - t)
            scale(o + jelly, o - jelly)
        }
        PlayerStyle.PERSIA -> {
            rotationZ = -360f * (1f - e)
            scale(o)
        }
        PlayerStyle.CYBERPUNK -> {
            val jump = if (t < 0.8f && (t * 18).toInt() % 3 == 0) 1f else 0f
            translationX = 320.dp.toPx() * (1f - e) + jump * 30.dp.toPx()
            scale(1f + jump * 0.2f, 1f - jump * 0.15f)
        }
        // Set down like a cup on the table.
        PlayerStyle.COFFEE -> {
            translationY = -90.dp.toPx() * (1f - e)
            rotationX = 70f * (1f - o)
            scale(1.4f - 0.4f * e)
        }
        // Climbs an arc across the sky.
        PlayerStyle.MOONLIGHT -> {
            translationX = -240.dp.toPx() * (1f - e)
            translationY = 240.dp.toPx() * (1f - e) * (1f - e)
            rotationZ = -60f * (1f - e)
        }
        PlayerStyle.RAINBOW -> {
            rotationY = 360f * (1f - e)
            rotationZ = 360f * (1f - e)
            scale(o)
        }
    }
}

/** Shapes behind the logo that belong to the theme. */
private fun DrawScope.scenery(style: PlayerStyle, t: Float, f: Float, primary: Color, tertiary: Color, ink: Color) {
    val e = easeOut(t)
    // The logo sits above the middle, with the name under it.
    val mid = center - Offset(0f, 34.dp.toPx())
    val base = 90.dp.toPx()
    fun rings(count: Int, color: Color) {
        for (i in 0 until count) {
            val p = (f + i.toFloat() / count) % 1f
            drawCircle(color.copy(alpha = (1f - p) * e * 0.7f), base * (0.8f + p * 1.6f), mid, style = Stroke(2.dp.toPx()))
        }
    }
    fun rays(count: Int, color: Color) = rotate(f * 360f / count * 2f, mid) {
        for (i in 0 until count) rotate(360f / count * i, mid) {
            drawLine(color.copy(alpha = 0.55f), mid + Offset(0f, -base * 1.1f), mid + Offset(0f, -base * (1.1f + 0.9f * e)), 5.dp.toPx(), StrokeCap.Round)
        }
    }
    fun waves(color: Color, level: Float, shift: Float) {
        val top = size.height * (1f - level * e)
        val path = Path().apply {
            moveTo(0f, size.height)
            var x = 0f
            while (x <= size.width + 12f) {
                lineTo(x, top + sin(x / 60.dp.toPx() + f * 2 * PI.toFloat() + shift) * 16.dp.toPx())
                x += 12f
            }
            lineTo(size.width, size.height)
            close()
        }
        drawPath(path, color.copy(alpha = 0.3f))
    }
    when (style) {
        PlayerStyle.GLASS, PlayerStyle.IMMERSIVE -> rings(3, primary)
        PlayerStyle.VINYL -> for (i in 0 until 6) drawCircle(ink.copy(alpha = 0.18f * e), base * (1f + i * 0.16f) * e, mid, style = Stroke(1.5.dp.toPx()))
        // Level meters on both sides of the deck.
        PlayerStyle.CASSETTE, PlayerStyle.MINIMAL -> for (i in 0 until 20) {
            val h = (8f + 40f * abs(sin(f * 2 * PI.toFloat() + i * 0.7f))).dp.toPx() * e
            val step = size.width / 20
            drawRect(primary.copy(alpha = 0.5f), Offset(i * step + step * 0.2f, size.height * 0.82f - h), Size(step * 0.6f, h))
        }
        PlayerStyle.CIRCLE -> {
            rings(4, primary)
            rotate(f * 360f, mid) {
                drawArc(tertiary, 0f, 100f * e, false, mid - Offset(base * 1.25f, base * 1.25f), Size(base * 2.5f, base * 2.5f), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
                drawArc(primary, 180f, 100f * e, false, mid - Offset(base * 1.25f, base * 1.25f), Size(base * 2.5f, base * 2.5f), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
            }
        }
        PlayerStyle.AURORA -> for (i in 0 until 3) waves(if (i % 2 == 0) primary else tertiary, 0.45f - i * 0.1f, i * 2f)
        PlayerStyle.SYNTHWAVE, PlayerStyle.SUNSET -> {
            rays(14, tertiary)
            drawCircle(primary.copy(alpha = 0.3f * e), base * 1.15f, mid)
        }
        PlayerStyle.OCEAN -> {
            waves(primary, 0.3f, 0f)
            waves(tertiary, 0.2f, 2.5f)
        }
        PlayerStyle.SAKURA, PlayerStyle.FOREST -> for (i in 0 until 10) rotate(36f * i + f * 36f, mid) {
            drawOval(
                (if (i % 2 == 0) primary else tertiary).copy(alpha = 0.45f),
                mid + Offset(-12.dp.toPx(), -base * (0.9f + 0.6f * e)), Size(24.dp.toPx(), 40.dp.toPx() * e),
            )
        }
        PlayerStyle.ROYAL -> {
            rays(24, primary)
            rings(2, tertiary)
        }
        PlayerStyle.MATRIX -> for (i in 0 until 16) {
            val x = size.width * (i + 0.5f) / 16
            val head = ((f + i * 0.37f) % 1f) * size.height
            for (k in 0 until 10) drawRect(
                primary.copy(alpha = (1f - k / 10f) * 0.6f * e), Offset(x, head - k * 18.dp.toPx()), Size(4.dp.toPx(), 12.dp.toPx()),
            )
        }
        PlayerStyle.ICE -> rotate(f * 60f, mid) {
            for (i in 0 until 6) rotate(60f * i, mid) {
                val tip = mid + Offset(0f, -base * (1f + 0.9f * e))
                drawLine(primary.copy(alpha = 0.6f), mid, tip, 4.dp.toPx(), StrokeCap.Round)
                for (side in listOf(-1f, 1f)) drawLine(
                    primary.copy(alpha = 0.6f), tip + Offset(0f, 26.dp.toPx()), tip + Offset(side * 18.dp.toPx(), 8.dp.toPx()), 4.dp.toPx(), StrokeCap.Round,
                )
            }
        }
        PlayerStyle.LAVA -> {
            waves(primary, 0.28f, 0f)
            waves(tertiary, 0.16f, 3f)
            rings(2, tertiary)
        }
        PlayerStyle.GALAXY, PlayerStyle.MOONLIGHT -> {
            for (i in 0 until 60) drawCircle(
                ink.copy(alpha = e * (0.2f + 0.8f * abs(sin(f * PI.toFloat() + i)))), (1f + i % 3).dp.toPx(),
                Offset(size.width * ((i * 0.618f) % 1f), size.height * ((i * 0.377f) % 1f)),
            )
            rotate(-20f, mid) {
                drawOval(primary.copy(alpha = 0.6f * e), mid - Offset(base * 1.6f, base * 0.45f), Size(base * 3.2f, base * 0.9f), style = Stroke(2.dp.toPx()))
            }
        }
        // Eight-pointed stars turning against each other.
        PlayerStyle.PERSIA -> for (k in 1..3) for (turn in listOf(0f, 45f)) rotate(turn + f * 90f * (if (k % 2 == 0) -1 else 1), mid) {
            val half = base * (0.75f + k * 0.22f) * e
            drawRect(tertiary.copy(alpha = 0.55f / k), mid - Offset(half, half), Size(half * 2, half * 2), style = Stroke(2.dp.toPx()))
        }
        PlayerStyle.CANDY, PlayerStyle.RAINBOW -> {
            val colors = listOf(Color(0xFFFF4D6D), Color(0xFFFFB020), Color(0xFFFFE347), Color(0xFF38D67A), Color(0xFF35C8FF), Color(0xFFA66BFF))
            colors.forEachIndexed { i, color ->
                val r = base * (1.15f + i * 0.14f)
                drawArc(color, -90f + f * 360f, 360f * e, false, mid - Offset(r, r), Size(r * 2, r * 2), alpha = 0.6f, style = Stroke(7.dp.toPx(), cap = StrokeCap.Round))
            }
        }
        PlayerStyle.CYBERPUNK -> for (i in 0 until 14) {
            val y = size.height * ((i * 0.618f + f) % 1f)
            val x = size.width * ((i * 0.377f + f * 2f) % 1f)
            drawRect((if (i % 2 == 0) primary else tertiary).copy(alpha = 0.55f), Offset(x, y), Size((30 + i * 9).dp.toPx(), (2 + i % 3).dp.toPx()))
        }
        // Steam curling up from the cup.
        PlayerStyle.COFFEE -> for (i in -1..1) {
            val path = Path().apply {
                val x = mid.x + i * 40.dp.toPx()
                moveTo(x, mid.y - base * 0.9f)
                for (k in 1..20) lineTo(x + sin(k * 0.5f - f * 2 * PI.toFloat() + i) * 12.dp.toPx(), mid.y - base * 0.9f - k * 8.dp.toPx() * e)
            }
            drawPath(path, tertiary.copy(alpha = 0.55f), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}
