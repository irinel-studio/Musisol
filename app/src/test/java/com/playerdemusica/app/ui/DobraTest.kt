package com.playerdemusica.app.ui

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class DobraTest {
    @Test
    fun cantoNoLugarNaoDobra() {
        assertNull(Dobra.de(Offset(300f, 600f), 600f, 300f, 600f))
    }

    @Test
    fun meioCaminhoDobraAoMeioDaLargura() {
        val dobra = Dobra.de(Offset(0f, 600f), 600f, 300f, 600f)
        assertNotNull(dobra)
        assertEquals(150f, dobra!!.k, 0.01f)
        assertTrue(dobra.recorte(-1).all { it.x <= 150.01f })
        assertTrue(dobra.recorte(1).all { it.x >= 149.99f })
        assertTrue(dobra.verso().all { it.x <= 150.01f })
    }

    @Test
    fun cantoNaoSeSoltaDaLombada() {
        val p = Dobra.limitar(Offset(300f, 0f), 600f, 300f)
        assertTrue(hypot(p.x, p.y - 600f) <= 300.01f)
    }
}
