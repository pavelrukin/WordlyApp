# Business Analysis: Native language setting and hint translations (step C)

> task_slug: `add-native-language-setting-and-hint-tra` · task_type: feature · date: 2026-12-18 · branch: `feature/native-language-translations` (from `main` after PR 18 and PR 19)
> Inputs: `_brief.md` (this folder); `docs/plans/word-length-learning-mode/01-business-analysis.md` (FR-3, FR-4, FR-5, Stories 3-4); `docs/plans/word-length-learning-mode/02-development-plan.md` (proposals 1, 2, 4, 9 and "Шаг C"). Both were written before steps A and B were merged. This document re-checks them against the current code.
> No `openspec/`, `CLAUDE.md` or `README` in the project root `[fact]` (Glob `{openspec/**,CLAUDE.md,README*}` returned nothing on 2026-12-18). No OpenSpec mirror is written. The user's global rules apply (`~/.claude/CLAUDE.md`).
> Scope: step C only. Steps A and B are out of scope.

## Executive summary

Players who learn a language with Wordly see the definition (hint) card above the grid only in the dictionary language. Step C adds a separate "native language" setting (one of the 8 supported languages or Off; the system language if unset). Tapping the hint card switches between the original hint and its translation into the native language. The first wave of content adds RU, UK and EN translations of every hint inside the existing dictionary entries. The UI language still follows the dictionary language (D4), the answer word is never translated, and the dictionary format stays at `version: 1`.

## Decisions carried over (not reopened)

| # | Decision | Label | Source |
|---|---|---|---|
| C-D1 | A separate "native language" setting: one of 8 languages or Off. If unset, the system language is the native language | `[user]` | `_brief.md:1` |
| C-D2 | Tapping the definition card toggles original ↔ translation. It is free. The lamp still reveals a letter and spends the counter | `[user]` | `_brief.md:1`; `02-development-plan.md:26-28` (proposal 1) |
| C-D3 | Wave 1: each dictionary's hints are translated into RU, UK and EN, except the dictionary's own language. Stored in a `translations` field per entry. `version` stays 1 | `[user]` | `_brief.md:1`; `02-development-plan.md:49-54` (proposal 4) |
| C-D4 | The answer word itself is not translated | `[user]` | task handoff for this run; `02-development-plan.md:26` (proposal 1, alternative 1c rejected) |
| C-D5 | UI language = dictionary language (old D4 stays). `MainActivity`, `getAppLocale`, notifications do not change | `[user]` | task handoff; `02-development-plan.md:34-36` (proposal 2) |
| C-D6 | The user reviews the translations as a native speaker later. That review blocks the release, not the merge | `[user]` | `word-length-learning-mode/01-business-analysis.md:17` (D2) |
| C-D7 | No changes to `versionCode`/`versionName`, CI or dependencies | `[user]` | task handoff; global CLAUDE.md |

## Current state of the code (re-checked on this branch)

### Dictionaries and parser
- DTO is `WordEntryDto(word, hint)` only. The parser uses `Json { ignoreUnknownKeys = true }`, so a `translations` field is silently dropped today `[fact]` `core/data/.../WordDictionary.kt:9-12`. The mapping to `WordEntry` copies only `word` and `hint` `[fact]` `WordDictionary.kt:17-18`.
- `data class WordEntry(val word: String, val hint: String)` lives in the data module `[fact]` `core/data/.../LocalWordRepository.kt:20`.
- The parser test feeds `"translations": {}` and expects `WordEntry("WORTE", "h")` `[fact]` `WordDictionaryTest.kt:111-117` (the old plan cited `:75-81`, which is outdated). If the new field has an empty default, this test stays green unchanged `[inference]`.
- No dictionary contains `translations` yet `[fact]` (Grep `translations` in `core/data/src/main/assets/words`: 0 matches).
- Each entry is on its own line: `{ "word": "ABEND", "hint": "..." }` `[fact]` `assets/words/de.json:5-8`.
- Existing content tests: version 1 and matching language code, upper case and length in `SUPPORTED`, unique words, letters on the keyboard, non-blank hint, ≥ 100 words per length, hint does not contain the word (case-insensitive substring), hint ≤ 60 characters `[fact]` `WordDictionaryTest.kt:22-109`, constants `:119-122`.

