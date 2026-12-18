# Development plan: Selectable word length 5/6/7 letters (step B)

> task_slug: `add-selectable-word-length-5-7-letters-6` · branch: `feature/word-length-selection` (from `main` after PR 18) · plan date: 2026-12-18
> Inputs: `01-business-analysis.md` (this folder), `_brief.md`, `docs/plans/word-length-learning-mode/02-development-plan.md` (step B, proposals 3, 5, 6, 10).
> Stack: Android, Kotlin, Compose (material3 **1.4.0** via BOM `2026.09.00`, resolved with `./gradlew :feature:settings:impl:dependencies`), Hilt, DataStore Preferences, kotlinx.serialization. No new dependencies, no `versionCode`/`versionName`/CI changes. Step C (native language, translations) is out of scope.
> No `openspec/` folder, so no `tasks.md` is maintained.

## Facts re-verified for this plan (beyond the BA report)

- Every hardcoded length/attempt value listed by the BA (H1-H16) is still at the cited lines: `GameViewModel.kt:90-99,138-150,236,306,329,350,386`, `GameContract.kt:15`, `ValidateWordUseCase.kt:8`, `LocalWordRepository.kt:33-34`, `WordRepository.kt:6`.
- `LocalWordRepository.kt:32` carries the comment "Unchanged signature — existing callers ... keep working exactly as before". It becomes false after the signature change and must be removed in the same edit.
- `WordRepository` has a single implementation (`LocalWordRepository`) and a single caller (`GameViewModel.kt:182`); `ValidateWordUseCase` has a single caller (`GameViewModel.kt:361`). Changing both signatures without defaults makes the compiler list every call site.
- `ValidateWordUseCase` and `GameEngine` are `@Inject constructor()` classes with no dependencies, so ViewModel tests can use real instances (fakes over mocks).
- **Hint-contains-word check run on the current 808 entries** (case-insensitive substring, one-off Node script in the scratchpad, not committed): exactly **2 failures**:
  - `en.json` `MOUNT` — "To climb onto something, or a mountain" (`MOUNT` inside "mountain").
  - `uk.json` `НИТКА` — "Тонка нитка, яку використовують для шиття".
- **Accent convention already in the dictionaries:** FR and IT words are written with accents stripped (`ECOLE`, `ELEVE` in `fr.json`; `CITTA` in `it.json`); ES keeps only `Ñ` (`ARAÑA`, `OTOÑO`). The BA inference that 7-letter words are "scarce" in FR/IT/ES does not hold: accented words are allowed in stripped form, so the pool is not narrowed by the keyboard.
- Current hint length: max 58 characters (EN), median 28-33 in all 8 files. The hint card sits above the grid and competes with it for height on 320x640.
- Dictionary entries are sorted alphabetically within each file (`fr.json:5-8`).
- material3 1.4.0 (resolved): `FilterChip` (`Chip.kt:461`) and `SingleChoiceSegmentedButtonRow` / `SegmentedButton` (`SegmentedButton.kt:328`, `:210`) are both stable (no `@ExperimentalMaterial3Api`). `SegmentedButton` sets `Role.RadioButton` (`:239`) and the row applies `selectableGroup()`; `FilterChip` exposes checkbox-like toggle semantics. Neither is used in the project yet.
- `SettingsScreen.kt` has no `@Preview`; settings rows are private composables (`VibrationSetting`, `NotificationSetting`) with an 18 sp SemiBold title and a 14 sp `onSurfaceVariant` description.
- `UiResourcesTest` checks key parity of `values-*` against `values-en` and the 5-letter demo word; the default `values/strings.xml` must also receive every new key (otherwise lint `MissingDefaultResource`).
- No class in the code base besides `UserPreferencesRepositoryImpl` implements `AppPreferencesRepository`; the 2 test files use strict `mockk()` and need stubs for the new member.

## Proposals

