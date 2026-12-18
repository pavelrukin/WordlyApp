# Business Analysis: Selectable word length 5/6/7 letters (step B)

> task_slug: `add-selectable-word-length-5-7-letters-6` · task_type: feature · branch: `feature/word-length-selection` (from `main` after PR 18) · analysis date: 2026-12-18
> Inputs: `_brief.md` (this folder); `docs/plans/word-length-learning-mode/01-business-analysis.md` (old BA); `docs/plans/word-length-learning-mode/02-development-plan.md` (old plan, proposals 3, 5, 6, 10 and "Шаг B").
> This is a re-verification pass. The old BA and plan were written before step A (PR 18) was merged. Every code reference below was re-read on the current branch.
> No `openspec/`, `CLAUDE.md` or `README` in the project root `[fact]` (Glob `{openspec/**,CLAUDE.md,README*}`: no matches). No OpenSpec mirror is written. The user's global rules (`~/.claude/CLAUDE.md`) apply.
> Out of scope: step C (native language, hint translations), `versionCode`/`versionName`, CI workflows, dependencies.

## Executive summary

Wordly plays only 5-letter words; the number 5 (and 6 attempts) is hardcoded in the game ViewModel, the board default, the validation use case, the repository filter and the dictionary test. Step B lets the player choose 5, 6 or 7 letters in Settings (6 attempts for every length, 5 by default so existing players see no change) and adds about 100 new 6-letter and 100 new 7-letter words with a hint in the dictionary language to each of the 8 dictionaries. Today the dictionaries contain no 6- or 7-letter words at all, so the content work (about 1,600 entries) dominates the effort; the code change is contained and partly prepared by step A.

## Decisions carried in (not reopened)

| # | Decision | Label | Source |
|---|---|---|---|
| D1 | Scope of this run is step B only: selectable length 5-7, 6 attempts, settings selector, ~100 new 6- and 7-letter words with hints per language in all 8 dictionaries, adapted tests | `[user]` | `_brief.md:1-3`; orchestrator task |
| D2 | Length is chosen in Settings, default 5, attempts always 6, changing the length immediately starts a new game (same as changing the language) | `[user]` | `_brief.md:1` points to step B, which adopts old plan proposal 3 (`02-development-plan.md:41-47`). Explicit acceptance of each alternative is not recorded separately |
| D3 | All lengths live in the same `words/{code}.json` file per language; length is derived from the word itself; `version` stays 1 | `[user]` | old plan proposal 5 (`02-development-plan.md:61-67`), adopted via brief |
| D4 | Existing tests are adapted, not disabled | `[user]` | old plan proposal 10 (`02-development-plan.md:102-106`); changing existing tests needs consent per global CLAUDE.md, the brief asks for "adapt tests" |
| D5 | Native-speaker review of the new words and hints is done by the user later; it blocks release, not merge | `[user]` | orchestrator task; old BA D2 (`01-business-analysis.md:17`) |
| D6 | DI is Hilt (not Koin); follow existing project style | `[fact]` `LocalWordRepository.kt:22-27` (`@Inject`, `@ApplicationContext`); `[user]` global CLAUDE.md |
| D7 | No changes to `versionCode`/`versionName`, CI, dependencies | `[user]` | orchestrator task; global CLAUDE.md |

## Current state of the code (re-verified on this branch)

### Hardcoded word length 5 and 6 attempts

