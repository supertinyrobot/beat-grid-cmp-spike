# Beat Grid — Compose Multiplatform Spike

A small, reversible spike copying the **Beat Machine loop-grid pattern**
(16 steps per bar, one boolean pattern per track, 16th-note step timing)
into Compose Multiplatform, to test one question:

> Can the *same* shared code — sequencer state, timing ticker, and the grid
> UI itself — drive both an Android shell and a desktop (JVM) shell?

- `shared/` — all of it: `StepSequencer` (state + coroutines ticker) and
  `App()` (the grid UI), in `commonMain`, plus JVM unit tests in `commonTest`.
- `androidApp/` — a ~14-line `ComponentActivity` that calls `App()`.
- `desktopApp/` — a ~13-line `application { Window { App() } }` main.

See `VERDICT.md` for the result. This spike does not modify Beat Machine.
