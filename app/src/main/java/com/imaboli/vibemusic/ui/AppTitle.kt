package com.imaboli.vibemusic.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imaboli.vibemusic.MainViewModel
import com.imaboli.vibemusic.data.TitleStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private const val NAME = "Vibe Music"

/** The app name, drawn in the chosen style with the colours and font of the theme. */
@Composable
fun AppTitle(style: TitleStyle, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val time by rememberInfiniteTransition(label = "title").animateFloat(
        0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart), label = "time",
    )
    val base = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
    fun moving() = Brush.linearGradient(
        listOf(c.primary, c.tertiary, c.primary),
        Offset(time * 400f, 0f), Offset(time * 400f + 400f, 60f), TileMode.Repeated,
    )
    @Composable
    fun name(textStyle: TextStyle, m: Modifier = Modifier) = Text(NAME, m, style = textStyle, maxLines = 1, softWrap = false)

    Box(modifier.padding(vertical = 4.dp)) {
        when (style) {
            TitleStyle.GRADIENT -> name(base.copy(brush = moving()))
            TitleStyle.NEON -> name(
                base.copy(color = c.primary, shadow = Shadow(c.primary, blurRadius = 16f + 20f * sin(time * PI).toFloat())),
            )
            TitleStyle.OUTLINE -> name(base.copy(brush = moving(), drawStyle = Stroke(3f)))
            TitleStyle.BADGE -> Text(
                NAME,
                Modifier.background(moving(), themeShape(LocalVibe.current.theme, 18)).padding(horizontal = 10.dp, vertical = 4.dp),
                color = c.onPrimary,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                maxLines = 1,
            )
            TitleStyle.RETRO -> {
                name(base.copy(color = c.tertiary), Modifier.offset(3.dp, 3.dp))
                name(base.copy(color = c.primary))
            }
            TitleStyle.TYPEWRITER -> Text(
                "> $NAME" + if (time < 0.5f) "_" else " ",
                style = base.copy(color = c.primary, fontFamily = FontFamily.Monospace, fontSize = 20.sp),
                maxLines = 1,
                softWrap = false,
            )
            TitleStyle.WAVE -> Row {
                NAME.forEachIndexed { i, ch ->
                    Text(
                        ch.toString(),
                        Modifier.graphicsLayer { translationY = sin(time * 2 * PI.toFloat() - i * 0.6f) * 4.dp.toPx() },
                        style = base.copy(color = if (i < 4) c.primary else c.tertiary),
                    )
                }
            }
            TitleStyle.SPACED -> Column {
                Text(
                    NAME.uppercase(),
                    style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 4.sp, fontWeight = FontWeight.Light),
                    maxLines = 1,
                    softWrap = false,
                )
                Box(Modifier.width((40 + 60 * sin(time * PI).toFloat()).dp).height(3.dp).background(moving()))
            }
            TitleStyle.CAPSULE -> {
                val shape = RoundedCornerShape(50)
                Box(
                    Modifier.background(c.primaryContainer.copy(alpha = 0.55f), shape)
                        .border(1.5.dp, moving(), shape).padding(horizontal = 16.dp, vertical = 6.dp),
                ) { name(base.copy(brush = moving(), fontSize = 21.sp, letterSpacing = 1.sp)) }
            }
            TitleStyle.AURORA -> name(
                base.copy(
                    brush = Brush.linearGradient(
                        listOf(Color(0xFF34D399), Color(0xFF60A5FA), Color(0xFFA78BFA), Color(0xFFF472B6), Color(0xFF34D399)),
                        Offset(time * 500f, 0f), Offset(time * 500f + 500f, 120f), TileMode.Repeated,
                    ),
                    fontWeight = FontWeight.Black,
                ),
            )
            TitleStyle.SHIMMER -> name(
                base.copy(
                    brush = Brush.linearGradient(
                        listOf(c.onBackground.copy(alpha = 0.55f), c.primary, c.onBackground.copy(alpha = 0.55f)),
                        Offset(time * 900f - 300f, 0f), Offset(time * 900f - 100f, 60f),
                    ),
                ),
            )
            TitleStyle.GLITCH -> {
                // Still most of the time, then a short jitter.
                val jolt = if (time > 0.82f) sin(time * 120f) * 3f else 1f
                val glitch = base.copy(fontFamily = FontFamily.Monospace, fontSize = 22.sp)
                name(glitch.copy(color = Color(0xFF00E5FF).copy(alpha = 0.8f)), Modifier.offset((-jolt).dp, 0.dp))
                name(glitch.copy(color = Color(0xFFFF2D75).copy(alpha = 0.8f)), Modifier.offset(jolt.dp, 1.dp))
                name(glitch.copy(color = c.onBackground))
            }
            TitleStyle.EXTRUDED -> {
                val solid = base.copy(fontWeight = FontWeight.Black, fontSize = 26.sp)
                for (depth in 4 downTo 1) {
                    name(solid.copy(color = lerp(c.primary, Color.Black, 0.25f + depth * 0.1f)), Modifier.offset(depth.dp, depth.dp))
                }
                name(solid.copy(color = lerp(c.primary, Color.White, 0.35f)))
            }
            TitleStyle.BOUNCE -> Row {
                NAME.forEachIndexed { i, ch ->
                    Text(
                        ch.toString(),
                        Modifier.graphicsLayer {
                            val hop = sin((time * NAME.length - i) * PI.toFloat() / 2f)
                            val active = (time * NAME.length - i) in 0f..2f
                            translationY = if (active) -hop * 7.dp.toPx() else 0f
                        },
                        style = base.copy(color = if (i % 2 == 0) c.primary else c.tertiary, fontWeight = FontWeight.Black),
                    )
                }
            }
            TitleStyle.EQUALIZER -> Row(verticalAlignment = Alignment.CenterVertically) {
                @Composable
                fun bars(shift: Float) = Row(
                    Modifier.height(24.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    repeat(4) { i ->
                        val level = abs(sin((time + i * 0.23f + shift) * 2 * PI.toFloat()))
                        Box(Modifier.width(3.dp).height((6 + 18 * level).dp).background(moving(), RoundedCornerShape(2.dp)))
                    }
                }
                bars(0f)
                name(base.copy(color = c.onBackground), Modifier.padding(horizontal = 8.dp))
                bars(0.5f)
            }
            TitleStyle.STACKED -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("VIBE", style = base.copy(brush = moving(), fontSize = 28.sp, lineHeight = 30.sp, fontWeight = FontWeight.Black), maxLines = 1)
                Text(
                    "M U S I C",
                    style = base.copy(color = c.onSurfaceVariant, fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1,
                )
            }
            TitleStyle.DUO -> Row {
                Text("Vibe", style = base.copy(color = c.onBackground, fontWeight = FontWeight.Black), maxLines = 1)
                Text(
                    "Music",
                    Modifier.padding(start = 6.dp).background(moving(), themeShape(LocalVibe.current.theme, 14)).padding(horizontal = 8.dp),
                    style = base.copy(color = c.onPrimary, fontWeight = FontWeight.Light),
                    maxLines = 1,
                )
            }
        }
    }
}

private fun titleStyleName(style: TitleStyle) = style.name.lowercase().replaceFirstChar { it.uppercase() }

/** Every title style, live, to pick from. */
@Composable
fun TitleStylesContent(model: MainViewModel) {
    val settings by model.store.settings.collectAsState()
    val c = MaterialTheme.colorScheme
    Text("✨ App name style", Modifier.padding(bottom = 8.dp), style = MaterialTheme.typography.titleLarge)
    Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
        TitleStyle.entries.forEach { style ->
            val selected = style == settings.titleStyle
            val shape = themeShape(LocalVibe.current.theme, 18)
            Row(
                Modifier.fillMaxWidth().padding(vertical = 5.dp).vibeSurface(18)
                    .border(if (selected) 2.dp else 1.dp, if (selected) c.primary else c.outlineVariant, shape)
                    .clickable { model.store.edit { it.copy(titleStyle = style) } }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) { AppTitle(style) }
                Text(titleStyleName(style), style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant)
                if (selected) Icon(Icons.Rounded.Check, null, Modifier.padding(start = 8.dp).size(20.dp), tint = c.primary)
            }
        }
    }
}
