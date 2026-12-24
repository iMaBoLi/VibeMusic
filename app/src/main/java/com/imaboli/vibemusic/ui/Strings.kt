package com.imaboli.vibemusic.ui

import java.util.Locale

fun unknownArtist(artist: String): String = artist.ifBlank { "Unknown artist" }

fun unknownAlbum(album: String): String = album.ifBlank { "Unknown album" }

/** Formats with English digits whatever the device language is. */
fun english(pattern: String, vararg args: Any): String = String.format(Locale.US, pattern, *args)

fun formatTime(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return if (s >= 3600) english("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)
    else english("%d:%02d", s / 60, s % 60)
}
