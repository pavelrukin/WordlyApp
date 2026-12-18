# Development: stable game background and animations (step A)

## Files created
- docs/plans/fix-game-background-animation-remove-dup/qa-artifacts/README.md — A1-A9 status table, S1-S9 marked blocked
- docs/plans/fix-game-background-animation-remove-dup/qa-artifacts/after/launch-splash-only.png — splash screenshot only

## Files modified
- core/ui/.../FloralBackground.kt — frame-clock phase (`withInfiniteAnimationFrameMillis`, `mutableLongStateOf` read only in `Canvas`), follows `MotionDurationScale` (0 stops the loop), sway `6.dp`
- core/ui/.../LetterTile.kt — `revealDelayMillis: Int? = null`, two-half flip (2 x 250 ms) via `Animatable`, scale/rotation read in `graphicsLayer { }`
- core/ui/.../Keyboard.kt — `remember(language)` for rows (A8)
- feature/game/.../GameScreen.kt — removed inner `FloralBackground` and its imports (Scaffold re-indented by ktlintFormat); `WordGrid(submittedRowCount)` with `REVEAL_STAGGER_MS = 250`; `GameContent` passes `uiState.currentRow`
- feature/onboarding/.../TutorialBoard.kt — `AnimatedVisibility(visibleState = MutableTransitionState(false).apply { targetState = true })` (A6)

## Key design decisions
1. Followed the approved proposals 1-9 as written.
2. Flip only for rows with `rowIndex < submittedRowCount`; a tile remembers its first-shown state so restores and recreations do not flip.
3. Stagger goes into `tween(delayMillis)` so it is scaled by animator duration scale.
4. `lerp` is `androidx.compose.ui.graphics.lerp`; it compiled.

## Deviations from spec
None. Import order and indentation are as ktlintFormat produced.

## Manual verification done
- `./gradlew ktlintFormat`: BUILD SUCCESSFUL (reformatted the changed files).
- `./gradlew ktlintCheck`: BUILD SUCCESSFUL.
- `./gradlew test`: BUILD SUCCESSFUL.
- `./gradlew :app:assembleDebug`: BUILD SUCCESSFUL, no `w:`/`e:` compiler lines in the filtered output.
- `./gradlew :core:ui:lintDebug`: BUILD SUCCESSFUL.
- Emulator: `Small_Phone` booted, APK installed, app launched, no AndroidRuntime errors seen, then the emulator hung on the splash screen. S1-S9 are **blocked, to be run by the user**. No "before" baseline captured. Emulator process stopped.

## Open issues / blockers for next phases
- Visual behavior (flip, shadow at 90 degrees, background continuity across back/dark-mode/fold, end dialog covering the last flip) is unverified on a device.
- `:feature:game:connectedDebugAndroidTest` was not run.
- Nothing committed, per instructions.
