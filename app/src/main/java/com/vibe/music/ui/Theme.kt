package com.vibe.music.ui

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import com.vibe.music.data.PlayerStyle
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.vibe.music.data.AppStyle
import com.vibe.music.data.Palette
import com.vibe.music.data.Settings
import com.vibe.music.data.ThemeMode

/** The two accent colours of each palette. DYNAMIC and ARTWORK override them at run time. */
fun Palette.colors(): Pair<Color, Color> = when (this) {
    Palette.AURORA -> Color(0xFF7C5CFF) to Color(0xFF22D3C5)
    Palette.OCEAN -> Color(0xFF1E88E5) to Color(0xFF26C6DA)
    Palette.SUNSET -> Color(0xFFFF6D3F) to Color(0xFFE9418A)
    Palette.FOREST -> Color(0xFF2E9E5B) to Color(0xFF9CCC4A)
    Palette.ROSE -> Color(0xFFE91E63) to Color(0xFFFF8A80)
    Palette.GOLD -> Color(0xFFD9A400) to Color(0xFFFF8F00)
    Palette.GRAPE -> Color(0xFF8E24AA) to Color(0xFF5C6BC0)
    Palette.MONO -> Color(0xFF78848F) to Color(0xFFB0BEC5)
    Palette.DYNAMIC -> Color(0xFF6750A4) to Color(0xFF7D5260)
    Palette.ARTWORK -> Color(0xFF5E7CE2) to Color(0xFFB56FD8)
}

data class Vibe(
    val style: AppStyle,
    val radius: Int,
    val dark: Boolean,
    val compact: Boolean,
    val theme: PlayerStyle = PlayerStyle.GLASS,
)

/** The palette colours and light or dark mode, before a theme is laid over them. */
val LocalBaseScheme = staticCompositionLocalOf { darkColorScheme() }
val LocalBaseDark = staticCompositionLocalOf { true }

fun themeFont(style: PlayerStyle): FontFamily = when (style) {
    PlayerStyle.VINYL, PlayerStyle.SAKURA, PlayerStyle.ROYAL, PlayerStyle.FOREST,
    PlayerStyle.PERSIA, PlayerStyle.COFFEE, PlayerStyle.MOONLIGHT,
    -> FontFamily.Serif
    PlayerStyle.CASSETTE, PlayerStyle.CIRCLE, PlayerStyle.MATRIX, PlayerStyle.CYBERPUNK -> FontFamily.Monospace
    else -> FontFamily.Default
}

/** The corner language of each theme, used by cards, rows and the floating player. */
fun themeShape(style: PlayerStyle, radius: Int): Shape = when (style) {
    PlayerStyle.OCEAN -> RoundedCornerShape(radius.dp, radius.dp, (radius / 4).dp, radius.dp)
    PlayerStyle.SAKURA -> RoundedCornerShape(radius.dp, (radius / 4).dp, radius.dp, (radius / 4).dp)
    PlayerStyle.ROYAL, PlayerStyle.CIRCLE -> CutCornerShape((radius / 2).dp)
    PlayerStyle.CASSETTE -> RoundedCornerShape(minOf(radius, 8).dp)
    PlayerStyle.MATRIX -> RoundedCornerShape(minOf(radius, 3).dp)
    PlayerStyle.MINIMAL -> RoundedCornerShape(0.dp)
    PlayerStyle.FOREST -> RoundedCornerShape((radius / 3).dp, radius.dp, (radius / 3).dp, radius.dp)
    PlayerStyle.ICE -> CutCornerShape((radius / 3).dp)
    PlayerStyle.LAVA -> RoundedCornerShape(radius.dp, radius.dp, (radius / 3).dp, (radius / 3).dp)
    PlayerStyle.CANDY -> RoundedCornerShape((radius * 3 / 2).dp)
    PlayerStyle.PERSIA -> RoundedCornerShape(radius.dp, radius.dp, (radius / 5).dp, (radius / 5).dp)
    PlayerStyle.CYBERPUNK -> CutCornerShape(topStart = (radius / 2).dp, bottomEnd = (radius / 2).dp)
    else -> RoundedCornerShape(radius.dp)
}

