package com.playerdemusica.app.ui

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.activity.compose.BackHandler
import kotlin.math.abs
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlinx.coroutines.launch
import com.playerdemusica.app.playback.SLEEP_END_OF_TRACK
import kotlin.math.min
import kotlinx.coroutines.delay

private val Pedra = Color(0xFF1D1A21)

/** O player: uma gravura em pixel onde a música é um dia que termina em eclipse. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingScreen(
    state: NowPlaying,
    player: Player,
    favorite: Boolean,
    onClose: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenEqualizer: () -> Unit,
    swipeSong: Boolean,
    doubleTapFavorite: Boolean,
    keepAwake: Boolean,
) {
    BackHandler(onBack = onClose)
    val viewModel = LocalLibrary.current
    val playback = LocalPlayback.current
    val motion = LocalMotion.current
    val parado = LocalMotionReduced.current
    var versos by rememberSaveable { mutableStateOf(false) }
    var temporizador by remember { mutableStateOf(false) }
    // Começo do trecho já marcado, esperando o fim.
    var inicioDoTrecho by remember(state.mediaId) { mutableStateOf(-1L) }
    val view = LocalView.current
    DisposableEffect(keepAwake) {
        view.keepScreenOn = keepAwake
        onDispose { view.keepScreenOn = false }
    }

    val cenario = remember { Paisagem() }
    var momento by remember { mutableFloatStateOf(0f) }
    var quadro by remember { mutableIntStateOf(0) }
    val volta = remember { Animatable(0f) }
    var faixaAnterior by remember { mutableStateOf(state.mediaId) }
    var indiceAnterior by remember { mutableIntStateOf(player.currentMediaItemIndex) }
    var paraTras by remember { mutableStateOf(false) }
    var folhaSolta by remember { mutableStateOf<ImageBitmap?>(null) }
    val virada = remember { Animatable(0f) }
    val tocando by rememberUpdatedState(state.playing)
    val duracao by rememberUpdatedState(state.durationMs)
    val ciclo by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    val visivel = ciclo.isAtLeast(Lifecycle.State.RESUMED)

    // Ao trocar de música o eclipse se desfaz e o dia volta até o amanhecer.
    LaunchedEffect(state.mediaId) {
        if (faixaAnterior != state.mediaId) {
            faixaAnterior = state.mediaId
            val indice = player.currentMediaItemIndex
            paraTras = indice < indiceAnterior
            indiceAnterior = indice
            if (!parado) {
                // A cena antiga vira a folha que se vai, por cima da nova.
                folhaSolta = cenario.copia()
                launch {
                    virada.snapTo(0f)
                    virada.animateTo(1f, tween(700, easing = CubicBezierEasing(0.6f, 0f, 0.3f, 1f)))
                    folhaSolta = null
                }
                volta.snapTo(momento)
                volta.animateTo(0f, tween(900, easing = FastOutSlowInEasing))
            }
        }
    }

    // Um só relógio: 30 quadros por segundo enquanto há movimento; parado, só quando a posição muda.
    LaunchedEffect(visivel, player, parado) {
        var tempo = 0f
        var ultimo = 0L
        var grave = 0f
        var pintado = -1f
        while (visivel) {
            val alvo = if (volta.isRunning) {
                volta.value
            } else if (duracao > 0) {
                (player.currentPosition.toFloat() / duracao).coerceIn(0f, 1f)
            } else {
                0f
            }
            if (!parado && (tocando || volta.isRunning)) {
                withFrameNanos { agora ->
                    if (agora - ultimo >= 33_000_000L) {
                        tempo += if (ultimo == 0L) 0f else ((agora - ultimo) / 1e9f).coerceAtMost(0.1f)
                        ultimo = agora
                        grave = Paisagem.suavizar(grave, motion.bass * motion.intensity)
                        momento = alvo
                        cenario.pintar(alvo, tempo, grave)
                        quadro++
                    }
                }
            } else {
                if (abs(alvo - pintado) > 0.0005f) {
                    momento = alvo
                    cenario.pintar(alvo, tempo, 0f)
                    quadro++
                    pintado = alvo
                }
                ultimo = 0L
                delay(200)
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Grimorio.Noite)
            // Impede que toques atravessem para a biblioteca.
            .pointerInput(Unit) { detectTapGestures {} },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                // Faixa preta do relógio e da bateria, como nos outros aplicativos.
                .background(Color.Black)
                .statusBarsPadding()
                .background(Pedra)
                .pointerInput(onClose) {
                    var arrastado = 0f
                    detectVerticalDragGestures(
                        onDragStart = { arrastado = 0f },
                        onDragEnd = { if (arrastado > 90.dp.toPx()) onClose() },
                    ) { _, quanto -> arrastado += quanto }
                }
                .pointerInput(player, swipeSong, versos) {
                    if (!swipeSong || versos) return@pointerInput
                    var arrastado = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { arrastado = 0f },
                        onDragEnd = {
                            if (arrastado < -70.dp.toPx()) player.seekToNext()
                            if (arrastado > 70.dp.toPx()) player.seekToPrevious()
                        },
                    ) { _, quanto -> arrastado += quanto }
                }
                .pointerInput(state.trackId, doubleTapFavorite, versos) {
                    if (!doubleTapFavorite || versos) return@pointerInput
                    detectTapGestures(onDoubleTap = { state.trackId?.let(viewModel::toggleFavorite) })
                },
        ) {
            if (versos) {
                PlayerTheme(dark = true) {
                    LyricsPanel(
                        state.trackId,
                        player,
                        state.playing,
                        Modifier.fillMaxSize().background(Grimorio.Noite).statusBarsPadding().padding(top = 52.dp),
                    )
                }
            } else {
                Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Paisagem da música" }) {
                    quadro // redesenha a cada quadro pintado, sem recompor
                    gravura(cenario.imagem)
                }
                folhaSolta?.let { antiga ->
                    Canvas(
                        Modifier.fillMaxSize().graphicsLayer {
                            val v = virada.value
                            // Para a frente a folha gira na margem esquerda; voltando, na direita.
                            transformOrigin = TransformOrigin(if (paraTras) 1f else 0f, 0.5f)
                            rotationY = (if (paraTras) 105f else -105f) * v
                            cameraDistance = 16f * density
                            alpha = 1f - ((v - 0.75f) / 0.25f).coerceIn(0f, 1f)
                        },
                    ) {
                        drawRect(Pedra)
                        gravura(antiga)
                        drawRect(Color.Black.copy(alpha = 0.55f * virada.value))
                    }
                }
                Anuncio(state.mediaId, state.title, Modifier.align(Alignment.Center))
            }
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 10.dp)) {
                BotaoDeCanto(PIXEL_BAIXO, "Fechar player", onClose)
                Box(Modifier.weight(1f))
                BotaoDeCanto(PIXEL_EQUALIZADOR, "Equalizador", onOpenEqualizer)
            }
        }

        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    TituloDaFaixa(state.title)
                    Text(
                        state.artist,
                        style = TextStyle(fontFamily = Texto, fontStyle = FontStyle.Italic, fontSize = 16.sp, color = Grimorio.Cinza),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val (batida, bater) = rememberGesto(520)
                Box(
                    Modifier.size(44.dp).pressable(
                        {
                            bater()
                            state.trackId?.let(viewModel::toggleFavorite)
                        },
                        label = if (favorite) "Remover das favoritas" else "Adicionar às favoritas",
                        pressedScale = 0.8f,
                        haptic = true,
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    IconePixel(
                        if (favorite) PIXEL_CORACAO else PIXEL_CORACAO_VAZIO,
                        if (favorite) Color(0xFFC23A34) else Grimorio.Cinza,
                        Modifier.size(24.dp).graphicsLayer {
                            val escala = quadros(batida.value, 0f to 1f, 0.3f to 1.45f, 0.55f to 0.9f, 0.75f to 1.15f, 1f to 1f)
                            scaleX = escala
                            scaleY = escala
                        },
                    )
                }
            }

            fun fracao(ms: Long) = if (ms < 0 || state.durationMs <= 0) -1f else ms.toFloat() / state.durationMs
            Lamina(
                momento = { momento },
                quadro = { quadro },
                marcaA = fracao(if (inicioDoTrecho >= 0) inicioDoTrecho else playback.loopA),
                marcaB = fracao(playback.loopB),
                onSegurar = {
                    val agora = player.currentPosition
                    when {
                        playback.loopA >= 0 -> {
                            inicioDoTrecho = -1L
                            playback.setLoop(-1L, -1L)
                        }
                        inicioDoTrecho < 0 -> inicioDoTrecho = agora
                        agora > inicioDoTrecho + 1_000 -> {
                            playback.setLoop(inicioDoTrecho, agora)
                            inicioDoTrecho = -1L
                        }
                        else -> inicioDoTrecho = -1L
                    }
                },
                onPosicao = { fracao ->
                    if (state.durationMs > 0) {
                        momento = fracao
                        player.seekTo((fracao * state.durationMs).toLong())
                    }
                },
            )
            Tempos({ momento }, state.durationMs)

            Row(
                Modifier.fillMaxWidth().height(76.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ArmaDeEstocada("Anterior", -1f, { player.seekToPrevious() }) {
                    Espada(state.playing, Modifier.size(90.dp, 48.dp).graphicsLayer { scaleX = -1f })
                }
                EscudoQueGira(state.playing) { player.togglePlayback() }
                ArmaDeEstocada("Próxima", 1f, { player.seekToNext() }) {
                    Espada(state.playing, Modifier.size(90.dp, 48.dp))
                }
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .drawBehind { tabuas() }
                    .border(1.dp, Color(0xFF8A6A2A))
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Casa("Acaso", DADO, state.shuffle) { player.shuffleModeEnabled = !state.shuffle }
                Casa(
                    if (state.repeatMode == Player.REPEAT_MODE_ONE) "Uma só" else "Repetir",
                    SERPENTE,
                    state.repeatMode != Player.REPEAT_MODE_OFF,
                    player::cycleRepeat,
                )
                Casa("Versos", ICONE_PERGAMINHO, versos) { versos = !versos }
                val dormindo = playback.sleepAt > 0 || playback.sleepAtEndOfTrack
                val rotulo = if (playback.sleepTracks > 0) {
                    "Mais ${playback.sleepTracks}"
                } else {
                    rotuloDoRepouso(playback.sleepAt, playback.sleepAtEndOfTrack)
                }
                Casa(rotulo, ICONE_AMPULHETA, dormindo || playback.sleepTracks > 0) { temporizador = true }
                Casa("Fila", LIVROS, false, onOpenQueue)
            }
        }
    }

    if (temporizador) PlayerTheme(dark = true) { SleepTimerDialog { temporizador = false } }
}

/** Preenche a largura; em telas baixas encolhe para a ponta do arco continuar visível. */
private fun DrawScope.gravura(imagem: ImageBitmap) {
    val escala = min(size.width / Paisagem.LARGURA, size.height / (Paisagem.PE - Paisagem.TOPO))
    val largura = (Paisagem.LARGURA * escala).toInt()
    val topo = (size.height - Paisagem.PE * escala).toInt()
    drawImage(
        imagem,
        srcSize = IntSize(Paisagem.LARGURA, Paisagem.PE),
        dstOffset = IntOffset((size.width.toInt() - largura) / 2, topo),
        dstSize = IntSize(largura, (Paisagem.PE * escala).toInt()),
        filterQuality = FilterQuality.None,
    )
}

