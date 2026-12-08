package com.carbonlift.app

import com.carbonlift.app.ui.screens.workout.RestTimerPhase
import com.carbonlift.app.ui.screens.workout.computeRestTimerUiModel
import org.junit.Assert.assertEquals
import org.junit.Test

class ClockBottomSheetTest {

    @Test
    fun idleAndCompletedTimer_showsTargetTimeAndFullCircle() {
        val fresh = computeRestTimerUiModel(targetSeconds = 90, remainingSeconds = 90, isTimerRunning = false)
        assertEquals(RestTimerPhase.IDLE, fresh.phase)
        assertEquals(90, fresh.displaySeconds)
        assertEquals(360f, fresh.sweepAngle, 0.001f)

        val finished = computeRestTimerUiModel(targetSeconds = 90, remainingSeconds = 0, isTimerRunning = false)
        assertEquals(RestTimerPhase.IDLE, finished.phase)
        assertEquals(90, finished.displaySeconds)
        assertEquals(360f, finished.sweepAngle, 0.001f)
    }

    @Test
    fun runningAndPausedTimer_preservesRemainingTimeAndFrozenArc() {
        val running = computeRestTimerUiModel(targetSeconds = 100, remainingSeconds = 40, isTimerRunning = true)
        assertEquals(RestTimerPhase.RUNNING, running.phase)
        assertEquals(40, running.displaySeconds)
        assertEquals(144f, running.sweepAngle, 0.01f)

        val paused = computeRestTimerUiModel(targetSeconds = 100, remainingSeconds = 40, isTimerRunning = false)
        assertEquals(RestTimerPhase.PAUSED, paused.phase)
        assertEquals(40, paused.displaySeconds)
        assertEquals(144f, paused.sweepAngle, 0.01f)
    }
}