private fun Typography.withFont(font: FontFamily): Typography {
    fun TextStyle.f() = copy(fontFamily = font)
    return Typography(
        displayLarge.f(), displayMedium.f(), displaySmall.f(), headlineLarge.f(), headlineMedium.f(),
        headlineSmall.f(), titleLarge.f(), titleMedium.f(), titleSmall.f(), bodyLarge.f(), bodyMedium.f(),
        bodySmall.f(), labelLarge.f(), labelMedium.f(), labelSmall.f(),
    )
}

val LocalVibe = staticCompositionLocalOf { Vibe(AppStyle.GLASS, 22, true, false) }

private val VibeTypography = Typography().let {
    it.copy(
        headlineMedium = it.headlineMedium.copy(fontWeight = FontWeight.Bold),
        headlineSmall = it.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = it.titleLarge.copy(fontWeight = FontWeight.Bold),
    )
}

private fun Color.onColor() = if (luminance() > 0.4f) Color(0xFF111114) else Color.White

private fun scheme(primary: Color, secondary: Color, dark: Boolean, amoled: Boolean): ColorScheme {
    val accent = if (dark) lerp(primary, Color.White, 0.25f) else lerp(primary, Color.Black, 0.12f)
    val second = if (dark) lerp(secondary, Color.White, 0.2f) else lerp(secondary, Color.Black, 0.15f)
    val base = when {
        dark && amoled -> Color.Black
        dark -> lerp(Color(0xFF0E0F14), primary, 0.05f)
        else -> lerp(Color(0xFFFBFBFE), primary, 0.04f)
    }
    val ink = if (dark) Color(0xFFECECF2) else Color(0xFF17181D)
    fun tone(f: Float) = lerp(base, lerp(ink, primary, 0.35f), f)
    val container = accent.copy(alpha = if (dark) 0.28f else 0.18f).compositeOver(base)
    val start = if (dark) darkColorScheme() else lightColorScheme()
    return start.copy(
        primary = accent,
        onPrimary = accent.onColor(),
        primaryContainer = container,
        onPrimaryContainer = ink,
        secondary = second,
        onSecondary = second.onColor(),
        secondaryContainer = container,
        onSecondaryContainer = ink,
        tertiary = second,
        background = base,
        onBackground = ink,
        surface = base,
        onSurface = ink,
        surfaceVariant = tone(0.1f),
        onSurfaceVariant = ink.copy(alpha = 0.68f).compositeOver(base),
        surfaceContainerLowest = base,
        surfaceContainerLow = tone(0.04f),
        surfaceContainer = tone(0.06f),
        surfaceContainerHigh = tone(0.08f),
        surfaceContainerHighest = tone(0.11f),
        outline = tone(0.35f),
        outlineVariant = tone(0.16f),
    )
}

