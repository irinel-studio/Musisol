package com.playerdemusica.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.playerdemusica.app.R
import com.playerdemusica.app.data.Track
import com.playerdemusica.app.data.countLabel
import com.playerdemusica.app.data.searchKey

private val NomeDaTela = TextStyle(fontFamily = Titulo, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Grimorio.Tinta)
private val Fraco = TextStyle(fontFamily = Texto, fontStyle = FontStyle.Italic, fontSize = 15.sp, color = Grimorio.TintaFraca)
private val Digitado = TextStyle(fontFamily = Texto, fontSize = 18.sp, color = Grimorio.Tinta)

/** Marcar músicas do aparelho para pôr numa lista; as que já estão nela não aparecem. */
@Composable
internal fun EscolherMusicas(
    lista: String,
    playlistId: Long,
    jaEstao: List<Track>,
    bottomPadding: PaddingValues,
    onFechar: () -> Unit,
) {
    val viewModel = LocalLibrary.current
    val library by viewModel.library.collectAsStateWithLifecycle()
    val foco = LocalFocusManager.current
    var busca by rememberSaveable { mutableStateOf("") }
    // Na ordem em que foram marcadas: é a ordem em que entram na lista.
    var marcadas by rememberSaveable { mutableStateOf(longArrayOf()) }
    BackHandler(onBack = onFechar)

    val disponiveis = remember(library, jaEstao, busca) {
        val atual = library ?: return@remember emptyList<Track>()
        val fora = jaEstao.mapTo(HashSet()) { it.id }
        val chave = busca.searchKey().trim()
        atual.searchIndex.filter { it.first.id !in fora && (chave.isEmpty() || it.second.contains(chave)) }
            .map { it.first }
    }
    val escolhidas = remember(marcadas) { marcadas.toHashSet() }

    Column(Modifier.fillMaxSize().padding(bottomPadding)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            PlainIconButton(R.drawable.ic_back, "Voltar", onClick = onFechar)
            Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                Text("Adicionar músicas", style = NomeDaTela)
                Text(lista, style = Fraco, maxLines = 1)
            }
        }
        Box(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(48.dp)
                .papel(RoundedCornerShape(Radii.card)).padding(horizontal = 14.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (busca.isEmpty()) Text("Procurar música ou artista", style = Fraco)
            BasicTextField(
                value = busca,
                onValueChange = { busca = it },
                singleLine = true,
                textStyle = Digitado,
                cursorBrush = SolidColor(Grimorio.OuroClaro),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { foco.clearFocus() }),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Procurar música ou artista" },
            )
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(top = 6.dp)) {
            if (disponiveis.isEmpty()) {
                item { Text("Nenhuma música para adicionar.", Modifier.padding(24.dp), style = Fraco) }
            }
            items(disponiveis, key = { it.id }) { faixa ->
                val marcada = faixa.id in escolhidas
                Row(
                    Modifier
                        .fillMaxWidth()
                        .pressable(
                            { marcadas = if (marcada) marcadas.filter { it != faixa.id }.toLongArray() else marcadas + faixa.id },
                            label = faixa.title,
                            pressedScale = 0.97f,
                        )
                        .semantics { selected = marcada }
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    CapaEmoldurada(faixa, 50.dp)
                    TwoLines(faixa.title, faixa.artist ?: "Artista desconhecido", Modifier.weight(1f))
                    Box(
                        Modifier.size(30.dp).molduraDeOuro(if (marcada) Grimorio.Rubrica else Grimorio.Campo),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (marcada) Text("✓", style = NomeDaTela.copy(fontSize = 16.sp, color = Grimorio.OuroClaro))
                    }
                }
            }
        }
        PillButton(
            if (marcadas.isEmpty()) "Toque nas músicas" else "Adicionar ${countLabel(marcadas.size)}",
            null,
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            primary = marcadas.isNotEmpty(),
        ) {
            if (marcadas.isNotEmpty()) {
                viewModel.addToPlaylist(playlistId, marcadas.toList())
                onFechar()
            }
        }
    }
}