| # | Location | What is hardcoded | Label |
|---|---|---|---|
| H1 | `core/data/.../LocalWordRepository.kt:33-34` | `getRandomWord(language)` filters `it.word.length == 5`; no length parameter | `[fact]` |
| H2 | `core/domain/.../WordRepository.kt:6` | `getRandomWord(language: Language): String` has no length | `[fact]` |
| H3 | `feature/game/.../ValidateWordUseCase.kt:8` | `word.length == 5` (length check only, no dictionary lookup) | `[fact]` |
| H4 | `feature/game/.../GameContract.kt:15` | default board `List(6) { List(5) { BoardLetter() } }`; `GameUiState` has no length field (`:14-29`) | `[fact]` |
| H5 | `GameViewModel.kt:90-99` | save: `CharArray(30)`, `IntArray(30)`, loops `0 until 6` / `0 until 5`, index `r * 5 + c` | `[fact]` |
| H6 | `GameViewModel.kt:138-150` | restore: `List(6) { r -> List(5) { c -> ... r * 5 + c } }` | `[fact]` |
| H7 | `GameViewModel.kt:236` | `gameEngine.pickHintIndex(5, ...)`: positions 6 and 7 can never be revealed | `[fact]` |
| H8 | `GameViewModel.kt:306` | `maxTypedLetters = 5 - revealedHints.size` | `[fact]` |
| H9 | `GameViewModel.kt:329` | current row rebuilt as `List(5)` | `[fact]` |
| H10 | `GameViewModel.kt:350` | `val wordLength = 5` in `handleEnterClick` | `[fact]` |
| H11 | `GameViewModel.kt:386` | `isLastAttempt = currentRow == 5` (6 attempts) | `[fact]` |
| H12 | `GameViewModel.kt:289-301` | `resetGame()` builds `GameUiState(...)` with the default 6x5 board | `[fact]` |
| H13 | `GameScreen.kt:364` | `WordGrid` fallback `board.firstOrNull()?.size ?: 5` (only for an empty board, harmless) | `[fact]` |
| H14 | `GameScreen.kt:423-434` | previews use 5-column boards | `[fact]` |
| H15 | `TutorialBoard.kt:40` | onboarding demo row `for (i in 0 until 5)` | `[fact]` (stays 5, see below) |
| H16 | `core/ui/src/main/res/values*/strings.xml` (`tutorial_intro_desc`, line 43-46 in all 9 files) | "Guess the word in 6 attempts. Each word must be a valid 5-letter word." and translations | `[fact]` Grep over `values*/strings.xml` |

Not length-dependent: `GameEngine.checkGuess`, `pickHintIndex(wordLength, ...)`, `buildFullGuess(..., wordLength)` `[fact]` `GameEngine.kt:13-76`; `WordGrid` takes length and attempts from the board and sizes tiles by width and height, clamped 24..64 dp `[fact]` `GameScreen.kt:364-373`.

### Game state persistence
- The only game persistence is `SavedStateHandle` (process death); DataStore keys are only language, vibration, notifications, tutorial, premium, hint count `[fact]` `UserPreferencesRepositoryImpl.kt:25-32`. A game is not persisted across a cold start after the task is removed `[inference]` from the absence of any other store.
- The saved bundle has no explicit length key; the target word is saved as `target_word` `[fact]` `GameViewModel.kt:81,416`. Deriving the length from `target_word.length` makes an old 5-letter bundle (30 cells, index `r * 5 + c`) restore with identical index layout `[inference]` from `GameViewModel.kt:90-99,138-150`.
- Whether an Android app update preserves the saved instance state of an in-progress game at all is not verified `[hypothesis]` (orchestrator assumes the "old saved game after update" case is reachable). The requirement is written defensively regardless.
- Existing adjacent defect (not in scope): after process death `wordHint` is not reloaded, so the hint card disappears `[fact]` `GameViewModel.kt:162-172` (no `wordHint`), `:53-61` (no reset when language unchanged). Old plan proposal 9 assigns the fix to step C.

### Language change behaviour
- A language change resets the game: the language flow compares with `_uiState.value.language` and calls `resetGame()` `[fact]` `GameViewModel.kt:53-61`.
- With a second preference (length), two independent subscriptions could reset twice at startup `[inference]` (old plan risk "Двойной сброс при старте", `02-development-plan.md:250`).

### Settings
- `SettingsState` fields: language, vibration, notifications, premium, subscription options `[fact]` `SettingsContract.kt:7-13`. Intents: `OnLanguageChange`, `OnVibrationChange`, `OnNotificationsChange`, `OnRepeatTutorialClick`, `OnPurchasePremiumClick` `[fact]` `SettingsContract.kt:15-21`.
- `SettingsViewModel` subscribes to each preference flow with `onEach/launchIn` and writes via `appPreferencesRepository.update*` `[fact]` `SettingsViewModel.kt:32-97`.
- `SettingsScreen` column is scrollable; `LanguageSetting` comes first, followed by `HorizontalDivider()` and the other settings `[fact]` `SettingsScreen.kt:148-164`. The language list expands with `AnimatedVisibility` `[fact]` `:254-279`.
- `AppPreferencesRepository` has one implementation, `UserPreferencesRepositoryImpl`; there are no hand-written fakes `[fact]` Grep `AppPreferencesRepository` (14 files: interface, impl, consumers `MainActivity`, `AppViewModel`, `OnboardingViewModel`, `SettingsViewModel`, `GameViewModel`, `DailyReminderWorkerEntryPoint`, `DataModule`, two tests). Adding members breaks only the `mockk()` stubs in tests.
- A new DataStore Preferences key needs no migration: a missing key yields the default, as already done for `hint_count` `[fact]` `UserPreferencesRepositoryImpl.kt:54-56`.