@Composable
fun isDark(s: Settings): Boolean = when (s.themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/** Colours of the chosen palette; themes other than Glass replace most of them. */
fun baseScheme(s: Settings, context: Context, dark: Boolean, artworkColor: Color?): ColorScheme =
    if (s.palette == Palette.DYNAMIC && Build.VERSION.SDK_INT >= 31) {
        val dynamic = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        if (dark && s.amoled) dynamic.copy(background = Color.Black, surface = Color.Black) else dynamic
    } else {
        var (a, b) = s.palette.colors()
        if (s.palette == Palette.ARTWORK && artworkColor != null) {
            a = artworkColor
            b = lerp(artworkColor, Color.White, 0.3f)
        }
        scheme(a, b, dark, s.amoled)
    }

@Composable
fun VibeTheme(s: Settings, artworkColor: Color?, content: @Composable () -> Unit) {
    val baseDark = isDark(s)
    val base = baseScheme(s, LocalContext.current, baseDark, artworkColor)
    val colors = playerScheme(s.playerStyle, base, baseDark)
    val dark = if (s.playerStyle == PlayerStyle.GLASS) baseDark else colors.background.luminance() < 0.5f
    val density = LocalDensity.current
    val radius = s.cornerRadius
    val shape = RoundedCornerShape(radius.dp)
    val small = RoundedCornerShape((radius / 2).dp)
    CompositionLocalProvider(
        // The interface is English only, so it stays left-to-right on right-to-left devices.
        LocalLayoutDirection provides LayoutDirection.Ltr,
        LocalDensity provides Density(density.density, density.fontScale * s.fontScale),
        LocalBaseScheme provides base,
        LocalBaseDark provides baseDark,
        LocalVibe provides Vibe(s.appStyle, radius, dark, s.compactList, s.playerStyle),
    ) {
        MaterialTheme(
            colorScheme = colors,
            typography = VibeTypography.withFont(themeFont(s.playerStyle)),
            shapes = Shapes(small, small, shape, shape, shape),
            content = content,
        )
    }
}

/** The card look of the chosen theme; Glass follows the app style. */
@Composable
fun Modifier.vibeSurface(radius: Int = LocalVibe.current.radius): Modifier {
    val vibe = LocalVibe.current
    val c = MaterialTheme.colorScheme
    val shape = themeShape(vibe.theme, radius)
    if (vibe.theme != PlayerStyle.GLASS) {
        if (vibe.theme == PlayerStyle.MINIMAL) return clip(shape)
        val edge = when (vibe.theme) {
            PlayerStyle.CASSETTE -> Brush.linearGradient(listOf(c.onBackground, c.onBackground))
            PlayerStyle.ROYAL, PlayerStyle.MATRIX ->
                Brush.linearGradient(listOf(c.primary.copy(alpha = 0.55f), c.primary.copy(alpha = 0.3f)))
            else -> Brush.linearGradient(listOf(c.primary.copy(alpha = 0.6f), c.tertiary.copy(alpha = 0.35f)))
        }
        return clip(shape).background(c.surfaceVariant.copy(alpha = 0.82f)).border(1.dp, edge, shape)
    }
    return when (vibe.style) {
        AppStyle.GLASS -> clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (vibe.dark) 0.11f else 0.85f),
                        Color.White.copy(alpha = if (vibe.dark) 0.04f else 0.45f),
                    ),
                ),
            )
            .border(1.dp, Color.White.copy(alpha = if (vibe.dark) 0.14f else 0.9f), shape)
        AppStyle.SOLID -> clip(shape).background(c.surfaceContainerHighest)
        AppStyle.NEON -> clip(shape).background(c.surfaceContainerLow)
            .border(1.5.dp, Brush.linearGradient(listOf(c.primary, c.tertiary)), shape)
        AppStyle.SOFT -> shadow(5.dp, shape).background(c.surfaceContainer)
        AppStyle.MINIMAL -> clip(shape)
    }
}

/** Full-screen background of the theme. [decorate] is false while the player covers it. */
@Composable
fun VibeBackground(artUri: Uri?, decorate: Boolean, content: @Composable BoxScope.() -> Unit) {
    val vibe = LocalVibe.current
    val c = MaterialTheme.colorScheme
    val themed = vibe.theme != PlayerStyle.GLASS
    val brush = when {
        !themed && vibe.style == AppStyle.GLASS -> Brush.linearGradient(
            listOf(
                c.primary.copy(alpha = 0.32f).compositeOver(c.background),
                c.background,
                c.tertiary.copy(alpha = 0.24f).compositeOver(c.background),
            ),
        )
        !themed && vibe.style == AppStyle.SOFT -> Brush.verticalGradient(
            listOf(c.primary.copy(alpha = 0.14f).compositeOver(c.background), c.background),
        )
        else -> Brush.verticalGradient(listOf(c.background, c.background))
    }
    CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides c.onBackground) {
        Box(Modifier.fillMaxSize().background(c.background).background(brush)) {
            // Faded, so lists stay readable over the artwork of the theme.
            if (themed && decorate) Box(Modifier.fillMaxSize().alpha(0.6f)) { PlayerBackground(vibe.theme, artUri) }
            content()
        }
    }
}
