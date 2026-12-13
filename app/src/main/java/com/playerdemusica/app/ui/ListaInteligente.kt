package com.playerdemusica.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.playerdemusica.app.R
import com.playerdemusica.app.data.Library
import com.playerdemusica.app.data.SmartList
import com.playerdemusica.app.data.SmartPlays
import com.playerdemusica.app.data.SmartSort
import com.playerdemusica.app.data.applySmartList
import com.playerdemusica.app.data.countLabel

private val NomeDaTela = TextStyle(fontFamily = Titulo, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Grimorio.Tinta)
private val Contagem = TextStyle(fontFamily = Texto, fontStyle = FontStyle.Italic, fontSize = 15.sp, color = Grimorio.TintaFraca)
private val Pergunta = TextStyle(fontFamily = Texto, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Grimorio.Tinta)

private val Rascunho = listSaver<SmartList, Any>(
    save = {
        listOf(it.id, it.name, it.idleDays, it.plays, it.addedDays, it.genre.orEmpty(), it.onlyFavorites, it.sort, it.maxSize)
    },
    restore = {
        SmartList(
            it[0] as Long, it[1] as String, it[2] as Int, it[3] as Int, it[4] as Int,
            (it[5] as String).ifEmpty { null }, it[6] as Boolean, it[7] as Int, it[8] as Int,
        )
    },
)

/** Criar ou mudar uma lista inteligente: a regra é escolhida tocando nas fichas. */
@Composable
internal fun EditorDeLista(library: Library, inicial: SmartList, onFechar: () -> Unit) {
    val viewModel = LocalLibrary.current
    var regra by rememberSaveable(inicial.id, stateSaver = Rascunho) { mutableStateOf(inicial) }
    val quantas = remember(library, regra.copy(name = "")) {
        applySmartList(regra, library.songs, library.plays, library.favoriteIds, System.currentTimeMillis()).size
    }
    val generos = remember(library) { library.songs.mapNotNull { it.genre }.distinct().sorted() }
    BackHandler(onBack = onFechar)

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            PlainIconButton(R.drawable.ic_back, "Voltar", onClick = onFechar)
            Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                Text(if (inicial.id == 0L) "Nova lista inteligente" else "Mudar a regra", style = NomeDaTela)
                Text(if (quantas == 1) "1 música se encaixa" else "${countLabel(quantas)} se encaixam", style = Contagem)
            }
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                Modifier.fillMaxWidth().height(48.dp).papel(RoundedCornerShape(Radii.card)).padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (regra.name.isEmpty()) Text("Nome da lista", style = Contagem)
                BasicTextField(
                    value = regra.name,
                    onValueChange = { regra = regra.copy(name = it) },
                    singleLine = true,
                    textStyle = Pergunta.copy(fontWeight = FontWeight.Normal),
                    cursorBrush = SolidColor(Grimorio.OuroClaro),
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Nome da lista" },
                )
            }
            Escolha(
                "Não ouço há", listOf(0, 7, 30, 90), regra.idleDays,
                { when (it) { 0 -> "Tanto faz"; 7 -> "1 semana"; 30 -> "1 mês"; else -> "3 meses" } },
            ) { regra = regra.copy(idleDays = it) }
            Escolha(
                "Quantas vezes já ouvi", SmartPlays.entries, SmartPlays.entries.getOrElse(regra.plays) { SmartPlays.Any },
                { it.label },
            ) { regra = regra.copy(plays = it.ordinal) }
            Escolha(
                "Chegou ao celular", listOf(0, 7, 30), regra.addedDays,
                { when (it) { 0 -> "Tanto faz"; 7 -> "Nesta semana"; else -> "Neste mês" } },
            ) { regra = regra.copy(addedDays = it) }
            if (generos.isNotEmpty()) {
                Escolha("Gênero", listOf("") + generos, regra.genre.orEmpty(), { it.ifEmpty { "Todos" } }) {
                    regra = regra.copy(genre = it.ifEmpty { null })
                }
            }
            Escolha("Só favoritas", listOf(false, true), regra.onlyFavorites, { if (it) "Sim" else "Não" }) {
                regra = regra.copy(onlyFavorites = it)
            }
            Escolha("Ordem", SmartSort.entries, SmartSort.entries.getOrElse(regra.sort) { SmartSort.Random }, { it.label }) {
                regra = regra.copy(sort = it.ordinal)
            }
            Escolha("Tamanho", listOf(25, 50, 100, 0), regra.maxSize, { if (it == 0) "Todas" else "$it" }) {
                regra = regra.copy(maxSize = it)
            }
            PillButton("Guardar lista", null, Modifier.fillMaxWidth().padding(top = 6.dp)) {
                viewModel.saveSmartList(regra.copy(name = regra.name.trim().ifEmpty { "Minha lista" }))
                onFechar()
            }
            if (inicial.id > 0) {
                PillButton("Apagar lista", null, Modifier.fillMaxWidth(), primary = false) {
                    viewModel.deleteSmartList(inicial.id)
                    onFechar()
                }
            }
            Box(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun <T> Escolha(titulo: String, opcoes: List<T>, escolhida: T, nome: (T) -> String, onEscolher: (T) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(titulo, style = Pergunta)
        Fichas(opcoes, escolhida, nome, onEscolher)
    }
}