### Repository and caching
- `getHint(word, language)` looks up the entry in the cached list `[fact]` `LocalWordRepository.kt:45-46`. Each language file is read once on `dispatchers.io` and cached under a `Mutex`. A missing or corrupt file gives an empty list that is not cached `[fact]` `LocalWordRepository.kt:29-30,52-73`.
- The domain interface has `getHint(...) = null` as a default method. The same pattern fits a translation lookup `[fact]` `core/domain/.../WordRepository.kt:5-8`.
- `getRandomWord(language, length)` already filters by length `[fact]` `LocalWordRepository.kt:32-38`.

### Game state and the hint card
- `GameUiState.wordHint: String?` is the only hint field `[fact]` `GameContract.kt:33`. `GameUiEvent` has no card event `[fact]` `GameContract.kt:36-50`.
- The hint is set only in `loadNewWord()` `[fact]` `GameViewModel.kt:192-193`.
- **Known gap, confirmed:** `restoreStateFromHandle()` does not restore or reload `wordHint` `[fact]` `GameViewModel.kt:167-178`. After restore, the `combine(language, wordLength)` subscription resets the game only if a setting changed or `targetWord` is empty `[fact]` `GameViewModel.kt:55-64`. So after process death the hint card disappears for the rest of that game `[inference]` from these two facts. No test covers the hint after restore `[fact]` (Grep `wordHint` in tests: only `GameViewModelTest.kt:82`).
- Saved-state keys: target word, language, row, guess, status, revealed letters, board, keyboard `[fact]` `GameViewModel.kt:424-436`. Length is restored from `target_word.length` `[fact]` `GameViewModel.kt:112-114`.
- `resetGame()` builds a fresh `GameUiState` and keeps only language, length, vibration, hint count and premium `[fact]` `GameViewModel.kt:296-311`. Any new per-word field resets there automatically unless it is copied over `[inference]`.
- The hint card: a `Surface` (surfaceVariant, alpha 0.75, 16 dp corners, `widthIn(max = 350.dp)`) with a centred `Text`. It is shown only when `wordHint` is not blank. It is not clickable and has no semantics beyond the text `[fact]` `GameScreen.kt:195-214`.
- The lamp: `IconButton` with `Icons.Default.Lightbulb`, `contentDescription = tutorial_hint_title` `[fact]` `GameScreen.kt:137-143`. It reveals a letter and spends `hintCount`, or opens the ad dialog at zero `[fact]` `GameViewModel.kt:233-266`. Step C does not touch it.
- Previews exist for default, DE 320x640, PL 320x640/foldable/tablet, PL 7 letters 320x640 `[fact]` `GameScreen.kt:396-423`.
- `material-icons-extended` is already a dependency `[fact]` `02-development-plan.md:19` (cites `libs.versions.toml:86`; not re-read in this run).

### Preferences and language
- DataStore Preferences `user_preferences` with keys `language`, `vibration_enabled`, `notifications_enabled`, `tutorial_completed`, `is_premium`, `hint_count`, `word_length` `[fact]` `UserPreferencesRepositoryImpl.kt:20,26-34`. A missing key falls back to a default in the `map` `[fact]` `:36-62`.
- `AppPreferencesRepository` has no native-language member `[fact]` `core/domain/.../AppPreferencesRepository.kt:10-26`.
- `Language.fromCode` falls back to `EN` for unknown codes. `getSystemLanguage()` maps `Locale.getDefault().language` and so also gives `EN` for an unsupported system language (for example `hu`) `[fact]` `core/model/.../Language.kt:14-23`, `LanguageTest.kt:30-38`.
- The app does not change `Locale.getDefault()`: the UI locale is applied only through `localizedContext` / `LocalLocalizedContext` `[fact]` `MainActivity.kt:138-149,187-191`, `LocalizationUtils.kt:31-45`; Grep `setApplicationLocales|Locale.setDefault` in `*.kt` main code: no matches. So `getSystemLanguage()` reflects the real system language, not the dictionary language `[inference]`.

