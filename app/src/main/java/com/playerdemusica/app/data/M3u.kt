package com.playerdemusica.app.data

import java.net.URI

/** Leitura e escrita de playlists .m3u / .m3u8. */
object M3u {
    private const val STORAGE_ROOT = "/storage/emulated/0/"

    /** Caminhos das músicas, na ordem do arquivo. */
    fun parse(text: String): List<String> = text
        .removePrefix("﻿")
        .lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("#") }
        .map { entry ->
            val path = if (entry.startsWith("file:", ignoreCase = true)) {
                runCatching { URI(entry).path }.getOrNull() ?: entry.substringAfter("file://")
            } else {
                entry
            }
            path.replace('\\', '/')
        }
        .toList()

    /** Encontra cada entrada na biblioteca pelo nome do arquivo e, se preciso, pela pasta. */
    fun match(entries: List<String>, tracks: List<Track>): List<Track> {
        val byName = tracks.groupBy { it.fileName.lowercase() }
        return entries.mapNotNull { entry ->
            val path = entry.lowercase()
            val candidates = byName[path.substringAfterLast('/')].orEmpty()
            candidates.singleOrNull()
                ?: candidates.firstOrNull { path.endsWith(it.relativePath.lowercase()) }
                ?: candidates.firstOrNull()
        }
    }

    fun write(tracks: List<Track>): String = buildString {
        append("#EXTM3U\n")
        tracks.forEach { track ->
            val label = listOfNotNull(track.artist, track.title).joinToString(" - ")
            append("#EXTINF:${track.durationMs / 1000},$label\n")
            append(STORAGE_ROOT).append(track.relativePath).append('\n')
        }
    }
}