### Dictionaries (content sizing)
- Format: JSON v1 `{ "version": 1, "language": "<code>", "words": [ { "word": "<UPPERCASE>", "hint": "<text>" } ] }`, one entry per line, parsed with `ignoreUnknownKeys = true` `[fact]` `WordDictionary.kt:6-18`, `de.json:1-12`.
- Loading: lazy per language, IO dispatcher, cached under a `Mutex`; a read/parse error returns an empty list that is not cached `[fact]` `LocalWordRepository.kt:49-74`. A broken JSON makes the whole language unplayable ("Failed to load word" with Retry) `[fact]` `GameScreen.kt:242-256`.
- Current word counts (all 5 letters; zero words of 6+ letters) `[fact]` Grep `"word":` count and Grep `"word": *"[^"]{6,}"` (0 matches) on `core/data/src/main/assets/words/*.json`, 2026-12-18:

| Language | 5 letters | 6 letters | 7 letters | To add (~100 + ~100) |
|---|---|---|---|---|
| de | 102 | 0 | 0 | ~200 |
| en | 100 | 0 | 0 | ~200 |
| es | 102 | 0 | 0 | ~200 |
| fr | 103 | 0 | 0 | ~200 |
| it | 100 | 0 | 0 | ~200 |
| pl | 101 | 0 | 0 | ~200 |
| ru | 100 | 0 | 0 | ~200 |
| uk | 100 | 0 | 0 | ~200 |
| **Total** | **808** | **0** | **0** | **~1,600** |

- Alphabet constraints come from the keyboard rows, enforced by the test "every letter of every word is on the language keyboard" `[fact]` `Language.kt:4-11`, `WordDictionaryTest.kt:48-57`. Consequences for content `[inference]`: FR, ES, IT words must be written without accented vowels (the FR/IT keyboards have no accents; ES has only `Ñ`); RU has no `Ё` (use `Е`); UK has `Ї Є Ґ І` but no apostrophe, so words like "М'ЯСО" are excluded; DE has `Ä Ö Ü` but no `ß`, and `"ß".uppercase()` is `"SS"`, so `ß` words are excluded (the uppercase test catches them `[fact]` `WordDictionaryTest.kt:34`); PL has its full diacritic row.
- The existing rule "hint does not contain the word" is not checked today `[fact]` (no such assertion in `WordDictionaryTest.kt`). Whether the existing 808 entries pass such a rule is unknown `[hypothesis]`.

### Existing tests affected
| Test | Current behaviour | Impact | Label |
|---|---|---|---|
| `WordDictionaryTest` "all words are upper case with exactly five letters" | asserts length 5 for every entry | fails on the first 6-letter word | `[fact]` `WordDictionaryTest.kt:30-38` |
| `WordDictionaryTest` "migrated dictionaries keep the entry counts" | asserts **exactly** 100 entries in EN, RU, UK (whole file) | fails as soon as any 6/7-letter word is added to those files (the old BA described it as "по 100 слов", it is an equality, not a minimum) | `[fact]` `WordDictionaryTest.kt:68-73` |
| `WordDictionaryTest` version / unique / keyboard / non-blank hint / parser | length-agnostic | unchanged | `[fact]` `:20-28,40-66,75-81` |
| `GameViewModelTest` | strict `mockk()`; stubs `getRandomWord(any())`, `getRandomWord(Language.X)`; stubs only language, vibration, hintCount, isPremium | needs stub for the new length flow and new `getRandomWord` arity | `[fact]` `GameViewModelTest.kt:32-47,119-120,152-153` |
| `SettingsViewModelTest` | strict `mockk()` stubs for language, vibration, notifications, isPremium | needs stub for the new length flow | `[fact]` `SettingsViewModelTest.kt:23-32` |
| `GameEngineTest` | engine already parameterized | unchanged | `[fact]` `GameEngine.kt:56-76` |
| `UiResourcesTest` | key parity across `values-*`; tutorial demo word = 5 letters | new string keys must exist in all `values-*`; demo word stays 5 | `[fact]` `UiResourcesTest.kt:24-42` |
| `RevealDelayTest`, `LetterTileFlipRuleTest`, `FloralBackgroundPhaseTest` (step A) | length-agnostic helpers | unchanged; a 7-column case is optional | `[fact]` `RevealDelayTest.kt:11-28`, Glob of `core/ui/src/test` |
| `GameScreenTest` (androidTest) | renders default state, checks keys | unchanged | `[fact]` `GameScreenTest.kt:18-44` |

