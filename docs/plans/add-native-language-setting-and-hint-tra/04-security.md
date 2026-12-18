# Security Review: native language setting and hint translations (step C)

Branch `feature/native-language-translations`, base `main`. Reviewed 2026-12-18 by reading the changed files, the 02-development report and the 8 `02-development-translations-*.md` reports, plus ripgrep scans of the 8 dictionaries.

## Summary
- Critical: 0 (handed to the fix pass: none)
- High: 0 (handed to the fix pass: none)
- Medium: 1 (documented as a recommendation)
- Out of scope (Low/Info): 7
- Known and user-accepted, not counted: AdMob consent gap (D3). Pre-existing, not counted: `hints[colIndex]!!`, `catch (e: Exception)` in `loadNewWord`, no logging on dictionary load failure.

**Two requested checks could not be executed in this run.** This agent has no shell, so `git diff` and `git diff --stat main -- ...` were not run. Substitute evidence is given below, with the exact commands for the caller to run. Neither gap produced a finding.

## Checks that need a shell (run by the caller)

### A. Existing words and hints unchanged in the 8 dictionaries: NOT independently verified
Evidence available without git:
- Each of the 8 translation reports states its own validator compared every word and hint against `git show HEAD:<file>`: 0 violations (en, ru, de, fr, es, it, pl, uk reports).
- All 2,666 entry lines match the canonical single-line layout `    { "word": "...", "hint": "...", "translations": { ... } },`, with the exact key sets and order: en.json `ru,uk`; ru.json `en,uk`; uk.json `en,ru`; de/es/fr/it/pl `en,ru,uk`. Counts per file (de 326, en 329, es 322, fr 329, it 373, pl 340, ru 324, uk 323) match the BA table. Translation strings: 1,690 x 3 + 976 x 2 = 7,022, as claimed.
- One entry contains an escaped quote (`uk.json:106`, EN `"The opposite of \"few\""`); it is valid JSON.
- `WordDictionaryTest` (17 tests), `LocalWordRepositoryTest` (14), `NativeLanguagePreferenceTest` (7), `UiResourcesTest` (8) and `GameViewModelTest` (48) have 0 failures and 0 errors in `core/data/build/test-results` and `feature/game/build/test-results`, with timestamps 2026-12-18T18:33Z that sit after the last dictionary edit in modification-time order. This is local build output, not CI.

Not covered: a hint or word edited by hand after the validators ran would not be visible here. The line-level `git diff` will show every entry line as changed (the translations are appended on the same line), so use a content-aware check. From the repo root:

```
node -e "const {execSync}=require('child_process');const fs=require('fs');for(const l of ['de','en','es','fr','it','pl','ru','uk']){const p='core/data/src/main/assets/words/'+l+'.json';const a=JSON.parse(execSync('git show main:'+p,{encoding:'utf8'}));const b=JSON.parse(fs.readFileSync(p,'utf8'));const ok=a.version===b.version&&a.language===b.language&&a.words.length===b.words.length&&a.words.every((w,i)=>w.word===b.words[i].word&&w.hint===b.words[i].hint);console.log(l,ok?'OK':'DIFF')}"
```
Expected output: 8 lines ending in `OK`.

### B. Manifest, dependencies, Gradle, CI, versionCode/versionName unchanged: mtime-based, NOT confirmed with git
One Glob call over `app/src/main/AndroidManifest.xml`, `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties`, `.github/workflows/ci.yml`, `.github/workflows/release.yml`, root, `settings.gradle.kts`, `app/build.gradle.kts` and the `core/{data,ui,model,domain}`, `feature/{game,settings/impl}` `build.gradle.kts` files returned all of them before `_brief.md` (oldest first), so none was touched after the task started. The `git status` snapshot at session start also lists no modified path that sorts before `core/data` (so nothing under `.github/`, `app/` or the root `build.gradle.kts`), and no `core/data/build.gradle.kts` or `feature/game/build.gradle.kts`. `versionCode` and `versionName` are read from `libs.versions.toml` (`appVersionCode`, `appVersionName`), which is in the untouched set. Confirm with:

