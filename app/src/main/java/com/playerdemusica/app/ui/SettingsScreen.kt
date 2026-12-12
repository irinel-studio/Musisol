package com.playerdemusica.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.playerdemusica.app.R
import com.playerdemusica.app.data.AppPrefs
import com.playerdemusica.app.data.AppSettings.Ajuste
import com.playerdemusica.app.data.Effects
import com.playerdemusica.app.data.EqCurves
import com.playerdemusica.app.data.EqSettings
import com.playerdemusica.app.data.Library
import com.playerdemusica.app.data.ReduceMotion
import com.playerdemusica.app.data.ReplayGainMode
import com.playerdemusica.app.data.searchKey
import java.util.Locale
import kotlin.math.roundToInt

private val Tinta = Grimorio.Tinta
private val Rubrica = Grimorio.Rubrica
private val TituloOpcao = TextStyle(fontFamily = Texto, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Tinta)
private val Ajuda = TextStyle(fontFamily = Texto, fontSize = 14.sp, color = Grimorio.TintaFraca)
private val Cabeca = TextStyle(fontFamily = Titulo, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Rubrica)

private val PALETA_CAPITULOS = mapOf(
    'K' to 0xFF2A190E.toInt(), 'G' to 0xFFA9802F.toInt(), 'R' to 0xFFB32A26.toInt(),
    'W' to 0xFFF3E6C4.toInt(), 'B' to 0xFF3A5A9A.toInt(), 'Y' to 0xFFF0C96A.toInt(),
)

private enum class Capitulos(val titulo: String, val resumo: String, val desenho: List<String>) {
    Reproducao(
        "Reprodução", "Anterior, passagens e velocidade",
        listOf("......GGGGG...", "......GGGGGG..", "......G....G..", "......G....G..", "......G.......", "......G.......", "..GGG.G.......", ".GGGGGG.......", ".GGGGG........", "..GGG........."),
    ),
    Som(
        "Som", "Equalizador, graves e volume",
        listOf("..............", ".....KK...K...", "....KKK....K..", "KKKKKKK..K..K.", "KKKKKKK...K.K.", "KKKKKKK...K.K.", "KKKKKKK..K..K.", "....KKK....K..", ".....KK...K..."),
    ),
    Fone(
        "Fone e carro", "Conectar, desconectar e ligações",
        listOf("....KKKKKK....", "..KK......KK..", ".K..........K.", ".K..........K.", ".K..........K.", "KRR........RRK", "KRR........RRK", "KRR........RRK", ".RR........RR."),
    ),
    Sono(
        "Sono e descanso", "Temporizador e horários",
        listOf("...YYYYYYYY...", "....WYYYYW....", ".....WYYW.....", "......WW......", "......YW......", ".....W.YW.....", "....W.YY.W....", "....WYYYYW....", "...YYYYYYYY..."),
    ),
    Biblioteca(
        "Biblioteca", "O que aparece no grimório",
        listOf("...RRRRRRRR...", "..RYRRRRRRRW..", "...RRRRRRRR...", "..GGGGGGGGG...", ".GYGGGGGGGGW..", "..GGGGGGGGG...", "....BBBBBBBBB.", "...BYBBBBBBBW.", "....BBBBBBBBB."),
    ),
    Aparencia(
        "Aparência e gestos", "Cenário, movimento e toques",
        listOf("....KKKKKK....", "..KKWWWWWWKK..", ".KWWWBBBBWWWK.", "KWWWBKKKKBWWWK", ".KWWWBBBBWWWK.", "..KKWWWWWWKK..", "....KKKKKK...."),
    ),
    Privacidade(
        "Dados e privacidade", "Internet e o que o app guarda",
        listOf(".....KKKK.....", "....K....K....", "....K....K....", "...GGGGGGGG...", "...GGGKKGGG...", "...GGGKKGGG...", "...GGGGGGGG...", "...GGGGGGGG..."),
    ),
}

