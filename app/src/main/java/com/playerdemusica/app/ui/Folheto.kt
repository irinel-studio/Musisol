package com.playerdemusica.app.ui

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.playerdemusica.app.data.Track

// Menus e caixas de diálogo com moldura, no lugar dos cantos redondos do Android.

/** O painel das caixas e menus: preto e ouro. */
private fun Modifier.folhaDePergaminho(): Modifier = this
    .border(2.dp, Color.Black)
    .padding(2.dp)
    .border(2.dp, Grimorio.Ouro)
    .padding(2.dp)
    .background(Grimorio.Painel)

/** A caixa de diálogo do livro; mesmos espaços do [AlertDialog]. */
@Composable
internal fun CaixaDoLivro(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
) {
    PlayerTheme(dark = false) {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            modifier = Modifier.folhaDePergaminho(),
            shape = RectangleShape,
            containerColor = Color.Transparent,
            title = title,
            text = text,
            confirmButton = confirmButton,
            dismissButton = dismissButton,
        )
    }
}

/** Folha que sobe do pé da tela com a capa da música e as opções dela. */
@Composable
internal fun FolhetoDaMusica(track: Track, onDismiss: () -> Unit, opcoes: @Composable () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        PlayerTheme(dark = false) {
            Box(
                Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { onDismiss() } },
                contentAlignment = Alignment.BottomCenter,
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(10.dp)
                        // Toques na folha não fecham o menu.
                        .pointerInput(Unit) { detectTapGestures {} }
                        .folhaDePergaminho()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CapaEmoldurada(track, 50.dp)
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(track.title, style = Nome, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${track.artist ?: "Artista desconhecido"} · ${durationText(track.durationMs)}",
                                style = Sub,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Filete(Modifier.padding(vertical = 4.dp))
                    opcoes()
                }
            }
        }
    }
}

/** Uma linha do folheto: ícone em pixel e o que ela faz. */
@Composable
internal fun OpcaoDoFolheto(icone: List<String>, texto: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(50.dp).pressable(onClick, label = texto),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        IconePixel(icone, Grimorio.OuroClaro, Modifier.size(22.dp))
        Text(texto, style = Nome.copy(fontSize = 17.sp), maxLines = 1)
    }
}

private val Nome = TextStyle(fontFamily = Texto, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = Grimorio.Tinta)
private val Sub = TextStyle(fontFamily = Texto, fontStyle = FontStyle.Italic, fontSize = 15.sp, color = Grimorio.TintaFraca)
