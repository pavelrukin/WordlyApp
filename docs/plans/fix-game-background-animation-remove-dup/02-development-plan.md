# Development plan: stable game background and animations (step A)

> task_slug: `fix-game-background-animation-remove-dup` · type: fix · branch `fix/fix-game-background-animation-remove-dup` from `main` · date: 2026-12-18
> Source: `docs/plans/word-length-learning-mode/01-business-analysis.md` (findings A1-A9, Story 5, FR-7) and `02-development-plan.md` ("Шаг A", proposals 7 and 8). Steps B (word length) and C (native language, translations) are out of scope.
> Stack: Android, Kotlin 2.4.21, Compose BOM 2026.09.00 (Compose runtime/ui/animation 1.13.0 in the Gradle cache), Hilt, Navigation3 1.2.0. No new dependencies, no version changes, no `versionCode`/`versionName` or CI changes.
> No `openspec/` directory, so there is no `tasks.md`.

## Verified facts

Every claim in step A was checked against the code before planning.

| # | Claim | Result | Evidence |
|---|---|---|---|
| A1 | `FloralBackground` is drawn twice | Confirmed. `WordlyTheme` draws it around the whole app (`Theme.kt:67`) and `GameContent` wraps its `Scaffold` in a second one (`GameScreen.kt:117`). There are no other `FloralBackground(` calls. Both use the same `darkTheme`, because `MainActivity.kt:192` calls `WordlyTheme { }` with the default `isSystemInDarkTheme()`, so removing the inner one does not change the colors | grep `FloralBackground\(` |
| A1 | The game screen still shows the theme background after the removal | Confirmed. The game `Scaffold` and `TopAppBar` are transparent (`GameScreen.kt:119,156`) and `colorScheme.background = Color.Transparent` (`Theme.kt:31,41`) | |
| A2 | Five `infiniteTransition.animate*` calls, read only inside `Canvas` | Confirmed (`FloralBackground.kt:35-90`, reads at `:116,124,127`). The jump comes from `rememberInfiniteTransition` starting at phase 0 every time it enters composition | |
| A3 | No `configChanges`, so recreation restarts the animation | Confirmed. `AndroidManifest.xml:22` has no `configChanges`. Orientation is locked to portrait only for `smallestScreenWidthDp < 600` (`MainActivity.kt:308-317`) | |
| A4 | Sway is in pixels | Confirmed: `sin(...) * 20f` px (`FloralBackground.kt:124`). Flower alpha is 0.3 (`:103-105`) | |
| A5 | `LetterTile` reads `scale` in composition and has no flip | Confirmed (`LetterTile.kt:56-60,72`). Also: the "pop" target is `1.1f` for every typed tile that is still `INITIAL`, so typed tiles stay at 110% until the row is submitted. It is a steady enlargement, not a pop | |
| A5 | Hint letters in the current row are `CORRECT` before submission | **New finding, it changes the flip design.** `updateBoardWithCurrentGuess` writes `BoardLetter(hint, CORRECT)` into the current row (`GameViewModel.kt:329-331`). This happens when the lightbulb is pressed and on the first keystroke of each new row, because `revealedHints` gains every green letter after Enter (`:393-396`). A tile that flips on any `INITIAL → final` change would flip on a keystroke | |
| A5 | Game-end dialog and keyboard colors change in the same state update as the board | Confirmed (`GameViewModel.kt:398-407`, `GameScreen.kt:306`) | |
| A6 | `AnimatedVisibility(visible = true)` never animates | Confirmed in code (`TutorialBoard.kt:25-29`). The `visibleState: MutableTransitionState<Boolean>` overload exists in animation 1.13.0 (`AnimatedVisibility.kt:372`) | sources jar |
| A7 | `forEach` without `key(...)` | Confirmed (`GameScreen.kt:375-383`, `Keyboard.kt:94-117`). Keys by index equal positional identity | |
| A8 | Rows rebuilt on every recomposition | Confirmed (`Keyboard.kt:60`) | |
| A9 | No deprecated animation APIs | Nothing found by reading. `:core:ui:lintDebug` and compiler warnings will confirm | |

