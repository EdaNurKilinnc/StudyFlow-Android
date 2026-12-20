package com.example.uygulamaodev5.ui

import com.example.uygulamaodev5.domain.FocusState
import com.example.uygulamaodev5.domain.FocusTimer
import com.example.uygulamaodev5.domain.TimerType
import com.example.uygulamaodev5.domain.TimerStatus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.os.SystemClock
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class FocusViewModel : ViewModel() {
    private val _state = MutableStateFlow(FocusState())
    val state = _state.asStateFlow()
    private var ticker: Job? = null
    private var startedAt = 0L
    private var baseMillis = 0L
    private fun currentTime(): Long {
        val elapsed = SystemClock.elapsedRealtime() - startedAt
        return FocusTimer.timeAt(_state.value.type, baseMillis, elapsed)
    }
    fun toggle() { when (_state.value.status) {
        TimerStatus.RUNNING -> pause()
        TimerStatus.IDLE, TimerStatus.PAUSED -> start()
    } }
    fun start() {
        if (_state.value.status == TimerStatus.RUNNING) return
        baseMillis = _state.value.millis; startedAt = SystemClock.elapsedRealtime()
        _state.value = _state.value.copy(status = TimerStatus.RUNNING, completed = false)
        ticker = viewModelScope.launch {
            while (true) {
                delay(100)
                val millis = currentTime()
                if (_state.value.type == TimerType.COUNTDOWN && millis == 0L) {
                    _state.value = FocusState(type = TimerType.COUNTDOWN, completed = true)
                    break
                }
                _state.value = _state.value.copy(millis = millis)
            }
        }
    }
    fun pause() {
        if (_state.value.status != TimerStatus.RUNNING) return
        ticker?.cancel(); _state.value = _state.value.copy(status = TimerStatus.PAUSED, millis = currentTime())
    }
    fun stop(type: TimerType = _state.value.type) {
        ticker?.cancel(); _state.value = FocusState(type, millis = FocusTimer.initialTime(type))
    }
    fun clearCompleted() { _state.value = _state.value.copy(completed = false) }
}
