# Security Review: Selectable word length 5/6/7 (step B)

Branch `feature/word-length-selection`, base `main`. Reviewer: security analyst (report-only, no code changed).

## Method and limits
- Read: `02-development.md`, the four `02-development-content-*.md` reports, and the current content of every changed file named in them (GameViewModel, GameContract, GameScreen, GameEngine, ValidateWordUseCase, LocalWordRepository, WordDictionary, UserPreferencesRepositoryImpl, SettingsViewModel, SettingsScreen, WordLength, all 9 `strings.xml`, the three data/game/settings test files, the manifest and backup XML).
- All 8 dictionaries were read from the first 6-letter entry to the end (about 2,666 entries in total, including the 5-letter block; the files are 330 to 380 lines each, about 25-35 KB, not about 2,000 lines).
- No shell was available in this run, so no `git diff` was possible. Findings are based on the current file state plus the developer reports. "Unchanged" for manifest, Gradle and CI is established by file modification times (see item 7), not by a diff.
- The AdMob consent gap (decision D3) is a known, user-accepted item and is not re-reported.

## Summary
- Critical: 0 (handed to the fix pass)
- High: 0 (handed to the fix pass)
- Medium: 1 (documented as recommendation)
- Out of scope (Low/Info): 3 Low plus Info notes
- Nothing blocks merge from a security standpoint. There is no must-fix item.

## Critical findings (for the fix pass)
None.

## High findings (for the fix pass)
None.

## Medium recommendations (not fixed this run)

### 1. Hint and ENTER handlers dereference an empty target word (crash) - GameViewModel.kt:244, :376 (GameEngine.kt:19-20)
**Issue:** `targetWord` is `""` from `resetGame()` (line 298) until `loadNewWord()` succeeds, and stays `""` for good when the load fails (`loadNewWord` throws "Empty word received" or the dictionary read fails, lines 189-198). In that state `gameStatus` is still `PLAYING`, the keyboard in `GameScreen.kt:226-234` is still enabled (the spinner at line 239 and the retry column at line 243 are overlays that do not block the keyboard), and neither `handleHintClick` (line 232) nor `handleEnterClick` (line 355) checks `targetWord`/`isLoading`. Result: `targetWord[hintIdx]` (line 244) or `GameEngine.checkGuess` -> `targetWord[i]` (GameEngine.kt:19-20) throws `StringIndexOutOfBoundsException` on the main thread.
**Exploit / trigger:** not attacker-controlled. Needs a dictionary load failure (asset missing or corrupt, which cannot happen in a signed APK) or a tap inside the cold-start loading window (DataStore read plus first asset read). Then one tap on the hint button, or typing a full word and ENTER, kills the app.
**Relation to this change:** the structure is not new, but this change adds a second reset trigger (language or length change from Settings). After the first read the dictionary is cached and the reload is effectively synchronous, so the new window is negligible. The 100-words-per-length test in `WordDictionaryTest` protects against an empty length bucket in the shipped assets.
**Recommended fix:** in `GameViewModel.onEvent` (lines 204-229) guard `OnKeyClick`, `OnDeleteClick`, `OnEnterClick` and `OnHintClick` with `targetWord.isNotEmpty() && !_uiState.value.isLoading` (or add `if (targetWord.isEmpty()) return` as the first line of `handleHintClick` and `handleEnterClick`). Optionally pass `enabled = uiState.targetWord.isNotEmpty() && !uiState.isLoading` to `Keyboard` in `GameScreen.kt` line 226. Add a ViewModel test: repository returns `""`, then `OnEnterClick` and `OnHintClick` must not throw.
**Why deferred:** reliability hardening for a path that needs a corrupt APK or a sub-100 ms tap window, outside the scope of this feature, and the global rules say to report neighbouring issues instead of fixing them unasked.

## Out of scope (Low/Info)

