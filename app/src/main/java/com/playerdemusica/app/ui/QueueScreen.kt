package com.playerdemusica.app.ui

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.playerdemusica.app.R

/** Altura fixa de cada linha; o arraste usa a mesma medida para trocar de posição. */
private val RowHeight = 72.dp

@Composable
fun QueueScreen(player: Player, onClose: () -> Unit) {
    BackHandler(onBack = onClose)

    val items = remember { mutableStateListOf<MediaItem>() }
    var current by remember { mutableIntStateOf(player.currentMediaItemIndex) }
    var dragIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var salvando by remember { mutableStateOf(false) }
    val viewModel = LocalLibrary.current
    val biblioteca by viewModel.library.collectAsStateWithLifecycle()

    if (salvando) {
        TextInputDialog(
            title = "Salvar fila como lista",
            initial = "",
            confirm = "Salvar",
            onConfirm = { nome -> viewModel.createPlaylist(nome, items.mapNotNull { it.mediaId.toLongOrNull() }) },
            onDismiss = { salvando = false },
        )
    }

    fun reload() {
        items.clear()
        repeat(player.mediaItemCount) { items.add(player.getMediaItemAt(it)) }
        current = player.currentMediaItemIndex
    }

    /** Muda a posição na lista local e no player, na mesma ordem. */
    fun moveTo(from: Int, to: Int) {
        if (from == to || from !in items.indices || to !in items.indices) return
        items.add(to, items.removeAt(from))
        player.moveMediaItem(from, to)
    }

    DisposableEffect(player) {
        reload()
        val listener = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                // Durante o arraste a lista local já está à frente do player.
                if (dragIndex == null) reload() else current = player.currentMediaItemIndex
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures {} }
            .safeDrawingPadding(),
    ) {
        Header("Fila", onBack = onClose) {
            if (items.isNotEmpty()) BotaoMoldura(R.drawable.ic_add, "Salvar fila como lista") { salvando = true }
        }
        Text(
            "Arraste a alça para reordenar. Toque numa música para tocar.",
            Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (items.isEmpty()) {
            ListEmptyState(
                icon = R.drawable.ic_playlist,
                title = "A fila está vazia",
                message = "Use \"Adicionar à fila\" no menu de uma música para ela aparecer aqui.",
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                itemsIndexed(items) { index, item ->
                    val dragging = index == dragIndex
                    val isCurrent = index == current
                    val title = item.mediaMetadata.title?.toString() ?: "Sem título"
                    val artist = item.mediaMetadata.artist?.toString() ?: "Artista desconhecido"
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(RowHeight)
                            .zIndex(if (dragging) 1f else 0f)
                            .graphicsLayer { translationY = if (dragging) dragOffset else 0f }
                            .background(if (dragging) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                            .marcaDoQueToca(isCurrent)
                            // Mesmas ações sem arrastar, para leitor de tela e quem não alcança a alça.
                            .semantics {
                                customActions = listOf(
                                    CustomAccessibilityAction("Mover para cima") {
                                        moveTo(index, index - 1)
                                        true
                                    },
                                    CustomAccessibilityAction("Mover para baixo") {
                                        moveTo(index, index + 1)
                                        true
                                    },
                                    CustomAccessibilityAction("Remover da fila") {
                                        player.removeMediaItem(index)
                                        true
                                    },
                                )
                            }
                            .pressable(
                                onClick = {
                                    player.seekToDefaultPosition(index)
                                    player.play()
                                },
                                label = "Tocar $title",
                                role = null,
                                pressedScale = 0.98f,
                            )
                            .padding(end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(56.dp)
                                .pointerInput(index) {
                                    val rowPx = RowHeight.toPx()
                                    detectDragGestures(
                                        onDragStart = {
                                            dragIndex = index
                                            dragOffset = 0f
                                        },
                                        onDragEnd = {
                                            dragIndex = null
                                            dragOffset = 0f
                                            reload()
                                        },
                                        onDragCancel = {
                                            dragIndex = null
                                            dragOffset = 0f
                                            reload()
                                        },
                                    ) { change, amount ->
                                        change.consume()
                                        dragOffset += amount.y
                                        val from = dragIndex ?: return@detectDragGestures
                                        if (dragOffset > rowPx / 2 && from < items.lastIndex) {
                                            moveTo(from, from + 1)
                                            dragIndex = from + 1
                                            dragOffset -= rowPx
                                        } else if (dragOffset < -rowPx / 2 && from > 0) {
                                            moveTo(from, from - 1)
                                            dragIndex = from - 1
                                            dragOffset += rowPx
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_drag),
                                contentDescription = "Arrastar para reordenar",
                                modifier = Modifier.size(24.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        CapaEmoldurada(item.mediaId.toLongOrNull()?.let { biblioteca?.byId?.get(it) }, 46.dp)
                        Column(Modifier.weight(1f).padding(start = 14.dp)) {
                            Text(
                                title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary else Color.Unspecified,
                                fontWeight = if (isCurrent) FontWeight.Bold else null,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        ActionIcon(R.drawable.ic_close, "Remover da fila") {
                            player.removeMediaItem(index)
                        }
                    }
                }
            }
        }
    }
}