### Settings
- `SettingsState` has `language`, `wordLength`, vibration, notifications, premium, subscriptions. `SettingsIntent` has one case per setting `[fact]` `SettingsContract.kt:8-24`.
- `SettingsViewModel` subscribes to each preference flow and resolves a null language with `getSystemLanguage()` `[fact]` `SettingsViewModel.kt:32-63`.
- `LanguageSetting` is a clickable header (title + current value) that expands a list of 8 `LanguageItem` with `AnimatedVisibility` `[fact]` `SettingsScreen.kt:241-293`. `WordLengthSetting` is a segmented row below it `[fact]` `SettingsScreen.kt:295-335`. The column scrolls `[fact]` `SettingsScreen.kt:154-160`.
- Language names are endonyms defined only in default `values` with `translatable="false"` `[fact]` `values/strings.xml:64-71`, guarded by `UiResourcesTest.kt:70-80`.

### Strings and tests
- 9 string files: `values`, `values-{en,ru,uk,de,fr,es,it,pl}` `[fact]` (Glob `core/ui/src/main/res/values*/strings.xml`). Key parity of all 8 `values-*` against `values-en` is tested `[fact]` `UiResourcesTest.kt:24-30`. The default `values` folder is not in the parity test, only in specific checks `[fact]` `UiResourcesTest.kt:32-45`.
- `GameViewModelTest` and `SettingsViewModelTest` use strict `mockk()` for `AppPreferencesRepository` with explicit `every { }` stubs `[fact]` `GameViewModelTest.kt:39,48-54`, `SettingsViewModelTest.kt:23,29-33`. A new flow on the interface breaks both until stubbed `[inference]`.
- `LocalWordRepositoryTest` builds dictionaries from inline JSON `[fact]` `LocalWordRepositoryTest.kt:42-45,86-94`.
- One instrumented Compose test exists `[fact]` `feature/game/src/androidTest/.../GameScreenTest.kt:18-27`.

## Content sizing (first wave)

Entries per dictionary `[fact]` (Grep `"word"\s*:` count and per-length regex `"word": "\p{L}{n}"` in `core/data/src/main/assets/words/*.json`, 2026-12-18):

| Dict | 5 | 6 | 7 | Total | Targets | Translation strings |
|---|---|---|---|---|---|---|
| de | 102 | 112 | 112 | 326 | ru, uk, en | 978 |
| en | 100 | 111 | 118 | 329 | ru, uk | 658 |
| es | 102 | 110 | 110 | 322 | ru, uk, en | 966 |
| fr | 103 | 115 | 111 | 329 | ru, uk, en | 987 |
| it | 100 | 121 | 152 | 373 | ru, uk, en | 1,119 |
| pl | 101 | 124 | 115 | 340 | ru, uk, en | 1,020 |
| ru | 100 | 110 | 114 | 324 | uk, en | 648 |
| uk | 100 | 111 | 112 | 323 | ru, en | 646 |
| **Total** | 808 | 914 | 944 | **2,666** | 21 pairs | **7,022** |

- The old plan estimated ~6,300 strings for ~300 words per language `[fact]` `02-development-plan.md:50`. The real figure is **7,022** `[inference]` (arithmetic on the table above).
- Natural batch units for the plan: 21 (source, target) pairs of 323-373 strings each, or 8 files with 2-3 targets each `[inference]`.
- Size: 7,022 strings × ~40-60 characters, with Cyrillic at 2 bytes in UTF-8, adds roughly 0.4-0.8 MB of raw JSON. Assets are compressed in the APK `[inference]` (estimate, not measured).
- Hint length limit: hints are ≤ 60 characters `[fact]` `WordDictionaryTest.kt:99-109`. Translations should obey the same limit so the card height on 320x640 is the same in both states `[inference]` from old FR-6 (`word-length-learning-mode/01-business-analysis.md:76`). RU/UK translations of short Romance or German hints often run longer, so some will need rewording `[hypothesis]`.
- Answer leak: the existing check only covers the hint in the dictionary language `[fact]` `WordDictionaryTest.kt:87-97`. Translations can leak the answer too:
  - in the dictionary language through shared words: RU↔UK (many identical words), and Latin-script dictionaries → EN (cognates such as FR/EN `TABLE`, IT/EN `PIANO`) `[inference]`. A case-insensitive substring check of the answer word against every translation catches exact hits `[inference]`;
  - in the target language, when the translation names the target-language equivalent of the answer (DE `APFEL` → EN "apple"). This cannot be checked automatically without word translations. It is part of the native-speaker review (C-D6) `[inference]`.
