# Development: Selectable word length 5/6/7 (step B, part 1: code, tests, strings)

Branch: `feature/word-length-selection`. Nothing committed. Part 2 (dictionary content) is not done.

## Files created
- `core/model/src/main/kotlin/com/rukinpavel/wordlyapp/core/model/WordLength.kt` - `DEFAULT = 5`, `SUPPORTED = [5, 6, 7]`, `MAX_ATTEMPTS = 6`.

## Files modified
- `core/domain/.../repository/WordRepository.kt` - `getRandomWord(language, length)`, no default.
- `core/domain/.../repository/AppPreferencesRepository.kt` - `wordLength: Flow<Int>`, `updateWordLength(length)`.
- `core/data/.../repository/LocalWordRepository.kt` - filter by `length`; stale "Unchanged signature" comment removed.
- `core/data/.../repository/UserPreferencesRepositoryImpl.kt` - `word_length` int key; read falls back to 5 when missing or not in `SUPPORTED`.
- `feature/game/.../domain/usecase/ValidateWordUseCase.kt` - `invoke(word, length)`.
- `feature/game/.../GameContract.kt` - `GameUiState.wordLength`, `internal fun emptyBoard(wordLength)`, default board built from it.
- `feature/game/.../GameViewModel.kt` - one `combine(language, wordLength)` subscription that resets only when language or length differs from state or no word is loaded; `resetGame`, `loadNewWord`, save/restore (arrays `6 * length`, index `r * length + c`, same keys), hint index, key limit, board update, ENTER and last-attempt check all use the state length / `WordLength.MAX_ATTEMPTS`. A restored bundle whose `target_word` length is not in `SUPPORTED` (including empty) is discarded.
- `feature/game/.../GameScreen.kt` - preview helper takes `wordLength`, new `PL 7 letters 320x640` preview. `WordGrid` not touched.
- `feature/settings/impl/.../SettingsContract.kt`, `SettingsViewModel.kt` - `wordLength` state, `OnWordLengthChange`, subscription, `updateWordLength`.
- `feature/settings/impl/.../SettingsScreen.kt` - private `WordLengthSetting` (title, description, `SingleChoiceSegmentedButtonRow` with buttons "5", "6", "7", content description from `word_length_value`) placed after the language row; reselecting the current length does nothing.
- `core/ui/src/main/res/values{,-en,-ru,-uk,-de,-fr,-es,-it,-pl}/strings.xml` - keys `word_length`, `word_length_description`, `word_length_value`; `tutorial_intro_desc` reworded (texts exactly as in plan step 6). "Settings" wording in each locale matches the file's existing `settings` string (checked).
- `core/data/src/test/.../WordDictionaryTest.kt` - length test now "in `WordLength.SUPPORTED`"; exact-count test replaced by "at least 100 words of each supported length" (all languages x lengths, message has code, length, count); new "hint does not contain the word" and "hints are at most 60 characters".
- `feature/game/src/test/.../GameViewModelTest.kt` - 4 existing tests keep their mocks, only stubs adapted (`wordLength` flow, 2-argument `getRandomWord`). 10 new tests with real `GameEngine()` and `ValidateWordUseCase()`.
- `feature/settings/impl/src/test/.../SettingsViewModelTest.kt` - `wordLength` stub, initial-state assertion, 2 new tests.

## Key design decisions
1. Single `combine` subscription in `GameViewModel` so startup loads one word, and unrelated DataStore re-emissions (hint count, premium) never reset the game.
2. Saved-state keys unchanged; length is derived from `target_word.length`, so a 5-letter bundle from the current release is byte-compatible (covered by a hand-built bundle test).
3. Signatures changed without defaults so the compiler found every caller (`getRandomWord`, `ValidateWordUseCase`).
4. `SingleChoiceSegmentedButtonRow` (stable in material3 1.4.0, no `@OptIn`) for radio semantics; digits as labels, "%1$d letters" as content description.
5. Plural resources not needed ("букв", "літер", "liter" are correct for 5, 6, 7).

## Deviations from plan
None. Notes:
- Two test helper details: `createSevenLetterViewModel` and `createRealViewModel` are private helpers in `GameViewModelTest`.
- The same-length re-emission test uses `MutableSharedFlow(replay = 1)` because `MutableStateFlow` would swallow equal values.
- `ktlintFormat` rewrote parts of `GameViewModel.kt` formatting (the `combine` block); result is the current file state.
- Pre-existing `hints[colIndex]!!` in `GameViewModel.updateBoardWithCurrentGuess` left untouched (reported only).

