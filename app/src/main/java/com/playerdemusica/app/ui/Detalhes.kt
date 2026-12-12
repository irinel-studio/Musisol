package com.playerdemusica.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.launch

// Os detalhes do player aprovados em docs/mockups/detalhes.html: título, barra de espada e golpes.

/**
 * Um gesto curto que vai de 0 a 1 quando [disparar] é chamado; parado, vale 1.
 * Com "reduzir movimento" ligado, nada se mexe.
 */
@Composable
internal fun rememberGesto(duracaoMs: Int): Pair<Animatable<Float, *>, () -> Unit> {
    val valor = remember { Animatable(1f) }
    val escopo = rememberCoroutineScope()
    val parado by rememberUpdatedState(LocalMotionReduced.current)
    val disparar: () -> Unit = remember(valor) {
        {
            if (!parado) {
                escopo.launch {
                    valor.snapTo(0f)
                    valor.animateTo(1f, tween(duracaoMs, easing = LinearEasing))
                }
            }
        }
    }
    return valor to disparar
}

/** O valor no instante [t], em linha reta entre os pontos (instante, valor). */
internal fun quadros(t: Float, vararg pontos: Pair<Float, Float>): Float {
    var anterior = pontos.first()
    for (ponto in pontos) {
        if (t <= ponto.first) {
            val vao = ponto.first - anterior.first
            val k = if (vao <= 0f) 1f else (t - anterior.first) / vao
            return anterior.second + (ponto.second - anterior.second) * k
        }
        anterior = ponto
    }
    return anterior.second
}

/** Faíscas que saltam de um ponto, na segunda metade de um golpe. */
internal fun Modifier.faiscas(gesto: () -> Float, centroX: Float): Modifier = drawWithContent {
    drawContent()
    val t = (gesto() - 0.45f) / 0.55f
    if (t <= 0f || t >= 1f) return@drawWithContent
    val lado = 3.dp.toPx()
    val centro = Offset(size.width * centroX, size.height / 2)
    for (i in 0 until 7) {
        val angulo = i * 0.9f + 0.4f
        val longe = (12 + (i * 7) % 16).dp.toPx() * t
        drawRect(
            Color(0xFFFFD27A).copy(alpha = 1f - t),
            Offset(centro.x + cos(angulo) * longe, centro.y + sin(angulo) * longe + 10.dp.toPx() * t * t),
            Size(lado, lado),
        )
    }
}

/**
 * O nome da faixa sem cortes: uma linha grande; se não couber, duas linhas menores;
 * se ainda assim não couber, desliza com as pontas esmaecidas.
 */