/** Uma opção: título, explicação, palavras extras para a busca e o controle. */
private class Opcao(
    val capitulo: Capitulos,
    val titulo: String,
    val ajuda: String = "",
    val palavras: String = "",
    /** Chave: o controle fica na mesma linha do título. */
    val chave: Pair<Boolean, (Boolean) -> Unit>? = null,
    val controle: (@Composable () -> Unit)? = null,
)

/** Os ajustes são mais um livro: um sumário e sete capítulos, com busca no alto. */
@Composable
fun SettingsScreen(library: Library, startAtSound: Boolean, onBack: () -> Unit) {
    var aberto by rememberSaveable { mutableStateOf(if (startAtSound) Capitulos.Som else null) }
    var busca by rememberSaveable { mutableStateOf("") }

    fun voltar() {
        when {
            busca.isNotEmpty() -> busca = ""
            aberto != null && !startAtSound -> aberto = null
            else -> onBack()
        }
    }
    BackHandler(onBack = ::voltar)

    val opcoes = opcoes(library)
    val chave = busca.searchKey().trim()
    val capitulo = aberto
    val visiveis = when {
        chave.isNotEmpty() -> opcoes.filter {
            "${it.titulo} ${it.ajuda} ${it.palavras} ${it.capitulo.titulo}".searchKey().contains(chave)
        }
        capitulo != null -> opcoes.filter { it.capitulo == capitulo }
        else -> emptyList()
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PlainIconButton(R.drawable.ic_back, "Voltar", tint = Tinta, onClick = ::voltar)
            Text(
                if (chave.isEmpty()) capitulo?.titulo ?: "Ajustes" else "Ajustes",
                Modifier.weight(1f),
                style = Cabeca,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
            Spacer(Modifier.width(44.dp))
        }
        Box(
            Modifier.fillMaxWidth().padding(vertical = 6.dp).height(44.dp).papel(Ogival).padding(horizontal = 14.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (busca.isEmpty()) Text("Buscar nos ajustes", style = Ajuda.copy(fontStyle = FontStyle.Italic, fontSize = 16.sp))
            BasicTextField(
                value = busca,
                onValueChange = { busca = it },
                singleLine = true,
                textStyle = TituloOpcao.copy(fontWeight = FontWeight.Normal),
                cursorBrush = SolidColor(Rubrica),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Buscar nos ajustes" },
            )
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = 32.dp)) {
            if (chave.isEmpty() && capitulo == null) {
                items(Capitulos.entries) { item -> Sumario(item) { aberto = item } }
            } else {
                if (visiveis.isEmpty()) {
                    item {
                        Text(
                            "Nada encontrado para \"${busca.trim()}\".",
                            Modifier.fillMaxWidth().padding(top = 24.dp),
                            style = Ajuda.copy(fontSize = 16.sp),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                items(visiveis, key = { "${it.capitulo} ${it.titulo}" }) { Linha(it) }
            }
        }
    }
}

private val Ogival = androidx.compose.foundation.shape.RoundedCornerShape(Radii.card)

@Composable
private fun Sumario(capitulo: Capitulos, onClick: () -> Unit) {
    val desenho: ImageBitmap = remember(capitulo) { pixels(capitulo.desenho, PALETA_CAPITULOS) }
    Row(
        Modifier.fillMaxWidth().height(70.dp).pressable(onClick, label = capitulo.titulo, pressedScale = 0.98f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Pixel(desenho, Modifier.size(36.dp, (36f * desenho.height / desenho.width).dp))
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(capitulo.titulo, style = Cabeca.copy(fontSize = 17.sp, color = Tinta), maxLines = 1)
            Text(capitulo.resumo, style = Ajuda.copy(fontStyle = FontStyle.Italic), maxLines = 1)
        }
        Text("›", style = TituloOpcao.copy(fontSize = 28.sp, color = Rubrica))
    }
    Divisor()
}

@Composable
private fun Divisor() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Tinta.copy(alpha = 0.22f)))
}

@Composable
private fun Linha(opcao: Opcao) {
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(opcao.titulo, style = TituloOpcao)
                if (opcao.ajuda.isNotEmpty()) Text(opcao.ajuda, style = Ajuda)
            }
            val chave = opcao.chave
            if (chave != null) {
                Spacer(Modifier.width(10.dp))
                Chave(chave.first, opcao.titulo, chave.second)
            }
        }
        opcao.controle?.let {
            Spacer(Modifier.height(8.dp))
            it()
        }
    }
    Divisor()
}

