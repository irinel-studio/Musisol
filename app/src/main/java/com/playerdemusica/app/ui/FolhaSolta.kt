package com.playerdemusica.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/** Desenhada uma vez só: abrir uma tela não refaz o pergaminho. */
internal val papelDaFolha by lazy { pergaminho() }

/** Uma folha de pergaminho sobre o couro: a moldura das telas que não são capítulos. */
@Composable
fun FolhaSolta(content: @Composable () -> Unit) {
    PlayerTheme(dark = false) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Grimorio.Fundo)
                // Impede que toques atravessem para o que está embaixo.
                .pointerInput(Unit) { detectTapGestures {} }
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawImage(
                    papelDaFolha,
                    dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                    filterQuality = FilterQuality.Low,
                )
            }
            Box(Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 10.dp)) { content() }
        }
    }
}

/** Moldura fina de tinta, no lugar de cartões. */
@Composable
fun Modifier.papel(shape: Shape, forca: Float = 1f): Modifier = this
    .clip(shape)
    .background(Color(0xFF2A190E).copy(alpha = 0.05f * forca))
    .border(1.dp, Color(0xFF2A190E).copy(alpha = 0.4f), shape)
