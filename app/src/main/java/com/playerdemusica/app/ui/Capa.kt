package com.playerdemusica.app.ui

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** O livro fechado, que se abre na primeira vez que o app é aberto no dia. */
@Composable
internal fun CapaDeCouro() {
    val context = LocalContext.current
    val preferencias = remember { context.getSharedPreferences("grimorio", Context.MODE_PRIVATE) }
    var fechada by rememberSaveable {
        mutableStateOf(
            preferencias.getBoolean("capa", true) &&
                preferencias.getLong("aberto_em", -1L) != LocalDate.now().toEpochDay(),
        )
    }
    if (!fechada || LocalMotionReduced.current) return

    val abertura = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val couro = remember { pergaminho(seed = 9, base = 0xFF3A1F14.toInt()) }
    val sol = remember { eclipse() }

    suspend fun abrir() {
        abertura.animateTo(1f, tween(850, easing = CubicBezierEasing(0.6f, 0f, 0.3f, 1f)))
        preferencias.edit().putLong("aberto_em", LocalDate.now().toEpochDay()).apply()
        fechada = false
    }
    LaunchedEffect(Unit) {
        delay(600)
        abrir()
    }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                val v = abertura.value
                transformOrigin = TransformOrigin(0f, 0.5f)
                rotationY = -112f * v
                cameraDistance = 16f * density
                alpha = 1f - ((v - 0.7f) / 0.3f).coerceIn(0f, 1f)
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
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawImage(couro, dstSize = IntSize(size.width.toInt(), size.height.toInt()))
            val margem = 24.dp.toPx()
            drawRect(
                Grimorio.Ouro,
                Offset(margem, margem * 2),
                Size(size.width - margem * 2, size.height - margem * 4),
                style = Stroke(2.dp.toPx()),
            )
            // Cantoneiras de metal.
            val c = 56.dp.toPx()
            listOf(
                Triple(Offset(0f, 0f), 1f, 1f),
                Triple(Offset(size.width, 0f), -1f, 1f),
                Triple(Offset(0f, size.height), 1f, -1f),
                Triple(Offset(size.width, size.height), -1f, -1f),
            ).forEach { (canto, sx, sy) ->
                val path = Path().apply {
                    moveTo(canto.x, canto.y)
                    lineTo(canto.x + c * sx, canto.y)
                    lineTo(canto.x, canto.y + c * sy)
                    close()
                }
                drawPath(path, Grimorio.Ouro)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Pixel(sol, Modifier.size(192.dp))
            Text(
                "MUSISOL",
                Modifier.padding(top = 40.dp),
                style = TextStyle(
                    fontFamily = Titulo,
                    fontWeight = FontWeight.Bold,
                    fontSize = 38.sp,
                    letterSpacing = 6.sp,
                    color = Grimorio.Ouro,
                ),
            )
        }
    }
}
