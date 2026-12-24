package com.spike.beatgrid

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Shared step-sequencer state + timing — the Beat Machine loop-grid pattern,
 * distilled: 16 steps per bar (GridMath.STEPS_PER_BAR in the original), one
 * BooleanArray-style pattern per track, and a step length of a 16th note:
 * stepFrames = sampleRate * 60 / bpm / 4  ->  here, stepMillis = 60_000 / bpm / 4.
 *
 * Pure Kotlin + StateFlow: no UI, no audio clock, no platform APIs, so the
 * exact same holder drives Android and desktop and is JVM-unit-testable.
 */
data class SequencerState(
    val tracks: List<String> = listOf("Kick", "Snare", "Hat", "Bass"),
    val stepsPerBar: Int = 16,
    /** steps[track][step] */
    val steps: List<List<Boolean>> = defaultPattern(),
    val bpm: Int = 120,
    val currentStep: Int = 0,
    val isPlaying: Boolean = false,
) {
    companion object {
        fun defaultPattern(): List<List<Boolean>> {
            fun row(vararg on: Int) = List(16) { it in on }
            return listOf(
                row(0, 4, 8, 12),        // Kick: four on the floor
                row(4, 12),              // Snare: backbeat
                row(2, 6, 10, 14),       // Hat: offbeats
                row(0, 3, 6, 8, 11, 14), // Bass: syncopated
            )
        }
    }
}

class StepSequencer(initial: SequencerState = SequencerState()) {
    private val _state = MutableStateFlow(initial)
    val state: StateFlow<SequencerState> = _state.asStateFlow()

    fun toggleStep(track: Int, step: Int) {
        _state.update { s ->
            if (track !in s.steps.indices || step !in 0 until s.stepsPerBar) s
            else s.copy(steps = s.steps.mapIndexed { t, row ->
                if (t == track) row.mapIndexed { i, v -> if (i == step) !v else v } else row
            })
        }
    }

    fun setPlaying(playing: Boolean) = _state.update { it.copy(isPlaying = playing) }
    fun togglePlay() = _state.update { it.copy(isPlaying = !it.isPlaying) }

    fun setBpm(bpm: Int) = _state.update { it.copy(bpm = bpm.coerceIn(MIN_BPM, MAX_BPM)) }

    fun reset() = _state.update { it.copy(currentStep = 0) }

    /** Advance one step (wrapping at stepsPerBar). No-op while paused — this
     *  is the function the ticker calls, so play state gates timing in one place. */
    fun tick() {
        _state.update { s ->
            if (!s.isPlaying) s else s.copy(currentStep = (s.currentStep + 1) % s.stepsPerBar)
        }
    }

    /** Unconditional advance, for tests and manual stepping. */
    fun advance() = _state.update { it.copy(currentStep = (it.currentStep + 1) % it.stepsPerBar) }

    /** The shared ticker: a coroutines delay loop living in common code.
     *  Both shells get identical timing behaviour from this one loop. */
    fun startTicker(scope: CoroutineScope): Job = scope.launch {
        while (isActive) {
            val s = _state.value
            delay(stepDurationMillis(s.bpm))
            tick()
        }
    }

    companion object {
        const val MIN_BPM = 40
        const val MAX_BPM = 240
        /** One step is a 16th note: 60_000 ms / bpm / 4. At 120 BPM = 125 ms. */
        fun stepDurationMillis(bpm: Int): Long = 60_000L / bpm.coerceAtLeast(1) / 4
    }
}