- Native-speaker review is done by the user later (C-D6). Machine-drafted translations are allowed as a draft `[user]` `word-length-learning-mode/01-business-analysis.md:85` (stated there as `[inference]` and accepted with proposal 4, `02-development-plan.md:54`).

## Functional requirements

1. **Native language setting.** Settings show a separate "Native language" item with "Off" plus the 8 supported languages. The choice persists across sessions. If the player has never chosen, the native language is the system language mapped to one of the 8 `[user]` `_brief.md:1`. A system language outside the 8 maps to EN, because that is how `getSystemLanguage()` behaves today `[fact]` `Language.kt:15-22`, `LanguageTest.kt:37-38`. Whether EN is the right default for such players is open question 2. Changing the native language does not restart the game. The dictionary language, UI language and keyboard do not change `[user]` `02-development-plan.md:34-36,191` (C-D5).
2. **Translation is offered only when it exists.** The card can be toggled only if the native language is not Off, differs from the dictionary language, and the current word's entry has a non-blank translation for that native language. Otherwise the card looks and behaves exactly as today: hint text only, not tappable, no translate affordance `[user]` `02-development-plan.md:27,49` (proposals 1 and 4).
3. **Tap toggles original ↔ translation.** One text at a time; tapping again returns to the original. It is free and does not change `hintCount`, the lamp or the ad dialog `[user]` `_brief.md:1` (C-D2). The card shows the original hint at the start of every new word `[user]` `02-development-plan.md:27`.
4. **Toggle state lifecycle.** The shown/hidden state survives rotation and process death within the same word. It resets to the original on a new game (Play again, dictionary language change, word length change). If the native language changes mid-game, the translation is re-read for the new language. If none exists for it, the original is shown `[user]` `02-development-plan.md:27,191`; the fallback for a changed native language `[inference]`.
5. **Hint restore after process death.** After process death and restore, the hint card (and the translation, if one was shown) reappears for the restored word `[user]` `02-development-plan.md:95-96` (proposal 9). Today it disappears `[fact]` `GameViewModel.kt:55-64,167-178`. This fixes an existing defect next to the task. The plan already proposes it, but the user should confirm it explicitly (global CLAUDE.md: no fixes without consent).
6. **Translations in the dictionary.** Each entry may carry a `translations` map from a language code to the translated hint. A missing map, a missing key or a blank value means "no translation" and never causes an error or an empty card `[user]` `_brief.md:1`; `02-development-plan.md:49-55`. Wave 1 content: every entry of every dictionary has translations into {ru, uk, en} minus its own language. That is 7,022 strings `[user]` C-D3; count `[fact]` (see sizing). The answer word is not translated `[user]` C-D4. `version` stays 1 and older app builds ignore the field `[fact]` `WordDictionary.kt:12`.
7. **Content rules for translations.** Keys are codes of `Language` and never the dictionary's own code. Values are non-blank, ≤ 60 characters, and do not contain the answer word (case-insensitive) `[inference]` from `WordDictionaryTest.kt:87-109` and the leak analysis above. Machine-drafted text is allowed; native-speaker review blocks release (C-D6).

## Non-functional requirements

