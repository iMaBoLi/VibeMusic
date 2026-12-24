package com.imaboli.vibemusic.data

import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object Library {
    suspend fun scan(context: Context): List<Song> = withContext(Dispatchers.IO) {
        val base = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        @Suppress("DEPRECATION")
        val pathColumn = if (Build.VERSION.SDK_INT >= 29) MediaStore.Audio.Media.RELATIVE_PATH
        else MediaStore.Audio.Media.DATA
        val cols = arrayOf(
            MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM, MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_ADDED, MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.YEAR, MediaStore.Audio.Media.SIZE, pathColumn,
        )
        val out = ArrayList<Song>()
        runCatching {
            context.contentResolver.query(base, cols, "${MediaStore.Audio.Media.IS_MUSIC} != 0", null, null)
                ?.use { c ->
                    while (c.moveToNext()) {
                        val id = c.getLong(0)
                        val path = c.getString(9).orEmpty()
                        val folder = if (Build.VERSION.SDK_INT >= 29) path.trimEnd('/')
                        else path.substringBeforeLast('/', "")
                        out += Song(
                            id = id.toString(),
                            title = c.getString(1) ?: "?",
                            artist = c.getString(2).clean(),
                            album = c.getString(3).clean(),
                            folder = folder.substringAfterLast('/').ifBlank { "/" },
                            duration = c.getLong(4),
                            dateAdded = c.getLong(5),
                            track = c.getInt(6),
                            year = c.getInt(7),
                            size = c.getLong(8),
                            uri = ContentUris.withAppendedId(base, id),
                        )
                    }
                }
        }
        out
    }

    private fun String?.clean() = if (this == null || this == "<unknown>") "" else this
}

/** Applies the hidden-folder and minimum-duration filters, then the chosen order. */
fun List<Song>.visible(s: Settings): List<Song> =
    filter { it.folder !in s.hiddenFolders && it.duration >= s.minDurationSec * 1000L }
        .sortedSongs(s.sortBy, s.sortDescending)

fun List<Song>.sortedSongs(by: SortBy, descending: Boolean): List<Song> {
    val cmp: Comparator<Song> = when (by) {
        SortBy.TITLE -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }
        SortBy.ARTIST -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.artist }
        SortBy.ALBUM -> compareBy<Song, String>(String.CASE_INSENSITIVE_ORDER) { it.album }.thenBy { it.track }
        SortBy.DATE -> compareBy { it.dateAdded }
        SortBy.DURATION -> compareBy { it.duration }
    }
    return sortedWith(if (descending) cmp.reversed() else cmp)
}

fun List<Song>.search(query: String): List<Song> {
    val q = normalize(query)
    if (q.isEmpty()) return this
    return filter { q in normalize(it.title) || q in normalize(it.artist) || q in normalize(it.album) }
}

/** Makes Persian search tolerant of Arabic letter variants and half-spaces. */
fun normalize(text: String): String = text.trim().lowercase()
    .replace('ي', 'ی').replace('ك', 'ک').replace('\u200c', ' ')
