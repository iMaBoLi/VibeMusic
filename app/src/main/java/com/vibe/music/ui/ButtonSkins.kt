package com.vibe.music.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vibe.music.MainViewModel
import com.vibe.music.data.ButtonSkin

val LocalButtonSkin = staticCompositionLocalOf { ButtonSkin.THEME }

private val Hexagon = GenericShape { size, _ ->
    moveTo(size.width / 2, 0f)
    lineTo(size.width, size.height * 0.25f)
    lineTo(size.width, size.height * 0.75f)
    lineTo(size.width / 2, size.height)
    lineTo(0f, size.height * 0.75f)
    lineTo(0f, size.height * 0.25f)
    close()
}

private val KeyShape = RoundedCornerShape(26)

internal class SkinLook(
    val shape: Shape,
    val fill: Brush,
    val border: Modifier,
    val tint: Color,
    val iconScale: Float = 0.5f,
)

/** How one button looks in [skin]; [on] is null for buttons without a switched state. */
@Composable
internal fun skinLook(skin: ButtonSkin, on: Boolean?, primary: Boolean): SkinLook {
    val c = MaterialTheme.colorScheme
    val active = on == true
    val accent = Brush.linearGradient(listOf(c.primary, c.tertiary))
    val card = c.surfaceContainerHigh.compositeOver(c.background)
    val ink = if (active) c.primary else c.onBackground
    fun edge(shape: Shape, width: Float, brush: Brush) = Modifier.border(width.dp, brush, shape)
    return when (skin) {
        ButtonSkin.THEME, ButtonSkin.NEON -> SkinLook(
            CircleShape,
            SolidColor(if (primary) c.primary else if (active) c.primary.copy(alpha = 0.3f).compositeOver(c.background) else c.background.copy(alpha = 0.85f)),
            edge(CircleShape, if (active || primary) 3f else 2f, accent),
            if (primary) c.onPrimary else if (active) c.primary else c.onBackground,
        )
        ButtonSkin.ORBS -> {
            val off = on == false && !primary
            SkinLook(
                CircleShape,
                if (off) Brush.linearGradient(listOf(c.primary.copy(alpha = 0.22f), c.tertiary.copy(alpha = 0.22f))) else accent,
                edge(CircleShape, 1.5f, SolidColor(Color.White.copy(alpha = 0.4f))),
                if (off) c.onBackground else c.onPrimary,
                0.54f,
            )
        }
        ButtonSkin.CRYSTAL -> {
            val shape = RoundedCornerShape(34)
            SkinLook(
                shape,
                if (primary) Brush.verticalGradient(listOf(c.primary, c.primary.copy(alpha = 0.65f)))
                else Brush.verticalGradient(
                    listOf(c.onBackground.copy(alpha = if (active) 0.34f else 0.2f), c.primary.copy(alpha = if (active) 0.3f else 0.06f)),
                ),
                edge(shape, 1.5f, Brush.verticalGradient(listOf(c.onBackground.copy(alpha = 0.6f), c.onBackground.copy(alpha = 0.08f)))),
                if (primary) c.onPrimary else ink,
            )
        }
        ButtonSkin.ARCADE -> {
            val face = if (primary) c.primary else if (active) c.tertiary.copy(alpha = 0.4f).compositeOver(card) else card
            SkinLook(
                KeyShape,
                Brush.verticalGradient(listOf(lerp(face, Color.White, 0.18f), face)),
                edge(KeyShape, 1f, SolidColor(Color.White.copy(alpha = 0.3f))),
                if (primary) c.onPrimary else ink,
                0.56f,
            )
        }
        ButtonSkin.HONEYCOMB -> SkinLook(
            Hexagon,
            if (primary) accent else SolidColor(c.primary.copy(alpha = if (active) 0.45f else 0.15f).compositeOver(c.background)),
            edge(Hexagon, 2f, accent),
            if (primary) c.onPrimary else c.onBackground,
            0.46f,
        )
        ButtonSkin.CAPSULE -> SkinLook(
            CircleShape,
            if (primary) accent else SolidColor(c.primary.copy(alpha = if (active) 0.45f else 0.18f).compositeOver(c.background)),
            Modifier,
            if (primary) c.onPrimary else c.onBackground,
        )
        ButtonSkin.BOLD -> SkinLook(
            CircleShape,
            SolidColor(if (primary) c.onBackground else Color.Transparent),
            Modifier,
            if (primary) c.background else if (active) c.primary else c.onBackground.copy(alpha = if (on == false) 0.55f else 1f),
            if (primary) 0.6f else 0.72f,
        )
    }
}