- **Performance:** translations ride in the same file and cache as hints, so no extra file reads `[fact]` `LocalWordRepository.kt:52-57`. Dictionary parsing stays off the main thread `[fact]` `LocalWordRepository.kt:59-60`. The bigger files (~2-3× per line) must not visibly delay the first word on a cold start. Measure it on a low-end AVD rather than assume `[inference]`.
- **Security:** no network, permissions or personal data. The native language is stored only in local DataStore `[inference]` (no backend; `LocalWordRepository` is the only word source).
- **Compliance:** GDPR/UMP is out of scope `[user]` `word-length-learning-mode/01-business-analysis.md:16` (D1). Translations are self-written or machine-drafted, not copied from licensed lists `[user]` `word-length-learning-mode/01-business-analysis.md:85`.
- **Accessibility:** when toggleable, the card is announced by TalkBack as a button. Its action label says what a tap will do ("show translation" / "show original"), from resources in all 9 `values*` files. The touch target is ≥ 48 dp `[inference]` (Material guidance; `02-development-plan.md:192`). The action labels are in the UI (= dictionary) language per C-D5 `[inference]`. Ideally the translated text is spoken with the native language's TTS voice, not the dictionary language's. Platform support for that in Compose is unverified `[hypothesis]`.
- **Layout:** on 320x640 dp with PL (4 keyboard rows) and length 7, toggling must not change the card height enough to push the grid below the old FR-6 thresholds (cell ≥ 28 dp, all 6 rows visible, keys ≥ 40 dp) `[user]` `word-length-learning-mode/01-business-analysis.md:76`. Text switching must not cause a visible jump. Light and dark themes both stay readable `[inference]`.
- **Compatibility:** a missing `native_language` key means "system language". Saved games from before the update restore normally (no new required bundle key) `[inference]` `UserPreferencesRepositoryImpl.kt:36-62`, `GameViewModel.kt:111-181`.
- **Process:** `ktlintFormat` → `ktlintCheck` → `test` → `:app:assembleDebug` after Kotlin changes `[user]` (auto-memory "Run ktlintFormat after code"). Content goes in a separate commit from code `[user]` `02-development-plan.md:70`.

## User stories (Gherkin)

### Story 1: See the hint in my native language
**As a** Russian speaker playing the German dictionary
**I want** to tap the definition card to read it in Russian
**So that** I understand the word's meaning while learning German

**Acceptance criteria:**
- Given dictionary DE, native language RU and the current entry has a `ru` translation, When the game screen shows the word, Then the card shows the German hint and indicates it can be translated.
- Given that state, When I tap the card, Then the card shows the Russian translation, and `hintCount` and the revealed letters are unchanged.
- Given the translation is shown, When I tap the card again, Then the German hint is shown again.
- Given the translation is shown, When I finish the word and start a new game, Then the new word's card shows the German hint.

### Story 2: No translation available
**As a** player whose native language has no translation for this dictionary
**I want** the card to behave exactly as before
**So that** nothing looks broken

**Acceptance criteria:**
- Given native language Off, When a word loads, Then the card shows the original hint, is not tappable and shows no translate affordance.
- Given native language equals the dictionary language (for example RU/RU), When a word loads, Then the card behaves as today.
- Given dictionary EN and native language DE (not in wave 1), When a word loads, Then the card shows the English hint, is not tappable, and no error or snackbar appears.
- Given the entry has no `translations` field, or a blank value for the native language, When a word loads, Then the original hint is shown without error.

### Story 3: Choose my native language
**As a** player
**I want** to set my native language, or turn translation off, in Settings
**So that** translations match the language I actually speak

**Acceptance criteria:**
- Given a fresh install on a Ukrainian system, When I open Settings, Then "Native language" shows Українська without me choosing it.
- Given Settings, When I expand "Native language", Then I see "Off" and the 8 languages, with the current choice marked.
- Given I pick "Off", When I return to the game, Then the card is not tappable, the current game is not restarted, and the choice survives an app restart.
- Given a game in progress with DE/RU and the translation shown, When I change the native language to EN, Then the game is not restarted and the card shows the EN translation (or the original if none exists).

### Story 4: The state survives interruptions
**As a** player
**I want** the hint and my translation choice to stay after rotation or after the system kills the app
**So that** I don't lose context mid-game

