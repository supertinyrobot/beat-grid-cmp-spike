package com.spike.beatgrid

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The one shared UI. Android's MainActivity and desktop's main() both call
 * exactly this composable — there is no per-platform UI code in the spike.
 */
@Composable
fun App(sequencer: StepSequencer = remember { StepSequencer() }) {
    val state by sequencer.state.collectAsState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { sequencer.startTicker(scope) }

    MaterialTheme {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().padding(16.dp)) {
                Text("Beat Grid — CMP Spike", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Same shared code on Android + Desktop · step ${state.currentStep + 1}/${state.stepsPerBar}",
                    fontSize = 13.sp, color = Color.Gray,
                )
                Spacer(Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = { sequencer.togglePlay() }) {
                        Text(if (state.isPlaying) "Pause" else "Play")
                    }
                    Spacer(Modifier.width(16.dp))
                    Button(onClick = { sequencer.reset() }) { Text("Reset") }
                    Spacer(Modifier.width(24.dp))
                    Text("BPM: ${state.bpm}", fontWeight = FontWeight.SemiBold)
                }
                Slider(
                    value = state.bpm.toFloat(),
                    onValueChange = { sequencer.setBpm(it.toInt()) },
                    valueRange = StepSequencer.MIN_BPM.toFloat()..StepSequencer.MAX_BPM.toFloat(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))

                state.tracks.forEachIndexed { track, name ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    ) {
                        Text(name, modifier = Modifier.width(52.dp), fontWeight = FontWeight.Medium)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            for (step in 0 until state.stepsPerBar) {
                                val on = state.steps[track][step]
                                val isCurrent = step == state.currentStep
                                val beatStart = step % 4 == 0
                                val bg = when {
                                    on && isCurrent -> Color(0xFFFF7043)
                                    on -> Color(0xFF7C4DFF)
                                    isCurrent -> Color(0xFFFFE082)
                                    beatStart -> Color(0xFFB0BEC5)
                                    else -> Color(0xFFECEFF1)
                                }
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(bg)
                                        .then(
                                            if (isCurrent) Modifier.border(2.dp, Color(0xFF212121), RoundedCornerShape(6.dp))
                                            else Modifier
                                        )
                                        .clickable { sequencer.toggleStep(track, step) },
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Tap pads to toggle. The orange column is the playhead — " +
                    "it advances from the shared ticker in common code.",
                    fontSize = 12.sp, color = Color.Gray,
                )
                Box(Modifier.size(1.dp)) // keeps layout imports honest across targets
            }
        }
    }
}
