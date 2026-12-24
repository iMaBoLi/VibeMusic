package com.imaboli.vibemusic.playback

import android.media.audiofx.Visualizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs

/** Waveform of what is actually playing. Runs only while a visualizer is on screen. */
object AudioMeter {
    const val BARS = 48
    @Volatile var sessionId: Int = 0
    private var visualizer: Visualizer? = null
    private val _bars = MutableStateFlow(FloatArray(BARS))
    val bars: StateFlow<FloatArray> = _bars

    /** Requires RECORD_AUDIO; a failure leaves the bars flat. */
    @Synchronized fun start() {
        stop()
        if (sessionId <= 0) return
        runCatching {
            val v = Visualizer(sessionId)
            visualizer = v
            v.captureSize = Visualizer.getCaptureSizeRange()[1]
            v.setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                override fun onWaveFormDataCapture(v: Visualizer, data: ByteArray, rate: Int) {
                    _bars.value = levels(data, BARS)
                }
                override fun onFftDataCapture(v: Visualizer, data: ByteArray, rate: Int) = Unit
            }, Visualizer.getMaxCaptureRate(), true, false)
            v.enabled = true
        }
    }

    /** Waveform samples are unsigned bytes centred on 128. */
    fun levels(data: ByteArray, count: Int): FloatArray = FloatArray(count) { i ->
        val from = i * data.size / count
        val to = ((i + 1) * data.size / count).coerceAtMost(data.size)
        var sum = 0f
        for (j in from until to) sum += abs((data[j].toInt() and 0xFF) - 128) / 128f
        if (to > from) (sum / (to - from) * 1.8f).coerceIn(0f, 1f) else 0f
    }

    @Synchronized fun stop() {
        runCatching { visualizer?.enabled = false }
        runCatching { visualizer?.release() }
        visualizer = null
        _bars.value = FloatArray(BARS)
    }
}