### Low
1. **Saved-state restore does not range-check or type-check everything** - GameViewModel.kt:123, 132-139, and 123-130.
   - `current_row` is restored as is. A value of 6 or more means no row matches in `mapIndexed`, `isLastAttempt` (line 394) is never true, so the game can never reach LOST. A negative value behaves the same. No crash.
   - `hints_keys` entries outside `0 until wordLength` shrink `maxTypedLetters` (line 314) to 0 or below and make ENTER always answer "not enough letters". No crash.
   - `savedStateHandle.get<Int>/<String>/<IntArray>/<CharArray>` use erased generics, so a bundle with a wrong type under a known key would throw `ClassCastException` inside `init` (line 49) with no try/catch.
   - What is covered well: `target_word` length outside `WordLength.SUPPORTED` (including empty) discards the bundle (line 114); board arrays are read with `idx < size` guards (line 146); `LetterState` ordinals use `getOrElse` (lines 149, 162); `Language.valueOf` and `GameStatus.valueOf` are wrapped (lines 117-130); hint and keyboard arrays are only used when sizes match (lines 135, 160); the 5-letter bundle from the current release restores byte-compatibly. There is no `!!` in the restore path.
   - Threat model: the saved-state bundle is private to the app and written by the app itself, so this needs a rooted device or a cross-version type change. Optional hardening: `currentRow.coerceIn(0, WordLength.MAX_ATTEMPTS)`, drop hint entries whose key is not in `0 until wordLength`, and wrap `restoreStateFromHandle()` in `runCatching` returning `null` (the function is not suspending, so no `CancellationException` concern).
2. **Swallowed errors, lost stack traces** - LocalWordRepository.kt:68-72 and GameViewModel.kt:195-198. `readWords` converts every `Exception` into `emptyList()` and `loadNewWord` drops `e`; there is no logging anywhere in the changed modules (a search for `Log.`, `Timber`, `println`, `printStackTrace` found nothing). A missing asset, malformed JSON and an empty length bucket are indistinguishable after the fact. The user does see the "failed to load word" message and a retry button, and the empty result is deliberately not cached (so retry works), so this is not a silent wrong answer. Recommendation: log the exception class and language code (never the dictionary content or the target word) at warning level, and in `readWords` narrow the catch to `IOException` and `SerializationException`.
3. **Alcohol references in two new hints** (G-rated content policy, product decision for the user):
   - fr.json:195 `RAISIN` - "Petit fruit en grappe dont on fait le vin".
   - it.json:245 `CANTINA` - "Stanza fresca sotto la casa dove si tiene il vino".
   - Both are neutral definitions, not promotion. The app uses a child-directed ad configuration, so the user may prefer wording without wine, for example RAISIN "Petit fruit sucre qui pousse en grappe" and CANTINA "Stanza fresca sotto la casa dove si tengono le conserve" (native speaker to confirm).
   - Pre-existing, not changed by this diff, same category: ru.json:69 `ВОДКА` ("Крепкий алкогольный напиток") and uk.json:104 `ТЮТЮН` ("Рослина, листя якої використовують для куріння"). Listed so the user can decide on them together.

### Info
- G-rated scan (item 6) of all 6- and 7-letter entries in the 8 files, read line by line plus a keyword search (profanity, slurs, sexual, drugs, alcohol, tobacco, weapons, war, blood, religion, politics in 8 languages): no profanity, slur, sexual, drug or violence term found. Items worth a native-speaker glance only: uk `МАЙДАН` (generic "square" hint, but the word carries a strong political association in Ukraine), de `HEIMAT` (neutral hint), uk `СТРІЛА` and es/it `ESCUDO`/`SCUDO` (arrow and shield, fine), de `SPINAT` (cartoon character, fine), fr `COUTEAU` (kitchen knife, fine). Gendered clothing hints (de `KLEIDER`, es `VESTIDO`, it `ABITINO`) are stereotyped but harmless.
- The two hint fixes are in place: en.json:102 `MOUNT` and uk.json:75 `НИТКА`. Neither contains the word itself.
- Language quality notes seen in passing (not security): uk `БАЛКОН` hint uses "площадка" and uk `ПАЛЬТО` hint uses "одежа" (Russian-influenced forms; "майданчик" and "одяг" are the standard Ukrainian words).
- `UserPreferencesRepositoryImpl.updateWordLength` writes any `Int` without validation (line 94). Safe because the only caller is the Settings segmented buttons built from `WordLength.SUPPORTED`, and the read side (line 60-62) coerces anything not in `SUPPORTED` back to 5.
- `GameViewModel.loadNewWord` is not cancelled when a second reset starts; on the first (uncached) dictionary read a rapid 5 -> 6 -> 7 switch can briefly show the previous word's hint. The last update wins and the final state is consistent. Pre-existing pattern (language switching has the same shape).
- The hint text is not part of the saved state, so after process-death restore the hint chip is missing. Functional, pre-existing, not security.
- Pre-existing and outside this diff: `android:allowBackup="true"` with the unedited template `data_extraction_rules.xml`/`backup_rules.xml` means the whole DataStore file (including `is_premium`, `hint_count` and now `word_length`) is eligible for cloud backup. Restoring a tampered file needs root and is harmless for `word_length` (coerced on read).