@Composable
internal fun TituloDaFaixa(titulo: String) {
    val densidade = LocalDensity.current
    val medidor = rememberTextMeasurer()
    val parado = LocalMotionReduced.current
    // A altura não muda de uma música para a outra, para os controles não pularem.
    val altura = with(densidade) { 44.sp.toDp() }
    val grande = TextStyle(
        fontFamily = Titulo,
        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
        fontSize = 21.sp,
        color = Grimorio.Osso,
        textAlign = TextAlign.Center,
    )
    BoxWithConstraints(Modifier.fillMaxWidth().height(altura), contentAlignment = Alignment.Center) {
        val largura = constraints.maxWidth
        val (estilo, linhas) = remember(titulo, largura, densidade) {
            fun cabe(estilo: TextStyle, linhas: Int) = !medidor.measure(
                titulo,
                estilo,
                maxLines = linhas,
                softWrap = linhas > 1,
                constraints = Constraints(maxWidth = largura),
            ).hasVisualOverflow
            val menores = listOf(17, 15).map {
                grande.copy(fontSize = it.sp, lineHeight = 21.sp, lineBreak = LineBreak.Heading)
            }
            when {
                cabe(grande, 1) -> grande to 1
                else -> menores.firstOrNull { cabe(it, 2) }?.let { it to 2 } ?: (grande to 0)
            }
        }
        when {
            linhas > 0 -> Text(titulo, Modifier.fillMaxWidth(), style = estilo, maxLines = linhas)
            parado -> Text(
                titulo,
                Modifier.fillMaxWidth(),
                style = grande.copy(fontSize = 15.sp, lineHeight = 21.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            else -> Text(
                titulo,
                Modifier
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            Brush.horizontalGradient(
                                0f to Color.Transparent,
                                0.08f to Color.Black,
                                0.92f to Color.Black,
                                1f to Color.Transparent,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                    .basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1500)
                    .padding(horizontal = 18.dp),
                style = grande,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

// A barra é uma grade de 110 por 17 pontos; a parte que enche começa em INICIO e mede CURSO.
private const val INICIO = 14
private const val CURSO = 92

/** A barra de progresso: uma espada forjada que se enche de sangue do cabo até a ponta. */
@Composable
internal fun Lamina(
    momento: () -> Float,
    quadro: () -> Int,
    marcaA: Float,
    marcaB: Float,
    onSegurar: () -> Unit,
    onPosicao: (Float) -> Unit,
) {
    val posicionar by rememberUpdatedState(onPosicao)
    val segurar by rememberUpdatedState(onSegurar)
    val haptics = LocalHapticFeedback.current
    val parado = LocalMotionReduced.current
    var puxando by remember { mutableStateOf<Float?>(null) }
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(50.dp)
            .semantics { contentDescription = "Posição da música" }
            .pointerInput(Unit) {
                awaitEachGesture {
                    fun fracao(x: Float) = ((x / size.width * 110f - INICIO) / CURSO).coerceIn(0f, 0.995f)
                    val toque = awaitFirstDown()
                    toque.consume()
                    // Parado sobre a lâmina por um instante marca o trecho; qualquer outro gesto muda a posição.
                    val folga = viewConfiguration.touchSlop
                    val segurou = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                        var moveu = false
                        while (!moveu) {
                            val mudanca = awaitPointerEvent().changes.firstOrNull { it.id == toque.id }
                            if (mudanca == null || !mudanca.pressed) break
                            moveu = abs(mudanca.position.x - toque.position.x) > folga
                        }
                        true
                    } == null
                    if (segurou) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        segurar()
                        while (true) {
                            val mudanca = awaitPointerEvent().changes.firstOrNull { it.id == toque.id } ?: break
                            mudanca.consume()
                            if (!mudanca.pressed) break
                        }
                        return@awaitEachGesture
                    }
                    var valor = fracao(currentEvent.changes.firstOrNull { it.id == toque.id }?.position?.x ?: toque.position.x)
                    puxando = valor
                    while (currentEvent.changes.any { it.id == toque.id && it.pressed }) {
                        val mudanca = awaitPointerEvent().changes.firstOrNull { it.id == toque.id } ?: break
                        mudanca.consume()
                        valor = fracao(mudanca.position.x)
                        puxando = valor
                    }
                    posicionar(valor)
                    puxando = null
                }
            },
    ) {
        val lado = size.width / 110f
        val sobra = (size.height - 17 * lado) / 2f
        fun peca(cor: Long, x: Int, y: Int, w: Int = 1, h: Int = 1) {
            if (w > 0) drawRect(Color(cor), Offset(x * lado, sobra + y * lado), Size(w * lado, h * lado))
        }
        // Pomo com rubi.
        peca(0xFFF0CF7A, 2, 6, 2)
        peca(0xFFF0CF7A, 1, 7, 4)
        peca(0xFFC9A24E, 0, 8, 6, 3)
        peca(0xFF7D5F2A, 1, 11, 4)
        peca(0xFF7D5F2A, 2, 12, 2)
        peca(0xFFB32A26, 2, 9, 2, 2)
        peca(0xFFFF8A70, 2, 9)
        // Cabo enrolado em couro.
        peca(0xFF140C08, 6, 7, 6, 6)
        for (x in 6 until 12) for (y in 8 until 12) peca(if ((x + y) % 3 < 2) 0xFF8A6238 else 0xFF4A2F1C, x, y)
        // Guarda curvada.
        peca(0xFFC9A24E, 12, 5, 3, 10)
        peca(0xFFF0CF7A, 12, 5, 1, 10)
        peca(0xFF7D5F2A, 14, 5, 1, 10)
        peca(0xFFC9A24E, 14, 4, 3)
        peca(0xFFF0CF7A, 16, 3, 2)
        peca(0xFFC9A24E, 14, 15, 3)
        peca(0xFF7D5F2A, 16, 16, 2)
        peca(0xFFB32A26, 13, 9, 1, 2)
        // Lâmina, ponta e sulco com runas.
        peca(0xFF140C08, 15, 6, 90, 8)
        peca(0xFFDFE4EA, 15, 7, 90)
        peca(0xFF98A1AE, 15, 8, 90, 2)
        peca(0xFF8E96A3, 15, 10, 90)
        peca(0xFF565D69, 15, 11, 90)
        peca(0xFF140C08, 105, 6, 3, 2)
        peca(0xFF140C08, 105, 12, 3, 2)
        peca(0xFF98A1AE, 105, 8, 2, 4)
        peca(0xFFDFE4EA, 107, 9, 1, 2)
        peca(0xFF565D69, 15, 9, 80, 2)
        for (x in 20..92 step 8) {
            peca(0xFFD9B45C, x, 9, 1, 2)
            peca(0xFFD9B45C, x + 1, 10)
            peca(0xFFD9B45C, x + 2, 9)
        }
        // Sangue que sobe pela lâmina.
        val agora = (puxando ?: momento()).coerceIn(0f, 1f)
        val n = (agora * CURSO).toInt()
        val cheio = min(n, CURSO - 1) - 1
        peca(0xFF5E0C0F, 15, 8, cheio, 4)
        peca(0xFFB32A26, 15, 9, cheio, 2)
        val brilho = if (parado) 0 else (quadro() / 4) % 3
        for (x in 17 until 15 + cheio - 3 step 8) peca(0xFFE05A3A, x + brilho, 9)
        listOf(marcaA, marcaB).filter { it >= 0f }.forEach {
            peca(0xFF8FD0FF, INICIO + (it.coerceAtMost(1f) * CURSO).toInt(), 4, 1, 12)
        }
        // Onde a música está.
        val ponta = INICIO + n
        peca(0x66F6C453, ponta - 2, 7, 1, 6)
        peca(0x66F6C453, ponta + 1, 7, 1, 6)
        peca(0xFFF6C453, ponta - 1, 5, 2, 10)
        peca(0xFFFFF0C0, ponta - 1, 8, 2, 4)

        marcaDoEclipse(agora, if (parado) -1 else quadro(), lado, sobra)
    }
}

/** O pequeno eclipse acima da lâmina: a lua vai cobrindo o sol e a marca pulsa quando ele está perto. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.marcaDoEclipse(
    momento: Float,
    quadro: Int,
    lado: Float,
    sobra: Float,
) {
    val perto = if (momento > 0.89f) 0f else ((momento - 0.72f) / 0.08f).coerceIn(0f, 1f)
    val total = momento >= 0.8f && momento < 0.88f
    val pulso = if (quadro < 0) 0.5f else 0.5f + 0.5f * sin(quadro * if (total) 0.07f else 0.17f)
    // Pontos três vezes mais finos que os da espada.
    val fino = lado / 3f
    val centro = INICIO + (CURSO * 0.83f).roundToInt()
    fun ponto(cor: Color, x: Int, y: Int, h: Int = 1) {
        drawRect(cor, Offset(centro * lado + x * fino, sobra + (7 + y) * fino), Size(fino, h * fino))
    }
    if (perto > 0f) {
        val raio = 7 + 4 * pulso * perto
        val coroa = Color(if (total) 0xFFE2603A else 0xFFB32A26)
        for (y in -11..6) for (x in -11..11) {
            val d = hypot(x.toFloat(), y.toFloat())
            if (d > 5 && d < raio && (x + y) and 1 != 0) ponto(coroa, x, y)
        }
    }
    val daLua = if (total) 0f else 6 - 6 * perto
    for (y in -5..5) for (x in -5..5) {
        if (hypot(x.toFloat(), y.toFloat()) > 5.3f) continue
        val lua = hypot(x - daLua, y.toFloat()) <= 4.4f
        ponto(Color(if (lua) 0xFF0A0608 else if (perto > 0f) 0xFFFFD27A else 0xFFC9A24E), x, y)
    }
    ponto(Color(0x88C9A24E), 0, 6, 4)
}
