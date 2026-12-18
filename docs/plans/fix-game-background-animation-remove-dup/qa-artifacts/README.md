# QA artifacts: stable game background and animations (step A)

Emulator scenarios S1-S9 from `02-development-plan.md` are **blocked, to be run by the user**.
The `Small_Phone` AVD booted, the new debug APK installed and the app launched without a crash,
but the emulator became unresponsive (adb screencap hung) and stayed on the splash screen, so no scenario was verified.
No "before" baseline was captured (it needs a rebuild of the unchanged branch). The emulator was stopped.

| Finding | Status before | Status after | Evidence | Decision |
|---|---|---|---|---|
| A1 duplicate `FloralBackground` | confirmed in code | fixed in code (inner wrapper removed) | code diff; S1/S2 not run | proposal 1 |
| A2 / A3 phase restarts | confirmed in code | fixed in code (frame-clock phase) | S1/S3 not run | proposal 1 |
| A4 sway in px | confirmed in code | 6.dp | S1-S3 not run | proposal 5 |
| A5 tile flip / graphicsLayer | confirmed in code | implemented | S5/S6 not run | proposals 2, 3, 6 |
| A6 onboarding `AnimatedVisibility` | confirmed in code | `visibleState` overload | S8 not run | A6 |
| A7 keys | unchanged | unchanged | S9 not run | proposal 9 |
| A8 keyboard rows | confirmed in code | `remember(language)` | S9 not run | proposal 9 |
| A9 deprecated APIs | none found | `:core:ui:lintDebug` passed | lint | - |

Files: `after/launch-splash-only.png` shows only the splash screen after install (not evidence for any scenario).
