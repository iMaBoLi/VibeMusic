@file:OptIn(ExperimentalLayoutApi::class)

package com.imaboli.vibemusic.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imaboli.vibemusic.MainViewModel
import com.imaboli.vibemusic.data.Settings

private val MusicEmojis = "🎵 🎶 🎧 🎤 🎼 🎹 🎸 🎷 🎺 🎻 🥁 🪕 🪗 📻 📼 💿 📀 🔊 🕺 💃 🔥 ⚡ ✨ 🌙 ❤️ 💜 🌸 👑 🚀 🦋".split(" ")

fun titleEmoji(s: Settings): String = s.titleEmoji.ifBlank { tabEmojis(s.playerStyle).first() }

/** The changeable emoji beside the app name. */
@Composable
fun TitleEmojiButton(settings: Settings, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val shape = buttonShape(LocalVibe.current.theme)
    Box(
        Modifier.size(42.dp).clip(shape).background(c.primaryContainer.copy(alpha = 0.6f))
            .border(1.dp, c.primary.copy(alpha = 0.6f), shape)
            .clickable(onClickLabel = "Change emoji", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            titleEmoji(settings),
            transitionSpec = {
                scaleIn(spring(Spring.DampingRatioHighBouncy)) + fadeIn() togetherWith scaleOut() + fadeOut()
            },
            label = "emoji",
        ) { Text(it, fontSize = 22.sp) }
    }
}

@Composable
fun TitleEmojiContent(model: MainViewModel) {
    val settings by model.store.settings.collectAsState()
    val c = MaterialTheme.colorScheme
    Text("🎵 App emoji", Modifier.padding(bottom = 8.dp), style = MaterialTheme.typography.titleLarge)
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Blank means "whatever the theme uses".
        (listOf("") + MusicEmojis).forEach { emoji ->
            val selected = emoji == settings.titleEmoji
            val shape = buttonShape(LocalVibe.current.theme)
            Box(
                Modifier.size(52.dp).clip(shape).background(if (selected) c.primaryContainer else c.surfaceContainerHigh)
                    .border(if (selected) 2.dp else 1.dp, if (selected) c.primary else c.outlineVariant, shape)
                    .clickable { model.store.edit { it.copy(titleEmoji = emoji) } },
                contentAlignment = Alignment.Center,
            ) {
                if (emoji.isEmpty()) Text("Auto", style = MaterialTheme.typography.labelMedium)
                else Text(emoji, fontSize = 24.sp)
            }
        }
    }
}
