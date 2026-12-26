@file:OptIn(ExperimentalLayoutApi::class)

package com.vibe.music.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.vibe.music.R

/** [alias] is the activity-alias in the manifest that carries the icon. */
private class AppIcon(val alias: String, val label: String, val background: Int, val foreground: Int)

private val appIcons = listOf(
    AppIcon("IconClassic", "Classic", R.drawable.ic_launcher_background, R.drawable.ic_launcher_foreground),
    AppIcon("IconMidnight", "Midnight", R.drawable.ic_bg_midnight, R.drawable.ic_launcher_foreground),
    AppIcon("IconSunset", "Sunset", R.drawable.ic_bg_sunset, R.drawable.ic_launcher_foreground),
    AppIcon("IconOcean", "Ocean", R.drawable.ic_bg_ocean, R.drawable.ic_launcher_foreground),
    AppIcon("IconGold", "Gold", R.drawable.ic_bg_gold, R.drawable.ic_fg_gold),
    AppIcon("IconVinyl", "Vinyl", R.drawable.ic_bg_vinyl, R.drawable.ic_fg_vinyl),
    AppIcon("IconWave", "Wave", R.drawable.ic_bg_wave, R.drawable.ic_fg_wave),
    AppIcon("IconNote", "Note", R.drawable.ic_bg_note, R.drawable.ic_fg_note),
)

private fun AppIcon.component(context: Context) = ComponentName(context.packageName, "com.vibe.music.$alias")

/** The system remembers which alias is enabled; none means the first icon. */
private fun currentIcon(context: Context): AppIcon = appIcons.firstOrNull {
    context.packageManager.getComponentEnabledSetting(it.component(context)) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
} ?: appIcons.first()

private fun setIcon(context: Context, icon: AppIcon) {
    fun state(target: AppIcon, enabled: Boolean) = context.packageManager.setComponentEnabledSetting(
        target.component(context),
        if (enabled) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
        PackageManager.DONT_KILL_APP,
    )
    // Enable the new one first, so the app is never without a launcher entry.
    state(icon, true)
    appIcons.filter { it !== icon }.forEach { state(it, false) }
}

/** The icon the launcher shows now, without its square crop: the caller clips it. */
@Composable
fun AppLogo(modifier: Modifier) {
    val context = LocalContext.current
    val icon = remember { currentIcon(context) }
    Box(modifier) { IconLayers(icon) }
}

@Composable
private fun IconLayers(icon: AppIcon) {
    // A launcher shows the middle two thirds of an adaptive icon.
    listOf(icon.background, icon.foreground).forEach {
        Image(painterResource(it), null, Modifier.fillMaxSize().graphicsLayer { scaleX = 1.5f; scaleY = 1.5f })
    }
}

@Composable
fun AppIconPicker() {
    val context = LocalContext.current
    var selected by remember { mutableStateOf(currentIcon(context)) }
    val shape = RoundedCornerShape(18.dp)
    Text("The home screen may take a few seconds to show the new icon.", style = MaterialTheme.typography.bodySmall)
    FlowRow(
        Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        appIcons.forEach { icon ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(68.dp)
                        .border(3.dp, if (icon === selected) MaterialTheme.colorScheme.primary else Color.Transparent, shape)
                        .padding(4.dp)
                        .clip(shape)
                        .clickable(onClickLabel = icon.label) {
                            setIcon(context, icon)
                            selected = icon
                        },
                ) {
                    IconLayers(icon)
                }
                Text(icon.label, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
