package com.imaboli.vibemusic.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.text.SpannableString
import android.text.Spanned
import android.text.style.TypefaceSpan
import android.widget.RemoteViews
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontFamily
import com.imaboli.vibemusic.MainActivity
import com.imaboli.vibemusic.R
import com.imaboli.vibemusic.data.Library
import com.imaboli.vibemusic.data.PlayerStyle
import com.imaboli.vibemusic.data.Store
import com.imaboli.vibemusic.data.ThemeMode
import com.imaboli.vibemusic.playback.PlayerConnection
import com.imaboli.vibemusic.ui.ArtworkCache
import com.imaboli.vibemusic.ui.baseScheme
import com.imaboli.vibemusic.ui.playerScheme
import com.imaboli.vibemusic.ui.playerStyleEmoji
import com.imaboli.vibemusic.ui.themeFont
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** What the widgets show; remembered so a widget added later is not empty. */
data class NowPlaying(
    val id: String = "",
    val title: String = "",
    val artist: String = "",
    val uri: Uri? = null,
    val playing: Boolean = false,
    val shuffle: Boolean = false,
    val repeat: Boolean = false,
)

private const val TOGGLE = "com.imaboli.vibemusic.widget.TOGGLE"
private const val NEXT = "com.imaboli.vibemusic.widget.NEXT"
private const val PREVIOUS = "com.imaboli.vibemusic.widget.PREVIOUS"
private const val SHUFFLE = "com.imaboli.vibemusic.widget.SHUFFLE"
private const val REPEAT = "com.imaboli.vibemusic.widget.REPEAT"
private const val FAVORITE = "com.imaboli.vibemusic.widget.FAVORITE"

/** [width] and [height] are only the proportions of the background picture. */
private data class Kind(val provider: Class<out BaseWidget>, val layout: Int, val width: Int, val height: Int)

object Widgets {
    private val kinds = listOf(
        Kind(MiniWidget::class.java, R.layout.widget_mini, 160, 160),
        Kind(CoverWidget::class.java, R.layout.widget_cover, 300, 300),
        Kind(BarWidget::class.java, R.layout.widget_bar, 600, 130),
        Kind(MediumWidget::class.java, R.layout.widget_medium, 500, 240),
        Kind(LargeWidget::class.java, R.layout.widget_large, 400, 420),
    )
    private val scope = MainScope()
    private var job: Job? = null

    private fun prefs(context: Context) = context.getSharedPreferences("widget", Context.MODE_PRIVATE)

    fun save(context: Context, now: NowPlaying) {
        prefs(context).edit()
            .putString("id", now.id).putString("title", now.title).putString("artist", now.artist)
            .putString("uri", now.uri?.toString()).putBoolean("playing", now.playing)
            .putBoolean("shuffle", now.shuffle).putBoolean("repeat", now.repeat)
            .apply()
        refresh(context)
    }

    fun stopped(context: Context) = save(context, load(context).copy(playing = false))

    private fun load(context: Context): NowPlaying = prefs(context).run {
        NowPlaying(
            getString("id", "").orEmpty(), getString("title", "").orEmpty(), getString("artist", "").orEmpty(),
            getString("uri", null)?.let(Uri::parse), getBoolean("playing", false),
            getBoolean("shuffle", false), getBoolean("repeat", false),
        )
    }

    /** Redraws every widget on the home screen with the current song and theme. */
    fun refresh(context: Context, done: () -> Unit = {}) {
        val app = context.applicationContext
        val manager = AppWidgetManager.getInstance(app) ?: return done()
        job?.cancel()
        val next = scope.launch {
            val placed = kinds.map { it to manager.getAppWidgetIds(ComponentName(app, it.provider)) }
                .filter { it.second.isNotEmpty() }
            if (placed.isEmpty()) return@launch
            val now = load(app)
            val art = now.uri?.let { ArtworkCache.load(app, it, 300) }
            placed.forEach { (kind, ids) -> manager.updateAppWidget(ids, views(app, kind, now, art)) }
        }
        next.invokeOnCompletion { done() }
        job = next
    }