### 1. The dev phase drafts the dictionary content itself: about 110 six-letter and about 110 seven-letter words per language (~1,760 entries), one language per batch, appended as alphabetically sorted blocks after the existing 5-letter block, gated by `WordDictionaryTest` after each batch, and committed as one content commit per language, separate from the code commits. Native-speaker review by the user follows and blocks release, not merge
Each batch follows the rules: uppercase, letters only from that language's keyboard, accents stripped in FR/IT (and ES except `Ñ`) as the existing files already do (`ECOLE`, `CITTA`), RU `Ё` written as `Е`, no `ß` in DE, no apostrophe words in UK, common everyday nouns/verbs, G-rated (no profanity, violence, politics, religion, body/sexual terms, drugs), nothing copied from CC BY-SA/GPL word lists, hint in the dictionary language, one short sentence, no form of the answer in it. Existing lines are not touched (except the 2 hint fixes of proposal 3), so the diff is append-only and easy to review per language. The ~10 % margin above the gate of 100 lets the user delete weak entries during review without breaking the test. `02-development.md` lists per language the counts per length and any entries the author is unsure of (rare word, cognate in hint) for the user's review. Suggested commit sequence (commits are made only when the user asks): `feat: add selectable word length` (code + strings), `test: cover word length selection`, then `feat: add 6 and 7 letter {Language} words` × 8, then the docs commit.
**Why not exactly 100 per length (1a)?** Any entry the user removes during native review would then fail the hard gate of proposal 2 and force a second content round before merge.
Alternatives:
- 1a — exactly 100 per length: ~160 fewer entries, but zero headroom for review deletions.
- 1b — one content commit for all 8 languages: fewer commits, but a ~1,760-line diff and no per-language revert.
- 1c — dev writes code only, content comes from the user or an external source later: no draft content risk, but step B cannot merge with green tests (proposal 2 gate) and the feature is not playable at 6/7.

### 2. The dictionary test gate is hard: at least 100 words of each length 5, 6 and 7 in every one of the 8 languages. It replaces the exact-count test (`EN/RU/UK == 100`), and the length test becomes "length in `WordLength.SUPPORTED`"
Closes BA open question 3. The scarcity concern behind a lower threshold rests on the BA `[inference]` that FR/IT/ES must avoid accented words; the files show accents are stripped, not avoided (see facts), so 100 per length is realistic in all languages. A minimum of 100 for length 5 holds today in all 8 files (100-103) and protects against accidental deletions. The test also guarantees that `getRandomWord(language, length)` never filters down to an empty list for a supported length.
**Why not a lower threshold such as 80 for scarce languages (2a)?** No language is actually short of words once accents are stripped, and a per-language threshold makes the test harder to read and weakens the "~100 words" requirement without a real constraint behind it.
Alternatives:
- 2a — 80 minimum for FR/IT/ES at length 7: less content work in three languages, uneven repeat rate.
- 2b — keep the current per-language 5-letter counts as exact floors (102, 100, 103, ...): stricter, but any review deletion of a 5-letter word fails the test.

### 3. The "hint does not contain the word" rule (case-insensitive substring) applies to all entries, including the existing 808. The 2 existing failures are fixed in the EN and UK content commits with the replacement hints listed below, recorded old → new in `02-development.md` for the user's approval. A second new rule caps hints at 60 characters
Closes BA open question 2. The check was run already; only 2 of 808 entries fail (facts above), so applying the rule everywhere costs 2 edits. Proposed replacements (dev may refine wording, the user approves in review):
- `en.json` `MOUNT`: "To climb onto a horse or a bike" (was "To climb onto something, or a mountain").
- `uk.json` `НИТКА`: "Тонке волокно, яким шиють одяг" (was "Тонка нитка, яку використовують для шиття").
The 60-character cap keeps the hint card to at most two lines on a 320 dp screen, so the 7-column grid keeps its height budget; all existing hints are ≤ 58 characters, so no existing entry fails. Inflected forms and cognates (for example "KNIGA" vs "книжка") are not caught by a substring test and stay with the native review.
**Why not apply the rule only to new 6/7-letter entries (3a)?** It would need a length condition in the test and leave two known answer-revealing hints in the 5-letter game, for a saving of two one-line edits.
Alternatives:
- 3a — rule only for new entries: no edits to existing content, two hints keep revealing the answer.
- 3b — no 60-character cap: fewer test rules, but a long new hint can push the 7-letter grid below a readable tile size on 320x640.

