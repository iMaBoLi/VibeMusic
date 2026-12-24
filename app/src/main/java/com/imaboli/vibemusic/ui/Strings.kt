package com.imaboli.vibemusic.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.imaboli.vibemusic.data.Lang

val LocalLang = staticCompositionLocalOf { Lang.FA }

/** Picks the Persian or English text for the selected interface language. */
@Composable
fun tr(fa: String, en: String): String = if (LocalLang.current == Lang.FA) fa else en

@Composable
fun unknownArtist(artist: String): String = artist.ifBlank { tr("هنرمند ناشناس", "Unknown artist") }

@Composable
fun unknownAlbum(album: String): String = album.ifBlank { tr("آلبوم ناشناس", "Unknown album") }

fun formatTime(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60)
    else "%d:%02d".format(s / 60, s % 60)
}
