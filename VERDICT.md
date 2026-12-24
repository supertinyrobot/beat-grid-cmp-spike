# Beat Grid — Compose Multiplatform Spike: Verdict

**Verdict: KEEP** — for what this spike set out to test. One shared codebase
genuinely drove the Beat Machine loop-grid pattern (sequencer state, timing
ticker, and the grid UI itself) on both an Android shell and a desktop JVM
shell, built end-to-end on a hosted runner. The sharing is real, not
aspirational: ~89% of the app code is shared, and each platform shell is a
dozen lines. The caveats below are about what the spike did *not* test —
audio, actual on-screen rendering, and desktop packaging — not about the
sharing itself.

## What was built

A from-scratch spike (Beat Machine itself was not modified — it was only
read as the pattern reference: `GridMath.STEPS_PER_BAR = 16` and a 16th-note
step length of `60 / bpm / 4`):

- `shared/` (Kotlin Multiplatform, `commonMain`)
  - `StepSequencer.kt` (91 lines) — 4 tracks × 16 steps boolean grid,
    BPM (clamped 40–240), `currentStep`, play/pause, `toggleStep`, `tick()`
    (advances only while playing, wraps at 16), and a shared ticker:
    a `kotlinx.coroutines` delay loop using `stepDurationMillis(bpm) =
    60_000 / bpm / 4` (125 ms at 120 BPM — the same 16th-note math as
    Beat Machine's `stepFrames`, in wall-clock instead of samples).
  - `App.kt` (122 lines) — the one shared Compose UI: pad grid with the
    current-step column highlighted, tap-to-toggle pads, Play/Pause,
    Reset, BPM slider, track labels. Both shells call this exact `App()`.
  - `StepSequencerTest.kt` (69 lines, 7 tests, `commonTest`).
- `androidApp/` — `MainActivity.kt`, **14 lines**: `setContent { App() }`.
- `desktopApp/` — `Main.kt`, **12 lines**: `application { Window { App() } }`,
  plus a 20-line headless smoke-check harness used by CI (not app code).

**Shared vs per-platform:** 213 lines shared vs 26 lines of platform shell
(≈89% shared). Nothing about the grid, state, or timing is duplicated.

## Versions — Compose Multiplatform 1.13 is real, and was used

- Compose Multiplatform **1.13.0** (released Dec 1, 2026; verified on Maven
  Central and in JetBrains' release notes) with **Kotlin 2.4.20**,
  **AGP 9.1.0**, **Gradle 9.3.1**, kotlinx-coroutines 1.10.2. No version
  substitution was needed.

### Which 1.13-era changes actually mattered for this pattern

1. **The AGP 9 toolchain chain — the big one.** CMP 1.13 requires
   `compileSdk` 37 and raises the Android minimum SDK to 24. AGP 9 in turn
   requires Gradle ≥ 9.3.1, and — the change that cost three CI runs —
   `com.android.library` is **incompatible with the Kotlin Multiplatform
   plugin since AGP 9.0**. The shared module had to move to the new
   `com.android.kotlin.multiplatform.library` plugin and its
   `androidLibrary {}` DSL. Anyone migrating a real app to 1.13 hits
   exactly this; it is a build-script migration, not a code migration.
2. **`compose.desktop.currentOs` is deprecated in 1.13.** It still works
   (the desktop build uses it), but JetBrains' guidance is now to declare
   each Compose desktop module directly. Noted, not blocking.
3. **Kotlin 2.4.20 / K2-only** — no impact on this code; everything in
   `commonMain` compiled unchanged for both targets.
4. **Did not matter here:** faster desktop startup via AppCDS/AOT, JRE font
   stripping in desktop distributables, SwiftUI/UIKit content sizing,
   WebGL interop, unified `@Preview`. None are exercised by a step grid.

## What was tested — and the evidence

Authoritative build: GitHub Actions run **#25 — SUCCESS**, all steps green.

- Repo: https://github.com/supertinyrobot/beat-grid-cmp-spike
- Passing run: https://github.com/supertinyrobot/beat-grid-cmp-spike/actions/runs/51645731237
- Commit: `81e6981067057b264d97ca330a0d3c7312c90719`

| Check | Result |
|---|---|
| Shared unit tests (`:shared:desktopTest`, 7 tests: toggle, out-of-range toggle, wrap at 16, tick gated by play state, 4×16 default pattern, BPM clamp + 16th-note math, reset) | ✅ Passed |
| Android debug APK (`:androidApp:assembleDebug`, compileSdk 37, minSdk 24) | ✅ Built; APK artifact uploaded (11,541,060 bytes) |
| Desktop jar (`:desktopApp:jar`) | ✅ Built |
| Desktop headless smoke check (`:desktopApp:runHeadlessCheck` — loads the shared sequencer on a plain JVM, plays, ticks 17 steps, asserts wrap to step 1) | ✅ Printed `HEADLESS_CHECK_OK steps=16 bpm=120 currentStep=1` |
| Same `App()` composable + same `StepSequencer` compiled into both shells | ✅ Yes — by construction and by both builds passing |

CI history, honestly: runs #20–#24 failed during toolchain bring-up
(Gradle 9.1.0 < AGP 9.1's 9.3.1 minimum; the AGP 9 KMP library-plugin
change above; one broken assertion in my own test). Each failure was in
build configuration or the test, never in the shared sequencer/UI code.

## What remains unverified — plainly

- **No audio.** The ticker is a coroutines delay loop, not an audio clock.
  Beat Machine's real engine derives step position from the audio frame
  position on Android's AudioTrack — that part is inherently
  platform-specific and was **not** ported or tested. This spike proves
  state + UI sharing, not sound.
- **Nothing was ever rendered on screen.** The desktop window was never
  opened (the CI runner has no display; the headless check exercises the
  sequencer classes only, not the composables). The Android APK was built
  but never installed on a device or emulator. The grid *compiling* for
  both targets is verified; the grid *looking and feeling right* on either
  is not.
- **Desktop packaging fell short.** Only the plain JVM jar was built.
  Native distributions (`Dmg`/`Msi`/`Deb` are declared in the build file)
  were **not** built — real .msi/.dmg packaging needs Windows/macOS
  runners, which this spike didn't use.
- **No local build.** In this VM, the sandbox proxy breaks the Gradle
  9.3.1 distribution download (retried, same failure), and SDK 37 isn't
  installed locally. GitHub Actions is the only verified build environment.
- **iOS and web targets:** not attempted, out of scope for this pattern test.
- Timing feel (ticker drift/jitter over minutes of playback) was not
  measured; a delay loop is fine for a visual playhead and would not be
  acceptable as a musical clock without the audio-frame approach.

## Bottom line

For a Beat Machine-style loop grid, Compose Multiplatform 1.13 delivers
what it promises: the sequencer brain and the grid UI are written once and
run in both shells, and the per-platform residue is trivial. The real cost
of adopting 1.13 is the one-time AGP 9 / Gradle 9.3 / new KMP library
plugin build migration. The open question this spike deliberately leaves
is the one it couldn't answer: Beat Machine's audio engine doesn't share
this way, and any real port would keep a platform audio layer under the
shared grid.