### 4. Settings shows "Word length" directly below the language setting as a title, a one-line description ("Letters per word. Changing it starts a new game.") and a full-width `SingleChoiceSegmentedButtonRow` with three `SegmentedButton`s labelled "5", "6", "7"; each button gets the content description "%1$d letters" from resources
Settles the Settings UI shape. Segmented buttons are the Material 3 control for one exclusive choice among 2-5 options; they expose `Role.RadioButton` inside a `selectableGroup`, so TalkBack announces "7 letters, radio button, selected, 3 of 3". With `weight(1f)` each button is ~96 dp wide on a 320 dp screen (16 dp padding each side) and the touch target is ≥ 48 dp (`Surface(onClick)` applies the minimum interactive size). Digits as visible labels avoid overflow: "7 Buchstaben" plus the checkmark icon would not fit in 96 dp. The description warns about the reset (D2) before the player taps. Tapping the already selected button does nothing (same guard as `LanguageItem`, `SettingsScreen.kt:271`).
**Why not a row of three `FilterChip`s (4a)?** A filter chip is a multi-select toggle with checkbox semantics, so TalkBack announces an exclusive choice as independent checkboxes; making it read as a radio group needs extra semantics work that the segmented row has built in. Visual size is otherwise similar.
Alternatives:
- 4a — `FilterChip` row (old plan B5): familiar chip look, wrong a11y semantics for single choice.
- 4b — expandable list like `LanguageSetting`: consistent with the language row, but three items in a collapsible list cost an extra tap and more height.
- 4c — labels "5 letters" etc. on the buttons: self-explanatory, but overflows in DE ("Buchstaben") and FR at 320 dp.

### 5. The saved game keeps its current `SavedStateHandle` keys; the word length is derived from `target_word.length`, the board arrays are sized `6 × length` with index `row * length + col`. A restored bundle whose target length is not in {5, 6, 7} is discarded and a new game starts
Settles saved-state format and backward compatibility. For a 5-letter target this is byte-for-byte the current layout (30 cells, `r * 5 + c`), so a bundle written by 2.0.4 restores unchanged without a migration branch (BA FR-5 `[inference]`, covered by a unit test with a hand-built bundle). The existing per-cell index guard (`GameViewModel.kt:141`) already tolerates arrays of the wrong size. After restore, the combined language/length subscription (plan step 4) resets the game if the stored preference differs from the restored length (Story 4, AC3).
**Why not a new explicit `word_length` key in the bundle (5a)?** It duplicates information the target word already carries and adds a second source of truth that can disagree with it (for example a corrupted bundle), which then needs its own conflict rule.
Alternatives:
- 5a — explicit `KEY_WORD_LENGTH`: self-describing bundle, redundant with `target_word`, needs a mismatch rule.
- 5b — restore a corrupted-length bundle using the target length anyway: keeps odd games alive, but the board then has a length the Settings cannot show.

### 6. The onboarding sentence is rephrased in all 9 string files to say words have 5 letters by default and 6 or 7 can be chosen in Settings. The demo board and `tutorial_demo_word` stay 5 letters
Closes BA open question 1. Only the second sentence of `tutorial_intro_desc` changes; the key stays, so `UiResourcesTest` is unaffected. Texts are in plan step 6. Drafts are written by the dev phase and reviewed by the user together with the dictionaries.
**Why not leave the copy unchanged (6a)?** The sentence "Each word must be a valid 5-letter word" becomes wrong for every player who selects 6 or 7, and repeating the tutorial from Settings shows it again.
Alternatives:
- 6a — leave unchanged (old plan): zero string edits, inaccurate copy.
- 6b — make the tutorial dynamic ("%1$d letters" from the current setting): accurate, but onboarding would need the preference and a demo for each length.

### 7. No layout code changes for 7 columns: `WordGrid` already sizes tiles by `min(width, height)`; correctness at 320x640 is checked by a new PL 7-letter preview and by the user on an emulator. The result dialog is not delayed to wait for the 2,000 ms flip of 7 tiles
Settles 320x640 behaviour. On 320 dp width the 7-column tile is ~38-40 dp, so height (6 rows) remains the binding constraint exactly as at length 5 (BA edge case `[inference]`); the 60-character hint cap (proposal 3) bounds the hint card. The flip/dialog overlap (BA S3) already exists at length 5 (1,500 ms) and is a separate UX decision.
**Why not delay the win/lose dialog until the last tile has flipped (7a)?** It changes the game flow for every length and the step A behaviour that was just merged; it is a UX change outside "selectable length" and can be planned on its own if the emulator check shows it hurts.
Alternatives:
- 7a — delay the result dialog by `(length - 1) × 250 + 500 ms`: nicer reveal at 7 letters, behaviour change at all lengths.
- 7b — cap tile size or reduce spacing for 7 columns: no measured need; adds layout branches.