/** What a style draws around and under its buttons. */
@Composable
internal fun Modifier.skinDecor(skin: ButtonSkin, primary: Boolean): Modifier {
    val c = MaterialTheme.colorScheme
    return when (skin) {
        // A halo of light.
        ButtonSkin.NEON, ButtonSkin.ORBS -> drawBehind {
            val r = size.minDimension * 0.8f
            val color = if (primary) c.primary else c.tertiary
            drawCircle(
                Brush.radialGradient(listOf(color.copy(alpha = if (primary) 0.8f else 0.4f), Color.Transparent), center, r),
                r,
            )
        }
        // The side of the key, which the cap sinks into.
        ButtonSkin.ARCADE -> drawBehind {
            val side = lerp(if (primary) c.primary else c.surfaceVariant.compositeOver(c.background), Color.Black, 0.45f)
            drawRoundRect(side, Offset(0f, 6.dp.toPx()), size, CornerRadius(size.minDimension * 0.26f))
        }
        else -> this
    }
}

/** The panel behind the transport buttons. */
@Composable
internal fun Modifier.skinDeck(skin: ButtonSkin): Modifier {
    val c = MaterialTheme.colorScheme
    if (skin != ButtonSkin.ARCADE && skin != ButtonSkin.CRYSTAL) return this
    val shape = RoundedCornerShape(28.dp)
    return background(c.surfaceContainer.compositeOver(c.background).copy(alpha = 0.7f), shape)
        .border(1.dp, Brush.linearGradient(listOf(c.primary.copy(alpha = 0.7f), c.tertiary.copy(alpha = 0.2f))), shape)
        .padding(horizontal = 8.dp, vertical = 14.dp)
}

/** The strip under the row of extra buttons. */
@Composable
internal fun Modifier.skinBar(skin: ButtonSkin): Modifier {
    val c = MaterialTheme.colorScheme
    return when (skin) {
        ButtonSkin.CRYSTAL -> background(c.onBackground.copy(alpha = 0.08f), CircleShape)
        ButtonSkin.ARCADE -> background(c.surfaceContainer.compositeOver(c.background), RoundedCornerShape(18.dp))
            .padding(bottom = 6.dp)
        ButtonSkin.CAPSULE -> background(c.primary.copy(alpha = 0.14f), CircleShape)
        ButtonSkin.BOLD -> drawBehind {
            drawLine(c.onBackground.copy(alpha = 0.25f), Offset.Zero, Offset(size.width, 0f), 1.dp.toPx())
        }
        else -> this
    }
}

/** Every button style with a live preview; picking one restyles the whole player. */
@Composable
fun ButtonStylesContent(model: MainViewModel) {
    val settings by model.store.settings.collectAsState()
    val c = MaterialTheme.colorScheme
    val style = settings.playerStyle
    val icons = playerIcons(style)
    Text("🎛️ Player style", Modifier.padding(bottom = 8.dp), style = MaterialTheme.typography.titleLarge)
    Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
        ButtonSkin.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { skin ->
                    val selected = skin == settings.buttonSkin
                    val pick = { model.store.edit { it.copy(buttonSkin = skin, playerLayout = skin.layout) } }
                    val shape = themeShape(style, 22)
                    Column(
                        Modifier.weight(1f).padding(vertical = 5.dp).vibeSurface(22)
                            .border(if (selected) 3.dp else 1.dp, if (selected) c.primary else c.outlineVariant, shape)
                            .clickable(onClick = pick)
                            .padding(vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CompositionLocalProvider(LocalButtonSkin provides skin) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                ThemedButton(style, icons.previous, "Previous", pick, 34.dp)
                                ThemedButton(style, icons.play, "Play", pick, 46.dp, primary = true)
                                ThemedButton(style, icons.next, "Next", pick, 34.dp)
                            }
                        }
                        Text(
                            skin.label,
                            Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) c.primary else c.onSurface,
                        )
                    }
                }
            }
        }
    }
}
