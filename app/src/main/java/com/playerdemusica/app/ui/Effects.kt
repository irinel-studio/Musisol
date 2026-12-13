package com.playerdemusica.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import com.playerdemusica.app.playback.AudioLevels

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

/** Ligado quando o usuário pede menos movimento. */
internal val LocalMotionReduced = staticCompositionLocalOf { false }