### No share text or statistics
There is no share feature, statistics or streak in the code, so nothing else depends on length `[fact]` Grep `(?i)share|statistic|streak|ACTION_SEND` over `*.kt` (only `SharedFlow` matches). The notification text "in 6 attempts" stays correct `[fact]` `values*/strings.xml:66-80`.

## Step A impact on step B (conflicts with the old plan text)

| # | Old plan text | Current code after PR 18 | Effect on step B | Label |
|---|---|---|---|---|
| S1 | A3: `LetterTile(revealDelayMillis: Int = 0)` | Actual API is `revealDelayMillis: Int? = null`; flip happens only when the delay is non-null and the shown state goes `INITIAL → final` | No conflict. Length-agnostic | `[fact]` `LetterTile.kt:37-63` |
| S2 | B4: "`WordGrid` не меняется, длину он берёт из доски" | Still true; `WordGrid` now also takes `submittedRowCount` and calls `revealDelayFor(rowIndex, colIndex, submittedRowCount)` | No change needed; `GameScreen` passes `submittedRowCount = uiState.currentRow` | `[fact]` `GameScreen.kt:215,352-393` |
| S3 | — | Stagger is `colIndex * 250 ms`, each flip half 250 ms | With 7 columns the last tile finishes at 6 × 250 + 500 = 2,000 ms (1,500 ms with 5). The win/lose dialog appears as soon as `gameStatus` changes and is not delayed, so it covers the end of the flip more with longer words. Pre-existing behaviour, made more visible | `[fact]` `GameScreen.kt:68,304-347`, `LetterTile.kt:34,56-58`; visibility `[inference]` |
| S4 | — | When a game resets to a different length, tiles in columns 0-4 are reused positionally (no `key`), columns 5-6 are composed fresh | Reset sets every cell to `INITIAL`, so `shouldFlip` is false and tiles snap; no spurious flip expected | `[inference]` `LetterTile.kt:37-41,54-63`; verify on emulator |
| S5 | Old BA/plan cite `GameScreen.kt:117` (second background) and `:360-369` (WordGrid) | Second `FloralBackground` removed; `Scaffold` is transparent at `:116-117`; `WordGrid` is at `:359-393` | Line references in the old plan for `GameScreen` are stale; `GameViewModel` references (`:90-101,138-150,236,306,329,350,386`) are still exact | `[fact]` |
| S6 | Plan: "UiResourcesTest не меняется: онбординг остаётся на 5 буквах" | `tutorial_intro_desc` states "Each word must be a valid 5-letter word" in all 9 string files | Onboarding copy becomes inaccurate when the player selects 6 or 7. Gap not covered by the old plan (open question 1) | `[fact]` Grep `values*/strings.xml:43-46` |
| S7 | Plan B8: "`WordDictionaryTest`: ... не меньше 100 слов на каждую длину" | Current test asserts exactly 100 for EN/RU/UK on the whole file | The equality test must be replaced, not just extended (consistent with proposal 10) | `[fact]` `WordDictionaryTest.kt:68-73` |

## Functional requirements

