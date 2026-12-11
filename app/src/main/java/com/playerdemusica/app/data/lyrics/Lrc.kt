package com.playerdemusica.app.data.lyrics

data class LyricLine(val timeMs: Long, val text: String)

/** Letra pronta para exibir; [synced] indica se há tempos por linha. */
data class Lyrics(val lines: List<LyricLine>, val synced: Boolean, val source: String)

object Lrc {
    private val TIME = Regex("\\[(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?]")
    private val OFFSET = Regex("^\\[offset:\\s*([+-]?\\d+)\\s*]$", RegexOption.IGNORE_CASE)
    private val TAG = Regex("^\\[[a-zA-Z]+:.*]$")

    fun parse(text: String, source: String): Lyrics? {
        var offset = 0L
        val synced = mutableListOf<LyricLine>()
        val plain = mutableListOf<String>()

        text.removePrefix("﻿").lineSequence().forEach { raw ->
            val line = raw.trim()
            OFFSET.find(line)?.let {
                offset = it.groupValues[1].toLong()
                return@forEach
            }
            val times = TIME.findAll(line).toList()
            if (times.isEmpty() || times.first().range.first != 0) {
                if (!TAG.matches(line)) plain += line
                return@forEach
            }
            val content = line.substring(times.last().range.last + 1).trim()
            times.forEach { match ->
                val minutes = match.groupValues[1].toLong()
                val seconds = match.groupValues[2].toLong()
                val fraction = match.groupValues[3]
                val millis = when (fraction.length) {
                    0 -> 0L
                    1 -> fraction.toLong() * 100
                    2 -> fraction.toLong() * 10
                    else -> fraction.take(3).toLong()
                }
                // Offset positivo adianta a letra.
                val time = (minutes * 60_000 + seconds * 1_000 + millis - offset).coerceAtLeast(0)
                synced += LyricLine(time, content)
            }
        }

        if (synced.isNotEmpty()) return Lyrics(synced.sortedBy { it.timeMs }, synced = true, source)
        val lines = plain.dropWhile { it.isBlank() }.dropLastWhile { it.isBlank() }
        if (lines.isEmpty()) return null
        return Lyrics(lines.map { LyricLine(-1, it) }, synced = false, source)
    }

    /** Linha que está tocando, ou -1 antes da primeira. */
    fun currentIndex(lines: List<LyricLine>, positionMs: Long): Int {
        var low = 0
        var high = lines.lastIndex
        var found = -1
        while (low <= high) {
            val mid = (low + high) / 2
            if (lines[mid].timeMs <= positionMs) {
                found = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return found
    }
}