## Checklist results (focus items)
1. **Saved-state restore:** no crash path found from malformed array sizes, out-of-range lengths or index math; see Low 1 for the unvalidated row, hint keys and type casts. Index math `r * length + c` is identical in save (line 99) and restore (line 145), and the array size `MAX_ATTEMPTS * length` is derived from `state.wordLength`, which equals `targetWord.length` for restored games.
2. **DataStore handling:** read side accepts only 5, 6, 7 and defaults to 5 for missing, 0, 4, 8, negative and huge values (covered by `UserPreferencesRepositoryWordLengthTest`). A corrupt DataStore file would still propagate `CorruptionException` through every preference flow (no `ReplaceFileCorruptionHandler`), which is pre-existing for all keys.
3. **Dictionary loading:** whole file read with `readText()` (about 30 KB per language), parsed with kotlinx.serialization (`ignoreUnknownKeys`), cached per language under a mutex, empty results not cached. Malformed JSON or a missing file gives an empty list, never a crash in the repository. Memory is negligible (at most 8 languages of about 350 entries). No logging of content. `getRandomWord` filters by length on every call (O(n), n about 350).
4. **Settings UI and strings:** `word_length`, `word_length_description`, `word_length_value` exist in all 9 resource folders, `word_length_value` is `%1$d` in every locale and is called as `localizedString(id, length)` with an `Int`. The count of format specifiers per `strings.xml` is 6 in all 9 files (no drift). No unescaped apostrophes in the new or reworded strings (`tutorial_intro_desc` checked in all 9). Segmented button content description comes from the resource, not a hard-coded string.
5. **Secrets and personal data:** searches for `aws[_-]?access|api[_-]?key|secret|password|bearer|token`, absolute user paths (`C:\Users`, `/Users/`, `/home/`), e-mail addresses and IPv4 addresses over `docs/plans/add-selectable-word-length-5-7-letters-6/` found nothing. The same search over `src/main` and `src/test` of `core/` and `feature/` found only the Play Billing `offerToken`/`purchaseToken` identifiers in unchanged `BillingRepositoryImpl.kt` and the word "secret" in the tutorial text. The dictionary files contain no URLs, e-mails or IPs.
6. **G-rated content:** see Low 3 and the Info note above.
7. **Manifest, dependencies, Gradle, CI:** `app/src/main/AndroidManifest.xml`, `gradle/libs.versions.toml`, `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `app/build.gradle.kts`, `core/{data,ui,model}/build.gradle.kts`, `feature/{game,settings/impl}/build.gradle.kts`, `app/proguard-rules.pro`, `.github/workflows/ci.yml` and `release.yml` all have a modification time older than `docs/plans/.../_brief.md` (the start of this task), and they are not in the visible part of the `git status` snapshot. Treated as unchanged. The manifest has a single exported component (`MainActivity`, launcher only), no deep links, and no new permission. This is an mtime-based conclusion, not a diff; run `git diff --stat main -- app/src/main/AndroidManifest.xml gradle .github '*.gradle.kts'` to confirm.

## Entry points and call sites read
- Entry points: `GameViewModel` `init`, `restoreStateFromHandle`, `onEvent` and its handlers, `loadNewWord`, `resetGame`, `watchAd`; `SettingsViewModel.onIntent(OnWordLengthChange)`; `SettingsScreen.WordLengthSetting`; `UserPreferencesRepositoryImpl.wordLength`/`updateWordLength`; `LocalWordRepository.getRandomWord`/`getHint`/`readWords`; `MainActivity` (manifest).
- Callers traced: `WordRepository.getRandomWord` (only `GameViewModel.loadNewWord`), `ValidateWordUseCase` (only `handleEnterClick`), `updateWordLength` (SettingsViewModel and tests), `WordLength.SUPPORTED` (restore, preference read, settings UI, dictionary tests), `localizedString(id, vararg)` for `word_length_value`.
