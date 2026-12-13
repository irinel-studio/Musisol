package com.playerdemusica.app.data

private const val DAY_MS = 86_400_000L

/** A partir de quantas vezes uma música conta como muito ouvida. */
private const val MANY_PLAYS = 5

enum class SmartPlays(val label: String) { Any("Tanto faz"), None("Nenhuma"), Few("Poucas"), Many("Muitas") }

enum class SmartSort(val label: String) { Random("Ao acaso"), Title("Título"), Newest("Mais novas"), LeastPlayed("Menos ouvidas") }

/** Listas que já vêm prontas; o id negativo não existe no banco. */
val BUILT_IN_SMART_LISTS = listOf(
    SmartList(id = -1, name = "Esquecidas", idleDays = 30, maxSize = 0),
    SmartList(id = -2, name = "Nunca ouvidas", plays = SmartPlays.None.ordinal, maxSize = 0),
)

/** Uma lista inteligente já com as músicas que se encaixam agora. */
data class SmartView(val rule: SmartList, val tracks: List<Track>)

/** A regra em palavras, para mostrar embaixo do nome. */
fun SmartList.description(): String {
    val parts = buildList {
        when (idleDays) {
            0 -> Unit
            7 -> add("não ouço há uma semana")
            30 -> add("não ouço há um mês")
            else -> add("não ouço há ${idleDays / 30} meses")
        }
        when (SmartPlays.entries.getOrElse(plays) { SmartPlays.Any }) {
            SmartPlays.Any -> Unit
            SmartPlays.None -> add("nunca ouvidas")
            SmartPlays.Few -> add("pouco ouvidas")
            SmartPlays.Many -> add("muito ouvidas")
        }
        if (addedDays == 7) add("chegaram nesta semana")
        if (addedDays == 30) add("chegaram neste mês")
        genre?.let(::add)
        if (onlyFavorites) add("só favoritas")
    }
    return parts.joinToString(" · ").ifEmpty { "todas as músicas" }
}

/**
 * As músicas de [songs] que se encaixam na regra. "Ao acaso" sorteia uma ordem por dia,
 * para a lista não se embaralhar cada vez que a biblioteca é relida.
 */
fun applySmartList(
    rule: SmartList,
    songs: List<Track>,
    stats: Map<Long, PlayStat>,
    favorites: Set<Long>,
    now: Long,
): List<Track> {
    fun count(track: Track) = stats[track.id]?.count ?: 0
    val plays = SmartPlays.entries.getOrElse(rule.plays) { SmartPlays.Any }
    val matching = songs.filter { track ->
        val last = stats[track.id]?.lastPlayed
        (rule.idleDays == 0 || last == null || now - last >= rule.idleDays * DAY_MS) &&
            when (plays) {
                SmartPlays.Any -> true
                SmartPlays.None -> count(track) == 0
                SmartPlays.Few -> count(track) in 1 until MANY_PLAYS
                SmartPlays.Many -> count(track) >= MANY_PLAYS
            } &&
            (rule.addedDays == 0 || now - track.dateAdded * 1000 <= rule.addedDays * DAY_MS) &&
            (rule.genre == null || track.genre == rule.genre) &&
            (!rule.onlyFavorites || track.id in favorites)
    }
    val sorted = when (SmartSort.entries.getOrElse(rule.sort) { SmartSort.Random }) {
        SmartSort.Random -> {
            val day = now / DAY_MS
            matching.sortedBy { kotlin.random.Random(it.id * 31 + day * 1_000_003 + rule.id).nextInt() }
        }
        SmartSort.Title -> matching
        SmartSort.Newest -> matching.sortedByDescending { it.dateAdded }
        SmartSort.LeastPlayed -> matching.sortedBy(::count)
    }
    return if (rule.maxSize > 0) sorted.take(rule.maxSize) else sorted
}