### 8. New ViewModel tests use real `GameEngine()` and `ValidateWordUseCase()` instead of mocks; the existing 4 `GameViewModelTest` cases keep their mocks and only receive the new stubs and the 2-argument `getRandomWord`
Settles the test approach (BA D4, old plan proposal 10). The length-7 scenarios (input limit, ENTER, hint positions, win/lose, save/restore) exercise the engine; stubbing `checkGuess`/`pickHintIndex` would test the stubs. Both classes have no dependencies, so the real objects are the fakes the user's rules prefer. Existing tests are adapted, not rewritten or disabled.
**Why not mock the engine in the new tests too (8a)?** The bug class this step guards against is a missed hardcoded `5`, which only shows up when real length-dependent logic runs end to end in the ViewModel.
Alternatives:
- 8a — mock `GameEngine` everywhere: uniform with existing tests, weaker coverage of length logic.
- 8b — migrate all existing tests to real engine: more consistent, but changes existing tests beyond what the feature needs.

## Implementation order

Each step that touches Kotlin ends with `./gradlew ktlintFormat` then `./gradlew ktlintCheck` (user rule). Full verification is in the last step.

### Step 1. Shared definition (`core:model`)
Create `core/model/src/main/kotlin/com/rukinpavel/wordlyapp/core/model/WordLength.kt`:
```kotlin
object WordLength {
    const val DEFAULT: Int = 5
    val SUPPORTED: List<Int> = listOf(5, 6, 7)
    const val MAX_ATTEMPTS: Int = 6
}
```
Pure Kotlin, visible to domain, data (and its tests), game and settings.

### Step 2. Domain (`core:domain`)
- `WordRepository.kt`: `suspend fun getRandomWord(language: Language, length: Int): String` (no default, so the compiler finds the caller).
- `AppPreferencesRepository.kt`: add `val wordLength: Flow<Int>` next to `hintCount` and `suspend fun updateWordLength(length: Int)` next to `updateHintCount`.

### Step 3. Data (`core:data`)
- `LocalWordRepository.kt`: `override suspend fun getRandomWord(language: Language, length: Int)`, filter `it.word.length == length`; remove the stale comment at `:32`. Nothing else changes (cache, error handling, `getHint`).
- `UserPreferencesRepositoryImpl.kt`: `val WORD_LENGTH = intPreferencesKey("word_length")`; `wordLength` maps `preferences[WORD_LENGTH]?.takeIf { it in WordLength.SUPPORTED } ?: WordLength.DEFAULT`; `updateWordLength` writes the value with `edit`, following `updateHintCount`. No DataStore migration: a missing key yields the default, like `hint_count`.

### Step 4. Game (`feature:game`)
- `ValidateWordUseCase.kt`: `operator fun invoke(word: String, length: Int): Boolean = word.length == length`.
- `GameContract.kt`:
  - `GameUiState.wordLength: Int = WordLength.DEFAULT`; `board` default `emptyBoard(WordLength.DEFAULT)`.
  - `internal fun emptyBoard(wordLength: Int): List<List<BoardLetter>> = List(WordLength.MAX_ATTEMPTS) { List(wordLength) { BoardLetter() } }` in the same file.
- `GameViewModel.kt`:
  - `init`: replace the `language` subscription (`:53-61`) by one subscription on `combine(appPreferencesRepository.language, appPreferencesRepository.wordLength) { language, length -> (language ?: Language.getSystemLanguage()) to length }`; in `onEach`, if `state.language != language || state.wordLength != length || targetWord.isEmpty()`, update `language` and `wordLength` and call `resetGame()`. One subscription means one word load at startup, and an emission caused by any other DataStore key (hint count, premium) changes nothing. The other three subscriptions stay as they are.
  - `resetGame()` (`:289-301`): `GameUiState(language = it.language, wordLength = it.wordLength, board = emptyBoard(it.wordLength), vibrationEnabled = ..., hintCount = ..., isPremium = ...)`.
  - `loadNewWord()` (`:182`): `wordRepository.getRandomWord(language, _uiState.value.wordLength)`.
  - `saveStateToHandle()` (`:90-99`): `val length = state.wordLength`, arrays of size `WordLength.MAX_ATTEMPTS * length`, loops over `0 until WordLength.MAX_ATTEMPTS` and `0 until length`, index `r * length + c`. Keys unchanged.
  - `restoreStateFromHandle()` (`:107-175`): after reading `savedTargetWord`, `val wordLength = savedTargetWord.length`; `if (wordLength !in WordLength.SUPPORTED) return null`; board `List(WordLength.MAX_ATTEMPTS) { r -> List(wordLength) { c -> ... r * wordLength + c } }`; pass `wordLength` into `GameUiState`.
  - `handleHintClick()` (`:236`): `pickHintIndex(currentState.wordLength, ...)`.
  - `handleKeyClick()` (`:306`): `currentState.wordLength - currentState.revealedHints.size`.
  - `updateBoardWithCurrentGuess()` (`:329`): `List(currentState.wordLength)`. The adjacent pre-existing `hints[colIndex]!!` (`:331`) is not touched (minimal diff; reported only).
  - `handleEnterClick()` (`:350,361,386`): `val wordLength = currentState.wordLength`; `validateWordUseCase(guess, wordLength)`; `isLastAttempt = currentState.currentRow == WordLength.MAX_ATTEMPTS - 1`.
