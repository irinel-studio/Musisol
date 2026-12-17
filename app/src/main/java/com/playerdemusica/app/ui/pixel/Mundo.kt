package com.playerdemusica.app.ui.pixel

import kotlin.random.Random

/** As coisas que podem acontecer. Cada uma tem começo, meio e fim e pode passar de um cenário para outro. */
internal enum class Evento(val duracao: Float) {
    /** O gato derruba o vaso de rosas na galeria e o sapo deixa o salão para arrumar. */
    VASO(52f),
}

/**
 * O relógio e a agenda do mundo, comuns aos cinco cenários.
 * O estado de cada evento sai só do relógio ([k]): quem desenha pergunta "em que ponto está?" e assim trocar de
 * aba mostra sempre a história no ponto certo. Só anda com música tocando e a animação ligada.
 */
internal class Mundo(private val sorteio: Random = Random.Default) {
    var relogio = 0f
        private set
    private var atual: Evento? = null
    private var inicio = 0f
    private var espera = PRIMEIRA_ESPERA
    private val fila = ArrayDeque<Evento>()

    /** Quantas vezes a lista de eventos foi toda embaralhada de novo. */
    var rodadas = 0
        private set

    @Synchronized
    fun avanca(dt: Float) {
        relogio += dt
        val e = atual
        if (e != null) {
            if (relogio - inicio > e.duracao) {
                atual = null
                espera = ESPERA_MIN + sorteio.nextFloat() * (ESPERA_MAX - ESPERA_MIN)
            }
            return
        }
        espera -= dt
        if (espera <= 0f) comeca(proximo())
    }

    /** O próximo da lista embaralhada; quando todos passaram, embaralha de novo e recomeça. */
    private fun proximo(): Evento {
        if (fila.isEmpty()) {
            fila.addAll(Evento.entries.shuffled(sorteio))
            rodadas++
        }
        return fila.removeFirst()
    }

    @Synchronized
    fun comeca(e: Evento) {
        atual = e
        inicio = relogio
    }

    /** Segundos desde o começo de [e], ou -1 se ele não está acontecendo. */
    @Synchronized
    fun k(e: Evento): Float = if (atual == e) relogio - inicio else -1f

    companion object {
        const val PRIMEIRA_ESPERA = 20f
        const val ESPERA_MIN = 30f
        const val ESPERA_MAX = 60f
    }
}

/** O mundo do app: um só, que todos os cenários consultam. */
internal val MUNDO = Mundo()