1. **Selectable length.** The player chooses word length 5, 6 or 7 in Settings. The choice persists across app restarts. Default is 5, so players who never touch the setting see the same game as today `[user]` `_brief.md:1`; default and "no change for existing players" from old BA FR-1 (`word-length-learning-mode/01-business-analysis.md:71`).
2. **Six attempts for every length.** The board always has 6 rows; the number of columns equals the current word length `[user]` `_brief.md:1` ("6 attempts").
3. **Whole game loop honours the length.** A new word of the selected length is drawn for the current dictionary language; typing stops at the word length (minus revealed hint letters); ENTER with fewer letters shows "Not enough letters" without spending an attempt; the hint bulb can reveal any position `0..length-1`; win/lose detection, keyboard colouring and the last-attempt rule work for every length `[user]` `_brief.md:1`; the exact places to change are H1-H12 `[fact]` (table above).
4. **Length change starts a new game.** Changing the length (like changing the language) discards the current game and loads a new word of the new length, whether the game was in progress or finished `[user]` D2 (old plan proposal 3); current language behaviour `[fact]` `GameViewModel.kt:53-61`.
5. **Saved game survives process death at any length.** Board, typed letters, revealed hint letters, keyboard colours, row, status and language are restored for 5, 6 and 7 letters. A bundle saved by the current release (5 letters, 30 cells, no length key) restores unchanged `[inference]` `GameViewModel.kt:79-175`; old BA NFR "Совместимость" (`01-business-analysis.md:86`).
6. **Dictionary content.** Each of the 8 dictionaries gains about 100 six-letter and about 100 seven-letter words, each with a non-blank hint in the dictionary language that does not contain the answer; all words uppercase, unique within the language, using only letters from that language's keyboard; no profanity or sensitive topics (ads are G-rated); nothing copied from CC BY-SA/GPL word lists `[user]` `_brief.md:1` (volume, hints, all 8 languages); content rules `[fact]` `WordDictionaryTest.kt:30-66` and `[user]` `add-eu-languages/02-development-plan.md:26-43` via old BA FR-2.
7. **Strings and layout.** The new setting's title and option labels exist in all 9 `values*/strings.xml`; the game board with 7 columns stays usable on a 320x640 dp window (all 6 rows visible, tiles not clipped, keyboard fully visible) and the 360x800 dp layout at length 5 is unchanged `[user]` global CLAUDE.md (strings in resources), old BA FR-6 (`01-business-analysis.md:76`); thresholds `[inference]` from that FR.

## Non-functional requirements

- **Performance:** each dictionary file is still read once per language and cached; filtering by length happens in memory `[fact]` `LocalWordRepository.kt:49-58`. The game must not load two words at startup because of two preference emissions `[inference]` (S-risk in old plan `02-development-plan.md:250`). File size grows from ~100 to ~300 entries per language (low tens of KB) `[inference]`.
- **Security:** no new permissions, network calls or personal data; the length is a local DataStore integer `[inference]` (offline app, single word source `LocalWordRepository`).
- **Compliance:** self-authored content, G-rated (AdMob), no copying of licensed word lists `[user]` (old BA NFR Compliance, `01-business-analysis.md:85`). GDPR/UMP stays out of scope `[user]` old BA D1.
- **Compatibility:** a missing `word_length` key means 5; an out-of-range stored value falls back to 5 `[inference]` (old plan B3, `02-development-plan.md:145`). Dictionary `version` stays 1 `[user]` D3.
- **Accessibility:** the length selector exposes its selected state to TalkBack and has touch targets of at least 48 dp `[inference]` (Material guidelines).
- **Process:** after Kotlin changes run `ktlintFormat`, `ktlintCheck`, `test`, `:app:assembleDebug` `[user]` user memory "Run ktlintFormat after code"; old plan B9.

## User stories (Gherkin)

### Story 1: Choose the word length
**As a** player who finds 5 letters too easy
**I want** to pick 5, 6 or 7 letters in Settings
**So that** I can play harder games

**Acceptance criteria:**
- Given a fresh install or an update with no stored length, When I open Settings, Then "Word length" shows 5 selected.
- Given I select 7, When I restart the app, Then 7 is still selected and the game uses 7 letters.
- Given a 320x640 dp screen, When I open Settings, Then the length options are fully visible and tappable (by scrolling if needed) in all 8 UI languages.
- Given any UI language, When I view the setting, Then its title and option labels come from that language's string resources (no hardcoded text).

### Story 2: Play a 6- or 7-letter game
**As a** player with length 7 selected
**I want** the board, input and checks to follow 7 letters
**So that** the game behaves like the 5-letter game

