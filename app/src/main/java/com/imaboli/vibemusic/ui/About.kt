package com.imaboli.vibemusic.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.imaboli.vibemusic.R

private const val GITHUB = "https://github.com/iMaBoLi"
private const val TELEGRAM = "https://t.me/TheaBoLi"
private const val SOURCE = "https://github.com/iMaBoLi/VibeMusic"

private val Features = listOf(
    "🎨" to "Eighteen themes for the app, player and widgets",
    "🎧" to "Equalizer, bass boost, speed and pitch",
    "🧩" to "Home screen widgets in five sizes",
    "🔍" to "Search, playlists, favorites and tag editing",
    "🔒" to "Fully offline: no ads and no internet access",
)

/** The app and the person who makes it, as described on their GitHub profile. */
@Composable
fun About() {
    val context = LocalContext.current
    val c = MaterialTheme.colorScheme
    val version = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()

    Block {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Vibe Music", style = MaterialTheme.typography.headlineSmall, color = c.primary)
            Text("Version $version", style = MaterialTheme.typography.labelLarge, color = c.onSurfaceVariant)
            Text(
                "An offline music player for Android, built with Kotlin, Jetpack Compose and Media3.",
                Modifier.padding(top = 8.dp),
                textAlign = TextAlign.Center,
            )
        }
    }
    Block {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painterResource(R.drawable.developer),
                "Aboli",
                Modifier.size(96.dp).clip(CircleShape).border(3.dp, Brush.linearGradient(listOf(c.primary, c.tertiary)), CircleShape),
            )
            Text("Aboli", Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleLarge)
            Text("@iMaBoLi · Developer", style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
            Text("🐍 Python Programmer!", Modifier.padding(top = 6.dp))
        }
        LinkRow("💻", "GitHub", "github.com/iMaBoLi") { open(context, GITHUB) }
        LinkRow("✈️", "Telegram", "t.me/TheaBoLi") { open(context, TELEGRAM) }
        LinkRow("📦", "Source code", "github.com/iMaBoLi/VibeMusic") { open(context, SOURCE) }
    }
    Block {
        Text("Features", style = MaterialTheme.typography.titleMedium)
        Features.forEach { (emoji, text) ->
            Row(Modifier.padding(top = 10.dp)) {
                Text(emoji)
                Text(text, Modifier.padding(start = 12.dp))
            }
        }
    }
    Block {
        Text("Credits", style = MaterialTheme.typography.titleMedium)
        Text("App icon headphone from Fluent Emoji by Microsoft (MIT).", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun Block(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().appear().vibeSurface().padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        content()
    }
}

@Composable
private fun LinkRow(emoji: String, title: String, address: String, onClick: () -> Unit) {
    Row(
        Modifier.padding(top = 8.dp).fillMaxWidth().vibeSurface(16).clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(emoji)
        Column(Modifier.padding(start = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Hands the link to the browser or Telegram; the app itself has no internet access. */
private fun open(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        .onFailure { Toast.makeText(context, url, Toast.LENGTH_LONG).show() }
}
