package com.playerdemusica.app.ui

import com.playerdemusica.app.R
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Toque tátil: o elemento afunda um pouco e volta com mola.
 * Substitui o ripple, que destoa do papel. Área de toque de pelo menos 40 dp.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.pressable(
    onClick: () -> Unit,
    label: String? = null,
    pressedScale: Float = 0.97f,
    role: Role? = Role.Button,
    haptic: Boolean = false,
    onLongClick: (() -> Unit)? = null,
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // Escala lida só em graphicsLayer: a mola muda por quadro sem recompor.
    val scale by animateFloatAsState(if (pressed) pressedScale else 1f, Motion3.snappy(), label = "press")
    val haptics = LocalHapticFeedback.current
    return this
        .sizeIn(minWidth = 40.dp, minHeight = 40.dp)
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .combinedClickable(
            interactionSource = interaction,
            indication = null,
            role = role,
            onClickLabel = label,
            onLongClick = onLongClick?.let {
                {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    it()
                }
            },
            onClick = {
                if (haptic) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        )
}

/** Entrada escalonada: cada bloco entra 100 ms depois do anterior, sobe 14 dp e aparece, uma única vez. */
@Composable
fun Modifier.enter(index: Int, enabled: Boolean): Modifier {
    if (!enabled) return this
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index.coerceAtMost(6) * 100L)
        progress.animateTo(1f, Motion3.gentle())
    }
    val distance = with(LocalDensity.current) { 14.dp.toPx() }
    return graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * distance
    }
}

/** Botão com moldura, com área de toque de pelo menos 44 dp. */
@Composable
fun BotaoMoldura(
    @DrawableRes icon: Int,
    description: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    tint: Color = LocalContentColor.current,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .size(size)
            .papel(RoundedCornerShape(Radii.card))
            .pressable(onClick, label = description),
        contentAlignment = Alignment.Center,
    ) {
        when (icon) {
            R.drawable.ic_back -> IconeDoApp("voltar", description)
            R.drawable.ic_search -> IconeDoApp("busca", description)
            else -> Icon(painterResource(icon), contentDescription = description, tint = tint, modifier = Modifier.size(size * 0.48f))
        }
    }
}

/** Ícone simples, sem fundo, com toque tátil. */
@Composable
fun PlainIconButton(
    @DrawableRes icon: Int,
    description: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 24.dp,
    tint: Color = LocalContentColor.current,
    onClick: () -> Unit,
) {
    Box(
        modifier.size(size).pressable(onClick, label = description),
        contentAlignment = Alignment.Center,
    ) {
        if (icon == R.drawable.ic_back) {
            IconeDoApp("voltar", description)
        } else {
            Icon(painterResource(icon), contentDescription = description, tint = tint, modifier = Modifier.size(iconSize))
        }
    }
}

/** Botão: cheio de rubrica (principal) ou só com moldura. */
@Composable
fun PillButton(
    text: String,
    @DrawableRes icon: Int?,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    onClick: () -> Unit,
) {
    val content = if (primary) Grimorio.OuroClaro else MaterialTheme.colorScheme.onSurface
    Row(
        modifier
            .height(48.dp)
            .pressable(onClick, label = text, haptic = true)
            .molduraDeOuro(if (primary) Grimorio.Rubrica else Grimorio.Campo)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(painterResource(icon), contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = content)
    }
}

/** Três barrinhas dançando: indica a música que está tocando. */
@Composable
fun PlayingBars(playing: Boolean, color: Color, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "bars")
    val heights = listOf(420, 560, 360).mapIndexed { index, duration ->
        transition.animateFloat(
            initialValue = 0.3f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(duration + index * 40), RepeatMode.Reverse),
            label = "bar$index",
        )
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(2.5.dp), verticalAlignment = Alignment.Bottom) {
        heights.forEach { height ->
            Box(
                Modifier
                    .width(3.5.dp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        val value = if (playing) height.value else 0.3f
                        scaleY = value
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                    }
                    .clip(RoundedCornerShape(2.dp))
                    .background(color),
            )
        }
    }
}

/** Título grande da tela, com ações à direita. */
@Composable
fun LargeTitle(title: String, subtitle: String? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.displaySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelLarge.merge(Tabular),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), content = actions)
    }
}

/** Cartão para agrupar opções. */
@Composable
fun Cartao(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .papel(RoundedCornerShape(Radii.card))
            .padding(vertical = 8.dp),
    ) { content() }
}

/** Linha fina de separação dentro de cartões. */
@Composable
fun Hairline(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(0.5.dp)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
    )
}