private fun DrawScope.losango(centro: Offset, lado: Float, cor: Color) {
    rotate(45f, centro) {
        drawRect(cor, Offset(centro.x - lado / 2, centro.y - lado / 2), Size(lado, lado))
    }
}

/** Uma chave de ferrolho: o losango desliza e acende. */
@Composable
private fun Chave(ligada: Boolean, rotulo: String, onMudar: (Boolean) -> Unit) {
    val posicao by animateFloatAsState(if (ligada) 1f else 0f, Motion3.bouncy(), label = "chave")
    Box(
        Modifier
            .size(52.dp, 40.dp)
            .pressable({ onMudar(!ligada) }, label = "$rotulo: ${if (ligada) "ligado" else "desligado"}", role = Role.Switch, haptic = true),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(52.dp, 26.dp)
                .background(if (ligada) Rubrica.copy(alpha = 0.22f) else Tinta.copy(alpha = 0.12f))
                .border(2.dp, Tinta),
        )
        Canvas(Modifier.size(52.dp, 26.dp)) {
            val x = 13.dp.toPx() + 26.dp.toPx() * posicao
            losango(Offset(x, size.height / 2), 14.dp.toPx(), if (ligada) Color(0xFFB3261F) else Color(0xFF6B5B48))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Fichas(opcoes: List<T>, escolhida: T, nome: (T) -> String, onEscolher: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        opcoes.forEach { opcao ->
            val ativa = opcao == escolhida
            Box(
                Modifier.pressable({ onEscolher(opcao) }, label = nome(opcao), pressedScale = 0.92f, haptic = true),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    nome(opcao),
                    Modifier
                        .background(if (ativa) Rubrica else Color.Transparent)
                        .border(1.dp, if (ativa) Rubrica else Tinta.copy(alpha = 0.55f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    style = TituloOpcao.copy(
                        fontWeight = FontWeight.Normal,
                        fontSize = 15.sp,
                        color = if (ativa) Color(0xFFF3E6C4) else Tinta,
                    ),
                )
            }
        }
    }
}

/** Barra com um losango dourado; [valor] e o resultado em números inteiros de [faixa]. */
@Composable
private fun Regua(valor: Int, faixa: IntRange, rotulo: (Int) -> String, onSalvar: (Int) -> Unit) {
    var atual by remember(valor) { mutableFloatStateOf(valor.toFloat()) }
    val salvar by rememberUpdatedState(onSalvar)
    val tamanho = (faixa.last - faixa.first).toFloat()
    Column {
        Text(rotulo(atual.roundToInt()), Modifier.fillMaxWidth(), style = Cabeca.copy(fontSize = 14.sp), textAlign = TextAlign.End)
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(40.dp)
                .semantics { contentDescription = rotulo(atual.roundToInt()) }
                .pointerInput(faixa) {
                    fun de(x: Float) = faixa.first + (x / size.width).coerceIn(0f, 1f) * tamanho
                    detectTapGestures {
                        atual = de(it.x)
                        salvar(atual.roundToInt())
                    }
                }
                .pointerInput(faixa) {
                    fun de(x: Float) = faixa.first + (x / size.width).coerceIn(0f, 1f) * tamanho
                    detectHorizontalDragGestures(onDragEnd = { salvar(atual.roundToInt()) }) { mudanca, _ ->
                        atual = de(mudanca.position.x)
                    }
                },
        ) {
            val meio = size.height / 2
            val x = (atual - faixa.first) / tamanho * size.width
            drawRect(Tinta.copy(alpha = 0.33f), Offset(0f, meio - 2.dp.toPx()), Size(size.width, 4.dp.toPx()))
            drawRect(Rubrica, Offset(0f, meio - 2.dp.toPx()), Size(x, 4.dp.toPx()))
            losango(Offset(x, meio), 16.dp.toPx(), Tinta)
            losango(Offset(x, meio), 11.dp.toPx(), Color(0xFFB9954A))
        }
    }
}

/** Dez faixas: passar o dedo por cima desenha a curva. */
@Composable
private fun DezFaixas(eq: EqSettings, onSalvar: (List<Int>) -> Unit) {
    var curva by remember(eq) { mutableStateOf(EqCurves.curva(eq.preset, eq.mine).takeIf { eq.preset < EqCurves.nomes.lastIndex } ?: eq.levels) }
    val salvar by rememberUpdatedState(onSalvar)
    Column {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(140.dp)
                .semantics { contentDescription = "Equalizador de dez faixas" }
                .pointerInput(eq) {
                    awaitEachGesture {
                        fun marcar(ponto: Offset) {
                            val faixa = (ponto.x / size.width * 10).toInt().coerceIn(0, 9)
                            val nivel = ((0.5f - ponto.y / size.height) * 2 * EqCurves.LIMITE).roundToInt()
                                .coerceIn(-EqCurves.LIMITE, EqCurves.LIMITE)
                            curva = curva.toMutableList().also { it[faixa] = nivel }
                        }
                        val toque = awaitFirstDown()
                        toque.consume()
                        marcar(toque.position)
                        while (true) {
                            val mudanca = awaitPointerEvent().changes.firstOrNull { it.id == toque.id } ?: break
                            mudanca.consume()
                            if (!mudanca.pressed) break
                            marcar(mudanca.position)
                        }
                        salvar(curva)
                    }
                },
        ) {
            val largura = size.width / 10
            val margem = 8.dp.toPx()
            val alto = size.height - margem * 2
            drawRect(Tinta.copy(alpha = 0.2f), Offset(0f, size.height / 2), Size(size.width, 1.dp.toPx()))
            curva.forEachIndexed { i, nivel ->
                val x = largura * i + largura / 2
                val y = margem + alto * (0.5f - nivel / (2f * EqCurves.LIMITE))
                drawRect(Tinta.copy(alpha = 0.33f), Offset(x - 2.dp.toPx(), margem), Size(4.dp.toPx(), alto))
                losango(Offset(x, y), 15.dp.toPx(), Tinta)
                losango(Offset(x, y), 10.dp.toPx(), Rubrica)
            }
        }
        Row(Modifier.fillMaxWidth()) {
            EqCurves.frequencias.forEach {
                Text(it, Modifier.weight(1f), style = Ajuda.copy(fontSize = 11.sp), textAlign = TextAlign.Center, maxLines = 1)
            }
        }
    }
}