```
git diff --stat main -- app/src/main/AndroidManifest.xml gradle .github '*.gradle.kts'
```
Expected: empty output.

## Critical findings (for the fix pass)
None.

## High findings (for the fix pass)
None.

## Medium recommendations (not fixed this run)

### 1. Alcohol, tobacco and weapon vocabulary is now reproduced in 2-3 more languages in a child-directed app
**Issue:** The translations scan found no profanity, slurs, sexual, drug, political or gory wording (details in the content scan below). Three entries do reference alcohol or tobacco, and the new translations carry them into EN/RU/UK:
- `ru.json:69` ВОДКА, EN "A strong alcoholic drink", UK "Міцний алкогольний напій".
- `ru.json:55` БОКАЛ, EN "A glass vessel for wine on a thin stem", UK "Скляна посудина для вина на тонкій ніжці".
- `uk.json:104` ТЮТЮН, EN "A plant whose leaves are used for smoking", RU "Растение, листья которого используют для курения".

All three words and their source hints already exist in `main`, and the translations only restate them neutrally (a definition, not promotion). The new exposure is that a user reading the card in another language now sees the text, and that the Play content-rating and Families answers should still hold.
**Recommended fix:** The native-speaker reviewer and the owner decide whether to keep these three entries. If the words are removed, remove the whole entry (word, hint, translations) from the dictionary, which is a game-content change. Separately, re-check the Play Console content-rating questionnaire (alcohol/tobacco references) and the Families/child-directed declaration against the final dictionaries before the release tag.
**Why deferred:** Removing words changes existing game content and the global rule is not to delete without the owner's explicit decision. Policy classification is the owner's call.

## Out of scope (Low/Info)