**Acceptance criteria:**
- Given length 7 and language EN, When a new game starts, Then the target word has 7 letters and the board shows 6 rows of 7 tiles from the first frame after loading (no 5-column flash).
- Given length 7 and 6 typed letters, When I press ENTER, Then "Not enough letters" is shown and the attempt is not spent.
- Given length 7, When I type an 8th letter, Then it is ignored.
- Given length 7 and one hint letter already revealed, When I press the bulb again, Then one of the 6 remaining positions is revealed, including positions 6 and 7 (indices 5 and 6); typing is then limited to 5 letters.
- Given length 7 and five wrong guesses, When the sixth guess is wrong, Then the game is lost; When any guess is correct, Then the game is won.
- Given a 7-letter row is submitted, When the result is shown, Then the tiles flip left to right with the same stagger as for 5 letters.

### Story 3: Change length or language mid-game
**As a** player
**I want** a clear, predictable result when I change length or language during a game
**So that** I never get a mixed board

**Acceptance criteria:**
- Given a 5-letter game with two guesses, When I change length to 6 in Settings and return, Then a new 6-letter game has started with an empty 6x6 board and no revealed hints.
- Given a 6-letter game, When I change the dictionary language, Then a new game starts in the new language with length 6.
- Given app start with stored language and length, When the game screen opens, Then exactly one word is loaded (no double reset).
- Given I reopen Settings and select the length that is already selected, When I return, Then the current game is not reset.

### Story 4: Restore a game after process death
**As a** player who switched apps mid-game
**I want** my game restored exactly
**So that** I don't lose progress

**Acceptance criteria:**
- Given a 7-letter game in progress (rows, typed letters, revealed hints, keyboard colours), When the process is killed and restored, Then all of it is restored, including column 7.
- Given a saved bundle in the current format (5-letter target word, 30-cell arrays, no length key), When the new version restores it, Then the 5-letter game is restored unchanged.
- Given the stored length preference differs from the restored game's length (changed in Settings right before process death), When the game screen resumes, Then the behaviour matches FR-4 (new game at the stored length) and is covered by a test.
- Given restored submitted rows, When the board is first shown, Then tiles do not flip again.

### Story 5: Enough words per length and language
**As a** player in any of the 8 languages
**I want** enough distinct 6- and 7-letter words with hints
**So that** words do not repeat quickly and I understand them

**Acceptance criteria:**
- Given any language and each length 5, 6, 7, When the dictionary test runs, Then the count of words of that length meets the agreed minimum (about 100 for 6 and 7; the existing 5-letter counts are not reduced).
- Given any entry, When the dictionary test runs, Then the word is uppercase, its length is 5, 6 or 7, it is unique in its language, all letters are on that language's keyboard, the hint is non-blank and the hint does not contain the word (case-insensitive).
- Given length 6 and a language whose file fails to load, When a game starts, Then "Failed to load word" with Retry is shown and the app does not crash.

## Data model sketch

- **Preference** (DataStore Preferences, file `user_preferences`): new integer key `word_length`; absent → 5; value outside {5, 6, 7} → 5. Exposed to domain as a `Flow<Int>` plus an update operation on `AppPreferencesRepository` (old plan B2/B3).
- **Supported lengths and attempts:** one shared definition (5 default, {5, 6, 7} supported, 6 attempts) visible to domain, data tests and UI; old plan places it in `core:model`, a pure Kotlin module `[fact]` `core/model/build.gradle.kts:2` (`wordly.kotlin.library`).
- **Word source:** "random word" request takes language and length; repository filters cached entries by `word.length`.
- **Game state (`GameUiState`):** new `wordLength` (default 5); board 6 × `wordLength`; existing `revealedHints` keys range `0..wordLength-1`.
- **Saved state (`SavedStateHandle`):** no new key required; length derived from `target_word.length`; board arrays sized 6 × length, index `row * length + col` (identical to today for 5).
- **Settings state:** new `wordLength` field and a "length changed" intent.
- **Dictionary entry:** unchanged `{ word, hint }`; `version` 1.

## API contract sketch

None. The app is offline and has no network API `[fact]` (single word source `LocalWordRepository`, no HTTP client in the game path). Internal contract changes are listed in the data model sketch.

## Edge cases & error scenarios

