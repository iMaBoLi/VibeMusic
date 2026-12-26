package com.vibe.music.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.vibe.music.data.PlayerStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The drawings that make each theme recognisable on the home screen. */
internal object WidgetArt {
    private val rainbowColors = listOf(0xFFFF4D6D, 0xFFFF9F1C, 0xFFFFE14D, 0xFF3DDC84, 0xFF35C8FF, 0xFF9B6BFF).map { it.toInt() }

    private fun paint(color: Int, alpha: Int = 255, stroke: Float = 0f) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        this.alpha = alpha
        if (stroke > 0f) {
            style = Paint.Style.STROKE
            strokeWidth = stroke
        }
    }

    private fun wave(w: Float, h: Float, base: Float, height: Float, phase: Float, cycles: Float) = Path().apply {
        moveTo(0f, h)
        for (i in 0..32) {
            val x = w * i / 32f
            lineTo(x, base + sin(i / 32f * cycles * 2 * PI.toFloat() + phase) * height)
        }
        lineTo(w, h)
        close()
    }

    private fun dots(c: Canvas, w: Float, h: Float, count: Int, color: Int, alpha: Int, size: Float) {
        for (i in 0 until count) {
            c.drawCircle(w * ((i * 0.381f) % 1f), h * ((i * 0.617f) % 1f), size * (1 + i % 3) / 2f, paint(color, alpha))
        }
    }

    fun decorate(c: Canvas, style: PlayerStyle, w: Float, h: Float, primary: Int, tertiary: Int, bg: Int) {
        val unit = minOf(w, h)
        when (style) {
            PlayerStyle.GLASS -> {
                c.drawCircle(w * 0.15f, h * 0.1f, unit * 0.55f, paint(primary, 50))
                c.drawCircle(w * 0.9f, h * 0.95f, unit * 0.65f, paint(tertiary, 50))
            }
            PlayerStyle.VINYL -> for (i in 1..9) c.drawCircle(w, h / 2, unit * i * 0.11f, paint(primary, 35, 2f))
            PlayerStyle.CASSETTE -> listOf(0xFFD9481C.toInt(), 0xFFE9A23B.toInt(), 0xFF1F7A78.toInt()).forEachIndexed { i, color ->
                c.drawRect(0f, h * 0.72f + i * unit * 0.075f, w, h * 0.72f + i * unit * 0.075f + unit * 0.055f, paint(color, 170))
            }
            PlayerStyle.IMMERSIVE -> c.drawRect(0f, h * 0.5f, w, h, Paint().apply {
                shader = LinearGradient(0f, h * 0.5f, 0f, h, 0, 0xCC000000.toInt(), Shader.TileMode.CLAMP)
            })
            PlayerStyle.CIRCLE -> {
                for (i in -6..6) c.drawLine(w / 2 + i * w / 24, h * 0.62f, w / 2 + i * w / 5, h, paint(tertiary, 90, 2f))
                for (i in 0..5) {
                    val y = h * 0.62f + h * 0.38f * (i / 5f) * (i / 5f)
                    c.drawLine(0f, y, w, y, paint(primary, 90, 2f))
                }
            }
            PlayerStyle.MINIMAL -> c.drawRect(0f, h - unit * 0.05f, w * 0.4f, h, paint(primary))
            PlayerStyle.AURORA -> for (i in 0..2) {
                val x = w * (0.18f + i * 0.32f)
                c.save()
                c.rotate(-20f + i * 16f, x, h * 0.3f)
                c.drawOval(RectF(x - w * 0.08f, -h * 0.2f, x + w * 0.08f, h * 0.9f), paint(if (i % 2 == 0) primary else tertiary, 60))
                c.restore()
            }
            PlayerStyle.SYNTHWAVE -> {
                val r = unit * 0.42f
                c.drawCircle(w * 0.82f, h * 0.45f, r, paint(tertiary, 110))
                for (i in 0..5) c.drawRect(0f, h * 0.45f + r * i * 0.18f, w, h * 0.45f + r * i * 0.18f + 3f + i * 2f, paint(bg))
            }
            PlayerStyle.OCEAN -> for (i in 0..2) {
                c.drawPath(wave(w, h, h * (0.66f + i * 0.11f), unit * 0.05f, i * 1.7f, 2f), paint(tertiary, 45 + i * 20))
            }
            PlayerStyle.SAKURA -> for (i in 0 until 14) {
                val x = w * ((i * 0.381f) % 1f)
                val y = h * ((i * 0.617f) % 1f)
                c.save()
                c.rotate(i * 47f, x, y)
                c.drawOval(RectF(x - unit * 0.05f, y - unit * 0.028f, x + unit * 0.05f, y + unit * 0.028f), paint(primary, 75))
                c.restore()
            }
            PlayerStyle.ROYAL -> for (i in 1..7) {
                c.drawCircle(0f, 0f, unit * i * 0.14f, paint(primary, 50, 2f))
                c.drawCircle(w, h, unit * i * 0.14f, paint(primary, 50, 2f))
            }
            PlayerStyle.MATRIX -> {
                val cell = w / 24
                for (i in 0 until 24) for (k in 0 until 6) {
                    val y = h * ((i * 0.618f) % 1f) - k * cell
                    c.drawRect(i * cell + cell * 0.3f, y, i * cell + cell * 0.6f, y + cell * 0.6f, paint(primary, 90 - k * 14))
                }
            }
            PlayerStyle.SUNSET -> {
                c.drawCircle(w * 0.78f, h * 0.7f, unit * 0.3f, paint(primary, 110))
                for (i in 0..2) c.drawPath(wave(w, h, h * (0.74f + i * 0.09f), unit * 0.09f, i * 2f, 1.3f), paint(tertiary, 55 + i * 30))
            }
            PlayerStyle.FOREST -> {
                for (i in 0 until 12) {
                    val x = w * i / 11f
                    val top = h - unit * (0.25f + (i * 7 % 5) * 0.06f)
                    c.drawPath(Path().apply {
                        moveTo(x, top)
                        lineTo(x + unit * 0.11f, h)
                        lineTo(x - unit * 0.11f, h)
                        close()
                    }, paint(tertiary, if (i % 2 == 0) 90 else 55))
                }
                dots(c, w, h * 0.7f, 14, primary, 130, unit * 0.014f)
            }
            PlayerStyle.ICE -> for (i in 0 until 14) {
                val x = w * ((i * 0.381f) % 1f)
                val y = h * ((i * 0.617f) % 1f)
                val arm = unit * (0.02f + (i % 4) * 0.012f)
                for (k in 0 until 3) {
                    val dx = cos(k * PI / 3).toFloat() * arm
                    val dy = sin(k * PI / 3).toFloat() * arm
                    c.drawLine(x - dx, y - dy, x + dx, y + dy, paint(primary, 100, 2f))
                }
            }
            PlayerStyle.LAVA -> {
                c.drawPath(wave(w, h, h * 0.84f, unit * 0.06f, 0f, 2.5f), paint(primary, 130))
                c.drawPath(wave(w, h, h * 0.91f, unit * 0.04f, 2f, 3f), paint(tertiary, 130))
                dots(c, w, h * 0.8f, 26, tertiary, 150, unit * 0.022f)
            }
            PlayerStyle.GALAXY -> {
                dots(c, w, h, 60, 0xFFFFFFFF.toInt(), 150, unit * 0.011f)
                val x = w * 0.86f
                val y = h * 0.2f
                c.drawCircle(x, y, unit * 0.1f, paint(primary, 150))
                c.save()
                c.rotate(-18f, x, y)
                c.drawOval(RectF(x - unit * 0.19f, y - unit * 0.045f, x + unit * 0.19f, y + unit * 0.045f), paint(tertiary, 200, 3f))
                c.restore()
            }
            PlayerStyle.CANDY -> for (i in 0 until 12) {
                val color = listOf(primary, tertiary, 0xFFFFC93C.toInt())[i % 3]
                c.drawCircle(w * ((i * 0.381f) % 1f), h * ((i * 0.617f) % 1f), unit * (0.04f + (i % 4) * 0.02f), paint(color, 70))
            }
            PlayerStyle.PERSIA -> for (x in listOf(0f, w)) for (y in listOf(0f, h)) {
                val d = unit * 0.22f
                for (angle in listOf(0f, 45f, 22.5f, 67.5f)) {
                    c.save()
                    c.rotate(angle, x, y)
                    c.drawRect(x - d, y - d, x + d, y + d, paint(if (angle % 45f == 0f) primary else tertiary, 70, 2f))
                    c.restore()
                }
            }
            PlayerStyle.CYBERPUNK -> for (i in 0 until 9) {
                val bw = w / 9
                val bh = h * (0.14f + (i * 37 % 7) * 0.035f)
                c.drawRect(i * bw + 2f, h - bh, (i + 1) * bw - 2f, h, paint(tertiary, 45))
                c.drawRect(i * bw + bw * 0.3f, h - bh + 8f, i * bw + bw * 0.7f, h - bh + 12f, paint(primary, 150))
            }
            PlayerStyle.COFFEE -> for (i in 0 until 10) {
                val x = w * ((i * 0.381f) % 1f)
                val y = h * ((i * 0.617f) % 1f)
                c.save()
                c.rotate(i * 47f, x, y)
                c.drawOval(RectF(x - unit * 0.03f, y - unit * 0.045f, x + unit * 0.03f, y + unit * 0.045f), paint(primary, 55))
                c.restore()
            }
            PlayerStyle.MOONLIGHT -> {
                dots(c, w, h, 40, 0xFFFFFFFF.toInt(), 130, unit * 0.01f)
                c.drawCircle(w * 0.86f, h * 0.2f, unit * 0.17f, paint(primary, 45))
                c.drawCircle(w * 0.86f, h * 0.2f, unit * 0.1f, paint(primary, 190))
            }
            PlayerStyle.RAINBOW -> rainbowColors.forEachIndexed { i, color ->
                c.drawCircle(w / 2, h * 1.05f, w * (0.6f - i * 0.055f), paint(color, 70, w * 0.04f))
            }
        }
    }

    /** The outline of the widget, in the manner of the theme. */
    fun frame(c: Canvas, style: PlayerStyle, path: Path, w: Float, h: Float, primary: Int, tertiary: Int) {
        val line = paint(primary, 200, 4f)
        when (style) {
            PlayerStyle.MINIMAL, PlayerStyle.IMMERSIVE -> return
            PlayerStyle.MATRIX -> line.pathEffect = DashPathEffect(floatArrayOf(14f, 8f), 0f)
            PlayerStyle.CANDY -> {
                line.strokeWidth = 12f
                line.pathEffect = DashPathEffect(floatArrayOf(18f, 12f), 0f)
            }
            PlayerStyle.ICE -> {
                line.color = 0xFFFFFFFF.toInt()
                line.strokeWidth = 10f
            }
            PlayerStyle.GLASS -> line.alpha = 120
            else -> line.shader = LinearGradient(0f, 0f, w, h, primary, tertiary, Shader.TileMode.CLAMP)
        }
        c.drawPath(path, line)
        if (style == PlayerStyle.ROYAL) {
            c.drawRect(12f, 12f, w - 12f, h - 12f, paint(primary, 120, 2f))
        }
    }

    fun coverFrame(c: Canvas, style: PlayerStyle, path: Path, side: Float, primary: Int, tertiary: Int) {
        val mid = side / 2
        when (style) {
            PlayerStyle.VINYL -> {
                c.drawCircle(mid, mid, mid * 0.82f, paint(0xFF101012.toInt(), 215, mid * 0.36f))
                for (i in 0..3) c.drawCircle(mid, mid, mid * (0.7f + i * 0.08f), paint(0xFFFFFFFF.toInt(), 40, 1.5f))
                c.drawCircle(mid, mid, mid * 0.09f, paint(0xFF101012.toInt()))
            }
            PlayerStyle.CASSETTE -> for (x in listOf(0.3f, 0.7f)) {
                c.drawCircle(side * x, side * 0.74f, side * 0.1f, paint(0xFF101012.toInt()))
                c.drawCircle(side * x, side * 0.74f, side * 0.045f, paint(0xFFFFFFFF.toInt()))
            }
            PlayerStyle.GALAXY -> {
                c.save()
                c.rotate(-18f, mid, mid)
                c.drawArc(RectF(3f, side * 0.34f, side - 3f, side * 0.66f), -10f, 200f, false, paint(tertiary, 255, 7f))
                c.restore()
            }
            PlayerStyle.MATRIX -> {
                var y = 0f
                while (y < side) {
                    c.drawRect(0f, y, side, y + 3f, paint(0xFF000000.toInt(), 90))
                    y += 8f
                }
                c.drawPath(path, paint(primary, 255, 6f))
            }
            PlayerStyle.COFFEE -> c.drawPath(path, paint(0xFFFFFFFF.toInt(), 255, 14f))
            PlayerStyle.ICE, PlayerStyle.CANDY, PlayerStyle.SAKURA -> c.drawPath(path, paint(0xFFFFFFFF.toInt(), 255, 14f))
            PlayerStyle.MINIMAL, PlayerStyle.IMMERSIVE, PlayerStyle.GLASS -> Unit
            else -> c.drawPath(path, paint(primary, 255, 9f).apply {
                shader = LinearGradient(0f, 0f, side, side, primary, tertiary, Shader.TileMode.CLAMP)
            })
        }
    }

    /** A solid play or pause button in the theme's button shape. */
    fun playButton(context: Context, style: PlayerStyle, icon: Int, primary: Int, tertiary: Int, onPrimary: Int): Bitmap {
        val side = 128
        val bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val c = Canvas(bitmap)
        val s = side.toFloat()
        val rect = RectF(4f, 4f, s - 4f, s - 4f)
        val path = Path()
        fun rounded(topLeft: Float, topRight: Float, bottomRight: Float, bottomLeft: Float) = path.addRoundRect(
            rect,
            floatArrayOf(topLeft, topLeft, topRight, topRight, bottomRight, bottomRight, bottomLeft, bottomLeft),
            Path.Direction.CW,
        )
        when (style) {
            PlayerStyle.ROYAL, PlayerStyle.CIRCLE, PlayerStyle.ICE, PlayerStyle.CYBERPUNK -> path.apply {
                val cut = s * 0.28f
                moveTo(cut, 4f)
                lineTo(s - cut, 4f)
                lineTo(s - 4f, cut)
                lineTo(s - 4f, s - cut)
                lineTo(s - cut, s - 4f)
                lineTo(cut, s - 4f)
                lineTo(4f, s - cut)
                lineTo(4f, cut)
                close()
            }
            PlayerStyle.CASSETTE, PlayerStyle.MATRIX -> rounded(10f, 10f, 10f, 10f)
            PlayerStyle.GLASS, PlayerStyle.CANDY -> rounded(48f, 48f, 48f, 48f)
            PlayerStyle.SAKURA, PlayerStyle.FOREST -> rounded(60f, 22f, 60f, 22f)
            PlayerStyle.OCEAN -> rounded(60f, 60f, 22f, 60f)
            PlayerStyle.LAVA -> rounded(60f, 60f, 34f, 34f)
            PlayerStyle.PERSIA -> rounded(60f, 60f, 20f, 20f)
            PlayerStyle.RAINBOW -> rounded(42f, 42f, 42f, 42f)
            PlayerStyle.MINIMAL -> path.addRect(rect, Path.Direction.CW)
            else -> path.addOval(rect, Path.Direction.CW)
        }
        c.drawPath(path, paint(primary).apply {
            shader = LinearGradient(0f, 0f, s, s, primary, if (style == PlayerStyle.MINIMAL) primary else tertiary, Shader.TileMode.CLAMP)
        })
        context.getDrawable(icon)?.mutate()?.let {
            it.setTint(onPrimary)
            it.setBounds(30, 30, side - 30, side - 30)
            it.draw(c)
        }
        return bitmap
    }
}
