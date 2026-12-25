package com.imaboli.vibemusic.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/** Slide towards the new page: from the right going deeper, from the left going back. */
fun <S> AnimatedContentTransitionScope<S>.pageTransition(forward: Boolean): ContentTransform {
    val sign = if (forward) 1 else -1
    return (slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { sign * it / 3 } + fadeIn(tween(250)) + scaleIn(initialScale = 0.95f)) togetherWith
        (slideOutHorizontally(tween(200)) { -sign * it / 4 } + fadeOut(tween(150)) + scaleOut(targetScale = 0.95f))
}

/** Fades, rises and grows into place when first shown. */
@Composable
fun Modifier.appear(delayMillis: Int = 0): Modifier {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(320, delayMillis)) }
    return graphicsLayer {
        val t = progress.value
        alpha = t
        translationY = (1f - t) * 28.dp.toPx()
        scaleX = 0.94f + 0.06f * t
        scaleY = scaleX
    }
}
