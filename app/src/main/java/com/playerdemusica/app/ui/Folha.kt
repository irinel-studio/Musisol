package com.playerdemusica.app.ui

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.abs
import kotlin.math.min
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Identifica uma página: a fita, o capítulo aberto dentro dela e o número da folha. */
internal data class Pagina(val fita: Int, val aberto: String?, val numero: Int)

private class Virada(val destino: Pagina, val frente: Boolean, val cantoY: Float)

/** Estado do livro: a página à vista e a folha que está dobrando. */
@Stable
internal class Livro(inicial: Pagina) {
    var atual by mutableStateOf(inicial)
    private var virada by mutableStateOf<Virada?>(null)

    /** Onde está o canto puxado. Lido só no desenho: não recompõe a cada quadro. */
    private var ponto by mutableStateOf(Offset.Zero)
    private var animacao: Job? = null
    var largura = 0f
    var altura = 0f

    val destino: Pagina? get() = virada?.destino

    /** A folha que dobra é a atual quando se avança e a de destino quando se volta. */
    val folha: Pagina? get() = virada?.let { if (it.frente) atual else it.destino }

    fun dobra(): Dobra? {
        val v = virada ?: return null
        return Dobra.de(ponto, v.cantoY, largura, altura)
    }

    private fun terminar() {
        animacao?.cancel()
        animacao = null
        virada?.let { atual = it.destino }
        virada = null
    }

    fun comecar(destino: Pagina, frente: Boolean, cantoY: Float) {
        terminar()
        ponto = Offset(if (frente) largura else -largura, cantoY)
        virada = Virada(destino, frente, cantoY)
    }

    /** O canto segue o dedo, sem passar do que a lombada deixa. */
    fun puxar(alvo: Offset) {
        val v = virada ?: return
        ponto = Dobra.limitar(alvo, v.cantoY, largura)
    }

    fun soltar(scope: CoroutineScope, concluir: Boolean, velocidade: Offset) {
        val v = virada ?: return
        val fim = Offset(if (concluir == v.frente) -largura else largura, v.cantoY)
        animacao?.cancel()
        animacao = scope.launch {
            animate(
                Offset.VectorConverter,
                ponto,
                fim,
                initialVelocity = velocidade,
                animationSpec = spring(dampingRatio = 1f, stiffness = 140f, visibilityThreshold = Offset(2f, 2f)),
            ) { valor, _ -> puxar(valor) }
            if (concluir) atual = v.destino
            virada = null
            animacao = null
        }
    }

    /** Vira sozinho, subindo pelo canto de baixo: usado pelas fitas e pelas letras. */
    fun folhear(scope: CoroutineScope, destino: Pagina, frente: Boolean, suave: Boolean) {
        if (destino == atual && virada == null) return
        terminar()
        if (!suave || largura == 0f) {
            atual = destino
            return
        }
        comecar(destino, frente, altura)
        soltar(scope, concluir = true, velocidade = Offset(if (frente) -largura else largura, -altura * 1.4f))
    }
}

private fun caminho(pontos: List<Offset>) = Path().apply {
    pontos.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
    close()
}

/**
 * As páginas empilhadas e a dobra por cima. As vizinhas ficam montadas fora da tela,
 * para nada ser construído enquanto o dedo arrasta.
 */
