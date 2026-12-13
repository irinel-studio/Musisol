package com.playerdemusica.app.ui

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.playerdemusica.app.ui.pixel.Portao
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** O portão do castelo, que se abre toda vez que o app é aberto. */
@Composable
internal fun CapaDeCouro() {
    val context = LocalContext.current
    val preferencias = remember { context.getSharedPreferences("grimorio", Context.MODE_PRIVATE) }
    var fechada by rememberSaveable {
        mutableStateOf(preferencias.getBoolean("capa", true))
    }
    if (!fechada || LocalMotionReduced.current) return

    val abertura = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val portao = remember { Portao() }
    val quadro = remember { Bitmap.createBitmap(portao.w, portao.h, Bitmap.Config.ARGB_8888) }
    val imagem = remember { quadro.asImageBitmap() }

    suspend fun abrir() {
        abertura.animateTo(1f, tween(1000, easing = LinearEasing))
        fechada = false
    }
    LaunchedEffect(Unit) {
        delay(500)
        abrir()
    }

    Canvas(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                // Depois de aberto, a cena some e entrega a biblioteca.
                alpha = 1f - ((abertura.value - 0.72f) / 0.28f).coerceIn(0f, 1f)
            }
            // Um toque pula a espera; nada por baixo recebe o toque enquanto está fechado.
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val evento = awaitPointerEvent()
                        evento.changes.forEach { it.consume() }
                        if (evento.changes.any { it.pressed } && !abertura.isRunning) scope.launch { abrir() }
                    }
                }
            },
    ) {
        val v = abertura.value
        val abre = (v / 0.7f).coerceIn(0f, 1f)
        portao.pintar(abre * abre * (3 - 2 * abre), (v * 10).toInt())
        quadro.setPixels(portao.d, 0, portao.w, 0, 0, portao.w, portao.h)
        // Cobre a tela inteira, com o portão preso embaixo.
        val escala = maxOf(size.width / portao.w, size.height / portao.h)
        val largura = (portao.w * escala).roundToInt()
        val altura = (portao.h * escala).roundToInt()
        drawImage(
            imagem,
            dstOffset = IntOffset((size.width.roundToInt() - largura) / 2, size.height.roundToInt() - altura),
            dstSize = IntSize(largura, altura),
            filterQuality = FilterQuality.None,
        )
    }
}