- `GameScreen.kt`: `GameScreenPreviewContent(language, wordLength = WordLength.DEFAULT)` builds the board from `wordLength` (row 0 keeps the 5 sample letters and pads with `BoardLetter()`, other rows `List(wordLength)`), passes `wordLength` into `GameUiState`; add `@Preview(name = "PL 7 letters 320x640", widthDp = 320, heightDp = 640)` calling it with `Language.PL, 7`. `WordGrid` and its `?: 5` fallback (`:364`, only for an empty board) are not changed.

### Step 5. Settings (`feature:settings:impl`)
- `SettingsContract.kt`: `SettingsState.wordLength: Int = WordLength.DEFAULT`; `SettingsIntent.OnWordLengthChange(val length: Int)`.
- `SettingsViewModel.kt`: `appPreferencesRepository.wordLength.onEach { ... copy(wordLength = it) }.launchIn(viewModelScope)` after the language subscription; `is SettingsIntent.OnWordLengthChange -> viewModelScope.launch { appPreferencesRepository.updateWordLength(intent.length) }`.
- `SettingsScreen.kt`: after `LanguageSetting` and its `HorizontalDivider()`, a private `WordLengthSetting(selectedLength: Int, onLengthChange: (Int) -> Unit)` followed by `HorizontalDivider()`:
  - `Column(Modifier.fillMaxWidth().padding(vertical = 16.dp))` with title (`word_length`, 18 sp SemiBold) and description (`word_length_description`, 14 sp `onSurfaceVariant`), as in `VibrationSetting`;
  - `SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 12.dp))` with `WordLength.SUPPORTED.forEachIndexed { index, length -> SegmentedButton(selected = length == selectedLength, onClick = { if (length != selectedLength) onLengthChange(length) }, shape = SegmentedButtonDefaults.itemShape(index, WordLength.SUPPORTED.size), modifier = Modifier.semantics { contentDescription = valueLabel }) { Text(length.toString()) } }` where `valueLabel = localizedString(CoreUiR.string.word_length_value, length)`.
  - Imports: `SingleChoiceSegmentedButtonRow`, `SegmentedButton`, `SegmentedButtonDefaults`, `semantics`, `contentDescription`, `WordLength`. No `@OptIn` needed (stable in 1.4.0).

### Step 6. Strings (`core/ui/src/main/res/values{,-en,-ru,-uk,-de,-fr,-es,-it,-pl}/strings.xml`)
Three new keys next to `language_dictionary`, and the `tutorial_intro_desc` second sentence rephrased (proposal 6). Apostrophes must be escaped (`\'`) in FR/IT if wording changes.

| Locale | `word_length` | `word_length_description` | `word_length_value` | `tutorial_intro_desc` |
|---|---|---|---|---|
| default, en | Word length | Letters per word. Changing it starts a new game. | %1$d letters | Guess the word in 6 attempts. Words have 5 letters by default; you can choose 6 or 7 in Settings. |
| ru | Длина слова | Количество букв в слове. При смене начнётся новая игра. | %1$d букв | Угадайте слово за 6 попыток. По умолчанию в слове 5 букв, в настройках можно выбрать 6 или 7. |
| uk | Довжина слова | Кількість літер у слові. Після зміни почнеться нова гра. | %1$d літер | Відгадайте слово за 6 спроб. За замовчуванням у слові 5 літер, у налаштуваннях можна вибрати 6 або 7. |
| de | Wortlänge | Buchstaben pro Wort. Eine Änderung startet ein neues Spiel. | %1$d Buchstaben | Errate das Wort in 6 Versuchen. Wörter haben standardmäßig 5 Buchstaben, in den Einstellungen kannst du 6 oder 7 wählen. |
| fr | Longueur du mot | Nombre de lettres par mot. La modifier lance une nouvelle partie. | %1$d lettres | Devinez le mot en 6 essais. Les mots ont 5 lettres par défaut, vous pouvez choisir 6 ou 7 dans les paramètres. |
| es | Longitud de la palabra | Letras por palabra. Al cambiarla empieza una nueva partida. | %1$d letras | Adivina la palabra en 6 intentos. Las palabras tienen 5 letras por defecto; puedes elegir 6 o 7 en Ajustes. |
| it | Lunghezza della parola | Lettere per parola. Cambiandola inizia una nuova partita. | %1$d lettere | Indovina la parola in 6 tentativi. Le parole hanno 5 lettere di default; puoi sceglierne 6 o 7 nelle impostazioni. |
| pl | Długość słowa | Liczba liter w słowie. Zmiana rozpoczyna nową grę. | %1$d liter | Odgadnij słowo w 6 próbach. Domyślnie słowa mają 5 liter, w ustawieniach możesz wybrać 6 lub 7. |