/** Tábuas de madeira atrás do inventário. */
private fun DrawScope.tabuas() {
    drawRect(Color(0xFF352013))
    val veio = 4.dp.toPx()
    var y = veio
    var i = 0
    while (y < size.height) {
        drawRect(if (i % 2 == 0) Color(0xFF41281A) else Color(0xFF29180D), Offset(0f, y), Size(size.width, veio / 2))
        y += veio * 1.5f
        i++
    }
    val tabua = size.width / 5
    for (n in 1 until 5) drawRect(Color(0x99000000), Offset(n * tabua, 0f), Size(1.5.dp.toPx(), size.height))
}

/** O nome da faixa surge grande, como o nome de um lugar novo, e some. */
@Composable
private fun Anuncio(faixa: String, titulo: String, modifier: Modifier) {
    val vida = remember { Animatable(1f) }
    var primeira by remember { mutableStateOf(true) }
    LaunchedEffect(faixa) {
        if (primeira) {
            primeira = false
            return@LaunchedEffect
        }
        vida.snapTo(0f)
        vida.animateTo(1f, tween(2600))
    }
    Text(
        titulo,
        modifier.padding(horizontal = 32.dp).graphicsLayer {
            val v = vida.value
            alpha = (min(v / 0.2f, (1f - v) / 0.3f)).coerceIn(0f, 1f)
        },
        style = TextStyle(
            fontFamily = Titulo,
            fontWeight = FontWeight.SemiBold,
            fontSize = 28.sp,
            color = Grimorio.Osso,
            shadow = androidx.compose.ui.graphics.Shadow(Color.Black, blurRadius = 24f),
        ),
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun BotaoDeCanto(icone: List<String>, descricao: String, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).pressable(onClick, label = descricao), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(44.dp).background(Grimorio.Noite.copy(alpha = 0.85f)).border(1.dp, Grimorio.Ouro),
            contentAlignment = Alignment.Center,
        ) {
            IconePixel(icone, Grimorio.Osso, Modifier.size(22.dp))
        }
    }
}