### Compose API, checked against the Compose 1.13.0 sources

Context7 tools were not callable in this run. The APIs were checked in the `-sources.jar` files of `runtime-android`, `ui-android`, `animation-core-android` and `animation-android` 1.13.0 in `~/.gradle/caches`.

- **`MotionDurationScale` reaches effects.** `createLifecycleAwareWindowRecomposer` adds `MotionDurationScale` to the Recomposer context (`WindowRecomposer.android.kt:333-343`), and `LaunchedEffect` runs in that context. So `coroutineContext[MotionDurationScale]` works inside a `LaunchedEffect`. The Android implementation keeps `scaleFactor` in a `mutableFloatStateOf` that follows the system "animator duration scale" setting (`:423-449`). It is snapshot state, so `snapshotFlow { scale.scaleFactor }` reacts when the setting changes at runtime.
- **What happens today when animations are off.** `InfiniteTransition.run()` calls `skipToEnd()` on every frame when `durationScale == 0f` (`InfiniteTransition.kt:182-185`). The background is static at its end values, but the frame loop keeps running. There is no hang. Story 5 AC4 is already met, and the new code must not make it worse.
- **`withFrameMillis` vs `withInfiniteAnimationFrameMillis`.** `withInfiniteAnimationFrameMillis` (animation-core) is `withFrameNanos` routed through `InfiniteAnimationPolicy` (`InfiniteAnimationPolicy.kt`). `ComposeTestRule` installs that policy so infinite animations do not keep tests from going idle (`ui/platform/InfiniteAnimationPolicy.kt:24-34`). `rememberInfiniteTransition` uses the same function. A plain `withFrameMillis` loop does not respect the policy, so any instrumented test that renders `WordlyTheme` would never go idle. **The plan uses `withInfiniteAnimationFrameMillis`** instead of the `withFrameMillis` named in the source plan.
- **The frame time base** is the `Choreographer` vsync time, which is based on `System.nanoTime()` (CLOCK_MONOTONIC). It stays continuous when the Activity is recreated in the same process. This is what lets the phase continue after recreation.
- **`Modifier.scale(x)`** is `graphicsLayer(scaleX = x, scaleY = x)` with the value captured at composition (`draw/Scale.kt:39-57`). Moving the read into the `graphicsLayer { }` lambda block moves it to the layer phase, the same way `KeyItem` already does it (`Keyboard.kt:178-181`).
- **Animation spec delays are scaled.** `tween(delayMillis = …)` is part of the animation's play time, which is divided by `durationScale` (`SuspendAnimation.kt:325-339`). A manual `delay()` is not scaled. So the flip stagger goes into `delayMillis`, not into `delay()`.

### Environment

- `android` CLI: `<ANDROID_CLI_PATH>`. `adb` is in the SDK `platform-tools`.
- Existing AVDs: `Small_Phone`, `Pixel_6_Pro`, `Pixel_10_Pro_XL`, `Pixel_Tablet`, `Resizable_Experimental`. No device was connected while planning.
- Debug package: `com.rukinpavel.wordlyapp.debug` (`app/build.gradle.kts:14,35`). `targetSdk` 37, so predictive back is on by default on Android 16+ images.

## Proposals

