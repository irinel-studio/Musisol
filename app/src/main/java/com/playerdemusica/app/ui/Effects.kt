package com.playerdemusica.app.ui

import android.graphics.Bitmap
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.playerdemusica.app.playback.AudioLevels
import kotlin.math.PI
import kotlin.math.sin

/**
 * Relógio das animações e energia do som já suavizada.
 * Só avança com o app na frente e tocando; parado, nada é redesenhado.
 */
@Stable
class Motion {
    /** Lido nas fases de desenho para redesenhar a cada quadro, sem recompor. */
    val tick = mutableLongStateOf(0L)

    var time = 0f
        private set
    var level = 0f
        private set
    var bass = 0f
        private set
    var mid = 0f
        private set
    var treble = 0f
        private set

    /** 0 desliga as reações ao som; 1 é o padrão; acima disso, mais forte. */
    var intensity = 1f
        internal set

    private val raw = FloatArray(4)
    private val peaks = FloatArray(4) { 0.05f }
    private val smooth = FloatArray(4)

    internal fun step(frameNanos: Long, seconds: Float, audio: Boolean, delayMs: Int) {
        time += seconds
        if (audio) {
            AudioLevels.sample(System.nanoTime() - delayMs * 1_000_000L, raw)
        } else {
            raw.fill(0f)
        }
        for (i in 0 until 4) {
            // Pico adaptativo: músicas baixas e altas reagem parecido.
            peaks[i] = maxOf(peaks[i] * 0.997f, raw[i], 0.02f)
            val target = (raw[i] / peaks[i]).coerceIn(0f, 1f)
            val speed = if (target > smooth[i]) 0.55f else 0.12f
            smooth[i] += (target - smooth[i]) * speed
        }
        level = smooth[0] * intensity
        bass = smooth[1] * intensity
        mid = smooth[2] * intensity
        treble = smooth[3] * intensity
        tick.longValue = frameNanos
    }

    internal fun settle() {
        smooth.fill(0f)
        level = 0f
        bass = 0f
        mid = 0f
        treble = 0f
        tick.longValue = tick.longValue + 1
    }
}

val LocalMotion = staticCompositionLocalOf { Motion() }

@Composable
fun rememberMotion(running: Boolean, audio: Boolean, delayMs: Int, intensity: Float): Motion {
    val motion = remember { Motion() }
    motion.intensity = intensity

    DisposableEffect(audio) {
        AudioLevels.enabled = audio
        onDispose { AudioLevels.enabled = false }
    }

    LaunchedEffect(running, audio, delayMs) {
        if (!running) {
            motion.settle()
            return@LaunchedEffect
        }
        var last = 0L
        var skip = false
        while (true) {
            withFrameNanos { now ->
                // Metade dos quadros basta para o fundo e as ondas (60 fps em telas de 120 Hz).
                skip = !skip
                if (!skip) {
                    val seconds = if (last == 0L) 0f else ((now - last) / 1e9f).coerceAtMost(0.1f)
                    last = now
                    motion.step(now, seconds, audio, delayMs)
                }
            }
        }
    }
    return motion
}

private const val FLUID_SHADER = """
uniform float2 size;
uniform float time;
uniform float energy;
uniform float4 base;
uniform float4 c1;
uniform float4 c2;
uniform float4 c3;

half4 main(float2 p) {
    float2 uv = p / size;
    float t = time * 0.09;
    uv += 0.035 * float2(sin(uv.y * 6.0 + t * 3.0), cos(uv.x * 5.0 + t * 2.3));
    float2 a = float2(0.25 + 0.2 * sin(t * 1.3), 0.18 + 0.12 * cos(t * 1.1));
    float2 b = float2(0.82 + 0.14 * cos(t * 0.9), 0.55 + 0.18 * sin(t * 1.2));
    float2 c = float2(0.35 + 0.22 * sin(t * 0.7 + 2.0), 0.95 + 0.08 * cos(t * 1.5));
    float wa = exp(-dot(uv - a, uv - a) * 5.0) * (0.85 + energy * 0.5);
    float wb = exp(-dot(uv - b, uv - b) * 4.5);
    float wc = exp(-dot(uv - c, uv - c) * 6.5);
    float3 color = base.rgb;
    color = mix(color, c1.rgb, clamp(wa * 0.6, 0.0, 1.0));
    color = mix(color, c2.rgb, clamp(wb * 0.5, 0.0, 1.0));
    color = mix(color, c3.rgb, clamp(wc * 0.35, 0.0, 1.0));
    float vignette = smoothstep(1.25, 0.25, distance(p / size, float2(0.5, 0.45)));
    color *= mix(0.78, 1.0, vignette);
    return half4(color, 1.0);
}
"""

/**
 * Fundo em mesh gradient que se move devagar com as cores da capa.
 * Android 13+ usa shader AGSL; versões anteriores, manchas de luz estáticas.
 */
