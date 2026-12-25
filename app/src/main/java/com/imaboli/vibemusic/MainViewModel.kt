package com.imaboli.vibemusic

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.imaboli.vibemusic.data.Library
import com.imaboli.vibemusic.data.SavedQueue
import com.imaboli.vibemusic.data.Song
import com.imaboli.vibemusic.data.Store
import com.imaboli.vibemusic.data.TagEditor
import com.imaboli.vibemusic.data.Tags
import com.imaboli.vibemusic.playback.PlayerConnection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MainViewModel(app: Application) : AndroidViewModel(app) {
    val store = Store.get(app)
    val player = PlayerConnection(app)
    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs: StateFlow<List<Song>> = _songs
    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning
    private val _visible = MutableStateFlow(true)

    /** False while the app is in the background, so the visualizer can stop. */
    val visible: StateFlow<Boolean> = _visible
    private val _access = MutableStateFlow(false)
    val access: StateFlow<Boolean> = _access
    private var restored = false

    /** Called whenever the audio permission may have changed. */
    fun onAccess(granted: Boolean) {
        _access.value = granted
        if (granted) scan()
    }

    fun setVisible(value: Boolean) {
        _visible.value = value
    }

    fun scan() {
        if (_scanning.value) return
        viewModelScope.launch {
            _scanning.value = true
            _songs.value = Library.scan(getApplication<Application>())
            _scanning.value = false
            if (!restored && _songs.value.isNotEmpty()) {
                restored = true
                if (store.settings.value.rememberQueue) player.restore(_songs.value, store.savedQueue())
            }
        }
    }

    /** Writes the tags into the file, releasing it from the player while doing so. */
    fun saveTags(song: Song, tags: Tags, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val resume = player.release(song.id)
            val result = TagEditor.write(getApplication<Application>(), song, tags)
            _songs.value = Library.scan(getApplication<Application>())
            val updated = _songs.value.firstOrNull { it.id == song.id }
            resume(updated?.title ?: song.title, updated?.artist ?: song.artist)
            onDone(result.isSuccess)
        }
    }

    fun open(uri: Uri, title: String) = player.playUri(uri, title)

    fun clearQueue() {
        player.clear()
        store.saveQueue(SavedQueue())
    }

    override fun onCleared() = player.release()
}
