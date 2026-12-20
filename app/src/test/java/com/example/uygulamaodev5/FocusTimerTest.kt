package com.example.uygulamaodev5

import com.example.uygulamaodev5.domain.FocusTimer
import com.example.uygulamaodev5.domain.TimerType
import org.junit.Assert.assertEquals
import org.junit.Test

class FocusTimerTest {
    @Test fun countdownUsesElapsedTimeAndNeverBecomesNegative() {
        assertEquals(900L, FocusTimer.timeAt(TimerType.COUNTDOWN, 1000L, 100L))
        assertEquals(0L, FocusTimer.timeAt(TimerType.COUNTDOWN, 1000L, 1200L))
    }
    @Test fun countupResumesFromAccumulatedTime() {
        assertEquals(3500L, FocusTimer.timeAt(TimerType.COUNTUP, 2000L, 1500L))
        assertEquals(0L, FocusTimer.initialTime(TimerType.COUNTUP))
    }
}