@Composable
fun Modifier.fluidBackground(colors: ArtColors, base: Color, motion: Motion): Modifier {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return aurora(colors, base)
    // Interpretar o AGSL custa caro: uma vez por tela, nunca por quadro ou por tamanho.
    val shader = remember { RuntimeShader(FLUID_SHADER) }
    val brush = remember(shader) { ShaderBrush(shader) }
    return drawWithCache {
            shader.setFloatUniform("size", size.width, size.height)
            onDrawBehind {
                motion.tick.longValue
                shader.setFloatUniform("time", motion.time)
                shader.setFloatUniform("energy", motion.bass)
                shader.setFloatUniform("base", base.red, base.green, base.blue, 1f)
                shader.setFloatUniform("c1", colors.accent.red, colors.accent.green, colors.accent.blue, 1f)
                shader.setFloatUniform("c2", colors.second.red, colors.second.green, colors.second.blue, 1f)
                shader.setFloatUniform("c3", colors.third.red, colors.third.green, colors.third.blue, 1f)
                drawRect(brush)
            }
        }
}

/** Fundo das listas: cor sólida com um brilho estático da capa no alto. */
fun Modifier.ambientGlow(colors: ArtColors, base: Color, dark: Boolean): Modifier = drawBehind {
    drawRect(base)
    val first = size.width * 1.15f
    drawCircle(
        Brush.radialGradient(
            listOf(colors.accent.copy(alpha = if (dark) 0.24f else 0.2f), Color.Transparent),
            center = Offset(size.width * 0.1f, 0f),
            radius = first,
        ),
        radius = first,
        center = Offset(size.width * 0.1f, 0f),
    )
    val second = size.width * 0.85f
    drawCircle(
        Brush.radialGradient(
            listOf(colors.second.copy(alpha = if (dark) 0.16f else 0.12f), Color.Transparent),
            center = Offset(size.width, size.height * 0.12f),
            radius = second,
        ),
        radius = second,
        center = Offset(size.width, size.height * 0.12f),
    )
}

/** A capa atual, para o fundo desfocado do player. */
val LocalArtwork = compositionLocalOf<Bitmap?> { null }

/**
 * Fundo do player: a própria capa, ampliada e bem desfocada, com a malha de cor
 * animada por cima e um véu escuro para o texto ficar legível.
 */
@Composable
fun ArtBackdrop(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val artwork = LocalArtwork.current
    val colors = LocalArtColors.current
    val motion = LocalMotion.current
    Box(modifier.fillMaxSize().background(Color(0xFF0A0A14))) {
        if (artwork != null) {
            Crossfade(artwork, animationSpec = tween(700), label = "backdrop") { bitmap ->
                Image(
                    bitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.6f
                            scaleY = 1.6f
                        }
                        .blur(90.dp, BlurredEdgeTreatment.Unbounded),
                )
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = 0.4f }
                    .fluidBackground(colors, Color.Black, motion),
            )
        } else {
            Box(Modifier.fillMaxSize().fluidBackground(colors, Night, motion))
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.18f),
                            Color.Black.copy(alpha = 0.32f),
                            Color.Black.copy(alpha = 0.62f),
                        ),
                    ),
                ),
        )
        content()
    }
}

/** Versão sem shader: três manchas de luz sobre a cor base. */
fun Modifier.aurora(colors: ArtColors, base: Color): Modifier = drawBehind {
    drawRect(base)
    fun glow(color: Color, center: Offset, radius: Float) {
        drawCircle(
            brush = Brush.radialGradient(listOf(color, Color.Transparent), center = center, radius = radius),
            radius = radius,
            center = center,
        )
    }
    glow(colors.accent.copy(alpha = 0.42f), Offset(0f, size.height * 0.08f), size.width)
    glow(colors.second.copy(alpha = 0.3f), Offset(size.width, size.height * 0.55f), size.width * 0.9f)
    glow(colors.third.copy(alpha = 0.18f), Offset(size.width * 0.2f, size.height), size.width * 0.8f)
}

/** Ondas finas que respondem a graves, médios e agudos. */
fun Modifier.soundWave(motion: Motion, color: Color, strokeWidth: Float = 2f): Modifier = drawWithCache {
    val path = Path()
    val stroke = Stroke(width = strokeWidth.dp.toPx())
    val step = 4.dp.toPx()
    onDrawBehind {
        motion.tick.longValue
        val bands = floatArrayOf(motion.bass, motion.mid, motion.treble)
        val middle = size.height / 2
        bands.forEachIndexed { layer, energy ->
            val amplitude = size.height * 0.42f * (0.08f + energy)
            path.reset()
            var x = 0f
            while (x <= size.width) {
                val progress = x / size.width
                val envelope = sin(PI * progress).toFloat()
                val wave = sin(progress * 2 * PI * (1.5 + layer) + motion.time * (1.4 + layer * 0.8)).toFloat()
                val y = middle + amplitude * envelope * wave
                if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                x += step
            }
            drawPath(path, color.copy(alpha = 0.7f - layer * 0.2f), style = stroke)
        }
    }
}