**Acceptance criteria:**
- Given DE/RU with the translation shown, When the tablet rotates, Then the card still shows the translation.
- Given DE/RU with the translation shown, When the process is killed in the background (`adb shell am kill`) and I return, Then the board is restored and the card shows the RU translation of the same word.
- Given any restored game, When the screen appears, Then the hint card is visible (today it is missing).
- Given the translation is shown, When I change the dictionary language or the word length, Then the new game starts with the original hint.

### Story 5: Accessible and readable card
**As a** TalkBack user or a player on a small phone
**I want** the toggle to be announced and the text to fit
**So that** I can use the feature without sight or without the grid breaking

**Acceptance criteria:**
- Given a toggleable card, When TalkBack focuses it, Then it reads the current text and announces a button with an action like "show translation" (or "show original" when the translation is shown), in the UI language.
- Given a non-toggleable card, When TalkBack focuses it, Then it reads the text only, with no button role.
- Given PL dictionary, length 7, a 320x640 dp screen and a 60-character translation, When the translation is shown, Then all 6 grid rows are fully visible, cells ≥ 28 dp, keys ≥ 40 dp, and the text is not clipped.
- Given dark theme, When the translation is shown, Then the text and affordance keep contrast with the card.

## Data model sketch

- **Dictionary entry (JSON, asset `words/{code}.json`, `version: 1`):**
  `{ "word": "APFEL", "hint": "Eine runde Frucht, die am Baum wächst", "translations": { "ru": "…", "uk": "…", "en": "…" } }`.
  `translations` is optional; the key is a `Language.code` other than the file's `language`; the value is a non-blank string ≤ 60 characters. The answer word is never a key or a value.
- **Data model `WordEntry`:** adds a translations map that defaults to empty, so existing constructions and the parser test stay valid.
- **DataStore Preferences** (`user_preferences`): new string key `native_language`. Absent = use the system language. A sentinel value = Off. Otherwise a `Language.code`. An unknown stored code should resolve predictably: the system language or Off; the planner picks one, but it must not silently become EN via `fromCode` without a decision.
- **Domain preference:** a native-language flow where "Off" is distinguishable from a language, plus an update operation. The repository resolves "unset" to the system language, so consumers do not each repeat that rule.
- **Domain word lookup:** a translation lookup by (word, dictionary language, target language) that returns "none" when missing, with a default implementation like `getHint`.
- **Game UI state** (per word): the native language (or Off), the translation text for the current word (or none), and whether the translation is currently shown. "Can translate" derives from the translation being present. A new card event toggles the shown flag only when a translation exists.
- **Saved state:** a "translation shown" flag next to the existing keys. Hint and translation text are re-read from the dictionary after restore, not stored in the bundle (proposal 9).
- **Settings state:** the native language (or Off) and an intent to change it.
- **Strings (all 9 `values*`):** setting title, short description, the "Off" label, and the two card action labels ("show translation" / "show original"). Language names reuse the existing endonyms.

## API contract sketch

None. The app has no backend and step C adds no network calls. Internal layer contracts are in the data model sketch.

## Edge cases & error scenarios

