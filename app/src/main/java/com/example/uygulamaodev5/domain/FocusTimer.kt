package com.example.uygulamaodev5.domain

enum class TimerType { COUNTDOWN, COUNTUP }
enum class TimerStatus { IDLE, RUNNING, PAUSED }
data class FocusState(val type: TimerType = TimerType.COUNTDOWN, val status: TimerStatus = TimerStatus.IDLE,
    val millis: Long = 25 * 60 * 1000L, val completed: Boolean = false)
object FocusTimer {
    const val SESSION_MILLIS = 25 * 60 * 1000L
    fun initialTime(type: TimerType): Long = if (type == TimerType.COUNTDOWN) SESSION_MILLIS else 0L
    fun timeAt(type: TimerType, baseMillis: Long, elapsedMillis: Long): Long =
        if (type == TimerType.COUNTDOWN) (baseMillis - elapsedMillis).coerceAtLeast(0L) else baseMillis + elapsedMillis
}
