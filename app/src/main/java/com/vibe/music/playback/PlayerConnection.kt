package com.vibe.music.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.vibe.music.data.SavedQueue
import com.vibe.music.data.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class QueueItem(val id: String, val title: String, val artist: String, val uri: Uri?)

data class PlayerState(
    val connected: Boolean = false,
    val current: QueueItem? = null,
    val queue: List<QueueItem> = emptyList(),
    val index: Int = 0,
    val playing: Boolean = false,
    val duration: Long = 0,
    val shuffle: Boolean = false,
    val repeat: Int = Player.REPEAT_MODE_OFF,
    val error: Boolean = false,
    /** Whether the last change of track went forwards in the queue. */
    val forward: Boolean = true,
)

/** UI-side handle on the playback service. */
class PlayerConnection(context: Context) {
    private var controller: MediaController? = null
    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state
    private val pending = ArrayList<(MediaController) -> Unit>()
    /** The direction the user asked for, until the track has changed. */
    private var asked: Boolean? = null

    private val future: ListenableFuture<MediaController> = MediaController.Builder(
        context, SessionToken(context, ComponentName(context, PlaybackService::class.java)),
    ).buildAsync()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = publish()
        override fun onPlayerError(error: PlaybackException) {
            _state.value = _state.value.copy(error = true)
        }
    }

    init {
        future.addListener({
            val c = runCatching { future.get() }.getOrNull() ?: return@addListener
            controller = c
            c.addListener(listener)
            publish()
            pending.forEach { it(c) }
            pending.clear()
        }, ContextCompat.getMainExecutor(context))
    }

    private fun publish() {
        val c = controller ?: return
        val queue = List(c.mediaItemCount) { c.getMediaItemAt(it).toQueueItem() }
        val old = _state.value
        val index = c.currentMediaItemIndex
        var forward = old.forward
        if (old.current != null && c.currentMediaItem?.mediaId != old.current.id) {
            // Controls outside the app do not say which way they went; the neighbours of the new track do.
            forward = asked ?: when {
                c.previousMediaItemIndex == old.index -> true
                c.nextMediaItemIndex == old.index -> false
                else -> index > old.index
            }
            asked = null
        }
        _state.value = PlayerState(
            forward = forward,
            connected = true,
            current = c.currentMediaItem?.toQueueItem(),
            queue = queue,
            index = c.currentMediaItemIndex,
            playing = c.isPlaying,
            duration = c.duration.coerceAtLeast(0),
            shuffle = c.shuffleModeEnabled,
            repeat = c.repeatMode,
            error = c.playerError != null,
        )
    }

    private fun whenReady(action: (MediaController) -> Unit) {
        val c = controller
        if (c != null) action(c) else pending.add(action)
    }

    val position: Long get() = controller?.currentPosition?.coerceAtLeast(0) ?: 0

    fun play(songs: List<Song>, start: Int, shuffle: Boolean = false) = whenReady { c ->
        if (songs.isEmpty()) return@whenReady
        c.shuffleModeEnabled = shuffle
        val first = if (shuffle) songs.indices.random() else start.coerceIn(songs.indices)
        c.setMediaItems(songs.map { it.toMediaItem() }, first, 0)
        c.prepare()
        c.play()
    }

    /** Plays a file opened from another app. */
    fun playUri(uri: Uri, title: String) = whenReady { c ->
        c.setMediaItem(mediaItem(uri.toString(), uri, title, ""))
        c.prepare()
        c.play()
    }

    /** Restores the last session, paused, if nothing is loaded. */
    fun restore(library: List<Song>, saved: SavedQueue) = whenReady { c ->
        if (c.mediaItemCount > 0 || saved.ids.isEmpty()) return@whenReady
        val byId = library.associateBy { it.id }
        val songs = saved.ids.mapNotNull { byId[it] }
        if (songs.isEmpty()) return@whenReady
        val index = songs.indexOfFirst { it.id == saved.ids.getOrNull(saved.index) }
        c.setMediaItems(
            songs.map { it.toMediaItem() },
            index.coerceAtLeast(0),
            if (index >= 0) saved.position else 0,
        )
        c.prepare()
    }

    fun toggle() = whenReady {
        if (it.isPlaying) it.pause() else {
            if (it.playerError != null) it.prepare()
            if (it.playbackState == Player.STATE_ENDED) it.seekToDefaultPosition()
            it.play()
        }
    }

    fun next() = whenReady {
        if (it.hasNextMediaItem()) asked = true
        it.seekToNext()
    }

    fun previous() = whenReady {
        // Further into a track, "previous" only restarts it.
        if (it.hasPreviousMediaItem() && it.currentPosition <= it.maxSeekToPreviousPosition) asked = false
        it.seekToPrevious()
    }
    fun seekTo(ms: Long) = whenReady { it.seekTo(ms) }
    fun seekBy(ms: Long) = whenReady {
        val max = it.duration.takeIf { d -> d > 0 } ?: Long.MAX_VALUE
        it.seekTo((it.currentPosition + ms).coerceIn(0, max))
    }
    fun jumpTo(index: Int) = whenReady {
        if (index != it.currentMediaItemIndex) asked = index > it.currentMediaItemIndex
        it.seekToDefaultPosition(index)
        it.play()
    }
    fun remove(index: Int) = whenReady { it.removeMediaItem(index) }
    fun move(from: Int, to: Int) = whenReady { if (to in 0 until it.mediaItemCount) it.moveMediaItem(from, to) }
    fun clear() = whenReady { it.clearMediaItems() }
    fun toggleShuffle() = whenReady { it.shuffleModeEnabled = !it.shuffleModeEnabled }
    fun cycleRepeat() = whenReady {
        it.repeatMode = when (it.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun playNext(song: Song) = whenReady {
        if (it.mediaItemCount == 0) play(listOf(song), 0)
        else it.addMediaItem(it.currentMediaItemIndex + 1, song.toMediaItem())
    }

    fun enqueue(song: Song) = whenReady {
        if (it.mediaItemCount == 0) play(listOf(song), 0) else it.addMediaItem(song.toMediaItem())
    }

    /**
     * Stops playback if it is reading track [id], and returns how to carry on:
     * queue entries get the new title and artist, and the track resumes where it was.
     */
    fun release(id: String): (String, String) -> Unit {
        val c = controller ?: return { _, _ -> }
        val holding = c.currentMediaItem?.mediaId == id
        val index = c.currentMediaItemIndex
        val position = c.currentPosition
        val playing = c.playWhenReady
        if (holding) c.stop()
        return { title, artist ->
            for (i in 0 until c.mediaItemCount) {
                val item = c.getMediaItemAt(i)
                val uri = item.requestMetadata.mediaUri ?: item.localConfiguration?.uri
                if (item.mediaId == id && uri != null) c.replaceMediaItem(i, mediaItem(id, uri, title, artist))
            }
            if (holding) {
                c.seekTo(index, position)
                c.playWhenReady = playing
                c.prepare()
            }
        }
    }

    fun release() {
        controller?.removeListener(listener)
        controller = null
        MediaController.releaseFuture(future)
    }

    private fun Song.toMediaItem() = mediaItem(id, uri, title, artist)

    private fun mediaItem(id: String, uri: Uri, title: String, artist: String) = MediaItem.Builder()
        .setMediaId(id)
        .setUri(uri)
        .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(uri).build())
        .setMediaMetadata(MediaMetadata.Builder().setTitle(title).setArtist(artist).build())
        .build()

    private fun MediaItem.toQueueItem() = QueueItem(
        mediaId,
        mediaMetadata.title?.toString().orEmpty(),
        mediaMetadata.artist?.toString().orEmpty(),
        requestMetadata.mediaUri ?: localConfiguration?.uri,
    )
}