- **Native == dictionary language:** no translation is offered, even if a stray same-language key existed in the file.
- **Native Off:** no translation is offered. Switching from Off to a language mid-game makes the current card toggleable at once, with no restart.
- **System language outside the 8 (for example `hu`):** resolves to EN today `[fact]` `Language.kt:15-22`. With EN native, a player on the EN dictionary gets no translation, and on other dictionaries gets English. See open question 2.
- **System language changes after install while the setting is unset:** the native language follows the system on the next read, because unset means "system" `[inference]`.
- **Missing pair (native DE/FR/ES/IT/PL in wave 1), missing `translations`, blank value, corrupt file:** original hint, no error, no snackbar. A corrupt file already yields an empty list and the existing "failed to load" path `[fact]` `LocalWordRepository.kt:68-72`, `GameScreen.kt:243-256`.
- **Original hint missing or blank** (not possible with current content `[fact]` `WordDictionaryTest.kt:64-71`): the card stays hidden as today. A translation alone does not make the card appear `[inference]`.
- **Toggle during loading or after the game ends:** while loading, there is no card or toggle. After WON/LOST the card may still be toggled. Harmless, but QA should check it `[inference]`.
- **Race:** a translation lookup that finishes after a new word has loaded, or after another native-language change, must not show a stale translation for the wrong word `[inference]`.
- **Native language changes while the translation is shown:** re-read. If the new language has none, show the original and drop the shown flag `[inference]`.
- **Process death:** board, hint, translation and shown flag all restored. The old bundle without the new flag restores with the original shown `[inference]`.
- **Dictionary language or length change:** the game resets (existing behaviour `[fact]` `GameViewModel.kt:55-64`), and the toggle goes back to the original.
- **Answer leak through translation:** RU↔UK identical words and Latin-script cognates into EN. Exact hits are caught by a content test; target-language equivalents are caught only by review.
- **Long translations:** RU/UK often longer than the source. The 60-character cap plus a check on a 320x640 preview/AVD.
- **TalkBack language:** action labels are in the dictionary/UI language (C-D5), so a German-dictionary player with native RU hears German labels. Accepted by C-D5; noted for the user.
- **Two expanded lists in Settings on 320x640:** the column scrolls `[fact]` `SettingsScreen.kt:159`, so it is reachable.
- **GDPR delete / concurrent edits / payments:** not applicable. Only local preferences, no account data `[inference]`.

## Risks & dependencies

- **Content volume is the main cost:** 7,022 strings, about 11% more than the old plan's estimate. Native-speaker review of RU, UK and EN by the user blocks the release (C-D6).
- **Interface churn breaks tests:** a new member on `AppPreferencesRepository` requires new stubs in `GameViewModelTest` and `SettingsViewModelTest` (strict `mockk`) `[fact]` `GameViewModelTest.kt:48-54`, `SettingsViewModelTest.kt:29-33`. Editing existing tests needs the user's consent (global CLAUDE.md). The old plan proposal 10 covered this for step B.
- **Existing defect fix (FR-5):** the hint reload after restore changes behaviour outside the strict feature. It is proposed (proposal 9) but needs an explicit yes.
- **Settings default semantics differ from `language`:** for `language` the repository returns null when unset and view models resolve the system language `[fact]` `UserPreferencesRepositoryImpl.kt:36-38`, `GameViewModel.kt:56`, `SettingsViewModel.kt:35`. For the native language, null must mean Off. Mixing the two conventions is a source of bugs; the plan must state it clearly.
- **Discoverability:** most players' system language equals their dictionary language, so they see no change until they switch dictionaries or open Settings `[inference]` `02-development-plan.md:259`. The onboarding does not mention the feature (out of scope).
- **File growth and diff review:** each line grows 2-3×. Keep content commits separate from code (`02-development-plan.md:70`).
- **Old plan line references are stale** after PR 18/19 (for example the parser test moved to `WordDictionaryTest.kt:111-117`, restore to `GameViewModel.kt:111-181`). The planner should use the references in this document.
- **Dependencies:** none new. Icons extended is already present (`02-development-plan.md:19`, not re-read).

## Open questions for stakeholders

1. **Fix the hint-after-restore defect in this step (FR-5, proposal 9)?** Without it, Story 4 cannot pass. The recommended answer is yes, but the global rules require an explicit yes.
2. **Default native language when the system language is not one of the 8.** Use EN, as `getSystemLanguage()` does today, or default to Off for such players? This also covers what a stored unknown code resolves to.
3. **Translation length and leak rules as hard tests.** Enforce ≤ 60 characters and "answer word not contained" on every translation in `WordDictionaryTest`, so CI blocks merge on violations? Or keep them as review guidance so that machine drafts can merge before rewording?

## Estimated complexity

**large.** The code part is medium: about 12 files across data, domain, game and settings, plus strings in 9 files and tests. The 7,022 translation strings, with leak and length checks, push the whole step to large.
