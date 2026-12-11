package com.playerdemusica.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.playerdemusica.app.R

@Composable
fun QueueScreen(player: Player, onClose: () -> Unit) {
    BackHandler(onBack = onClose)

    val items = remember { mutableStateListOf<MediaItem>() }
    var current by remember { mutableIntStateOf(player.currentMediaItemIndex) }
    var dragIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }

    fun reload() {
        items.clear()
        repeat(player.mediaItemCount) { items.add(player.getMediaItemAt(it)) }
        current = player.currentMediaItemIndex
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
            .fluidBackground(LocalArtColors.current, MaterialTheme.colorScheme.background, LocalMotion.current)
            .pointerInput(Unit) { detectTapGestures {} }
            .safeDrawingPadding(),
    ) {
        Header("Fila", onBack = onClose)
        Text(
            "Arraste pela alça para reordenar.",
            Modifier.padding(horizontal = 20.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyColumn(Modifier.fillMaxSize()) {
            itemsIndexed(items) { index, item ->
                val dragging = index == dragIndex
                val isCurrent = index == current
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .zIndex(if (dragging) 1f else 0f)
                        .graphicsLayer { translationY = if (dragging) dragOffset else 0f }
                        .background(if (dragging) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                        .clickable {
                            player.seekToDefaultPosition(index)
                            player.play()
                        }
                        .padding(end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_drag),
                        contentDescription = "Arrastar para reordenar",
                        modifier = Modifier
                            .size(56.dp)
                            .pointerInput(index) {
                                val rowPx = 64.dp.toPx()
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
                                        items.add(from + 1, items.removeAt(from))
                                        player.moveMediaItem(from, from + 1)
                                        dragIndex = from + 1
                                        dragOffset -= rowPx
                                    } else if (dragOffset < -rowPx / 2 && from > 0) {
                                        items.add(from - 1, items.removeAt(from))
                                        player.moveMediaItem(from, from - 1)
                                        dragIndex = from - 1
                                        dragOffset += rowPx
                                    }
                                }
                            }
                            .padding(16.dp),
                    )
                    val color = if (isCurrent) MaterialTheme.colorScheme.primary else Color.Unspecified
                    Column(Modifier.weight(1f)) {
                        Text(
                            item.mediaMetadata.title?.toString() ?: "Sem título",
                            color = color,
                            maxLines = 1,
                        )
                        Text(
                            item.mediaMetadata.artist?.toString() ?: "Artista desconhecido",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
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
