package com.spike.beatgrid

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StepSequencerTest {
    @Test fun toggleFlipsOnePadOnly() {
        val seq = StepSequencer()
        val before = seq.state.value.steps[0][1]
        seq.toggleStep(0, 1)
        assertEquals(!before, seq.state.value.steps[0][1])
        assertEquals(before, seq.state.value.steps[0][0].let { seq.state.value.steps[0][0] })
        seq.toggleStep(0, 1)
        assertEquals(before, seq.state.value.steps[0][1])
    }

    @Test fun toggleOutOfRangeIsIgnored() {
        val seq = StepSequencer()
        val snapshot = seq.state.value.steps
        seq.toggleStep(99, 0); seq.toggleStep(0, 99); seq.toggleStep(-1, -1)
        assertEquals(snapshot, seq.state.value.steps)
    }

    @Test fun advanceWrapsAtSixteen() {
        val seq = StepSequencer()
        repeat(15) { seq.advance() }
        assertEquals(15, seq.state.value.currentStep)
        seq.advance()
        assertEquals(0, seq.state.value.currentStep)
    }

    @Test fun tickOnlyAdvancesWhilePlaying() {
        val seq = StepSequencer()
        seq.tick()
        assertEquals(0, seq.state.value.currentStep)
        seq.setPlaying(true)
        seq.tick()
        assertEquals(1, seq.state.value.currentStep)
        seq.togglePlay()
        assertFalse(seq.state.value.isPlaying)
        seq.tick()
        assertEquals(1, seq.state.value.currentStep)
    }

    @Test fun defaultPatternIs4x16() {
        val s = SequencerState()
        assertEquals(4, s.tracks.size)
        assertEquals(4, s.steps.size)
        assertTrue(s.steps.all { it.size == 16 })
        assertTrue(s.steps[0][0]); assertTrue(s.steps[1][4]); assertTrue(s.steps[1][12])
    }

    @Test fun bpmClampsAndStepMathIsSixteenthNote() {
        val seq = StepSequencer()
        seq.setBpm(999); assertEquals(StepSequencer.MAX_BPM, seq.state.value.bpm)
        seq.setBpm(1); assertEquals(StepSequencer.MIN_BPM, seq.state.value.bpm)
        assertEquals(125L, StepSequencer.stepDurationMillis(120))
        assertEquals(250L, StepSequencer.stepDurationMillis(60))
    }

    @Test fun resetReturnsPlayheadToZero() {
        val seq = StepSequencer()
        repeat(7) { seq.advance() }
        seq.reset()
        assertEquals(0, seq.state.value.currentStep)
    }
}