## New tests
- GameViewModelTest (10): startup with stored length 7 loads exactly one word; length 7 typing limit and ENTER with short guess (`not_enough_letters`, row stays 0); 7 premium hints reveal 0..6 and the 8th emits `all_hints_revealed`; six hints left leaves 1 typable letter; six wrong guesses -> LOST + `GameFinished`; correct guess -> WON + `GameFinished`; save/restore at length 7 incl. column index 6 and keyboard states; old 5-letter bundle (30 cells) restores unchanged; length 5 -> 6 resets (new word, 6x6 board, row 0, hints empty); re-emitting same language/length does not reset (`coVerify(exactly = 1)`); restored 5-letter game with stored length 6 resets; 9-letter bundle discarded.
- SettingsViewModelTest (2): `OnWordLengthChange(7)` calls `updateWordLength(7)`; stored length 6 shown in state.

## Command results (Windows, `./gradlew`)
- `ktlintFormat`: BUILD SUCCESSFUL.
- `ktlintCheck`: BUILD SUCCESSFUL.
- `test --continue`: BUILD FAILED, only `:core:data:testDebugUnitTest` (9 tests, 2 failed, both expected):
  - `WordDictionaryTest > every language has at least 100 words of each supported length` - no 6/7-letter words exist yet (first message: "only 0 words with 6 letters").
  - `WordDictionaryTest > hint does not contain the word` - `MOUNT` in `en.json` ("To climb onto something, or a mountain"); the test stops at the first violation, so `НИТКА` in `uk.json` is also still pending.
  - Everything else green, 0 skipped: the `feature:game` and `feature:settings:impl` unit test XMLs report 0 failures (result files with 16, 4 and 5 tests were read; per-class split not recorded).
- `:app:assembleDebug`: BUILD SUCCESSFUL.
- `:core:ui:lintDebug`: BUILD SUCCESSFUL (no new default-resource issue).
- `:feature:settings:impl:lintDebug`: not run.

## Manual verification
- Emulator checks (plan step 10, items 1-8) and the preview render of "PL 7 letters 320x640": not run, to be run by the user. Gradle build, unit tests and lint only.

## Part 2 (content) pending
- ~110 six-letter and ~110 seven-letter entries per language (8 files in `core/data/src/main/assets/words/`), alphabetical blocks appended after the 5-letter block, `version` stays 1.
- Hint fixes (EN/UK batches): `MOUNT` "To climb onto something, or a mountain" -> proposed "To climb onto a horse or a bike"; `НИТКА` "Тонка нитка, яку використовують для шиття" -> proposed "Тонке волокно, яким шиють одяг".
- Gate after each batch: `./gradlew :core:data:testDebugUnitTest --tests "*WordDictionaryTest*"`.
- Native-speaker review of the dictionaries and the 3 new strings plus reworded tutorial sentence in 7 non-English locales is still the user's step.

## Open issues
- The 5-column frame under the loading spinner on cold start at length 7 (plan risk) is unverified; check on emulator (item 7).

## Security fix pass

Fix 1 (Medium) - GameViewModel.onEvent: key, delete, enter and hint events are now ignored while `targetWord` is empty or `isLoading` is true (single `isBoardReady` check at the top of `onEvent`). Retry/loading behaviour, play-again, ad and dismiss events are unchanged. The on-screen Keyboard composable is not disabled.

Tests added (GameViewModelTest, real GameEngine / ValidateWordUseCase):
- events are ignored without throwing while the word is still loading
- events are ignored without throwing when the dictionary failed to load
- normal play still works once the word is loaded

Fix 2 (Low) - hints reworded, no wine mention:
- fr.json RAISIN: "Petit fruit en grappe dont on fait le vin" -> "Petit fruit rond qui pousse en grappe"
- it.json CANTINA: "Stanza fresca sotto la casa dove si tiene il vino" -> "Stanza fresca sotto casa per le provviste"

Results: ktlintFormat OK, ktlintCheck OK, test OK (first run had one failing new test due to a missing premium stub, fixed in the test), :app:assembleDebug OK.
