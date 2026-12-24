package com.imaboli.vibemusic.data

import android.content.Context
import java.io.File

data class LyricLine(val timeMs: Long, val text: String)

object Lyrics {
    private val stamp = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")

    /** Parses LRC. Text without any time stamp is returned as untimed lines (timeMs = -1). */
    fun parse(raw: String): List<LyricLine> {
        val timed = ArrayList<LyricLine>()
        raw.lineSequence().forEach { line ->
            val marks = stamp.findAll(line).toList()
            val text = stamp.replace(line, "").trim()
            marks.forEach { m ->
                val (min, sec, frac) = m.destructured
                val ms = if (frac.isEmpty()) 0L else frac.padEnd(3, '0').toLong()
                timed += LyricLine(min.toLong() * 60_000 + sec.toLong() * 1000 + ms, text)
            }
        }
        if (timed.isNotEmpty()) return timed.sortedBy { it.timeMs }
        return raw.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("[") }
            .map { LyricLine(-1, it) }
    }

    private fun file(context: Context, songId: String) =
        File(File(context.filesDir, "lyrics").apply { mkdirs() }, "$songId.lrc")

    fun load(context: Context, songId: String): String? =
        file(context, songId).takeIf { it.exists() }?.readText()

    fun save(context: Context, songId: String, text: String) {
        if (text.isBlank()) file(context, songId).delete() else file(context, songId).writeText(text)
    }
}