    private fun views(context: Context, kind: Kind, now: NowPlaying, art: Bitmap?): RemoteViews {
        val settings = Store.get(context).settings.value
        val night = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
        val dark = when (settings.themeMode) {
            ThemeMode.SYSTEM -> night
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
        val c = playerScheme(settings.playerStyle, baseScheme(settings, context, dark, null), dark)
        val ink = c.onBackground.toArgb()
        val accent = c.primary.toArgb()
        val views = RemoteViews(context.packageName, kind.layout)

        views.setImageViewBitmap(
            R.id.widget_bg,
            background(settings.playerStyle, kind.width, kind.height, c.background, c.primary, c.tertiary),
        )
        // Calls for views a layout does not have are ignored by the launcher.
        views.setImageViewBitmap(R.id.widget_art, cover(settings.playerStyle, art, c.primary, c.tertiary))
        val heading = playerStyleEmoji(settings.playerStyle) + " " + now.title.ifBlank { "Vibe Music" }
        views.setTextViewText(R.id.widget_title, styled(heading, settings.playerStyle))
        val subtitle = if (now.title.isBlank()) "Tap to open" else now.artist.ifBlank { "Unknown artist" }
        views.setTextViewText(R.id.widget_artist, styled(subtitle, settings.playerStyle))
        views.setTextColor(R.id.widget_title, ink)
        views.setTextColor(R.id.widget_artist, c.onSurfaceVariant.toArgb())

        val favorite = now.id in Store.get(context).user.value.favorites
        val playIcon = if (now.playing) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
        views.setImageViewResource(R.id.widget_play, playIcon)
        views.setImageViewResource(R.id.widget_fav, if (favorite) R.drawable.ic_widget_heart else R.drawable.ic_widget_heart_outline)
        // The mini button sits on a dark disc over the cover; elsewhere play is a solid themed button.
        if (kind.layout == R.layout.widget_mini) {
            views.setInt(R.id.widget_play, "setColorFilter", android.graphics.Color.WHITE)
        } else {
            val button = WidgetArt.playButton(context, settings.playerStyle, playIcon, accent, c.tertiary.toArgb(), c.onPrimary.toArgb())
            views.setInt(R.id.widget_play, "setColorFilter", android.graphics.Color.TRANSPARENT)
            views.setViewPadding(R.id.widget_play, 2, 2, 2, 2)
            views.setImageViewBitmap(R.id.widget_play, button)
        }
        views.setInt(R.id.widget_prev, "setColorFilter", ink)
        views.setInt(R.id.widget_next, "setColorFilter", ink)
        views.setInt(R.id.widget_fav, "setColorFilter", if (favorite) accent else ink)
        views.setInt(R.id.widget_shuffle, "setColorFilter", if (now.shuffle) accent else ink)
        views.setInt(R.id.widget_repeat, "setColorFilter", if (now.repeat) accent else ink)

        fun send(id: Int, action: String) = views.setOnClickPendingIntent(
            id,
            PendingIntent.getBroadcast(
                context, 0, Intent(context, kind.provider).setAction(action),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            ),
        )
        send(R.id.widget_play, TOGGLE)
        send(R.id.widget_prev, PREVIOUS)
        send(R.id.widget_next, NEXT)
        send(R.id.widget_fav, FAVORITE)
        send(R.id.widget_shuffle, SHUFFLE)
        send(R.id.widget_repeat, REPEAT)
        views.setOnClickPendingIntent(
            R.id.widget_root,
            PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            ),
        )
        return views
    }

    private fun outline(style: PlayerStyle, rect: RectF, radius: Float): Path = Path().apply {
        when (style) {
            PlayerStyle.ROYAL, PlayerStyle.CIRCLE -> {
                val cut = radius * 0.7f
                moveTo(rect.left + cut, rect.top)
                lineTo(rect.right - cut, rect.top)
                lineTo(rect.right, rect.top + cut)
                lineTo(rect.right, rect.bottom - cut)
                lineTo(rect.right - cut, rect.bottom)
                lineTo(rect.left + cut, rect.bottom)
                lineTo(rect.left, rect.bottom - cut)
                lineTo(rect.left, rect.top + cut)
                close()
            }
            else -> {
                val r = when (style) {
                    PlayerStyle.CASSETTE -> radius * 0.35f
                    PlayerStyle.MATRIX, PlayerStyle.MINIMAL -> radius * 0.1f
                    PlayerStyle.ICE -> radius * 0.3f
                    PlayerStyle.CANDY -> radius * 1.5f
                    else -> radius
                }
                addRoundRect(rect, r, r, Path.Direction.CW)
            }
        }
    }