1. **Late restored hint is not language-checked, `GameViewModel.kt:220` (Low).** `reloadRestoredHint` applies the hint when `it.targetWord == word`. If a settings mismatch resets the game and the new random word has the same spelling as the restored word in another language, the stale hint can overwrite the new one. Needs a spelling collision across languages plus a race, and the effect is a wrong hint text. Suggested change if wanted: `if (it.targetWord == word && it.language == language) it.copy(wordHint = hint) else it`.
2. **Unrecognised stored `native_language` fails open, `UserPreferencesRepositoryImpl.kt:25-28` (Info).** Only the exact string `"off"` maps to `Off`. `null`, blank, `"OFF"`, `"xx"` and any unknown code map to `Selected(system language)`. Nothing in the app writes such values, and DataStore is app-private (an unknown code could only come from a downgrade after a future wave adds a language). The behaviour is intended by the plan (unset means system language) and is covered by `NativeLanguagePreferenceTest` (7 tests). No change needed.
3. **Failure handling of the new coroutines (Info).** `reloadRestoredHint` and `refreshTranslation` have no try/catch, correctly, so `CancellationException` propagates; both rely on `readWords` catching `Exception`. An `Error` such as `OutOfMemoryError` during `readText()` would crash from `viewModelScope`; the files are small (below), so this is theoretical. `SettingsViewModel` `updateNativeLanguage` follows the existing `update*` pattern with no catch around the DataStore write (`IOException` would crash), same as the other seven settings. Silent-failure view: a translation load failure returns `null` and the card falls back to the original hint with no affordance, which is the intended FR-4 behaviour. Known item restated: a single malformed `translations` value makes `parseWordDictionary` throw, `readWords` returns an empty list with no log, and the whole language shows "failed to load word". CI and the release workflow both run `./gradlew test`, and `WordDictionaryTest` parses the real assets, so a malformed file cannot reach a tag unnoticed.
4. **Hint/word mismatch race in `loadNewWord`, `GameViewModel.kt:202-207` (Info, pre-existing).** `loadNewWord` writes and reads the `targetWord` field across suspension points and is not cancelled by `resetGame`. Two overlapping loads (settings change while a load is running) can pair one word with the other's hint. The new translation is keyed by `uiState.targetWord`, so it follows the word, not the hint; no new failure class.
5. **Mixed line endings in the working tree (Info).** `en.json` has CRLF on all 335 lines; the other seven dictionaries are LF. The `en` report states the checkout is CRLF and the index is LF, so with `core.autocrlf` git normalises them and the diff stays clean. The repo has no `.gitattributes`; if a contributor clones with `autocrlf=false`, `en.json` would show whole-file churn. No effect on the JSON parser.
6. **Hint card accessibility needs on-device confirmation (Info).** Code review: `HintCard` is a plain `Surface` with `Modifier.clickable(onClickLabel, role = Role.Button)`, `heightIn(min = 48.dp)` and a polite live region only when `isTranslatable`; the translate icon has `contentDescription = null` and the merged node reads text plus the click label; the translated text carries a `LocaleSpan` through `SpanStyle(localeList)`. Two items for the TalkBack check in plan step 10: (a) `AnimatedContent` keeps both texts in the tree during the cross-fade, so the live-region announcement might read both; (b) whether TalkBack switches voice for the locale span is device and engine dependent. The new Settings rows reuse the pre-existing click-without-role pattern (already listed by the developer).
7. **Dictionary size and cold start (Info).** Characters per file (including line breaks): de 70,225; en 57,484; es 65,559; fr 69,257; it 75,508; pl 65,926; ru 54,857; uk 55,667; total 514,483. The plan recorded 22-33 KB per file before this change, so files are about 2.5-3x larger. Estimated UTF-8 size is about 70-110 KB for the largest, because about a third of the characters are Cyrillic at 2 bytes. Each file is read once on the IO dispatcher inside the repository mutex, cached per language (at most 8, about 1-2 MB of heap if all are visited) and parsed by `kotlinx.serialization`. The extra work is a few tens of milliseconds at worst on a low-end device and is hidden behind the existing loading spinner; plan step 9 (low-end cold start with `it.json`) covers measurement. Log check: no `Log`, `println`, `Timber` or `printStackTrace` exists in `core/data/src/main` or `feature/game/src/main`, so dictionary or translation content is never logged.

## Review notes by focus area

### 1. GameViewModel (no finding above Info)
- Race guards are sound. `refreshTranslation` cancels the previous `translationJob` first and applies a result only when `it.targetWord == word && it.nativeLanguage == native`, so a slow load for an old word or old native language cannot land on another word. `resetGame` sets `targetWord = ""`, so a late job fails the guard. `CancellationException` is not caught anywhere in the new code. All state mutations run on `viewModelScope` (Main.immediate) through `MutableStateFlow.update`; there is no cross-thread access to `translationJob`.
- `reloadRestoredHint` is correct for the reset-by-settings case (word guard); see Info 1 for the language gap. The hint and translation text are never written to the saved state: only the `Boolean` `show_translation` is, so no untrusted displayable text enters from the bundle. `toggleTranslation` is a no-op unless `canTranslate`. A restored `show_translation = true` is dropped when native is `Off` or the translation is missing (covered by 3 tests).
- No new `!!`, no new index arithmetic. The saved-state read `savedStateHandle.get<Boolean>(KEY_SHOW_TRANSLATION) ?: false` has the same trust level as the existing keys (the bundle is app-private; a type-confused value would throw on restore for the existing keys too).
- The test suite names show coverage of: slow translation of an old language, late hint after reset, previous-word leak, translation not requested for Off or same language, blank translation never tappable, restore with and without the flag.

### 2. DataStore
- Key `native_language` (string). `Off` is stored as `"off"`; `Selected` stores `Language.code`. The flow never emits `null`; unset resolves to the system language per plan decision 2. See Info 2 for hostile or unknown values. `distinctUntilChanged()` in the game view model prevents a translation reload on unrelated DataStore writes.

