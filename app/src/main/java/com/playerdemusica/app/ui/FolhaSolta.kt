package com.playerdemusica.app.ui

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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

/** A moldura das telas fora da biblioteca: noite e a faixa preta no alto. */
@Composable
fun FolhaSolta(content: @Composable () -> Unit) {
    PlayerTheme(dark = false) {
        // A margem das barras fica no pai, para as telas de dentro não a somarem de novo.
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
                // Impede que toques atravessem para o que está embaixo.
                .pointerInput(Unit) { detectTapGestures {} }
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Box(Modifier.fillMaxSize().background(Grimorio.Fundo).padding(top = 4.dp)) { content() }
        }
    }
}

/** Fundo de campo e caixas, com o filete dourado. */
@Composable
fun Modifier.papel(shape: Shape, forca: Float = 1f): Modifier = this
    .clip(shape)
    .background(Grimorio.Campo.copy(alpha = forca.coerceIn(0f, 1f)))
    .border(1.dp, Grimorio.Ouro.copy(alpha = 0.55f), shape)
