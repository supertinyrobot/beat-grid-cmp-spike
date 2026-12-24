package com.spike.beatgrid.desktop

import com.spike.beatgrid.StepSequencer

/**
 * Non-UI smoke check used by CI: proves the shared sequencer classes load and
 * behave on a plain JVM with no display. Run: java -cp <jar> ...HeadlessCheckKt
 * (wired as the `headlessCheck` CI step via the desktop distribution jar).
 */
object HeadlessCheck {
    @JvmStatic
    fun main(args: Array<String>) {
        val seq = StepSequencer()
        check(seq.state.value.steps.size == 4)
        seq.setPlaying(true)
        repeat(17) { seq.tick() }
        check(seq.state.value.currentStep == 1) { "wrap failed: ${seq.state.value.currentStep}" }
        println("HEADLESS_CHECK_OK steps=16 bpm=${seq.state.value.bpm} currentStep=${seq.state.value.currentStep}")
    }
}