### 3. Dictionary parsing
- `translations: Map<String, String> = emptyMap()` on `WordEntryDto` and `WordEntry`; `Json { ignoreUnknownKeys = true }` and no `coerceInputValues`, so a wrong-typed value fails loudly in tests instead of being coerced. Lookup is `get(target.code)` on a trusted bundled asset; `takeIf { isNotBlank() }` guards blank values. Assets are not user-supplied, so size and type are fixed at build time and verified by tests (60-character cap, trimmed, no control characters, no answer word, not equal to the original hint). Verified independently with ripgrep: 0 values over 60 characters (5 entries have a value of 55-60 characters), 0 blank, 0 single-word values, 0 control characters, zero-width characters or NBSP in values, 0 curly or modifier apostrophes (ASCII only), no `<`, `>`, `&`, `%`, `$`, URLs or escapes; the only digits or Latin letters in RU/UK values are `fr.json:178` ("витамином C"), `fr.json:333` ("A, E, I, O") and `pl.json:13` ("24-hour" in the EN value). Duplicate keys inside one entry are impossible given the exact key-order match above.

### 4. UI and strings
- 5 new keys in all 9 locale files (`native_language`, `native_language_description`, `native_language_off`, `cd_show_translation`, `cd_show_original`): present and non-blank everywhere; `UiResourcesTest` checks key parity, that show-translation and show-original differ, and that default equals English. None contains a format placeholder. Existing placeholder strings (`word_length_value` `%1$d`, `word_was`, `hint_message`, 3 tutorial strings) have identical placeholder counts and types in all 9 locales; French apostrophes are escaped (`\'`). Settings UI: `NativeLanguageSetting` offers Off plus 8 languages, selection writes through `OnNativeLanguageChange`, `state.nativeLanguage == null` means not loaded. No injection surface: text is drawn through `Text` and `AnnotatedString` with no HTML parsing.

### 5. Secrets and personal data
- `rg -i 'aws[_-]?access|api[_-]?key|secret|password|bearer|token'` over `docs/plans/add-native-language-setting-and-hint-tra/`: 0 matches. Scan for `C:/Users`, `/home/`, `AppData`, e-mail addresses and IPv4 literals over the same folder: 0 matches. The same secret, absolute-path, e-mail and IP patterns over `core/**/src` and `feature/**/src`: only the game text "secret word" in `tutorial_hint_desc` (4 strings), which is benign. No stray scripts or backups in the repository (`*.mjs`, `*.cjs`, `*.bak` searched; the validators ran from the scratchpad). The dictionaries contain no personal data. The new preference is a language code in an app-private DataStore; `allowBackup="true"` already existed and the value is not sensitive.

