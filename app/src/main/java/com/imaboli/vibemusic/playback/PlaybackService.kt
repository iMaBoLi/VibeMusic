package com.imaboli.vibemusic.playback

import android.app.PendingIntent
import android.content.Intent
import android.media.AudioManager
import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.imaboli.vibemusic.MainActivity
import com.imaboli.vibemusic.data.SavedQueue
import com.imaboli.vibemusic.data.Store
import com.imaboli.vibemusic.widget.NowPlaying
import com.imaboli.vibemusic.widget.Widgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@androidx.annotation.OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var store: Store
    private var countJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        store = Store.get(this)
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                true,
            )
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        val audioSession = (getSystemService(Context.AUDIO_SERVICE) as AudioManager).generateAudioSessionId()
        player.audioSessionId = audioSession
        AudioMeter.sessionId = audioSession
        AudioEffects.attach(audioSession)

        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        session = MediaSession.Builder(this, player)
            .setSessionActivity(open)
            .setCallback(object : MediaSession.Callback {
                // Items arriving from a controller may lack their URI; restore it from the request.
                override fun onAddMediaItems(
                    mediaSession: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    mediaItems: MutableList<MediaItem>,
                ): ListenableFuture<MutableList<MediaItem>> = Futures.immediateFuture(
                    mediaItems.map {
                        it.buildUpon().setUri(it.requestMetadata.mediaUri ?: it.localConfiguration?.uri).build()
                    }.toMutableList(),
                )
            })
            .build()

        player.addListener(object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) = updateWidgets(player)
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO && SleepTimer.state.value.afterTrack) {
                    player.pause()
                    SleepTimer.cancel()
                }
                save(player)
                scheduleCount(player)
            }
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (!isPlaying) save(player) else scheduleCount(player)
            }
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) SleepTimer.cancel()
            }
        })

        scope.launch {
            store.settings.collect { s ->
                player.playbackParameters = PlaybackParameters(s.speed, s.pitch)
                player.skipSilenceEnabled = s.skipSilence
                player.setHandleAudioBecomingNoisy(s.pauseOnUnplug)
                AudioEffects.apply(s)
            }
        }
        // A new theme or favorite redraws the home-screen widgets.
        scope.launch {
            combine(
                store.settings.map { Triple(it.playerStyle, it.palette, it.themeMode) },
                store.user.map { it.favorites },
            ) { look, favorites -> look to favorites }
                .distinctUntilChanged()
                .collect { Widgets.refresh(this@PlaybackService) }
        }
        scope.launch {
            SleepTimer.state.collectLatest { sleep ->
                if (sleep.endsAt == null) return@collectLatest
                delay(sleep.remaining())
                player.pause()
                SleepTimer.cancel()
            }
        }
        scope.launch {
            var ticks = 0
            while (isActive) {
                delay(5_000)
                if (player.isPlaying) {
                    store.addListened(5_000)
                    if (++ticks % 3 == 0) save(player)
                }
            }
        }
    }

    private fun updateWidgets(player: Player) {
        val item = player.currentMediaItem ?: return Widgets.stopped(this)
        Widgets.save(
            this,
            NowPlaying(
                item.mediaId,
                item.mediaMetadata.title?.toString().orEmpty(),
                item.mediaMetadata.artist?.toString().orEmpty(),
                item.requestMetadata.mediaUri ?: item.localConfiguration?.uri,
                player.isPlaying,
                player.shuffleModeEnabled,
                player.repeatMode != Player.REPEAT_MODE_OFF,
            ),
        )
    }

    private var countedId: String? = null

    /** A play counts after ten seconds of the same track. */
    private fun scheduleCount(player: Player) {
        val id = player.currentMediaItem?.mediaId ?: return
        if (countedId == id) return
        countJob?.cancel()
        countJob = scope.launch {
            delay(10_000)
            if (player.isPlaying && player.currentMediaItem?.mediaId == id) {
                countedId = id
                store.recordPlay(id)
            }
        }
    }

    private fun save(player: Player) {
        if (player.mediaItemCount == 0) return
        store.saveQueue(
            SavedQueue(
                List(player.mediaItemCount) { player.getMediaItemAt(it).mediaId },
                player.currentMediaItemIndex,
                player.currentPosition.coerceAtLeast(0),
            ),
        )
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = session?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        session?.let {
            save(it.player)
            it.player.release()
            it.release()
        }
        session = null
        Widgets.stopped(this)
        scope.cancel()
        SleepTimer.cancel()
        AudioMeter.stop()
        AudioMeter.sessionId = 0
        AudioEffects.release()
        super.onDestroy()
    }
}
