package com.playerdemusica.app.ui.pixel

import org.junit.Assert.assertTrue
import org.junit.Test

/** Desenha cada cenário do começo ao fim de uma música, para um erro de desenho não derrubar o app. */
class CenasTest {
    private fun percorrer(cena: Cena, duracao: Float) {
        cena.duracao = duracao
        var t = 0f
        val passos = 400
        for (i in 0..passos) {
            val p = i / passos.toFloat()
            t += .37f
            cena.t = t
            cena.p = p
            cena.segundo = duracao * p
            cena.tocando = i % 50 != 0
            cena.batida = (i % 7) / 6f
            cena.pintar()
        }
        assertTrue(cena.d.all { it ushr 24 == 255 })
        assertTrue(cena.d.toHashSet().size > 16)
    }

    private fun conferir(nova: () -> Cena) {
        percorrer(nova(), 215f)
        percorrer(nova(), 40f)
        percorrer(nova(), 0f)
    }

    @Test
    fun castelo() = conferir { Castelo() }

    @Test
    fun galeria() = conferir { Galeria() }

    @Test
    fun salao() = conferir { Salao() }

    @Test
    fun estudo() = conferir { Estudo() }

    @Test
    fun tesouro() = conferir { Tesouro() }

    /** O evento Vaso caído do começo ao fim, na galeria e no salão, para passar por todas as poses. */
    @Test
    fun vasoCaido() {
        val mundo = Mundo()
        for (nova in listOf<() -> Cena>({ Galeria(mundo) }, { Salao(mundo) })) {
            val cena = nova()
            mundo.comeca(Evento.VASO)
            cena.duracao = 215f
            cena.tocando = true
            var s = 0f
            while (s <= Evento.VASO.duracao + 1) {
                cena.segundo = 120f + s
                cena.p = .55f
                cena.t = s
                cena.pintar()
                assertTrue(cena.d.all { it ushr 24 == 255 })
                mundo.avanca(.25f)
                s += .25f
            }
        }
    }

    @Test
    fun portao() {
        val portao = Portao()
        for (i in 0..20) portao.pintar(i / 20f, i)
        assertTrue(portao.d.all { it ushr 24 == 255 })
    }

    /** O roteiro do salão segundo a segundo, para passar por todas as poses dos músicos. */
    @Test
    fun musicos() {
        val salao = Salao()
        salao.duracao = 300f
        var s = 0f
        while (s <= 300f) {
            salao.segundo = s
            salao.p = s / 300f
            salao.t = s
            salao.tocando = true
            salao.pintar()
            s += .13f
        }
    }
}