The settings screen title in each locale should match how the Settings screen is named in that file's `settings` string (dev checks and aligns "Settings"/"Einstellungen"/"paramètres"/"Ajustes"/"impostazioni"/"ustawieniach"/"настройках"/"налаштуваннях"). For 5, 6 and 7 the single form ("букв", "літер", "liter") is grammatically correct in all 8 languages, so `plurals` is not needed.

### Step 7. Adapt existing tests and add new ones
Existing tests (adapt only, BA D4):
- `core/data/src/test/.../WordDictionaryTest.kt`:
  - "all words are upper case with exactly five letters" → "all words are upper case with a supported length": `assertTrue(entry.word.length in WordLength.SUPPORTED)`.
  - "migrated dictionaries keep the entry counts of the former Kotlin lists" → "every language has at least 100 words of each supported length" (proposal 2), for all `Language.entries` × `WordLength.SUPPORTED`, message with language code, length and actual count.
  - New "hint does not contain the word": `assertFalse(entry.hint.contains(entry.word, ignoreCase = true))`.
  - New "hints are at most 60 characters" (proposal 3).
  - Version / unique / keyboard / non-blank hint / parser tests unchanged.
- `feature/game/src/test/.../GameViewModelTest.kt`: `every { appPreferencesRepository.wordLength } returns flowOf(5)` in `setup`; `getRandomWord(any())` → `getRandomWord(any(), any())`; `getRandomWord(Language.X)` → `getRandomWord(Language.X, 5)`.
- `feature/settings/impl/src/test/.../SettingsViewModelTest.kt`: `every { appPreferencesRepository.wordLength } returns flowOf(5)` in `createViewModel`; initial-state test also asserts `wordLength == 5`.

New tests (proposal 8: real `GameEngine()` and `ValidateWordUseCase()`; QA may extend):
- `GameViewModelTest`:
  1. startup with stored length 7 loads exactly one word via `getRandomWord(EN, 7)`; board is 6 × 7 (`coVerify(exactly = 1)`).
  2. length 7: typing 8 letters keeps `currentGuess` at 7; ENTER with 6 letters emits `ShowError(not_enough_letters)` and `currentRow` stays 0.
  3. length 7, premium: 7 hint clicks reveal exactly indices `0..6`; the 8th emits `all_hints_revealed`; with 6 hints revealed typing is limited to 1 letter.
  4. length 7: six wrong guesses → `LOST`; a correct guess → `WON` and `GameFinished` effect.
  5. save/restore at length 7: after one submitted guess, a new ViewModel on the same `SavedStateHandle` restores row 0 with 7 cells including column index 6, the keyboard states and `wordLength == 7`.
  6. old-format bundle: hand-built `SavedStateHandle` with `target_word = "CRANE"`, 30-cell `board_chars`/`board_states`, no length key → board 6 × 5 equals the saved cells.
  7. length change `5 → 6` via `MutableStateFlow` resets: new word from `getRandomWord(EN, 6)`, board 6 × 6, `currentRow == 0`, `revealedHints` empty.
  8. re-emitting the same length (and a language emission with an unchanged value) does not reset (`coVerify(exactly = 1)`).
  9. restored 5-letter game while the stored preference is 6 → reset to a 6-letter game (Story 4 AC3).
  10. corrupted bundle with a 9-letter `target_word` → not restored; a new word of the stored length is loaded.
- `SettingsViewModelTest`: `OnWordLengthChange(7)` calls `updateWordLength(7)`; stored `wordLength` 6 is reflected in state.

### Step 8. Code verification (before content)
`./gradlew ktlintFormat` → `./gradlew ktlintCheck` → `./gradlew test`. Expected at this point: everything green except `WordDictionaryTest` "at least 100 words of each supported length" (no 6/7 words yet) and possibly "hint does not contain the word" (the 2 known entries). Then `./gradlew :app:assembleDebug`.