@Composable
private fun Botao(texto: String, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
            .pressable(onClick, label = texto, haptic = true)
            .border(1.dp, Tinta.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(texto, style = Cabeca.copy(fontSize = 14.sp))
    }
}

private fun velocidade(valor: Int): String =
    String.format(Locale.ROOT, "%.2f", valor / 100f).trimEnd('0').trimEnd('.').replace('.', ',') + "×"

private fun comSinal(valor: Int) = if (valor > 0) "+$valor" else "$valor"

/** Todas as opções. A ordem aqui é a ordem na página. */
@Composable
private fun opcoes(library: Library): List<Opcao> {
    val viewModel = LocalLibrary.current
    val playback = LocalPlayback.current
    val context = LocalContext.current
    val prefs: AppPrefs by viewModel.prefs.collectAsStateWithLifecycle()
    val progresso by viewModel.lookupProgress.collectAsStateWithLifecycle()
    var apagar by remember { mutableStateOf(false) }

    val pastaDeLetras = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) {
        if (it != null) viewModel.setLyricsFolder(it)
    }
    val guardar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        if (it != null) viewModel.backup(it)
    }
    val restaurar = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) viewModel.restore(it)
    }

    if (apagar) {
        CaixaDoLivro(
            onDismissRequest = { apagar = false },
            title = { Text("Apagar as contagens?") },
            text = { Text("\"Mais tocadas\" e \"Recentes\" recomeçam do zero. Favoritas e listas continuam. Não dá para desfazer.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        apagar = false
                        viewModel.clearPlayStats()
                    },
                ) { Text("Apagar") }
            },
            dismissButton = { TextButton(onClick = { apagar = false }) { Text("Cancelar") } },
        )
    }

    fun chave(valor: Boolean, mudar: (Boolean) -> Unit) = valor to mudar

    val r = Capitulos.Reproducao
    val s = Capitulos.Som
    val f = Capitulos.Fone
    val z = Capitulos.Sono
    val b = Capitulos.Biblioteca
    val a = Capitulos.Aparencia
    val d = Capitulos.Privacidade

    return listOf(
        Opcao(r, "Passagem suave", "O volume desce no fim e sobe na próxima.", "fade transicao crossfade") {
            Fichas(listOf(0, 2, 4, 6, 8), prefs.fadeSeconds, { if (it == 0) "Não" else "$it s" }, viewModel::setFadeSeconds)
        },
        Opcao(r, "Anterior reinicia a música", "Depois deste tempo, volta ao começo.", "voltar") {
            Fichas(listOf(0, 3, 5, 10), prefs.previousRestartSeconds, { if (it == 0) "Nunca" else "$it s" }, viewModel::setPreviousRestartSeconds)
        },
        Opcao(r, "Voltar dentro da música", "Nos botões da notificação e do fone.", "retroceder pular segundos") {
            Fichas(listOf(5, 10, 15, 30), prefs.seekBackSeconds, { "$it s" }, viewModel::setSeekBackSeconds)
        },
        Opcao(r, "Avançar dentro da música", "Nos botões da notificação e do fone.", "adiantar pular segundos") {
            Fichas(listOf(5, 10, 15, 30), prefs.seekForwardSeconds, { "$it s" }, viewModel::setSeekForwardSeconds)
        },
        Opcao(r, "Velocidade", palavras = "rapido lento ritmo") {
            Regua((prefs.playbackSpeed * 100).roundToInt(), 50..200, ::velocidade) {
                viewModel.setPlaybackSpeed((it / 5) * 5 / 100f)
            }
        },
        Opcao(r, "Tom", "Muda sem mexer na velocidade.", "semitom afinacao") {
            Regua(prefs.pitchSemitones, -6..6, { if (it == 0) "normal" else comSinal(it) }, viewModel::setPitchSemitones)
        },
        Opcao(
            r, "Pausar e tocar suave", "O volume desce e sobe em vez de cortar.", "fade transicao",
            chave = chave(prefs.softPause) { viewModel.set(Ajuste.SOFT_PAUSE, it) },
        ),
        Opcao(
            r, "Parar ao fechar o app", "Ao tirar dos recentes, a música para.", "encerrar segundo plano",
            chave = chave(prefs.stopOnClose) { viewModel.set(Ajuste.STOP_ON_CLOSE, it) },
        ),
        Opcao(
            r, "Continuar quando a fila acabar", "Toca outras da mesma pasta.",
            chave = chave(prefs.autoContinue) { viewModel.set(Ajuste.AUTO_CONTINUE, it) },
        ),
        Opcao(
            r, "Pular silêncios", "Corta o vazio no começo e no fim.",
            chave = chave(prefs.skipSilence) { viewModel.set(Ajuste.SKIP_SILENCE, it) },
        ),
        Opcao(r, "Repetir só um trecho", "No player, segure a lâmina para marcar o começo, de novo para o fim, e mais uma vez para soltar.", "ab loop"),
        Opcao(
            r, "Continuar áudios longos", "Com mais de 10 minutos, volta de onde parou.", "podcast audiolivro",
            chave = chave(prefs.longResume) { viewModel.set(Ajuste.LONG_RESUME, it) },
        ),
        Opcao(r, "Não parar com a tela apagada", "No HyperOS, use \"Sem restrições\" e \"Início automático\".", "bateria segundo plano") {
            Botao("Abrir ajustes do app") {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        },

        Opcao(s, "Volume além do máximo", "Muito alto distorce e pode ferir o ouvido.", "reforco aumentar alto") {
            Regua(prefs.boost, 0..100, { "${100 + it}%" }) { viewModel.set(Ajuste.BOOST, it) }
        },
        Opcao(
            s, "Proteger contra estouro", "Segura os picos quando o volume passa do normal.", "limitador",
            chave = chave(prefs.limiter) { viewModel.set(Ajuste.LIMITER, it) },
        ),
        Opcao(s, "Equalizador", palavras = "eq", chave = chave(prefs.eq.enabled) { viewModel.setEq(prefs.eq.copy(enabled = it)) }),
        Opcao(s, "Dez faixas", "Arraste o dedo por cima para desenhar o som.", "equalizador graves agudos bandas") {
            // Mexer numa faixa liga o equalizador e passa a ser o "Meu".
            DezFaixas(prefs.eq) {
                viewModel.setEq(prefs.eq.copy(enabled = true, preset = EqCurves.nomes.lastIndex, levels = it))
            }
        },
        Opcao(s, "Ajuste pronto", palavras = "preset rock pop voz grave equalizador") {
            Fichas(EqCurves.nomes.indices.toList(), prefs.eq.preset, { EqCurves.nomes[it] }) {
                viewModel.setEq(prefs.eq.copy(enabled = true, preset = it, levels = EqCurves.curva(it, prefs.eq.mine)))
            }
        },
        Opcao(s, "Salvar como Meu", "Guarda a curva de agora.", "equalizador") {
            Botao("Guardar curva") {
                val atual = EqCurves.curva(prefs.eq.preset, prefs.eq.levels)
                viewModel.setEq(prefs.eq.copy(mine = atual, levels = atual, preset = EqCurves.nomes.lastIndex))
            }
        },
        Opcao(s, "Pré-amplificador", palavras = "ganho") {
            Regua(prefs.preamp, -12..12, { "${comSinal(it)} dB" }) { viewModel.set(Ajuste.PREAMP, it) }
        },
        Opcao(s, "Reforço de graves", palavras = "bass") {
            Regua(prefs.bass, 0..100, { "$it%" }) { viewModel.set(Ajuste.BASS, it) }
        },
        Opcao(s, "Agudos", palavras = "treble brilho") {
            Regua(prefs.treble, 0..100, { "$it%" }) { viewModel.set(Ajuste.TREBLE, it) }
        },
        Opcao(s, "Ambiente", "Eco de sala.", "reverb") {
            Fichas(listOf(0, 1, 2, 3), prefs.reverb, { listOf("Não", "Sala", "Salão", "Catedral")[it] }) {
                viewModel.set(Ajuste.REVERB, it)
            }
        },
        Opcao(s, "Som mais aberto", "Para fones. Alguns aparelhos ignoram.", "virtualizador estereo") {
            Regua(prefs.wide, 0..100, { "$it%" }) { viewModel.set(Ajuste.WIDE, it) }
        },
        Opcao(s, "Nivelar volume", "Usa o ganho gravado nas músicas; só abaixa as altas.", "replaygain normalizar") {
            Fichas(ReplayGainMode.entries, prefs.replayGain, { it.label }, viewModel::setReplayGain)
        },
        Opcao(s, "Equilíbrio dos lados", palavras = "balanco esquerda direita") {
            Regua(prefs.balance, -100..100, { if (it == 0) "centro" else (if (it < 0) "Esq. " else "Dir. ") + kotlin.math.abs(it) }) {
                viewModel.set(Ajuste.BALANCE, it)
            }
        },
        Opcao(
            s, "Som mono", "Os dois lados iguais, para um fone só.",
            chave = chave(prefs.mono) { viewModel.set(Ajuste.MONO, it) },
        ),

        Opcao(
            f, "Voltar a tocar ao conectar o fone", "Se a pausa veio de tirar o fone, em até 10 minutos.", "bluetooth carro",
            chave = chave(prefs.resumeOnHeadset, viewModel::setResumeOnHeadset),
        ),
        Opcao(
            f, "Pausar ao tirar o fone", palavras = "desconectar bluetooth",
            chave = chave(prefs.pauseOnUnplug) { viewModel.set(Ajuste.PAUSE_ON_UNPLUG, it) },
        ),
        Opcao(
            f, "Voltar depois de uma ligação", "Também vale para avisos de outros apps.", "chamada telefone",
            chave = chave(prefs.resumeAfterCall) { viewModel.set(Ajuste.RESUME_AFTER_CALL, it) },
        ),

        Opcao(z, "Parar depois de", palavras = "temporizador dormir sono timer") {
            val atual = when {
                playback.sleepAtEndOfTrack -> com.playerdemusica.app.playback.SLEEP_END_OF_TRACK
                playback.sleepAt > 0 -> null
                playback.sleepTracks > 0 -> null
                else -> 0
            }
            Fichas(
                listOf(0, 15, 30, 45, 60, 90, com.playerdemusica.app.playback.SLEEP_END_OF_TRACK),
                atual,
                {
                    when (it) {
                        0 -> "Não"
                        com.playerdemusica.app.playback.SLEEP_END_OF_TRACK -> "Fim da música"
                        else -> "$it min"
                    }
                },
            ) { playback.setSleepTimer(it ?: 0) }
            if (playback.sleepAt > 0) Text("Temporizador ligado.", style = Ajuda)
        },
        Opcao(z, "Parar depois de quantas músicas", palavras = "temporizador dormir") {
            Fichas(listOf(0, 1, 3, 5, 10), playback.sleepTracks, { if (it == 0) "Não" else "$it" }) {
                if (it == 0) playback.setSleepTimer(0) else playback.sleepAfter(it)
            }
        },
        Opcao(
            z, "Baixar o volume aos poucos", "No último minuto antes de parar.",
            chave = chave(prefs.sleepFade) { viewModel.set(Ajuste.SLEEP_FADE, it) },
        ),
        Opcao(
            z, "Chacoalhar dá mais 15 minutos", "Só com o temporizador de tempo ligado.", "agitar balancar",
            chave = chave(prefs.sleepShake) { viewModel.set(Ajuste.SLEEP_SHAKE, it) },
        ),

        Opcao(b, "Ignorar áudios menores que", "Toques e notas de voz ficam de fora.", "duracao curto") {
            Fichas(listOf(0, 15, 30, 60), library.filters.minSeconds, { if (it == 0) "Não" else "$it s" }, viewModel::setMinSeconds)
        },
        Opcao(
            b, "Esconder áudios de conversa", "WhatsApp, Telegram e gravações.", "ocultar voz",
            chave = chave(library.filters.hideVoiceFolders, viewModel::setHideVoiceFolders),
        ),
        Opcao(b, "Pastas exibidas", "Desligue uma pasta para tirá-la do livro.", "ocultar esconder") {
            Column {
                library.allFolders.forEach { pasta ->
                    val nome = pasta.ifEmpty { "Armazenamento" }
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(nome, Modifier.weight(1f).padding(end = 10.dp), style = Ajuda.copy(color = Tinta, fontSize = 16.sp))
                        Chave(pasta !in library.filters.hiddenFolders, nome) { viewModel.setFolderHidden(pasta, !it) }
                    }
                }
            }
        },
        Opcao(b, "Ordem das canções", palavras = "ordenar titulo artista novas") {
            Fichas(Ordem.entries, Ordem.entries.getOrElse(prefs.songOrder) { Ordem.Titulo }, { it.rotulo }) {
                viewModel.set(Ajuste.SONG_ORDER, it.ordinal)
            }
        },
        Opcao(
            b, "Buscar capas e nomes no Wi-Fi", "Completa as músicas novas sozinho.", "automatico internet",
            chave = chave(prefs.autoLookupOnWifi, viewModel::setAutoLookup),
        ),
        Opcao(b, "Buscar capas e nomes agora", "Consulta serviços online para as músicas incompletas.", "metadados artista album") {
            if (progresso.running) {
                Column {
                    Text("Buscando ${progresso.done} de ${progresso.total} · ${progresso.updated} corrigidas", style = Ajuda)
                    Spacer(Modifier.height(6.dp))
                    Botao("Parar", viewModel::cancelLibraryLookup)
                }
            } else {
                Column {
                    if (progresso.total > 0) Text("Última busca: ${progresso.updated} de ${progresso.total} corrigidas", style = Ajuda)
                    Botao("Buscar agora", viewModel::startLibraryLookup)
                }
            }
        },
        Opcao(b, "Gravar correções nos arquivos", "Copia as correções para as tags. O Android pede confirmação.", "metadados salvar") {
            Botao("Gravar", viewModel::writeAllEdits)
        },
        Opcao(b, "Pasta de letras", "Arquivos .lrc.", "lyrics") {
            Botao(if (prefs.lyricsFolder == null) "Escolher pasta" else "Trocar pasta") { pastaDeLetras.launch(null) }
        },
        Opcao(b, "Reler a biblioteca", "Se uma música nova não apareceu.", "atualizar recarregar escanear") {
            Botao("Reler agora", viewModel::rescan)
        },
        Opcao(b, "Guardar minhas listas", "Um arquivo com as listas e favoritas.", "backup copia exportar") {
            Botao("Guardar cópia") { guardar.launch("musisol-listas.json") }
        },
        Opcao(b, "Trazer listas de volta", "Lê uma cópia guardada sem apagar nada.", "backup restaurar importar") {
            Botao("Abrir cópia") { restaurar.launch(arrayOf("application/json", "application/octet-stream")) }
        },

        Opcao(a, "Paisagem se mexe com o som", palavras = "efeitos ondas chamas visualizador") {
            Fichas(Effects.entries, prefs.effectsChoice, { it.label }, viewModel::setEffects)
        },
        Opcao(a, "Atraso da paisagem", "Aumente se o fone Bluetooth atrasar.", "latencia sincronia") {
            Regua(prefs.visualizerDelayMs, 0..1000, { "$it ms" }, viewModel::setVisualizerDelay)
        },
        Opcao(a, "Animações", "Em Poucas, os cenários ficam parados. Bom para telefone fraco.", "animacao cenario desempenho lento") {
            Fichas(listOf(0, 1, 2), prefs.animations, { listOf("Completas", "Poucas", "Nenhuma")[it] }) {
                viewModel.set(Ajuste.ANIMATIONS, it)
            }
        },
        Opcao(a, "Reduzir movimento", "Desliga as animações da tela e a capa de abertura.", "animacao acessibilidade") {
            Fichas(ReduceMotion.entries, prefs.reduceMotion, { it.label }, viewModel::setReduceMotion)
        },
        Opcao(
            a, "Deslizar a gravura troca de música", "Para os lados, no player.", "gesto arrastar",
            chave = chave(prefs.swipeSong) { viewModel.set(Ajuste.SWIPE_SONG, it) },
        ),
        Opcao(
            a, "Dois toques na gravura favoritam", palavras = "gesto favorita",
            chave = chave(prefs.doubleTapFavorite) { viewModel.set(Ajuste.DOUBLE_TAP_FAVORITE, it) },
        ),
        Opcao(
            a, "Manter a tela acesa no player", palavras = "apagar bloquear",
            chave = chave(prefs.keepAwake) { viewModel.set(Ajuste.KEEP_AWAKE, it) },
        ),
        Opcao(
            a, "Abrir o livro ao iniciar", "A capa de couro se abre quando o app é aberto.", "capa abertura",
            chave = chave(prefs.coverOnStart) {
                context.getSharedPreferences("grimorio", Context.MODE_PRIVATE).edit().putBoolean("capa", it).apply()
                viewModel.set(Ajuste.COVER_ON_START, it)
            },
        ),

        Opcao(
            d, "Permitir busca na internet", "Capas, nomes e letras. Só quando você pedir ou no Wi-Fi.", "online privacidade",
            chave = chave(prefs.online) { viewModel.set(Ajuste.ONLINE, it) },
        ),
        Opcao(
            d, "Contar quantas vezes ouvi", "Usado em Mais tocadas. Fica no celular.", "estatisticas",
            chave = chave(prefs.countPlays) { viewModel.set(Ajuste.COUNT_PLAYS, it) },
        ),
        Opcao(d, "Apagar contagens", "Favoritas e listas continuam.", "zerar estatisticas") {
            Botao("Apagar contagens") { apagar = true }
        },
    )
}
