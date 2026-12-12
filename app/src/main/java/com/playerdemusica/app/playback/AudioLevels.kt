package com.playerdemusica.app.playback

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sqrt

/**
 * Energia do som em três faixas, para animar a interface.
 * O serviço escreve; a tela lê com atraso, para casar com o que sai no fone.
 * Só analisa enquanto alguma tela visível pedir ([enabled]).
 */
object AudioLevels {
    @Volatile var enabled = false

    private const val SIZE = 512
    private val times = LongArray(SIZE)
    private val values = FloatArray(SIZE * 4)
    private var head = 0
    private var count = 0

    @Synchronized
    fun push(timeNanos: Long, level: Float, bass: Float, mid: Float, treble: Float) {
        times[head] = timeNanos
        val base = head * 4
        values[base] = level
        values[base + 1] = bass
        values[base + 2] = mid
        values[base + 3] = treble
        head = (head + 1) % SIZE
        if (count < SIZE) count++
    }

    /** Escreve em [out] nível, graves, médios e agudos no instante [atNanos]. */
    @Synchronized
    fun sample(atNanos: Long, out: FloatArray) {
        out.fill(0f)
        var best = -1
        var bestTime = Long.MIN_VALUE
        for (i in 0 until count) {
            val index = (head - 1 - i + SIZE) % SIZE
            val time = times[index]
            if (time <= atNanos && time > bestTime) {
                best = index
                bestTime = time
                break
            }
        }
        // Sem dado recente: silêncio.
        if (best < 0 || atNanos - bestTime > 200_000_000L) return
        for (k in 0 until 4) out[k] = values[best * 4 + k]
    }

    @Synchronized
    fun clear() {
        head = 0
        count = 0
    }
}

/** Equilíbrio dos lados (-1 esquerda, 1 direita) e som mono, lidos pelo [SidesProcessor]. */
object Sides {
    @Volatile var balance = 0f

    @Volatile var mono = false
}

/** Junta ou pesa os dois canais; sem ajuste, só repassa o som. */
class SidesProcessor : BaseAudioProcessor() {
    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat =
        if (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT && inputAudioFormat.channelCount == 2) {
            inputAudioFormat
        } else {
            AudioProcessor.AudioFormat.NOT_SET
        }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val size = inputBuffer.remaining()
        if (size == 0) return
        val output = replaceOutputBuffer(size)
        val balance = Sides.balance
        val mono = Sides.mono
        if (balance == 0f && !mono) {
            output.put(inputBuffer)
        } else {
            val left = (1f - balance).coerceIn(0f, 1f)
            val right = (1f + balance).coerceIn(0f, 1f)
            while (inputBuffer.remaining() >= 4) {
                var a = inputBuffer.short.toInt()
                var b = inputBuffer.short.toInt()
                if (mono) {
                    a = (a + b) / 2
                    b = a
                }
                output.putShort((a * left).toInt().toShort())
                output.putShort((b * right).toInt().toShort())
            }
        }
        output.flip()
    }
}

/** Passa o áudio adiante sem mudar nada e mede a energia a cada 10 ms. */
class LevelsProcessor : BaseAudioProcessor() {
    private var channels = 2
    private var sampleRate = 44_100
    private var lowAlpha = 0f
    private var midAlpha = 0f
    private var low = 0f
    private var lowMid = 0f
    private var timeline = 0L

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) return AudioProcessor.AudioFormat.NOT_SET
        channels = inputAudioFormat.channelCount
        sampleRate = inputAudioFormat.sampleRate
        lowAlpha = alpha(150f)
        midAlpha = alpha(2_000f)
        return inputAudioFormat
    }

    private fun alpha(cutoff: Float): Float = (1 - exp(-2 * PI * cutoff / sampleRate)).toFloat()

    override fun queueInput(inputBuffer: ByteBuffer) {
        val size = inputBuffer.remaining()
        if (size == 0) return
        if (AudioLevels.enabled) analyze(inputBuffer.duplicate().order(ByteOrder.nativeOrder()))
        val output = replaceOutputBuffer(size)
        output.put(inputBuffer)
        output.flip()
    }

    private fun analyze(buffer: ByteBuffer) {
        val samples = buffer.asShortBuffer()
        val frames = samples.remaining() / channels
        val window = (sampleRate / 100).coerceAtLeast(1)
        val windowNanos = window * 1_000_000_000L / sampleRate
        val now = System.nanoTime()
        // Linha do tempo do áudio processado; adiante de "agora" enquanto o buffer enche.
        var time = maxOf(now, timeline)

        var sumAll = 0f
        var sumBass = 0f
        var sumMid = 0f
        var sumTreble = 0f
        var inWindow = 0
        var index = 0
        repeat(frames) {
            var mono = 0f
            repeat(channels) { mono += samples.get(index++) }
            mono /= channels * 32_768f
            low += lowAlpha * (mono - low)
            lowMid += midAlpha * (mono - lowMid)
            val mid = lowMid - low
            val treble = mono - lowMid
            sumAll += mono * mono
            sumBass += low * low
            sumMid += mid * mid
            sumTreble += treble * treble
            if (++inWindow == window) {
                AudioLevels.push(
                    time,
                    sqrt(sumAll / window),
                    sqrt(sumBass / window),
                    sqrt(sumMid / window),
                    sqrt(sumTreble / window),
                )
                time += windowNanos
                sumAll = 0f
                sumBass = 0f
                sumMid = 0f
                sumTreble = 0f
                inWindow = 0
            }
        }
        timeline = time
    }

    @Deprecated("Media3 ainda chama esta versão pela padrão")
    override fun onFlush() {
        timeline = 0L
        low = 0f
        lowMid = 0f
        AudioLevels.clear()
    }

    override fun onReset() {
        timeline = 0L
        AudioLevels.clear()
    }
}

/** Renderizadores padrão com o [LevelsProcessor] na saída de áudio. */
class LevelsRenderersFactory(context: Context) : DefaultRenderersFactory(context) {
    override fun buildAudioSink(
        context: Context,
        enableFloatOutput: Boolean,
        enableAudioOutputPlaybackParams: Boolean,
    ): AudioSink = DefaultAudioSink.Builder(context)
        .setEnableFloatOutput(enableFloatOutput)
        .setEnableAudioOutputPlaybackParameters(enableAudioOutputPlaybackParams)
        .setAudioProcessors(arrayOf(SidesProcessor(), LevelsProcessor()))
        .build()
}