### Step 9. Content, one language per batch (proposals 1-3)
Order: EN, RU, UK (largest player base, and contains the 2 hint fixes), then DE, FR, ES, IT, PL. For each language:
1. Append ~110 six-letter entries (alphabetical) after the 5-letter block, then ~110 seven-letter entries (alphabetical), same one-entry-per-line JSON format; `version` stays 1.
2. EN and UK batches also replace the `MOUNT` and `НИТКА` hints (proposal 3).
3. Run `./gradlew :core:data:testDebugUnitTest --tests "*WordDictionaryTest*"`; fix any failure in that batch before starting the next language.
4. Record in `02-development.md`: counts per length, the 2 hint changes old → new, entries flagged for review.

### Step 10. Full verification
- `./gradlew ktlintFormat` → `./gradlew ktlintCheck` → `./gradlew test` → `./gradlew :app:assembleDebug` → `./gradlew :core:ui:lintDebug` (string resources) and, if time allows, `./gradlew :feature:settings:impl:lintDebug`.
- Preview render check in Android Studio: "PL 7 letters 320x640" (run by the user if the IDE is not driven).
- Emulator checks (run by the user unless an AVD and the `android` CLI can be driven in this session; report as "not verified" otherwise):
  1. Fresh install: Settings shows 5 selected; game unchanged at 360x800 (compare with a 2.0.4 screenshot).
  2. Select 7 → back → new 7-letter game, 6 × 7 board, no stray tile flip on the reset.
  3. 320x640 AVD, PL, length 7: all 6 rows and the 4-row keyboard visible, two-line hint card, tiles readable.
  4. Settings on 320x640 in DE and FR: title, description and the 3 segmented buttons fully visible (scroll allowed); TalkBack reads "7 letters, radio button".
  5. Mid-game length change (5 → 6) and language change at length 6: new game each time; reselecting the current length does not reset.
  6. Process death at length 7 (`adb shell am kill com.rukinpavel.wordlyapp` with the app in background, then return): board including column 7, typed letters, revealed hints and keyboard colours restored, no re-flip.
  7. Restart app with length 7 stored: game opens at 7 letters; note whether a 5-column frame is visible under the loading spinner (see risks).
  8. Onboarding via "Repeat tutorial": new intro sentence in each UI language; demo still 5 letters.

## Files

### Created
- `core/model/src/main/kotlin/com/rukinpavel/wordlyapp/core/model/WordLength.kt` — supported lengths, default, attempts.

### Modified
- `core/domain/src/main/kotlin/com/rukinpavel/wordlyapp/core/domain/repository/WordRepository.kt` — `length` parameter.
- `core/domain/src/main/kotlin/com/rukinpavel/wordlyapp/core/domain/repository/AppPreferencesRepository.kt` — `wordLength`, `updateWordLength`.
- `core/data/src/main/kotlin/com/rukinpavel/wordlyapp/core/data/repository/LocalWordRepository.kt` — filter by length, stale comment removed.
- `core/data/src/main/kotlin/com/rukinpavel/wordlyapp/core/data/repository/UserPreferencesRepositoryImpl.kt` — `word_length` key with sanitising read.
- `core/data/src/main/assets/words/{de,en,es,fr,it,pl,ru,uk}.json` — ~110 six- and ~110 seven-letter entries each; `MOUNT` (en) and `НИТКА` (uk) hints replaced.
- `feature/game/src/main/kotlin/com/rukinpavel/wordlyapp/feature/game/domain/usecase/ValidateWordUseCase.kt` — length parameter.
- `feature/game/src/main/kotlin/com/rukinpavel/wordlyapp/feature/game/GameContract.kt` — `wordLength`, `emptyBoard`.
- `feature/game/src/main/kotlin/com/rukinpavel/wordlyapp/feature/game/GameViewModel.kt` — combined subscription, variable length everywhere, save/restore.
- `feature/game/src/main/kotlin/com/rukinpavel/wordlyapp/feature/game/GameScreen.kt` — preview helper takes a length, new PL 7-letter 320x640 preview.
- `feature/settings/impl/src/main/kotlin/com/rukinpavel/wordlyapp/feature/settings/impl/presentation/SettingsContract.kt` — state field, intent.
- `feature/settings/impl/src/main/kotlin/com/rukinpavel/wordlyapp/feature/settings/impl/presentation/SettingsViewModel.kt` — subscription, update call.
- `feature/settings/impl/src/main/kotlin/com/rukinpavel/wordlyapp/feature/settings/impl/presentation/SettingsScreen.kt` — `WordLengthSetting`.
- `core/ui/src/main/res/values{,-en,-ru,-uk,-de,-fr,-es,-it,-pl}/strings.xml` — 3 new keys, `tutorial_intro_desc` rephrased.
- `core/data/src/test/kotlin/com/rukinpavel/wordlyapp/core/data/repository/WordDictionaryTest.kt` — length, minimum per length, hint rules.
- `feature/game/src/test/kotlin/com/rukinpavel/wordlyapp/feature/game/GameViewModelTest.kt` — stubs adapted, length tests.
- `feature/settings/impl/src/test/kotlin/com/rukinpavel/wordlyapp/feature/settings/impl/presentation/SettingsViewModelTest.kt` — stub adapted, length tests.

