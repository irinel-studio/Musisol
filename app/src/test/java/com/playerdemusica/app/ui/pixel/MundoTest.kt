package com.playerdemusica.app.ui.pixel

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MundoTest {
    private fun andar(m: Mundo, segundos: Float, passo: Float = .5f) {
        var t = 0f
        while (t < segundos) {
            m.avanca(passo)
            t += passo
        }
    }

    @Test
    fun nadaAconteceNoComecoNemComRelogioParado() {
        val m = Mundo(Random(1))
        assertEquals(-1f, m.k(Evento.VASO), 0f)
        andar(m, Mundo.PRIMEIRA_ESPERA - 1)
        assertEquals(-1f, m.k(Evento.VASO), 0f)
    }

    @Test
    fun oEventoComecaDepoisDaEsperaEAcabaNaDuracao() {
        val m = Mundo(Random(1))
        andar(m, Mundo.PRIMEIRA_ESPERA + 1)
        assertTrue(m.k(Evento.VASO) >= 0f)
        andar(m, Evento.VASO.duracao + 1)
        assertEquals(-1f, m.k(Evento.VASO), 0f)
    }

    @Test
    fun entreUmEventoEOutroPassam30a60Segundos() {
        val m = Mundo(Random(7))
        andar(m, Mundo.PRIMEIRA_ESPERA + 1)
        andar(m, Evento.VASO.duracao + 1)
        val fim = m.relogio
        var passou = 0f
        while (m.k(Evento.VASO) < 0f) {
            m.avanca(.5f)
            passou += .5f
        }
        assertTrue("esperou $passou", passou >= Mundo.ESPERA_MIN - 2 && passou <= Mundo.ESPERA_MAX + 2)
        assertTrue(m.relogio > fim)
    }

    @Test
    fun aListaEmbaralhaDeNovoQuandoTodosPassaram() {
        val m = Mundo(Random(3))
        andar(m, 3000f)
        assertTrue(m.rodadas >= 2)
    }

    @Test
    fun mesmaSementeMesmaHistoria() {
        fun inicios(seed: Int): List<Int> {
            val m = Mundo(Random(seed))
            val l = ArrayList<Int>()
            var antes = -1f
            for (i in 0 until 4000) {
                m.avanca(.5f)
                val k = m.k(Evento.VASO)
                if (k >= 0 && antes < 0) l += i
                antes = k
            }
            return l
        }
        assertEquals(inicios(5), inicios(5))
    }

    /** Dois cenários perguntando no mesmo relógio veem o mesmo ponto da história. */
    @Test
    fun trocarDeAbaMostraOMesmoPonto() {
        val m = Mundo(Random(1))
        m.comeca(Evento.VASO)
        andar(m, 20f)
        val galeria = Galeria(m)
        val salao = Salao(m)
        for (c in listOf(galeria, salao)) {
            c.duracao = 215f
            c.segundo = 100f
            c.p = .5f
            c.tocando = true
            c.pintar()
        }
        assertEquals(20f, m.k(Evento.VASO), .01f)
        // Aos 20 segundos o sapo não está no salão e está na galeria: as duas cenas pintaram sem erro.
        assertTrue(banquinhoVazio(20f))
    }

    @Test
    fun linhaDoTempoDoSapo() {
        val normal = EmCena(PoseMusico(-1), PALCO[SAPO].x, PALCO[SAPO].y)
        assertTrue(sapoNoSalao(5f, normal) === normal)
        assertTrue(sapoNoSalao(14f, normal)!!.x > PALCO[SAPO].x)
        assertEquals(null, sapoNoSalao(30f, normal))
        assertTrue(sapoNoSalao(46f, normal)!!.x > PALCO[SAPO].x)
        assertTrue(sapoNoSalao(60f, normal) === normal)
        assertEquals(null, sapoNoSalao(30f, null))
        assertTrue(vasoNoLugar(0f) && !vasoNoLugar(9f) && !vasoNoLugar(43f) && vasoNoLugar(44f))
    }
}
