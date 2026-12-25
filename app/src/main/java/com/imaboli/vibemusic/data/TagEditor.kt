package com.imaboli.vibemusic.data

import android.content.Context
import android.media.MediaScannerConnection
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import java.io.File
import kotlin.coroutines.resume

data class Tags(
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val albumArtist: String = "",
    val genre: String = "",
    val year: String = "",
    val track: String = "",
)

/** Reads and rewrites the tags stored inside the audio file itself. Needs Android 8 or newer. */
object TagEditor {
    private val keys = listOf(
        FieldKey.TITLE, FieldKey.ARTIST, FieldKey.ALBUM, FieldKey.ALBUM_ARTIST,
        FieldKey.GENRE, FieldKey.YEAR, FieldKey.TRACK,
    )

    suspend fun read(context: Context, song: Song): Result<Tags> = withContext(Dispatchers.IO) {
        attempt {
            val copy = copyOf(context, song, "read")
            try {
                val tag = AudioFileIO.read(copy).tag
                val v = keys.map { key -> tag?.getFirst(key).orEmpty() }
                Tags(v[0].ifBlank { song.title }, v[1], v[2], v[3], v[4], v[5], v[6])
            } finally {
                copy.delete()
            }
        }
    }

    /** Edits a private copy first; the original is put back if writing it fails. */
    suspend fun write(context: Context, song: Song, tags: Tags): Result<Unit> = withContext(Dispatchers.IO) {
        attempt {
            val backup = copyOf(context, song, "backup")
            val edited = copyOf(context, song, "edit")
            var keepBackup = false
            try {
                val file = AudioFileIO.read(edited)
                val tag = file.tagOrCreateAndSetDefault
                val values = with(tags) { listOf(title, artist, album, albumArtist, genre, year, track) }
                keys.zip(values).forEach { (key, value) ->
                    if (value.isBlank()) tag.deleteField(key) else tag.setField(key, value.trim())
                }
                file.commit()
                try {
                    overwrite(context, song, edited)
                } catch (e: Throwable) {
                    keepBackup = runCatching { overwrite(context, song, backup) }.isFailure
                    throw e
                }
                rescan(context, song)
            } finally {
                edited.delete()
                if (!keepBackup) backup.delete()
            }
        }
    }

    // Throwable, because an unsupported file can raise errors as well as exceptions.
    private inline fun <T> attempt(block: () -> T): Result<T> = runCatching(block)

    private fun query(context: Context, song: Song, column: String): String? =
        context.contentResolver.query(song.uri, arrayOf(column), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }

    private fun copyOf(context: Context, song: Song, name: String): File {
        val extension = query(context, song, MediaStore.Audio.Media.DISPLAY_NAME)
            ?.substringAfterLast('.', "")?.lowercase().orEmpty()
        val dir = File(context.filesDir, "tags").apply { mkdirs() }
        val out = File(dir, "${song.id}-$name.$extension")
        context.contentResolver.openInputStream(song.uri)!!.use { input ->
            out.outputStream().use { input.copyTo(it) }
        }
        return out
    }

    private fun overwrite(context: Context, song: Song, from: File) {
        context.contentResolver.openOutputStream(song.uri, "rwt")!!.use { out ->
            from.inputStream().use { it.copyTo(out) }
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun rescan(context: Context, song: Song) {
        val path = query(context, song, MediaStore.Audio.Media.DATA) ?: return
        suspendCancellableCoroutine { done ->
            MediaScannerConnection.scanFile(context, arrayOf(path), null) { _, _ -> done.resume(Unit) }
        }
    }
}
