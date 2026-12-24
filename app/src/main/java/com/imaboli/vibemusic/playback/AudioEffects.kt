package com.imaboli.vibemusic.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import com.imaboli.vibemusic.data.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class EqInfo(
    val frequencies: List<Int> = emptyList(),
    val min: Int = -1500,
    val max: Int = 1500,
    val presets: List<Pair<String, List<Int>>> = emptyList(),
)

/** Owns the system audio effects of the playback session. Devices may lack any of them. */
object AudioEffects {
    private var equalizer: Equalizer? = null
    private var bass: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudness: LoudnessEnhancer? = null
    private val _info = MutableStateFlow(EqInfo())
    val info: StateFlow<EqInfo> = _info

    fun attach(sessionId: Int) {
        release()
        equalizer = runCatching { Equalizer(0, sessionId) }.getOrNull()
        bass = runCatching { BassBoost(0, sessionId) }.getOrNull()
        virtualizer = runCatching { Virtualizer(0, sessionId) }.getOrNull()
        loudness = runCatching { LoudnessEnhancer(sessionId) }.getOrNull()
        equalizer?.let { eq ->
            runCatching {
                val bands = 0 until eq.numberOfBands
                val presets = (0 until eq.numberOfPresets).map { p ->
                    eq.usePreset(p.toShort())
                    eq.getPresetName(p.toShort()) to bands.map { eq.getBandLevel(it.toShort()).toInt() }
                }
                _info.value = EqInfo(
                    frequencies = bands.map { eq.getCenterFreq(it.toShort()) / 1000 },
                    min = eq.bandLevelRange[0].toInt(),
                    max = eq.bandLevelRange[1].toInt(),
                    presets = presets,
                )
            }
        }
    }

    fun apply(s: Settings) {
        runCatching {
            equalizer?.let { eq ->
                for (band in 0 until eq.numberOfBands) {
                    val level = s.eqLevels.getOrElse(band) { 0 }.coerceIn(_info.value.min, _info.value.max)
                    eq.setBandLevel(band.toShort(), level.toShort())
                }
                eq.enabled = s.eqEnabled
            }
        }
        runCatching {
            bass?.setStrength(s.bassBoost.toShort())
            bass?.enabled = s.eqEnabled && s.bassBoost > 0
        }
        runCatching {
            virtualizer?.setStrength(s.virtualizer.toShort())
            virtualizer?.enabled = s.eqEnabled && s.virtualizer > 0
        }
        runCatching {
            loudness?.setTargetGain(s.loudness)
            loudness?.enabled = s.eqEnabled && s.loudness > 0
        }
    }

    fun release() {
        listOf(equalizer, bass, virtualizer, loudness).forEach { runCatching { it?.release() } }
        equalizer = null
        bass = null
        virtualizer = null
        loudness = null
    }
}
