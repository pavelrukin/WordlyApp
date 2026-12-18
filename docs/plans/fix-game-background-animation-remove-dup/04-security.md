# Security Review: stable game background and animations (step A)

Scope: `FloralBackground.kt`, `LetterTile.kt`, `Keyboard.kt` (core/ui), `GameScreen.kt` (feature/game), `TutorialBoard.kt` (feature/onboarding), plus the new folder `docs/plans/fix-game-background-animation-remove-dup/` (including `qa-artifacts/`).

Method note: this agent has no shell, so `git diff -w` was not run. The five changed files were read in full and compared with `02-development.md`. The start-of-session `git status` shows only these five files modified plus the untracked docs folder, so there are no manifest, Gradle, dependency or resource changes.

## Summary
- Critical: 0 (handed to the fix pass)
- High: 0 (handed to the fix pass)
- Medium: 0 (documented as recommendations)
- Out of scope (Low/Info): 2 (one doc-hygiene item the caller asked about, one non-security quality note)

No code change is required for security reasons. Nothing blocks the pipeline.

## Critical findings (for the fix pass)
None.

## High findings (for the fix pass)
None.

## Medium recommendations (not fixed this run)
None.

## Checks performed (all clean unless listed under Out of scope)

- Secrets scan: `aws[_-]?access|api[_-]?key|secret|password|bearer|token` (case-insensitive) over the five changed files and over the whole new docs folder: 0 matches.
- Wider scan of the docs folder for absolute user paths, e-mails, IPv4 addresses, emulator serials, ANDROID_ID/IMEI, keystores, `ghp_`/`AKIA` tokens: 1 match (see Out of scope, item 1).
- Screenshot `qa-artifacts/after/launch-splash-only.png`: viewed. It shows only the app splash icon on a blank screen. No status bar contents, notifications, account names, device identifiers or user data. Safe to commit.
- `qa-artifacts/README.md`: contains only the AVD name `Small_Phone` and the findings table. No sensitive data.
- Logging: no `Log.*`, `println`, `Timber` or any other logging in the changed files. Nothing sensitive is logged.
- Exceptions: no `try/catch` anywhere in the changed code. `animateTo`, `snapTo` and `withInfiniteAnimationFrameMillis` are suspending and cancellable. `CancellationException` is not swallowed. No silent-failure pattern.
- Manifest and exported components: no changes. No intents, no deep links, no WebView, no file or network access in the changed code.
- Dependencies: no `libs.versions.toml` or Gradle change (`androidx.compose.animation.core.withInfiniteAnimationFrameMillis` and `androidx.compose.ui.MotionDurationScale` come from the already-used Compose BOM).
- Resource and DoS risk in `FloralBackground.kt:45-53`:
  - The `while (true)` frame loop runs in a `LaunchedEffect(Unit)`, so it is cancelled when the composition leaves. `FloralBackground` has a single call site (`Theme.kt:67`, above the navigation host), so exactly one loop exists. The duplicate inner instance was removed from `GameScreen.kt`.
  - `collectLatest` cancels the previous loop when the animator duration scale changes, so loops do not stack.
  - When the system animator duration scale is 0 the loop is not started (`return@collectLatest`). This is better than before: the old `InfiniteTransition` kept ticking every frame with animations off.
  - `withInfiniteAnimationFrameMillis` is driven by the window recomposer clock, which Compose pauses when the lifecycle is below STARTED. No frame work happens while the app is in the background.
  - No divide-by-zero: the `scale == 0f` case is excluded before `it / scale`.
- `LetterTile.kt:48-57`: the flip is purely presentational. `shownState` is set from the already-computed `state`, so the animation does not reveal or leak the target word. Cancellation mid-flip is safe: the next effect run does `snapTo(0f)` and assigns `shownState`. There is no suspension point between the end of the first half and `shownState = state`, so there is no half-applied state.
- `GameScreen.kt:380-386`: `rowIndex < submittedRowCount` and `colIndex * REVEAL_STAGGER_MS` are client-side values bounded by the board size (small ints). No overflow, no untrusted input.
- `TutorialBoard.kt:27-28`: the `MutableTransitionState` is created inside `remember`; no leak. `states[i]` and `word[i]` indexing is unchanged and out of this diff's scope.
- Keyboard `remember(language)`: pure derivation from an enum. No risk.

## Out of scope (Low/Info)

1. Absolute local user path in a doc that will be committed — `docs/plans/fix-game-background-animation-remove-dup/02-development-plan.md:40`
   Text: `` `android` CLI: `<ANDROID_CLI_PATH>` ``. It exposes the local Windows username. No other plan folder under `docs/` contains an absolute user path (searched `C:[\\/]Users` across `docs/`: this is the only hit), so it is a new instance. Suggested change, to be made by the owner of the doc: replace the path with `<ANDROID_CLI_PATH>` (or just "the `android` CLI on PATH / in the Android CLI install folder"). Low because a username alone is not a credential. Should be done before the docs folder is committed or pushed.

2. Float precision loss in the phase calculation (non-security, correctness/perf) — `core/ui/.../FloralBackground.kt:50`
   `(it / scale).toLong()` divides a `Long` millisecond value by a `Float`, so Kotlin converts to `Float` (24-bit mantissa). The Choreographer frame time is milliseconds since boot, so after a few days of uptime the value is above 2^27 ms and the timeline moves in steps of 16 ms or more (64 ms above about 6 days), which makes the background and flower sway visibly choppy on long-uptime devices. Suggested change: `frameTimeMillis.longValue = (it / scale.toDouble()).toLong()`. This is not exploitable and is not applied in this run. It is worth passing to the dev or QA pass.

Info, not a finding: the Canvas draw block allocates `listOf(...)`, a `Brush` and a `Path` per flower on every frame. This is a performance note only and has no security impact.

Info, not re-raised: the AdMob consent (CMP/UMP) gap stays user-accepted (decision D3, add-eu-languages). No ad or consent code was touched by this change.