/** Espada que recua e dá a estocada para o seu lado, soltando faíscas. */
@Composable
private fun ArmaDeEstocada(descricao: String, lado: Float, onClick: () -> Unit, desenho: @Composable () -> Unit) {
    val (golpe, golpear) = rememberGesto(420)
    Box(
        Modifier
            .size(96.dp, 74.dp)
            .faiscas({ golpe.value }, if (lado > 0) 0.94f else 0.06f)
            .pressable(
                {
                    golpear()
                    onClick()
                },
                label = descricao,
                pressedScale = 0.92f,
                haptic = true,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.graphicsLayer {
                val t = golpe.value
                translationX = lado * quadros(t, 0f to 0f, 0.25f to -7f, 0.55f to 14f, 1f to 0f).dp.toPx()
                rotationZ = lado * quadros(t, 0f to 0f, 0.25f to 5f, 0.55f to -4f, 1f to 0f)
            },
        ) {
            desenho()
        }
    }
}

/** O escudo vira de lado para trocar o sinal, também quando a pausa vem de fora (fone, notificação). */
@Composable
private fun EscudoQueGira(tocando: Boolean, onClick: () -> Unit) {
    val parado = LocalMotionReduced.current
    var mostrado by remember { mutableStateOf(tocando) }
    val giro = remember { Animatable(0f) }
    val (golpe, golpear) = rememberGesto(560)
    LaunchedEffect(tocando) {
        if (mostrado != tocando && !parado) {
            giro.animateTo(1f, tween(170))
            mostrado = tocando
            giro.animateTo(0f, tween(210))
        } else {
            mostrado = tocando
            giro.snapTo(0f)
        }
    }
    Box(
        Modifier
            .size(96.dp, 74.dp)
            .faiscas({ golpe.value }, 0.5f)
            .pressable(
                {
                    golpear()
                    onClick()
                },
                label = if (tocando) "Pausar" else "Tocar",
                pressedScale = 0.86f,
                haptic = true,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Escudo(
            mostrado,
            Modifier.size(60.dp, 72.dp).graphicsLayer {
                rotationY = 90f * giro.value
                scaleX = 1f - 0.14f * giro.value
                scaleY = 1f - 0.14f * giro.value
            },
        )
    }
}

@Composable
private fun Tempos(momento: () -> Float, duracao: Long) {
    // Recompõe só quando o segundo muda, não a cada quadro.
    val passado by remember(duracao) { derivedStateOf { (momento() * duracao).toLong() / 1000 } }
    val eclipse by remember { derivedStateOf { momento() >= 0.8f && momento() < 0.89f } }
    // Em degraus, para não recompor a cada quadro.
    val aviso by remember { derivedStateOf { if (momento() > 0.89f) 0f else ((momento() - 0.72f) / 0.03f * 10).toInt().coerceIn(0, 10) / 10f } }
    val estilo = TextStyle(fontFamily = Texto, fontSize = 14.sp, color = Grimorio.Cinza, fontFeatureSettings = "tnum")
    Box(Modifier.fillMaxWidth()) {
        Text(formatTime(passado * 1000), Modifier.align(Alignment.CenterStart), style = estilo)
        if (aviso > 0f) {
            Text(
                if (eclipse) "✦ eclipse ✦" else "o eclipse se aproxima",
                Modifier.align(Alignment.Center).graphicsLayer { alpha = aviso },
                style = estilo.copy(fontStyle = FontStyle.Italic, color = Color(0xFFF0A060)),
            )
        }
        Text(
            "-" + formatTime((duracao - passado * 1000).coerceAtLeast(0)),
            Modifier.align(Alignment.CenterEnd),
            style = estilo,
        )
    }
}

private val CORES_DOS_ITENS = mapOf(
    'W' to 0xFFEEE5CF.toInt(), 'D' to 0xFF8D8576.toInt(), 'K' to 0xFF241A14.toInt(), 'G' to 0xFFD9B45C.toInt(),
    'g' to 0xFF8A6A2A.toInt(), 'R' to 0xFFB32A26.toInt(), 'P' to 0xFFE4D0A0.toInt(), 'Y' to 0xFFF0C96A.toInt(),
    'B' to 0xFF3A5A9A.toInt(),
)
private val DADO = listOf(
    "..............", "....WWWWWWWW..", "...WWWWWWWWDW.", "..WWWWWWWWDDW.", "..KKKKKKKKDDW.", "..KWKWWWWKDDW.",
    "..KWWWWWWKDDW.", "..KWWWKWWKDDW.", "..KWWWWWWKDD..", "..KWWWWKWKD...", "..KKKKKKKK....",
)
private val SERPENTE = listOf(
    "..............", ".....GGGG.....", "...GGggggGG...", "..Gg......gG..", "..Gg......gGG.", ".Gg........RGG",
    ".Gg.......GGG.", ".Gg........G..", "..Gg......gG..", "..Gg......gG..", "...GGggggGG...", ".....GGGG.....",
)
private val LIVROS = listOf(
    "..............", "...RRRRRRRR...", "..RYRRRRRRRP..", "...RRRRRRRR...", "..GGGGGGGGG...", ".GYGGGGGGGGP..",
    "..GGGGGGGGG...", "....BBBBBBBBB.", "...BYBBBBBBBP.", "....BBBBBBBBB.",
)

private val Apagado = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.25f) })