@Composable
internal fun Folhas(
    livro: Livro,
    total: (Pagina) -> Int,
    papel: ImageBitmap,
    suave: Boolean,
    modifier: Modifier,
    conteudo: @Composable (Pagina) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val atual = livro.atual
    val paginas = remember(atual, livro.destino, total(atual)) {
        listOfNotNull(
            atual,
            atual.copy(numero = atual.numero + 1).takeIf { it.numero < total(atual) },
            atual.copy(numero = atual.numero - 1).takeIf { it.numero >= 0 },
            livro.destino,
        ).distinct()
    }

    Box(
        modifier
            .onSizeChanged {
                livro.largura = it.width.toFloat()
                livro.altura = it.height.toFloat()
            }
            .pointerInput(total, suave) {
            awaitEachGesture {
                val toque = awaitFirstDown(requireUnconsumed = false)
                val rastro = VelocityTracker()
                var frente = true
                var destino: Pagina? = null
                val inicio = awaitHorizontalTouchSlopOrCancellation(toque.id) { mudanca, passou ->
                    frente = passou < 0f
                    val pagina = livro.destino ?: livro.atual
                    val numero = pagina.numero + if (frente) 1 else -1
                    if (numero >= 0 && numero < total(pagina)) {
                        destino = pagina.copy(numero = numero)
                        mudanca.consume()
                    }
                } ?: return@awaitEachGesture
                val alvo = destino ?: return@awaitEachGesture
                val cantoY = if (toque.position.y < size.height * 0.45f) 0f else size.height.toFloat()
                val w = size.width.toFloat()
                livro.comecar(alvo, frente, cantoY)

                fun seguir(posicao: Offset) {
                    val dx = posicao.x - toque.position.x
                    val dy = posicao.y - toque.position.y
                    val sobe = min(90.dp.toPx(), abs(dx) * 0.35f) * if (cantoY == 0f) 1f else -1f
                    val x = if (frente) w + dx * 2f else -w + dx * 2.2f
                    livro.puxar(Offset(x, cantoY + sobe + dy * 0.6f))
                }
                seguir(inicio.position)
                var ultimo = inicio.position
                drag(inicio.id) { mudanca ->
                    rastro.addPosition(mudanca.uptimeMillis, mudanca.position)
                    ultimo = mudanca.position
                    seguir(mudanca.position)
                    if (mudanca.positionChange() != Offset.Zero) mudanca.consume()
                }
                // Um puxão rápido basta; devagar, é preciso passar de um sexto da largura.
                val rapidez = rastro.calculateVelocity().x
                val andou = ultimo.x - toque.position.x
                val concluir = if (abs(rapidez) > 500f) {
                    (rapidez < 0f) == frente
                } else {
                    if (frente) andou < -w / 6f else andou > w / 6f
                }
                livro.soltar(scope, concluir, Offset(rapidez * 2f, 0f))
                if (!suave) livro.folhear(scope, if (concluir) alvo else livro.atual, frente, suave = false)
            }
        },
    ) {
        paginas.forEach { pagina ->
            key(pagina) {
                val folha = livro.folha
                val visivel = pagina == atual || pagina == livro.destino
                Box(
                    Modifier
                        .fillMaxSize()
                        .zIndex(if (pagina == folha) 2f else if (visivel) 1f else 0f)
                        // Fora da tela quando não aparece: não desenha nem recebe toque.
                        .graphicsLayer { translationX = if (visivel) 0f else size.width * 4f }
                        .drawWithContent {
                            val dobra = if (pagina == livro.folha) livro.dobra() else null
                            val desenhar: () -> Unit = {
                                drawImage(papel, dstSize = IntSize(size.width.toInt(), size.height.toInt()))
                                drawContent()
                            }
                            if (dobra == null) {
                                desenhar()
                            } else {
                                clipPath(caminho(dobra.recorte(-1))) { desenhar() }
                            }
                        },
                ) {
                    conteudo(pagina)
                }
            }
        }

        // Sombra na página de baixo e o verso da folha.
        Canvas(Modifier.fillMaxSize().zIndex(3f)) {
            val dobra = livro.dobra() ?: return@Canvas
            val normal = Offset(dobra.nx, dobra.ny)
            val ancora = dobra.ancora()
            val alto = (dobra.distancia / 120.dp.toPx()).coerceAtMost(1f)
            val levantado = caminho(dobra.recorte(1))
            drawPath(
                levantado,
                Brush.linearGradient(
                    0f to Color.Black.copy(alpha = 0.55f * alto),
                    0.3f to Color.Black.copy(alpha = 0.2f * alto),
                    1f to Color.Transparent,
                    start = ancora,
                    end = ancora + normal * 100.dp.toPx(),
                ),
            )
            val verso = caminho(dobra.verso())
            translate(0f, 4.dp.toPx()) { drawPath(verso, Color.Black.copy(alpha = 0.3f * alto)) }
            clipPath(verso) {
                drawImage(papel, dstSize = IntSize(size.width.toInt(), size.height.toInt()))
                drawRect(
                    Brush.linearGradient(
                        0f to Color(0x803C1E08),
                        0.09f to Color(0x8CFFF4D6),
                        0.3f to Color(0x00FFF4D6),
                        1f to Color(0x383C1E08),
                        start = ancora,
                        end = ancora - normal * 160.dp.toPx(),
                    ),
                )
            }
        }
    }
}
