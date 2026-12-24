package com.imaboli.vibemusic.ui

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
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.imaboli.vibemusic.R
import com.imaboli.vibemusic.data.AppStyle
import com.imaboli.vibemusic.data.Lang
import com.imaboli.vibemusic.data.Palette
import com.imaboli.vibemusic.data.Settings
import com.imaboli.vibemusic.data.ThemeMode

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

data class Vibe(val style: AppStyle, val radius: Int, val dark: Boolean, val compact: Boolean)

val LocalVibe = staticCompositionLocalOf { Vibe(AppStyle.GLASS, 22, true, false) }

private val Vazirmatn = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
)

private fun typography(family: FontFamily): Typography {
    val t = Typography()
    return Typography(
        displayLarge = t.displayLarge.copy(fontFamily = family),
        displayMedium = t.displayMedium.copy(fontFamily = family),
        displaySmall = t.displaySmall.copy(fontFamily = family),
        headlineLarge = t.headlineLarge.copy(fontFamily = family),
        headlineMedium = t.headlineMedium.copy(fontFamily = family, fontWeight = FontWeight.Bold),
        headlineSmall = t.headlineSmall.copy(fontFamily = family, fontWeight = FontWeight.Bold),
        titleLarge = t.titleLarge.copy(fontFamily = family, fontWeight = FontWeight.Bold),
        titleMedium = t.titleMedium.copy(fontFamily = family),
        titleSmall = t.titleSmall.copy(fontFamily = family),
        bodyLarge = t.bodyLarge.copy(fontFamily = family),
        bodyMedium = t.bodyMedium.copy(fontFamily = family),
        bodySmall = t.bodySmall.copy(fontFamily = family),
        labelLarge = t.labelLarge.copy(fontFamily = family),
        labelMedium = t.labelMedium.copy(fontFamily = family),
        labelSmall = t.labelSmall.copy(fontFamily = family),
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

@Composable
fun VibeTheme(s: Settings, artworkColor: Color?, content: @Composable () -> Unit) {
    val dark = isDark(s)
    val context = LocalContext.current
    val colors = if (s.palette == Palette.DYNAMIC && Build.VERSION.SDK_INT >= 31) {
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
    val density = LocalDensity.current
    val radius = s.cornerRadius
    val shape = RoundedCornerShape(radius.dp)
    val small = RoundedCornerShape((radius / 2).dp)
    CompositionLocalProvider(
        LocalLang provides s.lang,
        LocalLayoutDirection provides if (s.lang == Lang.FA) LayoutDirection.Rtl else LayoutDirection.Ltr,
        LocalDensity provides Density(density.density, density.fontScale * s.fontScale),
        LocalVibe provides Vibe(s.appStyle, radius, dark, s.compactList),
    ) {
        MaterialTheme(
            colorScheme = colors,
            typography = typography(if (s.lang == Lang.FA) Vazirmatn else FontFamily.Default),
            shapes = Shapes(small, small, shape, shape, shape),
            content = content,
        )
    }
}

/** The card look of the chosen app style. */
@Composable
fun Modifier.vibeSurface(radius: Int = LocalVibe.current.radius): Modifier {
    val vibe = LocalVibe.current
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(radius.dp)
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

/** Full-screen background that matches the app style. */
@Composable
fun VibeBackground(content: @Composable BoxScope.() -> Unit) {
    val vibe = LocalVibe.current
    val c = MaterialTheme.colorScheme
    val brush = when (vibe.style) {
        AppStyle.GLASS -> Brush.linearGradient(
            listOf(
                c.primary.copy(alpha = 0.32f).compositeOver(c.background),
                c.background,
                c.tertiary.copy(alpha = 0.24f).compositeOver(c.background),
            ),
        )
        AppStyle.SOFT -> Brush.verticalGradient(
            listOf(c.primary.copy(alpha = 0.14f).compositeOver(c.background), c.background),
        )
        else -> Brush.verticalGradient(listOf(c.background, c.background))
    }
    CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides c.onBackground) {
        Box(Modifier.fillMaxSize().background(c.background).background(brush), content = content)
    }
}