/** Uma casa do inventário: o item em pixel e o nome embaixo. */
@Composable
private fun Casa(rotulo: String, linhas: List<String>, ativa: Boolean, onClick: () -> Unit) {
    val item = remember(linhas) { pixels(linhas, CORES_DOS_ITENS) }
    val (pulo, pular) = rememberGesto(420)
    val moldura by animateColorAsState(if (ativa) Grimorio.OuroClaro else Color(0xFF8A6A2A), tween(250), label = "casa")
    Column(
        Modifier.width(62.dp).pressable(
            {
                pular()
                onClick()
            },
            label = rotulo,
            pressedScale = 0.86f,
            haptic = true,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(52.dp, 50.dp)
                .background(Color(0xFF19161C))
                .border(2.dp, moldura)
                .padding(2.dp)
                .border(2.dp, Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                Modifier.size(34.dp, (34f * item.height / item.width).dp).graphicsLayer {
                    val t = pulo.value
                    translationY = quadros(t, 0f to 0f, 0.35f to -8f, 0.7f to 1f, 1f to 0f).dp.toPx()
                    rotationZ = quadros(t, 0f to 0f, 0.35f to -10f, 0.7f to 6f, 1f to 0f)
                },
            ) {
                drawImage(
                    item,
                    dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                    alpha = if (ativa) 1f else 0.6f,
                    colorFilter = if (ativa) null else Apagado,
                    filterQuality = FilterQuality.None,
                )
            }
        }
        Text(
            rotulo,
            Modifier.padding(top = 3.dp),
            style = TextStyle(
                fontFamily = Titulo,
                fontSize = 10.sp,
                color = if (ativa) Color(0xFFF0C96A) else Color(0xFFE8DCC0),
                shadow = androidx.compose.ui.graphics.Shadow(Color.Black, Offset(0f, 2f)),
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun rotuloDoRepouso(acordaEm: Long, fimDaFaixa: Boolean): String {
    val minutos by produceState(0L, acordaEm) {
        while (acordaEm > 0) {
            value = ((acordaEm - System.currentTimeMillis()) / 60_000L + 1).coerceAtLeast(0)
            delay(15_000)
        }
        value = 0
    }
    return when {
        fimDaFaixa -> "Ao fim"
        acordaEm > 0 -> "$minutos min"
        else -> "Repouso"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SleepTimerDialog(onDismiss: () -> Unit) {
    val playback = LocalPlayback.current
    val active = playback.sleepAt > 0 || playback.sleepAtEndOfTrack
    val falta = rotuloDoRepouso(playback.sleepAt, playback.sleepAtEndOfTrack)

    @Composable
    fun option(text: String, minutes: Int) {
        Box(
            Modifier
                .pressable({
                    playback.setSleepTimer(minutes)
                    onDismiss()
                }, label = text, pressedScale = 0.94f, haptic = true)
                .molduraDeOuro()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, style = MaterialTheme.typography.bodyLarge)
        }
    }

    CaixaDoLivro(
        onDismissRequest = onDismiss,
        title = { Text("Parar de tocar em…") },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Vela(acesa = active, Modifier.size(96.dp, 112.dp))
                if (active) {
                    Text(
                        falta,
                        Modifier.padding(vertical = 6.dp),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Grimorio.OuroClaro,
                    )
                }
                FlowRow(
                    Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    listOf(15, 30, 45, 60, 90).forEach { option("$it min", it) }
                    option("Fim da música", SLEEP_END_OF_TRACK)
                    if (active) option("Desligar", 0)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fechar") } },
    )
}

/** A vela do temporizador: acesa enquanto ele conta. */
@Composable
private fun Vela(acesa: Boolean, modifier: Modifier) {
    val parada = LocalMotionReduced.current
    var quadro by remember { mutableIntStateOf(0) }
    LaunchedEffect(acesa, parada) {
        while (acesa && !parada) {
            delay(100)
            quadro++
        }
    }
    Canvas(modifier) {
        val ponto = size.width / 30f
        fun r(cor: Long, x: Int, y: Int, l: Int = 1, a: Int = 1) =
            drawRect(Color(cor), Offset((x - 15) * ponto, y * ponto), Size(l * ponto, a * ponto))
        // O prato e a cera.
        r(0xFFF0CF7A, 16, 32, 28, 2)
        r(0xFFA8782E, 20, 34, 20, 1)
        r(0xFFE8DCC0, 24, 14, 12, 18)
        r(0xFFFFF6DC, 24, 14, 3, 18)
        r(0xFFB8A68C, 32, 14, 4, 18)
        r(0xFFE8DCC0, 23, 15, 2, 7)
        r(0xFF2C1E18, 29, 11, 1, 3)
        if (acesa) {
            val balanco = if (quadro % 3 == 0) 1 else 0
            r(0xFFE86030, 29 + balanco, 1, 2, 2)
            r(0xFFE86030, 28 + balanco, 3, 4, 2)
            r(0xFFE86030, 27, 5, 6, 4)
            r(0xFFE86030, 28, 9, 4, 2)
            r(0xFFFFC468, 28, 5, 4, 5)
            r(0xFFFFEEBE, 29, 7, 2, 4)
        }
    }
}

private fun formatTime(ms: Long): String {
    val seconds = ms / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