- **Old saved game after update** (5 letters, 30 cells): must restore with the same index layout `[inference]`; reachability after an app update is `[hypothesis]`, covered by a unit test with a hand-built bundle either way.
- **Restored bundle with a target length not in {5, 6, 7}** (corrupted bundle): restore must not crash; using the target word's length or starting a new game are both acceptable `[inference]`.
- **Language change mid-game:** resets, new word uses the current length `[fact]` `GameViewModel.kt:53-61`.
- **Length change mid-game, including a finished game with the result dialog open:** resets `[user]` D2.
- **Length preference and language preference emitting together at startup:** exactly one word load `[inference]`.
- **Hint reveal at length 7:** indices 5 and 6 must be reachable; "all hints revealed" only after all 7 positions `[fact]` `GameEngine.kt:56-59`, `GameViewModel.kt:236,255-257`.
- **Hint economy:** a 7-letter word may need more hint letters; the hint counter and ad reward (+3) stay unchanged `[inference]` `GameViewModel.kt:267`. Not in scope to rebalance.
- **Pre-existing quirk:** revealing a hint after the row is fully typed silently drops the last typed letter from view while `currentGuess` keeps it `[inference]` `GameViewModel.kt:306,321-344`. Exists at length 5; not in scope, report only.
- **320x640 with 7 columns:** width allows ~40 dp tiles ((320 − 16 − 6 × 3) / 7); height is the binding constraint, as for 5 letters `[inference]` `GameScreen.kt:187,367-373`. Verify PL (4 keyboard rows) with a two-line hint.
- **Flip duration at 7 letters** (2,000 ms) vs immediate result dialog (S3) `[inference]`.
- **Positional tile reuse on 5→7 reset** (S4) `[inference]`; verify no stray flip.
- **Dictionary pitfalls:** `ß` (length change on uppercase), accents on FR/ES/IT, `Ё` in RU, apostrophe in UK, duplicates across lengths are impossible (different lengths) but duplicates within a length must be caught `[fact]` `WordDictionaryTest.kt:40-46`.
- **Hint gives the answer:** exact substring caught by the new test; cognates and inflected forms are left to the user's native review `[inference]`.
- **Broken JSON after manual editing:** whole language unplayable `[fact]` `LocalWordRepository.kt:69-73`; caught by the dictionary test that parses every file.
- **Onboarding copy says "5-letter word"** while the player can choose 6 or 7 (S6).

## Risks & dependencies

- **Content volume (main risk):** ~1,600 new entries across 8 languages, ~200 per language, with hints; native review by the user (D5) blocks release. Seven-letter words without accents in FR/IT/ES and G-rated constraints narrow the pool `[inference]`.
- **Missed hardcoded 5:** silent bug, not a compile error. Mitigation: change signatures without defaults so the compiler finds all callers, plus ViewModel tests at length 7 `[inference]` (old plan risks, `02-development-plan.md:248`).
- **Changing existing tests** (`WordDictionaryTest` length and exact-count tests, both ViewModel tests) requires the user's consent per global CLAUDE.md; the brief asks for it `[user]` D4.
- **New "hint must not contain the word" rule** may fail on existing 808 entries `[hypothesis]`; fixing them means editing existing content (consent needed). See open question 2.
- **Step C dependency:** step C builds on `GameUiState` and the dictionary format after B (old plan proposal 6, `02-development-plan.md:69-74`). Keep the entry format unchanged in B.
- **Emulator verification** of 320x640 / PL / length 7 needs a working AVD and `android` CLI (`.agent/skills/android-cli/SKILL.md`) `[fact]` Glob; if unavailable, report as not verified.

## Open questions for stakeholders

1. **Onboarding copy.** `tutorial_intro_desc` says "Each word must be a valid 5-letter word" in all 9 string files. Rephrase it to cover 5-7 letters (8 translations + default, demo board stays 5 letters), or leave it unchanged as the old plan implied? Suggested default: rephrase only that sentence.
2. **Scope of the "hint does not contain the word" check.** Apply it to all entries, including the existing 808 five-letter ones (may require editing existing hints, needs your consent), or only to new 6/7-letter entries? Suggested default: all entries, and list any failing existing entries for your approval before editing.
3. **Minimum per length as a hard test gate.** Is "at least 100 words per length per language" a hard test threshold, or may a language ship with fewer (for example 80) if keyboard and G-rated constraints make 7-letter words scarce (FR/IT/ES without accents)? Suggested default: hard minimum 100 for 6 and 7; existing 5-letter counts must not drop below their current values.

## Estimated complexity

**large** overall: the code part is medium (about 12 files across `core:model`, `core:domain`, `core:data`, `feature:game`, `feature:settings:impl`, `core:ui` strings, 3 test files), the content part is large (~1,600 entries with hints in 8 languages, user review afterwards).
