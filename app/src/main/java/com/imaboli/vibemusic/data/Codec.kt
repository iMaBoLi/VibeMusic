package com.imaboli.vibemusic.data

import org.json.JSONArray
import org.json.JSONObject

/** JSON encoding for persisted state and the backup file. Unknown or broken values fall back to defaults. */
object Codec {
    private fun JSONArray?.strings(): List<String> =
        if (this == null) emptyList() else List(length()) { getString(it) }

    private inline fun <reified T : Enum<T>> JSONObject.enum(key: String, def: T): T =
        enumValues<T>().firstOrNull { it.name == optString(key) } ?: def

    fun encode(s: Settings): JSONObject = JSONObject()
        .put("themeMode", s.themeMode.name).put("palette", s.palette.name)
        .put("appStyle", s.appStyle.name).put("playerStyle", s.playerStyle.name).put("titleStyle", s.titleStyle.name).put("amoled", s.amoled)
        .put("cornerRadius", s.cornerRadius).put("fontScale", s.fontScale.toDouble())
        .put("compactList", s.compactList).put("visualizer", s.visualizer)
        .put("visualizerStyle", s.visualizerStyle.name).put("keepScreenOn", s.keepScreenOn)
        .put("speed", s.speed.toDouble()).put("pitch", s.pitch.toDouble()).put("skipSilence", s.skipSilence)
        .put("pauseOnUnplug", s.pauseOnUnplug).put("eqEnabled", s.eqEnabled)
        .put("eqLevels", JSONArray(s.eqLevels)).put("bassBoost", s.bassBoost)
        .put("virtualizer", s.virtualizer).put("loudness", s.loudness)
        .put("minDurationSec", s.minDurationSec).put("hiddenFolders", JSONArray(s.hiddenFolders.toList()))
        .put("sortBy", s.sortBy.name).put("sortDescending", s.sortDescending)
        .put("titleEmoji", s.titleEmoji).put("playerOpacity", s.playerOpacity.toDouble())
        .put("playerMotion", s.playerMotion).put("miniProgress", s.miniProgress).put("playButtons", s.playButtons)
        .put("tabEmojis", s.tabEmojis).put("tabNames", s.tabNames).put("startTab", s.startTab)
        .put("listArtwork", s.listArtwork).put("swipeGestures", s.swipeGestures)
        .put("doubleTapSeconds", s.doubleTapSeconds).put("rememberQueue", s.rememberQueue)
        .put("saveSearches", s.saveSearches)

    fun decodeSettings(o: JSONObject, d: Settings = Settings()): Settings = Settings(
        themeMode = o.enum("themeMode", d.themeMode),
        palette = o.enum("palette", d.palette),
        appStyle = o.enum("appStyle", d.appStyle),
        playerStyle = o.enum("playerStyle", d.playerStyle),
        titleStyle = o.enum("titleStyle", d.titleStyle),
        amoled = o.optBoolean("amoled", d.amoled),
        cornerRadius = o.optInt("cornerRadius", d.cornerRadius).coerceIn(0, 36),
        fontScale = o.optDouble("fontScale", d.fontScale.toDouble()).toFloat().coerceIn(0.85f, 1.3f),
        compactList = o.optBoolean("compactList", d.compactList),
        visualizer = o.optBoolean("visualizer", d.visualizer),
        visualizerStyle = o.enum("visualizerStyle", d.visualizerStyle),
        keepScreenOn = o.optBoolean("keepScreenOn", d.keepScreenOn),
        speed = o.optDouble("speed", d.speed.toDouble()).toFloat().coerceIn(0.5f, 2f),
        pitch = o.optDouble("pitch", d.pitch.toDouble()).toFloat().coerceIn(0.5f, 2f),
        skipSilence = o.optBoolean("skipSilence", d.skipSilence),
        pauseOnUnplug = o.optBoolean("pauseOnUnplug", d.pauseOnUnplug),
        eqEnabled = o.optBoolean("eqEnabled", d.eqEnabled),
        eqLevels = o.optJSONArray("eqLevels")?.let { a -> List(a.length()) { a.optInt(it) } } ?: d.eqLevels,
        bassBoost = o.optInt("bassBoost", d.bassBoost).coerceIn(0, 1000),
        virtualizer = o.optInt("virtualizer", d.virtualizer).coerceIn(0, 1000),
        loudness = o.optInt("loudness", d.loudness).coerceIn(0, 1500),
        minDurationSec = o.optInt("minDurationSec", d.minDurationSec).coerceIn(0, 120),
        hiddenFolders = o.optJSONArray("hiddenFolders")?.strings()?.toSet() ?: d.hiddenFolders,
        sortBy = o.enum("sortBy", d.sortBy),
        sortDescending = o.optBoolean("sortDescending", d.sortDescending),
        titleEmoji = o.optString("titleEmoji", d.titleEmoji),
        playerOpacity = o.optDouble("playerOpacity", d.playerOpacity.toDouble()).toFloat().coerceIn(0.3f, 1f),
        playerMotion = o.optBoolean("playerMotion", d.playerMotion),
        miniProgress = o.optBoolean("miniProgress", d.miniProgress),
        playButtons = o.optBoolean("playButtons", d.playButtons),
        tabEmojis = o.optBoolean("tabEmojis", d.tabEmojis),
        tabNames = o.optBoolean("tabNames", d.tabNames),
        startTab = o.optInt("startTab", d.startTab).coerceIn(0, 5),
        listArtwork = o.optBoolean("listArtwork", d.listArtwork),
        swipeGestures = o.optBoolean("swipeGestures", d.swipeGestures),
        doubleTapSeconds = o.optInt("doubleTapSeconds", d.doubleTapSeconds).coerceIn(5, 30),
        rememberQueue = o.optBoolean("rememberQueue", d.rememberQueue),
        saveSearches = o.optBoolean("saveSearches", d.saveSearches),
    )

    fun encode(u: UserData): JSONObject = JSONObject()
        .put("favorites", JSONArray(u.favorites.toList()))
        .put("playlists", JSONArray().also { a ->
            u.playlists.forEach {
                a.put(JSONObject().put("id", it.id).put("name", it.name).put("songs", JSONArray(it.songIds)))
            }
        })
        .put("playCounts", JSONObject(u.playCounts as Map<*, *>))
        .put("recent", JSONArray(u.recent))
        .put("listenedMs", u.listenedMs)
        .put("searches", JSONArray(u.searches))

    fun decodeUser(o: JSONObject): UserData {
        val lists = o.optJSONArray("playlists")
        val counts = o.optJSONObject("playCounts")
        return UserData(
            favorites = o.optJSONArray("favorites").strings().toSet(),
            playlists = if (lists == null) emptyList() else List(lists.length()) {
                val p = lists.getJSONObject(it)
                Playlist(p.getLong("id"), p.getString("name"), p.optJSONArray("songs").strings())
            },
            playCounts = counts?.keys()?.asSequence()?.associateWith { counts.getInt(it) } ?: emptyMap(),
            recent = o.optJSONArray("recent").strings(),
            listenedMs = o.optLong("listenedMs"),
            searches = o.optJSONArray("searches").strings(),
        )
    }
}
