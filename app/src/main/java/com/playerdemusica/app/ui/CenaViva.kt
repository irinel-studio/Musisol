package com.playerdemusica.app.ui

import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.playerdemusica.app.ui.pixel.Cena
import com.playerdemusica.app.ui.pixel.MUNDO
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Um cenário e os dois quadros dele: enquanto um está na tela, o outro é pintado.
 * Assim o desenho fica fora da linha da interface, o que pesa pouco em telefone fraco.
 */
internal class Palco(val cena: Cena) {
    private val trava = Mutex()
    private val quadros = Array(2) { Bitmap.createBitmap(cena.w, cena.h, Bitmap.Config.ARGB_8888) }
    private val imagens = quadros.map { it.asImageBitmap() }
    private var vez = 0

    suspend fun pintar(preparar: Cena.() -> Unit): ImageBitmap = withContext(Dispatchers.Default) {
        trava.withLock {
            cena.preparar()
            cena.pintar()
            vez = 1 - vez
            quadros[vez].setPixels(cena.d, 0, cena.w, 0, 0, cena.w, cena.h)
            imagens[vez]
        }
    }
}

/**
 * O cenário na largura toda, desenhado a partir do alto.
 * Só se move com música tocando, a tela à vista e [animar] ligado; senão fica um quadro parado.
 */
@Composable
internal fun CenaViva(palco: Palco, aVista: Boolean, animar: Boolean, modifier: Modifier = Modifier) {
    val player = LocalPlayback.current.player
    val state = LocalNowPlaying.current
    val motion = LocalMotion.current
    val ciclo by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    val ativa = aVista && ciclo.isAtLeast(Lifecycle.State.RESUMED)
    val tocando = state?.playing == true
    var quadro by remember(palco) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(palco, ativa, animar, tocando, state?.mediaId, state?.durationMs, player) {
        if (!ativa && quadro != null) return@LaunchedEffect
        var antes = SystemClock.uptimeMillis()
        while (true) {
            val inicio = SystemClock.uptimeMillis()
            val passou = (inicio - antes).coerceAtMost(200L) / 1000f
            antes = inicio
            // O mundo (os eventos que ligam os cenários) anda uma vez por quadro, de qualquer aba.
            if (animar && tocando) MUNDO.avanca(passou)
            // A posição do player só pode ser lida na linha principal, onde este efeito roda.
            val duracao = (state?.durationMs ?: 0L) / 1000f
            val segundo = (player?.currentPosition ?: 0L) / 1000f
            val grave = motion.bass.coerceIn(0f, 1f)
            quadro = palco.pintar {
                t += passou
                this.duracao = duracao
                this.segundo = segundo
                this.tocando = tocando
                p = if (duracao > 0f) (segundo / duracao).coerceIn(0f, 1f) else .3f
                batida += (grave * grave - batida) * .25f
            }
            if (!ativa || !tocando) break
            if (!animar) {
                delay(4_000)
            } else {
                // Cerca de 20 quadros por segundo; num aparelho lento, o ritmo cai sozinho.
                val gasto = SystemClock.uptimeMillis() - inicio
                delay((maxOf(50L, gasto * 2) - gasto).coerceAtLeast(1L))
            }
        }
    }

    Canvas(modifier) {
        val imagem = quadro ?: return@Canvas
        val largura = size.width.roundToInt()
        val altura = (size.width * Cena.ALTURA / Cena.LARGURA).roundToInt()
        drawImage(
            image = imagem,
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(largura, altura),
            filterQuality = FilterQuality.None,
        )
    }
}