### 1. The background phase comes from the frame clock through `withInfiniteAnimationFrameMillis`. A `mutableLongStateOf` starts at the current monotonic time and is read only inside the `Canvas` draw lambda. `MotionDurationScale` is followed: at 0 the frame loop stops and the last frame stays, any other value scales the speed as today
**Why not just remove the duplicate (1a)?** Removing it fixes the jump on Game ↔ Settings, because the theme background sits above `NavDisplay` and never leaves composition. It does not fix the restart on Activity recreation (A3: dark-mode switch, fold/unfold, tablet rotation), and the frame loop would keep running every frame with animations off. Starting the state at "now" instead of 0 avoids one frame at phase 0 after each recreation. A plain `withFrameMillis` (the source plan's wording) would hang Compose UI tests that render `WordlyTheme`.
Alternatives:
- 1a — remove only the second `FloralBackground` in `GameScreen`: about 3 lines, A3 and the reduce-motion loop stay.
- 1b — plain `withFrameMillis` as the source plan says: same visual result, but instrumented tests that render the theme never go idle.
- 1c — `android:configChanges` so the Activity is not recreated: affects resources, locale and orientation app-wide, hard to verify.

### 2. Flip only for rows that have just been submitted. `WordGrid` gets `submittedRowCount: Int = 0` and `GameContent` passes `uiState.currentRow`. `LetterTile` gets `revealDelayMillis: Int? = null`, where `null` means no flip. A tile flips only when its `state` changes from `INITIAL` to a result inside a row where `rowIndex < submittedRowCount`
**Why not flip on every `INITIAL → result` change, as the source plan says (2a)?** Hint letters appear in the current row as `CORRECT` when the lightbulb is pressed and on the first keystroke of each new row (`GameViewModel.kt:329-331,393-396`). The rule from the source plan would flip those tiles while the player types. Enter changes the row's states and `currentRow` in one state update, so the submitted row is flipped in the same composition. Restored boards are never flipped, because the tile remembers the state it first showed.
Alternatives:
- 2a — flip on any `INITIAL → result` change: no `WordGrid` change, but hint tiles flip while typing.
- 2b — no flip (only `graphicsLayer` and the A6/A8 fixes): smallest diff, colors still change instantly (source plan 8a).

### 3. Flip timing: two halves of 250 ms each (`rotationX` 0 → 90°, swap colors, 90° → 0), stagger `col * 250 ms` through `tween(delayMillis = …)`. A 5-letter row takes about 1.5 s
**Why not one 0 → 180° rotation with counter-rotated content, as `TutorialTile` does (3a)?** Two halves need no mirrored content layer and change the colors with exactly one recomposition, at the midpoint. With 180° the colors have to follow `rotation > 90f`, which is read in composition on every frame, the same cost A5 is meant to remove. With the delay inside the `tween`, the stagger is skipped when animations are off.
Alternatives:
- 3a — 180° flip copied from `TutorialTile`: consistent with onboarding, needs a per-frame color read or a second layer.
- 3b — no stagger (source plan 8b): simpler, but the whole row flips at once.

### 4. The game-end dialog and the keyboard colors are not delayed until the flip ends
**Why not hold the dialog for the duration of the row reveal (4a)?** The delay would need a timer in `GameContent` tied to the flip duration, plus handling for rotation and restore while it is pending. That is new behavior beyond step A. The risk is visible: on a winning or losing guess, the dialog and its scrim cover the last row while it flips. The emulator run records this so the user can decide on a follow-up.
Alternatives:
- 4a — in `GameContent`, show the end dialog after `LaunchedEffect(gameStatus) { delay(revealDuration) }`: the final flip can be seen, adds UI state and timing logic.
- 4b — also delay the keyboard colors: matches classic Wordle, needs the same timing in `Keyboard`.

### 5. The flower sway becomes `6.dp` instead of the literal `20.dp`
**Why not `20.dp` (5a)?** The current `20f` px is about 6 dp on the xxhdpi/xxxhdpi phones the app is tested on (Pixel 6 Pro density 3.5 gives 5.7 dp). `20.dp` would make the sway three to four times larger on those phones, but the brief asks to keep the visual. With `6.dp` the amplitude looks the same on modern phones and stays the same across densities, which is the A4 fix.
Alternatives:
- 5a — `20.dp`, the source plan's literal value: density-independent, but the sway is visibly stronger.
- 5b — keep `20f` px: no visual change at all, A4 stays.

### 6. The "pop" keeps today's look: typed tiles stay at 1.1x until submission. Only the read moves into `graphicsLayer { }`
**Why not make it a real pop, 1.0 → 1.1 → 1.0 on each keystroke (6a)?** That is a behavior change the user has not asked for (global rule: no changes without consent). A real pop would probably look more current, and the emulator screenshots of a typed row are attached so the user can decide.
Alternatives:
- 6a — real pop with `Animatable` on each `char` change: closer to modern Wordle, changes the look of a typed row.

### 7. Emulator checks use the existing AVDs: `Small_Phone`, `Pixel_6_Pro`, `Resizable_Experimental` (foldable) and `Pixel_Tablet`. No 320x640 AVD is created
**Why not create a 320x640 AVD as A0 lists (7a)?** That size matters for the grid budget in FR-6 (steps B and C). Step A does not change layout sizes, and the tiles keep their size while flipping. The existing AVDs cover phone, foldable (fold/unfold) and tablet (rotation recreates the Activity).
Alternatives:
- 7a — create a 320x640 mdpi AVD: one more device for each before/after run, no extra information for step A.

### 8. Screenshots (`.png`) and `android layout` dumps (`.json`) go to `qa-artifacts/`. Screen recordings (`.mp4`) are kept locally and listed with their frame stills, but are not added to the repository
**Why not keep everything in the repository (8a)?** Each 10-second recording at device resolution is several MB, and about 12 before/after clips would add tens of MB to the git history for a fix. Still frames from the transition (before and after the jump) show the evidence.
Alternatives:
- 8a — keep the `.mp4` files in `qa-artifacts/` as well: full evidence in the PR, larger repository.
- 8b — attach the recordings to the PR description by hand: no repository growth, but the evidence lives outside the repository.

### 9. A7 stays unchanged: no `key(...)` in `WordGrid` or `Keyboard`. A8 uses `remember(language)`
**Why not add `key(index)` (9a)?** A key by column index equals positional identity, so it changes nothing. A key by letter would reset the flip and pop state on every keystroke. A7 is reopened only if the emulator shows an artifact when the language changes.
Alternatives:
- 9a — `key(rowIndex, colIndex)`: no behavior change, more code.

## Files

### Modified
- `core/ui/src/main/kotlin/com/rukinpavel/wordlyapp/core/ui/FloralBackground.kt` — remove `rememberInfiniteTransition` and the five `animate*` calls. Phase comes from the frame clock, follows `MotionDurationScale`, sway in dp (proposals 1 and 5). The public signature `FloralBackground(modifier, darkTheme, content)` does not change.
- `core/ui/src/main/kotlin/com/rukinpavel/wordlyapp/core/ui/LetterTile.kt` — `revealDelayMillis: Int? = null`, two-half flip with `Animatable`, scale and rotation read in `graphicsLayer { }` (proposals 2, 3 and 6). The existing parameters and their order do not change. The new parameter goes after `modifier`, as `Keyboard` does with its trailing optional parameters.
- `core/ui/src/main/kotlin/com/rukinpavel/wordlyapp/core/ui/Keyboard.kt` — `val rows = remember(language) { … }` (A8). One line.
- `feature/game/src/main/kotlin/com/rukinpavel/wordlyapp/feature/game/GameScreen.kt` — remove the `FloralBackground` wrapper and the imports `FloralBackground` and `isSystemInDarkTheme` (A1). Re-indent only the `Scaffold` block that loses one nesting level. `WordGrid` gets `submittedRowCount: Int = 0` and passes `revealDelayMillis` (proposal 2). `GameContent` passes `uiState.currentRow`.
- `feature/onboarding/src/main/kotlin/com/rukinpavel/wordlyapp/feature/onboarding/components/TutorialBoard.kt` — `AnimatedVisibility(visibleState = remember { MutableTransitionState(false).apply { targetState = true } }, …)` (A6).

### Created
- `docs/plans/fix-game-background-animation-remove-dup/qa-artifacts/` — `before/` and `after/` subfolders with screenshots, `android layout` dumps and a `README.md` index holding the A1-A9 status table (proposal 8).
- `docs/plans/fix-game-background-animation-remove-dup/02-development.md` — the dev-phase report (pipeline deliverable).

### Not changed
`Theme.kt`, `MainActivity.kt`, `AndroidManifest.xml`, `TutorialTile.kt`, `GameViewModel.kt`, `GameContract.kt`, all strings, `libs.versions.toml`, Gradle files, CI workflows, `versionCode`/`versionName`, all existing tests. `GameScreenTest` keeps compiling: `WordGrid` gains only a parameter with a default, and `GameContent` keeps its signature.

## Implementation design

### FloralBackground (A1 follow-up, A2, A3, A4)

```kotlin
@Composable
fun FloralBackground(modifier: Modifier = Modifier, darkTheme: Boolean = false, content: @Composable () -> Unit) {
    val frameTimeMillis = remember { mutableLongStateOf(System.nanoTime() / NANOS_PER_MILLI) }
    LaunchedEffect(Unit) {
        val motionScale = coroutineContext[MotionDurationScale]
        snapshotFlow { motionScale?.scaleFactor ?: 1f }.collectLatest { scale ->
            if (scale == 0f) return@collectLatest // animations off: keep the last frame
            while (true) {
                withInfiniteAnimationFrameMillis { frameTimeMillis.longValue = (it / scale).toLong() }
            }
        }
    }
    val flowers = remember { /* unchanged, Random(42) */ }
    val swayAmplitudePx = with(LocalDensity.current) { SWAY_AMPLITUDE.toPx() }
    Box(modifier = modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val time = frameTimeMillis.longValue          // read in draw phase only
            val colorPhase = trianglePhase(time, COLOR_HALF_PERIOD_MS)
            val rotation = loopPhase(time, ROTATION_PERIOD_MS) * 360f
            val sway = loopPhase(time, SWAY_PERIOD_MS) * 2f * PI.toFloat()
            // colorStart = lerp(start, mid, colorPhase), colorMid = lerp(mid, end, colorPhase),
            // colorEnd = lerp(end, start, colorPhase): the same mapping the three animateColor calls produce today
            // drawRect + flowers exactly as today, sway * swayAmplitudePx instead of * 20f
        }
        content()
    }
}
```

- `trianglePhase(timeMs, halfPeriodMs)`: `t = timeMs % (2 * halfPeriodMs)`, then `t / half` while rising and `2 - t / half` while falling. This reproduces `tween(18000) + RepeatMode.Reverse` (18 s each way, 36 s full cycle). `loopPhase(timeMs, periodMs) = (timeMs % periodMs).toFloat() / periodMs` for rotation (60 s) and sway (10 s). Both are private top-level functions. The modulo is done on `Long`, so floats keep their precision after days of uptime.
- Constants are `private const val` (`COLOR_HALF_PERIOD_MS = 18_000L`, `ROTATION_PERIOD_MS = 60_000L`, `SWAY_PERIOD_MS = 10_000L`, `NANOS_PER_MILLI = 1_000_000L`) plus `private val SWAY_AMPLITUDE = 6.dp`.
- Dividing by `scale` keeps today's behavior for 0.5x and 5x scales. A change of scale shifts the phase once, which is acceptable because the user changed a developer setting.
- Starting the state at `System.nanoTime() / 1e6` gives the same time base as the `Choreographer` frame time, so the first drawn frame after recreation already has the continued phase. With animations off, that first frame is what stays on screen: a static background with no frame loop.
- `LaunchedEffect`, `snapshotFlow` and `collectLatest` keep cancellation intact (no `CancellationException` is caught). No `GlobalScope`, no `runBlocking`.
- Imports to add: `androidx.compose.animation.core.withInfiniteAnimationFrameMillis`, `androidx.compose.runtime.LaunchedEffect`, `mutableLongStateOf`, `snapshotFlow`, `androidx.compose.ui.MotionDurationScale`, `androidx.compose.ui.graphics.lerp`, `androidx.compose.ui.platform.LocalDensity`, `androidx.compose.ui.unit.dp`, `kotlinx.coroutines.flow.collectLatest`, `kotlin.math.PI`. Remove the unused `animateColor`, `LinearEasing`, `RepeatMode`, `animateFloat`, `infiniteRepeatable`, `rememberInfiniteTransition`, `tween`, `getValue`. The developer confirms that `lerp(Color, Color, Float)` is `androidx.compose.ui.graphics.lerp` by checking with the IDE or a compile before finishing.

### LetterTile (A5)

```kotlin
@Composable
fun LetterTile(char: Char, state: LetterState, size: Dp, modifier: Modifier = Modifier, revealDelayMillis: Int? = null) {
    var shownState by remember { mutableStateOf(state) }   // first composition: no flip (restore, recreation)
    val flipRotation = remember { Animatable(0f) }
    LaunchedEffect(state) {
        if (revealDelayMillis != null && shownState == LetterState.INITIAL && state != LetterState.INITIAL) {
            flipRotation.animateTo(90f, tween(FLIP_HALF_MS, delayMillis = revealDelayMillis))
            shownState = state
            flipRotation.animateTo(0f, tween(FLIP_HALF_MS))
        } else {
            flipRotation.snapTo(0f)
            shownState = state
        }
    }
    // background, border and text colors are derived from shownState (same `when` blocks as today)
    val scale by animateFloatAsState(/* unchanged target and spring */)
    Surface(
        modifier = modifier.size(size)
            .graphicsLayer {
                val pop = if (char != ' ' && shownState == LetterState.INITIAL) scale else 1f
                scaleX = pop; scaleY = pop
                rotationX = flipRotation.value
                cameraDistance = 12f * density
            }
            .shadow(…).border(…),   // order kept: the layer sits where .scale(...) was
        …
    )
}
```

- When the row is reset for a new game (result to `INITIAL`), the `else` branch snaps the tile without animation.
- If a tile leaves composition in the middle of a flip (navigation, recreation), the next composition starts from `remember { mutableStateOf(state) }` with the final state, so it shows the result with no flip.
- `cameraDistance` is the same as in `TutorialTile` (`TutorialTile.kt:83`), so the perspective looks the same as in onboarding.
- `FLIP_HALF_MS = 250` is a private constant in `LetterTile.kt`. `WordGrid` uses a matching private `REVEAL_STAGGER_MS = 250` in `GameScreen.kt`.
- The preview `LetterTilePreview` does not change. A flip only runs on a state change, so a static preview shows the final states.

### WordGrid (A5)

`fun WordGrid(board: List<List<BoardLetter>>, modifier: Modifier = Modifier, submittedRowCount: Int = 0)`. Iterate with `forEachIndexed` for rows and columns, and pass `revealDelayMillis = if (rowIndex < submittedRowCount) colIndex * REVEAL_STAGGER_MS else null`. In `GameContent`: `WordGrid(board = uiState.board, submittedRowCount = uiState.currentRow)`.

### TutorialBoard (A6) and Keyboard (A8)

As described under "Files". Add the imports `androidx.compose.animation.core.MutableTransitionState` and `androidx.compose.runtime.remember` in `TutorialBoard`. `Keyboard` already imports `remember`.

## Implementation order

1. **A0 baseline (no code changes).** Build `./gradlew :app:assembleDebug` on the unchanged branch and run the emulator scenarios below. Save to `qa-artifacts/before/`.
2. **A1** `GameScreen.kt`: remove the second background. Build.
3. **A2** `FloralBackground.kt`: frame-clock phase, reduce motion, sway in dp.
4. **A5** `LetterTile.kt` and `WordGrid` in `GameScreen.kt`: flip and `graphicsLayer`.
5. **A6** `TutorialBoard.kt`.
6. **A8** `Keyboard.kt`.
7. `./gradlew ktlintFormat`, then `./gradlew ktlintCheck`, `./gradlew test`, `./gradlew :app:assembleDebug`, `./gradlew :core:ui:lintDebug`.
8. **A6 re-run** of the emulator scenarios on the new APK. Save to `qa-artifacts/after/`. Fill in the status table in `qa-artifacts/README.md`.
9. Write `02-development.md`. Do not commit or push (the pipeline and the user decide).

## Verification plan

### Build and static checks (after each Kotlin change, before reporting done)
1. `./gradlew ktlintFormat`
2. `./gradlew ktlintCheck`
3. `./gradlew test` (existing JVM tests: `GameViewModelTest`, `SettingsViewModelTest`, `GameEngineTest`, `WordDictionaryTest`, `UiResourcesTest`, `LanguageTest`. None of them touch the changed composables, and all must stay green)
4. `./gradlew :app:assembleDebug`
5. `./gradlew :core:ui:lintDebug` (A9: no new deprecation or lint warnings in the changed files). Optional: `:feature:game:lintDebug`, `:feature:onboarding:lintDebug`.
6. Optional, if an emulator is up: `./gradlew :feature:game:connectedDebugAndroidTest`. `GameScreenTest` must still pass, and it must not time out waiting for idle (this checks the `InfiniteAnimationPolicy` choice from proposal 1, although `GameContent` no longer draws the background itself).

### Emulator scenarios (A0 before, A6 after), with the `android` CLI and `adb`
Setup on each AVD: `android emulator start <AVD>`, then `android run --apks=app/build/outputs/apk/debug/app-debug.apk`. Reset settings first with `adb shell settings put global animator_duration_scale 1` and `adb shell cmd uimode night no`.

| ID | Scenario | AVD | Evidence |
|---|---|---|---|
| S1 | Game → Settings → toolbar back; Game → Settings → system back gesture; predictive back (slow swipe from the edge, held, then released and cancelled) | Pixel_6_Pro | `adb shell screenrecord --time-limit 10 /sdcard/s1.mp4` + `adb pull`; `android screen capture -o qa-artifacts/{before,after}/s1-*.png` before, during and after the transition; frame stills from the recording where the gradient jumps (before) or does not (after) |
| S2 | Number of background layers on the game screen | Pixel_6_Pro | `android layout -p -o qa-artifacts/{before,after}/s2-game-layout.json`. `Canvas` has no semantics node and may not appear. If it does not, the evidence is the code diff plus Layout Inspector (Studio) showing one `FloralBackground` canvas, done by the user if Studio is not driven from the CLI |
| S3 | Dark ↔ light switch while in the game (recreates the Activity) | Pixel_6_Pro | `adb shell cmd uimode night yes/no`; screenshots right before and after. After the fix, the flowers' angle and gradient continue (only the palette changes) |
| S4 | Animations off | Small_Phone | `adb shell settings put global animator_duration_scale 0`, cold start, open the game, type and submit a row; two screenshots 5 s apart must be identical in the background. Flips finish instantly, nothing hangs. Then restore `1` |
| S5 | Submit rows: flip with stagger; hint (lightbulb) letter does not flip; win and loss rows with the dialog (proposal 4); a typed row at 1.1x (proposal 6) | Small_Phone, Pixel_6_Pro | screenrecord of submitting a guess; screenshots |
| S6 | Restore with no flip: in the middle of a game, `adb shell am kill com.rukinpavel.wordlyapp.debug` while in the background, then relaunch; rotate the tablet (`adb shell settings put system accelerometer_rotation 0` + `user_rotation 1`) | Pixel_Tablet | screenshots; the submitted rows show colors with no flip replay |
| S7 | Fold/unfold during a game | Resizable_Experimental | switch the posture in the emulator's extended controls (or `adb emu fold` / `adb emu unfold` if this emulator build supports it; not verified); screenshots before and after |
| S8 | Onboarding board appears with fade and scale (A6) | Pixel_6_Pro | `adb shell pm clear com.rukinpavel.wordlyapp.debug`, launch, screenrecord the first second |
| S9 | Keyboard language switch (A7/A8): change the language in Settings and return | Pixel_6_Pro | screenshots; look for leftover key colors or a stale animation |

Results go into `qa-artifacts/README.md` as a table: finding (A1-A9), status before (confirmed / not confirmed), status after, artifact links, decision (the proposal number). Recordings stay local (proposal 8). Their file names are listed in the README.

If the emulator or `android` CLI fails on this machine (for example, no hardware acceleration or the AVD does not boot), the dev report marks S1-S9 as **blocked, to be run by the user** and does not claim them as verified.

## Risks and edge cases

- **Instrumented tests and infinite loops.** A frame loop that bypasses `InfiniteAnimationPolicy` would keep `ComposeTestRule` from going idle. Mitigation: `withInfiniteAnimationFrameMillis` (proposal 1). `GameScreenTest` does not wrap content in `WordlyTheme` today, so it is not affected either way.
- **One frame at phase 0 after recreation.** This happens if the state starts at 0. Mitigation: initialize from `System.nanoTime()`, the same time base as `Choreographer`.
- **Time base mismatch.** If the frame clock is ever not based on `System.nanoTime` (for example in previews or layoutlib), the first frame may differ slightly from the second. This is only cosmetic in previews.
- **Phase jump on process death.** The monotonic clock continues, so after a process restart the phase still continues (it is not reset to 0). The jump can only come from the time it takes to restart, which is acceptable.
- **The reduce-motion frame is not phase 0.** The source plan said "phase 0". This plan freezes the first frame instead, to avoid a visible snap when the setting is read. Today the app freezes at the end values. Either way the background is static, which is what Story 5 AC4 requires.
- **Flip and the game-end dialog.** The dialog covers the last row's flip (proposal 4). Visible on the S5 recording.
- **Keyboard colors before the tiles.** Keys show the result about 1 s before the last tile flips (proposal 4b alternative).
- **Hint tiles inside a submitted row** already were `CORRECT` and do not flip, so a row can flip with gaps. This is intended (proposal 2). Visible on S5.
- **Rapid input during a flip.** Enter on the next row cannot happen until a full row is typed, which takes longer than about 1.5 s in practice. If it does happen, each tile's `LaunchedEffect` is independent, so nothing is lost.
- **`Surface` + `graphicsLayer` + `shadow` order.** The layer replaces `.scale(...)` in the same chain position, so the shadow and border rotate with the tile. Check on S5 that the shadow has no artifacts at 90°.
- **Flowers "disappearing" under panels (A4 hypothesis).** This is not fixed by alpha changes. The plan only makes the sway density-independent. If S1-S3 show the flowers hidden by the hint card (alpha 0.75) or the keyboard panel (0.55), it is reported as a follow-up for the user to decide, not changed here (no new design, BA question 5).
- **Battery.** One frame loop instead of two infinite transitions on the game screen. With animations off, no loop at all (today it keeps ticking).
- **Emulator availability.** No device was connected during planning. The S1-S9 evidence depends on a working AVD. See the fallback in the verification plan.
- **Predictive back gesture through `adb`.** A long `input swipe` from the edge approximates a held gesture, but it may not trigger predictive back on every system image. If it does not, the user does S1 by hand and records it.

## Contract for frontend

No frontend contract
