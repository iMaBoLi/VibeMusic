package com.imaboli.vibemusic.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject

/** Single source of truth for settings and user data, shared by the UI and the playback service. */
class Store private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("vibe", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(loadSettings())
    private val _user = MutableStateFlow(loadUser())
    val settings: StateFlow<Settings> = _settings
    val user: StateFlow<UserData> = _user

    private fun loadSettings(): Settings {
        prefs.getString("settings_v2", null)?.let { raw ->
            runCatching { return Codec.decodeSettings(JSONObject(raw)) }
        }
        // First run of 2.x: carry over what 1.x stored.
        return Settings(
            themeMode = ThemeMode.entries.firstOrNull { it.name == prefs.getString("theme", null) }
                ?: ThemeMode.SYSTEM,
        )
    }

    private fun loadUser(): UserData {
        prefs.getString("user_v2", null)?.let { raw ->
            runCatching { return Codec.decodeUser(JSONObject(raw)) }
        }
        return UserData(favorites = prefs.getStringSet("favorites", null)?.toSet() ?: emptySet())
    }

    fun edit(change: (Settings) -> Settings) {
        _settings.update(change)
        prefs.edit().putString("settings_v2", Codec.encode(_settings.value).toString()).apply()
    }

    private fun editUser(change: (UserData) -> UserData) {
        _user.update(change)
        prefs.edit().putString("user_v2", Codec.encode(_user.value).toString()).apply()
    }

    fun toggleFavorite(id: String) = editUser {
        it.copy(favorites = if (id in it.favorites) it.favorites - id else it.favorites + id)
    }

    fun createPlaylist(name: String, songIds: List<String> = emptyList()) = editUser {
        it.copy(playlists = it.playlists + Playlist(System.currentTimeMillis(), name.trim(), songIds))
    }

    private fun editPlaylist(id: Long, change: (Playlist) -> Playlist) = editUser { u ->
        u.copy(playlists = u.playlists.map { if (it.id == id) change(it) else it })
    }

    fun renamePlaylist(id: Long, name: String) = editPlaylist(id) { it.copy(name = name.trim()) }
    fun deletePlaylist(id: Long) = editUser { u -> u.copy(playlists = u.playlists.filterNot { it.id == id }) }
    fun addToPlaylist(id: Long, songId: String) =
        editPlaylist(id) { if (songId in it.songIds) it else it.copy(songIds = it.songIds + songId) }
    fun removeFromPlaylist(id: Long, songId: String) =
        editPlaylist(id) { it.copy(songIds = it.songIds - songId) }

    fun recordPlay(id: String) = editUser {
        it.copy(
            playCounts = it.playCounts + (id to (it.playCounts[id] ?: 0) + 1),
            recent = (listOf(id) + (it.recent - id)).take(50),
        )
    }

    fun addListened(ms: Long) = editUser { it.copy(listenedMs = it.listenedMs + ms) }
    fun addSearch(query: String) {
        val text = query.trim()
        if (text.isEmpty() || !_settings.value.saveSearches) return
        editUser { it.copy(searches = (listOf(text) + (it.searches - text)).take(10)) }
    }

    fun clearSearches() = editUser { it.copy(searches = emptyList()) }
    fun resetStats() = editUser { it.copy(playCounts = emptyMap(), recent = emptyList(), listenedMs = 0) }

    fun saveQueue(q: SavedQueue) = prefs.edit()
        .putString("queue", JSONObject().put("ids", JSONArray(q.ids)).put("index", q.index)
            .put("position", q.position).toString())
        .apply()

    fun savedQueue(): SavedQueue = runCatching {
        val o = JSONObject(prefs.getString("queue", "")!!)
        val ids = o.getJSONArray("ids")
        SavedQueue(List(ids.length()) { ids.getString(it) }, o.getInt("index"), o.getLong("position"))
    }.getOrDefault(SavedQueue())

    fun exportBackup(): String = JSONObject().put("app", "VibeMusic").put("version", 2)
        .put("settings", Codec.encode(_settings.value)).put("user", Codec.encode(_user.value)).toString(2)

    /** Returns false, changing nothing, when the text is not a Vibe Music backup. */
    fun importBackup(text: String): Boolean = runCatching {
        val o = JSONObject(text)
        require(o.getString("app") == "VibeMusic")
        val s = Codec.decodeSettings(o.getJSONObject("settings"))
        val u = Codec.decodeUser(o.getJSONObject("user"))
        edit { s }
        editUser { u }
    }.isSuccess

    companion object {
        @Volatile private var instance: Store? = null
        fun get(context: Context): Store = instance ?: synchronized(this) {
            instance ?: Store(context.applicationContext).also { instance = it }
        }
    }
}