    private fun background(style: PlayerStyle, w: Int, h: Int, bg: Color, primary: Color, tertiary: Color): Bitmap {
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val path = outline(style, RectF(2f, 2f, w - 2f, h - 2f), 36f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            intArrayOf(lerp(bg, primary, 0.28f).toArgb(), bg.toArgb(), lerp(bg, tertiary, 0.22f).toArgb()),
            null, Shader.TileMode.CLAMP,
        )
        canvas.drawPath(path, paint)
        paint.shader = null
        canvas.save()
        canvas.clipPath(path)
        WidgetArt.decorate(canvas, style, w.toFloat(), h.toFloat(), primary.toArgb(), tertiary.toArgb(), bg.toArgb())
        canvas.restore()
        WidgetArt.frame(canvas, style, path, w.toFloat(), h.toFloat(), primary.toArgb(), tertiary.toArgb())
        return bitmap
    }

    /** The cover cut to the theme's shape, round for the record themes. */
    private fun cover(style: PlayerStyle, art: Bitmap?, primary: Color, tertiary: Color): Bitmap {
        val side = 240
        val bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val rect = RectF(0f, 0f, side.toFloat(), side.toFloat())
        val round = style == PlayerStyle.VINYL || style == PlayerStyle.CIRCLE
        val path = if (round) Path().apply { addOval(rect, Path.Direction.CW) } else outline(style, rect, 44f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        paint.shader = if (art != null) {
            val square = minOf(art.width, art.height)
            val cropped = Bitmap.createBitmap(art, (art.width - square) / 2, (art.height - square) / 2, square, square)
            BitmapShader(Bitmap.createScaledBitmap(cropped, side, side, true), Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        } else {
            LinearGradient(0f, 0f, side.toFloat(), side.toFloat(), primary.toArgb(), tertiary.toArgb(), Shader.TileMode.CLAMP)
        }
        canvas.drawPath(path, paint)
        WidgetArt.coverFrame(canvas, style, path, side.toFloat(), primary.toArgb(), tertiary.toArgb())
        return bitmap
    }

    /** Titles carry the theme's emoji and font, so each theme reads differently. */
    private fun styled(text: String, style: PlayerStyle): CharSequence = SpannableString(text).apply {
        val family = when (themeFont(style)) {
            FontFamily.Serif -> "serif"
            FontFamily.Monospace -> "monospace"
            else -> null
        }
        if (family != null) setSpan(TypefaceSpan(family), 0, length, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
    }

    /** Runs a button press through the playback service, reloading the last queue if it was closed. */
    internal fun perform(context: Context, action: String, done: () -> Unit) {
        val app = context.applicationContext
        CoroutineScope(Dispatchers.Main).launch {
            var player: PlayerConnection? = null
            try {
                withTimeoutOrNull(8_000) {
                    val store = Store.get(app)
                    val connection = PlayerConnection(app).also { player = it }
                    var state = connection.state.first { it.connected }
                    if (state.current == null) {
                        val saved = store.savedQueue()
                        val songs = if (saved.ids.isEmpty()) emptyList() else Library.scan(app)
                        if (songs.none { it.id in saved.ids }) {
                            app.startActivity(Intent(app, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            return@withTimeoutOrNull
                        }
                        connection.restore(songs, saved)
                        state = connection.state.first { it.current != null }
                    }
                    when (action) {
                        TOGGLE -> connection.toggle()
                        NEXT -> connection.next()
                        PREVIOUS -> connection.previous()
                        SHUFFLE -> connection.toggleShuffle()
                        REPEAT -> connection.cycleRepeat()
                        FAVORITE -> state.current?.let { store.toggleFavorite(it.id) }
                    }
                    // Give the service time to start itself before we let go of it.
                    delay(1_500)
                    refresh(app)
                }
            } finally {
                player?.release()
                done()
            }
        }
    }

    internal fun isButton(action: String?) =
        action in listOf(TOGGLE, NEXT, PREVIOUS, SHUFFLE, REPEAT, FAVORITE)
}

abstract class BaseWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        Widgets.refresh(context) { pending.finish() }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != null && Widgets.isButton(action)) {
            val pending = goAsync()
            Widgets.perform(context, action) { pending.finish() }
        } else {
            super.onReceive(context, intent)
        }
    }
}

class MiniWidget : BaseWidget()
class CoverWidget : BaseWidget()
class BarWidget : BaseWidget()
class MediumWidget : BaseWidget()
class LargeWidget : BaseWidget()
