package com.vibe.music.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin

/** Where the theme's emojis sit around the name: horizontal and vertical bias, then size. */
private val Spots = listOf(
    Triple(-0.62f, -0.6f, 15), Triple(-0.5f, 0.7f, 11), Triple(-0.3f, -0.95f, 10),
    Triple(0.3f, 0.95f, 10), Triple(0.5f, -0.7f, 11), Triple(0.62f, 0.6f, 15),
)

/** The top of the home screen: a panel of the theme behind the buttons and the name, with its emojis floating. */
@Composable
fun HomeHeader(
    start: @Composable () -> Unit,
    end: @Composable () -> Unit,
    title: @Composable () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val vibe = LocalVibe.current
    val emojis = tabEmojis(vibe.theme)
    val time by rememberInfiniteTransition(label = "header").animateFloat(
        0f, (2 * PI).toFloat(), infiniteRepeatable(tween(6000, easing = LinearEasing)), label = "time",
    )
    Box(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp).heightIn(min = 72.dp)) {
        Box(
            Modifier.matchParentSize()
                .vibeSurface(vibe.radius.coerceAtMost(28))
                .background(
                    Brush.horizontalGradient(
                        listOf(c.primary.copy(alpha = 0.2f), Color.Transparent, c.tertiary.copy(alpha = 0.2f)),
                    ),
                )
                .background(Brush.radialGradient(listOf(c.primary.copy(alpha = 0.18f), Color.Transparent))),
        ) {
            Spots.forEachIndexed { i, (x, y, size) ->
                Text(
                    emojis[i % emojis.size],
                    Modifier.align(BiasAlignment(x, y * 0.85f)).graphicsLayer {
                        // Read while drawing, so floating does not recompose the header.
                        translationY = sin(time + i * 1.4f) * 3.dp.toPx()
                        rotationZ = sin(time + i * 2.1f) * 14f
                        alpha = 0.3f + 0.15f * sin(2 * time + i)
                    },
                    color = if (i < 3) c.primary else c.tertiary,
                    fontSize = size.sp,
                )
            }
        }
        Box(Modifier.align(Alignment.Center).padding(horizontal = 58.dp)) { title() }
        Box(Modifier.align(Alignment.CenterStart).padding(start = 8.dp)) { start() }
        Box(Modifier.align(Alignment.CenterEnd).padding(end = 8.dp)) { end() }
    }
}
