package com.imaboli.vibemusic.playback

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class Sleep(val endsAt: Long? = null, val afterTrack: Boolean = false) {
    val active get() = endsAt != null || afterTrack
    fun remaining(): Long = endsAt?.let { (it - SystemClock.elapsedRealtime()).coerceAtLeast(0) } ?: 0
}

object SleepTimer {
    private val _state = MutableStateFlow(Sleep())
    val state: StateFlow<Sleep> = _state
    fun minutes(m: Int) { _state.value = Sleep(SystemClock.elapsedRealtime() + m * 60_000L) }
    fun afterTrack() { _state.value = Sleep(afterTrack = true) }
    fun cancel() { _state.value = Sleep() }
}