### 6. Content scan of the 7,022 translations (EN 2,666 minus the files' own language, RU, UK)
Method: ripgrep with case-insensitive stem and word lists over the translation values, then reading every hit in context. Not a substitute for the native review.
- Profanity, slurs, sexual wording, body-shaming: 0 genuine hits. False positives checked: "breast" of birds (5 entries), "fat" in "Fat Thursday" and dairy hints (4), "Член экипажа" (`uk.json:160`, RU "crew member"), "в груди" (2, heart).
- Drugs: 0. Alcohol: 2 entries (ВОДКА, БОКАЛ). Tobacco: 1 entry (ТЮТЮН). See Medium 1. Neutral drink mentions (tea, water) are not counted.
- Violence and death: 12 entries, all neutral definitions of existing words: SPADA `it.json:87`, MIECZ `pl.json:79`, ЗБРОЯ `uk.json:52`, НОЖИК `uk.json:76`, SCUDO `it.json:100` ("in battle"), БИТВА `ru.json:51`, АТАКА `ru.json:10` and `uk.json:28`, FLECHE `fr.json:152` ("You shoot it with a bow"), LEBEN `de.json:85` ("between birth and death"), ALIVE `en.json:34`, HEART `en.json:85` (blood). No graphic wording.
- Religion: 4 entries: ІКОНА `uk.json:56`, АНГЕЛ `ru.json:7` and `uk.json:25`, ЯНГОЛ `uk.json:23`. Political, party or government wording: 0. Royalty (king, queen, prince, castle) appears in roughly 15-20 fairy-tale entries and is not political.
- Culture-specific wording for the reviewer: "Fat Thursday" (PĄCZEK), "name day" (CIASTO), Thanksgiving and Halloween (TURKEY, PUMPKIN in `en.json`), "Popeye" (SPINAT `de.json:205`).
- Answer leaks. Exact containment of the answer word (case-insensitive): enforced by `translations do not contain the word`, passing in the local run (17/17). Single-word translations that could be a bare equivalent: 0 of 7,022. Of 85 sampled cognate-prone Latin-script entries (ORANGE, PIANO, RADIO, TIGER, ZEBRA, TUNNEL, PIZZA, GARAGE, HAMSTER, KOMPASS, TELEFON, and similar) none has the English cognate in its EN text. Of the two-word translations (a larger set; the first 60 hits were read), the ones seen are the legitimate "Opposite of X", "Color of X", "Sixty minutes" style and none gives the answer word. What the tests and regexes cannot detect, and the agents flagged for the native reviewer: near-equivalents or shared roots such as de STAUNEN, fr CLAVIER ("клавиш"), fr CRAPAUD (UK "жаба"), fr NAVIRE ("морское судно"), fr JOUER (RU shares the root of "играть"), ru ГУСЕНОК/КОТЕНОК/ТЕЛЕНОК/ЯГНЕНОК ("baby of X"), ru ВЕПРЬ and БАТАТ (UK mirrors the hint), uk БІЛКА/ЯЛИНКА/ШКОЛЯР/КАЛЮЖА (RU close), it PIANO/MUSICA/RADIO/CINEMA/TIGRE (inherent in the source hint), de ROBBE vs SEEHUND, plus the entries each agent listed as weak, loose or ambiguous (about 60 in the de report and about 25 in the fr report; the other six reports list their own). Those counts are the agents' own figures and were not independently recounted.
- Quality (not security): the machine-drafted nature of the text stays a release blocker per the plan, not a merge blocker.

### 7. Manifest, dependencies, Gradle, CI, versions
- See check B above. The plan states no new dependencies, and the imports confirm it: `Icons.Filled.Translate` and the other new icons come from `material-icons-extended`, which the project already uses (`AutoAwesome`, `SentimentDissatisfied`). `app/src/main/AndroidManifest.xml` permissions (`INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, `BILLING`) are unchanged by mtime; the feature adds no network, permission or exported component.

## Entry points and callers read
- Entry points: `GameViewModel.init`, `onEvent(OnHintCardClick)`, `restoreStateFromHandle`, `loadNewWord`, `reloadRestoredHint`, `refreshTranslation`, `toggleTranslation`, `resetGame`; `SettingsViewModel.onIntent(OnNativeLanguageChange)`; `SettingsScreen.NativeLanguageSetting` and `SettingsChoiceItem`; `GameScreen.HintCard`/`HintText`; `UserPreferencesRepositoryImpl.nativeLanguage` and `updateNativeLanguage`; `LocalWordRepository.getHintTranslation`, `loadWords`, `readWords`; `parseWordDictionary`.
- Callers traced: `getHintTranslation` (only `GameViewModel.refreshTranslation`), `refreshTranslation` (`loadNewWord`, the `nativeLanguage` subscription), `reloadRestoredHint` (`init`), `nativeLanguageFromStored` (`UserPreferencesRepositoryImpl.nativeLanguage` and its unit test), `updateNativeLanguage` (`SettingsViewModel` only), `OnHintCardClick` (`GameScreen` card, handled in `onEvent`).
