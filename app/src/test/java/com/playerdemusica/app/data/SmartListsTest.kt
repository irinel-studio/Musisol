package com.playerdemusica.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SmartListsTest {
    private val day = 86_400_000L
    private val now = 1_000 * day

    private fun track(id: Long, genre: String? = null, addedDaysAgo: Long = 100) = Track(
        id = id, title = "Faixa $id", artist = null, album = null, albumId = 1, genre = genre,
        folder = "Music", trackNumber = 0, durationMs = 200_000, dateAdded = (now - addedDaysAgo * day) / 1000,
    )

    private val songs = listOf(track(1, "Rock"), track(2, "Folk", addedDaysAgo = 3), track(3))
    private val stats = mapOf(
        1L to PlayStat(1, 8, now - 2 * day),
        3L to PlayStat(3, 1, now - 60 * day),
    )

    private fun ids(rule: SmartList, favorites: Set<Long> = emptySet()) =
        applySmartList(rule, songs, stats, favorites, now).map { it.id }

    private val base = SmartList(name = "x", sort = SmartSort.Title.ordinal)

    @Test
    fun semRegraTrazTudo() = assertEquals(listOf(1L, 2L, 3L), ids(base))

    @Test
    fun naoOuvidasHaUmMesIncluiAsNuncaOuvidas() = assertEquals(listOf(2L, 3L), ids(base.copy(idleDays = 30)))

    @Test
    fun quantidadeDeVezes() {
        assertEquals(listOf(2L), ids(base.copy(plays = SmartPlays.None.ordinal)))
        assertEquals(listOf(3L), ids(base.copy(plays = SmartPlays.Few.ordinal)))
        assertEquals(listOf(1L), ids(base.copy(plays = SmartPlays.Many.ordinal)))
    }

    @Test
    fun chegadaGeneroEFavoritas() {
        assertEquals(listOf(2L), ids(base.copy(addedDays = 7)))
        assertEquals(listOf(1L), ids(base.copy(genre = "Rock")))
        assertEquals(listOf(3L), ids(base.copy(onlyFavorites = true), favorites = setOf(3L)))
    }

    @Test
    fun ordemETamanho() {
        assertEquals(listOf(2L, 3L), ids(base.copy(sort = SmartSort.LeastPlayed.ordinal, maxSize = 2)))
        assertEquals(2L, ids(base.copy(sort = SmartSort.Newest.ordinal)).first())
    }

    @Test
    fun acasoNaoMudaNoMesmoDia() {
        val rule = base.copy(sort = SmartSort.Random.ordinal)
        assertEquals(ids(rule), ids(rule))
    }
}