### Not changed
`GameEngine`, `Language`, `WordDictionary.kt` (entry format unchanged), `LetterTile`, `Keyboard`, `FloralBackground`, `TutorialBoard`, `UiResourcesTest`, `GameScreenTest` (androidTest), `MainActivity`, `AppViewModel`, `DataModule`, `gradle/libs.versions.toml`, build scripts, CI workflows, `versionCode`/`versionName`.

## Contract for frontend

No frontend contract

## Risks and edge cases

- **Content volume and quality (main risk).** ~1,760 drafted entries with hints in 8 languages. Tests catch format errors (length, keyboard, duplicates, answer in hint, hint length) but not rare words, wrong meanings, cognates in hints or tone. The user's native review blocks release (BA D5); the ~10 % margin keeps the gate green after deletions.
- **G-rated content.** Ads require G-rated words; the author avoids sensitive topics, and flagged words are listed for review. A substring test cannot enforce this.
- **Licensed word lists.** Entries must be self-authored; no bulk copying from Wiktionary/Hunspell/other CC BY-SA or GPL lists.
- **Missed hardcoded 5 or 6.** Mitigated by signature changes without defaults (`getRandomWord`, `ValidateWordUseCase`) and the length-7 ViewModel tests 2-5. `WordGrid`'s `?: 5` fallback only applies to an empty board.
- **Double reset at startup or on unrelated DataStore writes.** Prevented by one `combine` subscription plus comparison with current state (tests 1 and 8). Both flows come from the same DataStore `data`, so a hint-count update re-emits both with unchanged values and must not reset.
- **Restored game vs. stored preference mismatch** (length changed in Settings just before process death): the combined subscription resets to the stored length (test 9). Consequence: a restored game is discarded if the preference changed; consistent with D2.
- **Old saved bundles** (2.0.4, 5 letters, 30 cells): identical layout (test 6). Whether such bundles survive an app update at all is a BA `[hypothesis]`; covered defensively.
- **Corrupted bundle length** (not 5-7): discarded, new game (test 10).
- **5-column frame while loading at length 7.** On a cold start the default state (6 × 5 board, `isLoading = true`) is shown until DataStore emits (milliseconds). The spinner covers it, but a 5-column grid may be visible for a frame. BA Story 2 AC1 only requires the correct board after loading; emulator check 7 records it. If it is visible, hiding the grid while `targetWord` is empty is a small follow-up, not part of this plan.
- **Flip duration at 7 letters** (2,000 ms) vs. the immediate result dialog (BA S3): unchanged by decision (proposal 7); observe on the emulator.
- **Positional tile reuse on 5 → 7 reset** (BA S4): reset cells are `INITIAL`, so no flip is expected; emulator check 2.
- **Hint economy at 7 letters:** more letters may need more hints; the counter and the +3 ad reward stay unchanged (not rebalanced in this step).
- **Pre-existing issues reported, not fixed:** `wordHint` is not reloaded after process death (old plan proposal 9, step C); revealing a hint after the row is full hides the last typed letter while `currentGuess` keeps it; `ValidateWordUseCase` does not check the dictionary; `hints[colIndex]!!` at `GameViewModel.kt:331`.
- **Changing existing tests and existing content** (`WordDictionaryTest` 2 tests, both ViewModel test setups, 2 existing hints) needs the user's consent under the global rules; the brief asks to adapt tests, and the 2 hint edits are listed for approval (proposal 3).
- **Emulator availability.** If no AVD or `android` CLI can be driven, steps 10.3-10.8 are run by the user and reported as not verified.
- **Translation quality of the 3 new strings and the tutorial sentence** in 7 non-English locales: drafted by the dev phase, reviewed by the user with the dictionaries.
