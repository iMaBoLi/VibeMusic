package com.imaboli.vibemusic.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.imaboli.vibemusic.data.VisualizerStyle
import com.imaboli.vibemusic.playback.AudioMeter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun AudioVisualizer(style: VisualizerStyle, playing: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    if (!granted) {
        TextButton({ launcher.launch(Manifest.permission.RECORD_AUDIO) }) {
            Text(tr("برای نمایش موج صدا اجازه بده", "Allow audio capture to show the visualizer"))
        }
        return
    }
    DisposableEffect(playing) {
        if (playing) AudioMeter.start()
        onDispose { AudioMeter.stop() }
    }
    val bars by AudioMeter.bars.collectAsState()
    val c = MaterialTheme.colorScheme
    val brush = Brush.horizontalGradient(listOf(c.primary, c.tertiary))

    Canvas(modifier) {
        val n = bars.size
        when (style) {
            VisualizerStyle.BARS -> {
                val step = size.width / n
                bars.forEachIndexed { i, v ->
                    val h = (v * size.height).coerceAtLeast(3.dp.toPx())
                    drawRoundRect(
                        brush,
                        topLeft = Offset(i * step + step * 0.2f, (size.height - h) / 2),
                        size = Size(step * 0.6f, h),
                        cornerRadius = CornerRadius(step),
                    )
                }
            }
            VisualizerStyle.WAVE -> {
                val step = size.width / (n - 1)
                val path = Path()
                bars.forEachIndexed { i, v ->
                    val y = size.height / 2 + (if (i % 2 == 0) -1 else 1) * v * size.height / 2
                    if (i == 0) path.moveTo(0f, y) else path.lineTo(i * step, y)
                }
                drawPath(path, brush, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
            }
            VisualizerStyle.RADIAL -> {
                val radius = min(size.width, size.height) / 4
                bars.forEachIndexed { i, v ->
                    val a = 2 * PI * i / n
                    val dir = Offset(cos(a).toFloat(), sin(a).toFloat())
                    drawLine(
                        brush,
                        start = center + dir * radius,
                        end = center + dir * (radius + 2.dp.toPx() + v * radius),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}
