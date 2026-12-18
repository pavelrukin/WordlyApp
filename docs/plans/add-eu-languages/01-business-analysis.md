# Business Analysis: Add DE, FR, ES, IT, PL languages (UI, dictionaries, keyboards)

> task_slug: `add-eu-languages` · task_type: feature · branch `feature/add-eu-languages` from `release-2.0.3(13)` · analysis date: 2026-12-18
> Inputs: `docs/plans/add-eu-languages/_brief.md` (one line, points to `docs/plans/expand-eu-languages/`), `docs/plans/expand-eu-languages/01-business-analysis.md` (earlier BA, Russian), `docs/plans/expand-eu-languages/02-development-plan.md` (earlier plan, revision 2, holds the user's decisions).
> No `openspec/` directory in the project root `[fact]` (Glob `openspec/**`: no files), so no OpenSpec mirror is written.
> This document consolidates and re-verifies the earlier analysis. It does not restart discovery. All codebase line references below were re-checked on this branch.

## Executive summary

Wordly is an offline Android Wordle clone (5 letters, 6 attempts) that supports EN, RU and UK. To enter the EU market, the user is adding five languages: German, French, Spanish, Italian and Polish. In this app a "language" is one setting that drives the UI strings, the game dictionary with hints, and the on-screen keyboard. Each new language therefore needs translations, a word list with hints, a keyboard layout and letter rules. The keyboard and game screen must also adapt so all 8 languages fit on every window size, from 320x640 dp phones to tablets and foldables.

## Decisions already taken (not reopened)

| # | Decision | Label | Source |
|---|---|---|---|
| D1 | First wave is exactly DE, FR, ES, IT, PL. PT and NL come later | `[user]` | `expand-eu-languages/02-development-plan.md:9,17`; orchestrator handoff |
| D2 | Language stays a single setting (UI + dictionary + keyboard together) | `[user]` | `02-development-plan.md:9,17` |
| D3 | GDPR consent (UMP/CMP), guess validation against a dictionary (`not_in_word_list`), and Play listing localization are out of scope. CMP goes to the EU release checklist | `[user]` | `02-development-plan.md:11,89-92,181-185` |
| D4 | The keyboard (and game screen) must adapt for all 8 languages, not only PL/DE, and for all window sizes. No regression for current EN/RU/UK users | `[user]` | `02-development-plan.md:12,169,206`; orchestrator handoff |
| D5 | Native-speaker review of the new dictionaries and translations is done by the user later. It blocks the release, not the merge | `[user]` | `02-development-plan.md:184,204`; orchestrator handoff |
| D6 | Dictionaries move to JSON for all 8 languages. The user reviews the EN/RU/UK migration diff later | `[user]` | orchestrator handoff; commit `c94e129` subject "revise EU languages plan with keyboard adaptation and JSON dictionaries". **Conflict**: `02-development-plan.md:10` still says proposal 5 is "not yet accepted". See open question 3 |

## Current state of the code (re-verified)

- `Language` enum has EN, RU, UK. `fromCode` falls back to EN. `getSystemLanguage` has a hardcoded `when` that only knows `ru`/`uk` `[fact]` — `core/model/src/main/kotlin/com/rukinpavel/wordlyapp/core/model/Language.kt:3-23`.
- When no language is stored, both view models resolve it with `Language.getSystemLanguage()` `[fact]` — `feature/game/.../GameViewModel.kt:55`, `feature/settings/impl/.../SettingsViewModel.kt:35`. The stored value is a code string in DataStore, parsed with `fromCode` `[fact]` — `core/data/.../UserPreferencesRepositoryImpl.kt:34-36`.
- The UI locale comes from the app's own setting, not from system per-app locales: `getAppLocale` → `localizedContext` → `LocalLocalizedContext` `[fact]` — `MainActivity.kt:142-148,190`, `core/ui/.../LocalizationUtils.kt:31-50`. The system-locale whitelist is hardcoded as `listOf("en", "ru", "uk")` `[fact]` — `LocalizationUtils.kt:45`.
- Dictionaries are hardcoded Kotlin lists of about 100 `WordEntry(word, hint)` per language, selected by an exhaustive `when` in two methods. Entries that are not 5 characters long are silently filtered out `[fact]` — `core/data/.../repository/LocalWordRepository.kt:13,19-22,335-359`. The constructor has no dependencies `[fact]` — `LocalWordRepository.kt:15-17`. `core:data` has no serialization plugin or JSON library `[fact]` — `core/data/build.gradle.kts:1-23`. The version catalog has `kotlinxSerialization = "1.11.0"` and only `kotlinx-serialization-core` `[fact]` — `gradle/libs.versions.toml:43,104,121`.
- The repository contract is already parameterized by language: `getRandomWord(language)`, `getHint(word, language)` `[fact]` — `core/domain/.../WordRepository.kt:5-8`.
- Guess validation only checks the length (`word.length == 5`) `[fact]` — `feature/game/.../ValidateWordUseCase.kt:8`. The target word is upper-cased with `String.uppercase()`, and input with `Char.uppercaseChar()` `[fact]` — `GameViewModel.kt:182,308`.
- Keyboard layouts are an exhaustive `when` with 3 rows per language (RU/UK have 12 keys in a row). ENTER and DEL (weight 1.5) are added to the last row, whatever the row count. Key height is hardcoded at 56 dp. Row spacing is 8 dp, key spacing 4 dp, outer padding 8 dp. The ENTER label is 12 sp, `maxLines = 1` `[fact]` — `core/ui/.../Keyboard.kt:55-77,94-140,180,198-206`. The only small-screen preview is EN at 320 dp `[fact]` — `Keyboard.kt:214-236`.
- The game grid already adapts its cell size with `BoxWithConstraints`: 3 dp spacing below 360 dp width, cell size clamped to 24..64 dp `[fact]` — `feature/game/.../GameScreen.kt:347-354`.
- Settings: the language list comes from `Language.entries`. Display names come from two duplicated exhaustive `when`s `[fact]` — `SettingsScreen.kt:242-246,266,543-548`. The settings column is `fillMaxSize` + `Arrangement.Center` with no vertical scroll, and has a `Spacer(weight(1f))` above the version label `[fact]` — `SettingsScreen.kt:148-151,201`.
- String resources: `core/ui` has `values`, `values-en`, `values-ru`, `values-uk`, 71 `<string>` entries each `[fact]` (Grep count). **The default `values/` folder is Russian** (e.g. `language_dictionary` = "Язык и словарь") `[fact]` — `core/ui/src/main/res/values/strings.xml:4,57-78`. Language names are translated in EN ("Russian", "Ukrainian") and endonyms in RU/UK `[fact]` — `values-en/strings.xml:61-63`, `values-ru/strings.xml:59-61`. `app` holds only a non-translatable `app_name` `[fact]` — `app/src/main/res/values/strings.xml:2`.
- Onboarding demo word is a string resource (`WORDS`, `СЛОВА`). The tutorial text uses letters at indices 0, 2 and 3 `[fact]` — `values-en/strings.xml:64`, `OnboardingScreen.kt:39`, `TutorialExplanation.kt:67-77`.
- Notifications read strings from the Activity/application context, not the app-selected locale `[fact]` — `core/platform/android/.../NotificationHelper.kt:22-23`, `DailyReminderWorker.kt:63-64`. On a device with an unsupported system language they fall back to `values/`, which is Russian `[inference]`, from the two facts above.
- Build: `localeFilters += listOf("en", "ru", "uk")`, language split in AAB disabled `[fact]` — `app/build.gradle.kts:23-31`. `locales_config.xml` lists en/ru/uk `[fact]` — `app/src/main/res/xml/locales_config.xml:3-5`.
- Restoring a saved game uses `Language.valueOf(savedName)` with an EN fallback in `catch` `[fact]` — `GameViewModel.kt:111-116`.
- DI is **Hilt** (`@Inject`), not Koin `[fact]` — `LocalWordRepository.kt:16`. The implementation must follow the project style (Hilt) `[user]` — global `CLAUDE.md` "repeat the project's style".
- Tests: `GameViewModelTest` (with an EN→RU language-switch case at `:117-142`), `SettingsViewModelTest`, `GameScreenTest` (androidTest) exist `[fact]` (Grep). `core:model`, `core:data`, `core:ui` have no `src/test` `[fact]` (Glob). `core/model/build.gradle.kts` has no test dependencies `[fact]` — `core/model/build.gradle.kts:5-6`.

## Functional requirements

1. **Five new languages, DE, FR, ES, IT, PL**, selectable as the single "Language & dictionary" setting, alongside EN, RU, UK `[user]` — D1, D2.
2. **Full UI translation** for each new language: all 71 `core/ui` string keys, including the ENTER label and a 5-letter onboarding demo word whose letters at positions 1, 3 and 4 are distinct and present on that language's keyboard `[inference]` — rests on the 71-key count (Grep), `Keyboard.kt:109`, `TutorialExplanation.kt:67-77`.
3. **Game dictionary with hints** for each new language: about 100 common 5-letter words, each with a hint in the same language, no profanity or sensitive words (the app serves G-rated ads) `[user]` for the size and content rules — `02-development-plan.md:37-38`. Native-speaker review is a release blocker owned by the user `[user]` — D5.
4. **Dictionary storage moves to JSON assets for all 8 languages.** EN, RU and UK are migrated 1:1 with the same number of entries, and the Kotlin lists are removed. The repository contract (`getRandomWord`, `getHint`) and the 5-letter filter stay as they are `[user]` — D6 (with the conflict noted there). The format must be able to carry optional future fields (translations, longer words) without breaking older builds `[user]` — `02-development-plan.md:53-58,187-190`.
5. **Keyboard layout per language**, containing every letter that appears in that language's dictionary. Standalone alphabet letters get their own key (DE Ä Ö Ü, ES Ñ, PL Ą Ć Ę Ł Ń Ó Ś Ź Ż). Accents in FR/IT/ES are normalized to the base letter when the content is prepared. Words with ß or ligatures are excluded `[inference]` — this is proposal 2 in `02-development-plan.md:22-30`, **not yet explicitly confirmed by the user**, see open question 1.
6. **Adaptive keyboard and game screen** for all 8 languages on every window size: 320x640 dp portrait, 360x800 dp and up, foldable folded and unfolded, tablet. On 360x800 dp and larger, EN/RU/UK keep today's look. Game state and input survive fold/unfold and rotation `[user]` — D4; measurable thresholds in `02-development-plan.md:168-173`.
7. **System-language auto-detection on first launch** extends to the 5 new languages (region ignored: `de-AT` → DE). Unsupported languages fall back to EN `[inference]` — this extends today's RU/UK behaviour (`Language.kt:12-22`, `LocalizationUtils.kt:45`).
8. **Platform registration**: the new locales are added to `localeFilters` and `locales_config`. Otherwise the `values-xx` resources are stripped from the build `[fact]` — `app/build.gradle.kts:24`, `locales_config.xml:3-5`.
9. **Settings language list usable with 8 entries** on a 320x640 dp screen: every item reachable and scroll position preserved across configuration changes `[inference]` — rests on the non-scrolling column (`SettingsScreen.kt:148-151`). The proposed fix is in `02-development-plan.md:82-87` (proposal 8, not explicitly confirmed).
10. **No Russian fallback for EU users**: the default `values/` becomes English, so notifications and any missing key fall back to English `[inference]` — proposal 6 in `02-development-plan.md:68-73`, not explicitly confirmed; see open question 2. Language names become endonyms ("Deutsch", "Français", "Polski"…) `[inference]` — proposal 7 in `02-development-plan.md:75-80`, not explicitly confirmed; it **deletes** existing `lang_*` strings, which needs the user's consent under global `CLAUDE.md`.

## Non-functional requirements

- **Performance**: the first word after a cold start loads off the main thread in a few milliseconds. The game already shows `isLoading` `[inference]` — rests on the `suspend` repository contract (`WordRepository.kt:5-8`). APK growth is tens of KB, because the language split is off and every install ships all content `[inference]` — `app/build.gradle.kts:27-31`.
- **UI / accessibility**: key height at least 40 dp, DE letter key at least 24 dp wide at 320 dp, grid cell at least 28 dp at 320x640, no truncated ENTER labels (`ENTRÉE`, `ENVIAR`) or diacritic glyphs (Ą Ę Ż Ü). Keyboard at most 600 dp wide and centered on wide windows `[user]` — the user asked for adaptation (D4); the numbers are the planner's thresholds in `02-development-plan.md:170-172`.
- **Security**: no new network calls, permissions or personal data. Dictionaries are local assets `[inference]` — no backend in the app (`LocalWordRepository.kt` is the only word source).
- **Compliance**: GDPR/UMP is out of scope (D3) `[user]`. Without a CMP, AdMob serves only limited ads in the EEA/UK/CH `[fact]` — Google AdMob Help 13554116, read 2026-12-18 per the earlier BA (`01-business-analysis.md:55`). Content is written in-house and not copied from CC BY-SA/GPL word lists, so no attribution duty `[user]` — `02-development-plan.md:38`.
- **Compatibility**: a downgrade (stored code `de` in an older build) safely falls back to EN `[fact]` — `Language.kt:10`, `GameViewModel.kt:111-116`.
- **Process**: versioning and the release workflow are not touched. `app/build.gradle.kts` changes only in `localeFilters` `[user]` — global `CLAUDE.md` "CI/CD and releases"; `02-development-plan.md:120`. A new catalog entry `kotlinx-serialization-json` reuses the existing version ref and needs the user's consent `[user]` — `02-development-plan.md:60`.

## User stories (Gherkin)

### Story 1: Auto-detected European language on first launch
**As a** new player whose phone is set to German
**I want** the app to open in German on first launch
**So that** I don't have to look for the language setting

**Acceptance criteria:**
- Given the system language is `de` and no language is stored, When I open the app for the first time, Then onboarding, game UI, keyboard and target word are German.
- Given the system language is `de-AT` or `de-CH`, When I open the app, Then German is selected.
- Given the system language is `hu`, When I open the app, Then UI, dictionary and keyboard are English.
- (Same for `fr`, `es`, `it`, `pl`.)

### Story 2: Choose any of 8 languages in Settings
**As a** player
**I want** to pick any supported language under "Language & dictionary"
**So that** I can play in my native or target language

**Acceptance criteria:**
- Given I'm in Settings on a 320x640 dp screen, When I expand the language list, Then all 8 languages are listed and I can scroll to the last one.
- Given a game in English is in progress, When I pick "Français", Then the UI switches to French at once, and a new game starts with a French word and the AZERTY layout.
- Given I picked Polish and restarted the app, When the game opens, Then Polish is still selected.

### Story 3: Play with native letters
**As a** Polish, German or Spanish player
**I want** to type the letters of my alphabet
**So that** every target word can be guessed

**Acceptance criteria:**
- Given any of the 8 languages, When the game screen opens, Then every letter used by any word in that language's dictionary has a key.
- Given every dictionary, When it is loaded, Then every word is exactly 5 characters, equal to its own upper-case form, unique, with a non-empty hint.
- Given the target word "SŁOWA" (PL), When I type S Ł O W A and press ENTER, Then all 5 tiles turn green and the Ł key is colored green.

### Story 4: Keyboard fits every window
**As a** player on a small phone, foldable or tablet
**I want** the grid and keyboard to fit fully on screen
**So that** I can play without anything clipped or overlapping

**Acceptance criteria:**
- Given a 320x640 dp portrait window and any of the 8 languages (PL has 4 rows), When the game screen is shown with a two-line hint, Then all 6 grid rows are fully visible with cells at least 28 dp, the keyboard sits fully above the navigation bar, keys are at least 40 dp tall, and no label or glyph is clipped.
- Given a 360x800 dp or larger window, When EN, RU or UK is selected, Then keys are 56 dp tall as today, with no visual regression.
- Given a tablet or an unfolded foldable, When the game screen is shown, Then the keyboard is at most 600 dp wide and centered.
- Given a game in progress with typed letters, When I fold/unfold or rotate, Then the game, the typed letters and the settings scroll position are preserved.

### Story 5: No foreign-language fallback
**As a** player whose phone is set to German or an unsupported language
**I want** reminders and onboarding in a language I understand
**So that** the app doesn't look broken or spammy

**Acceptance criteria:**
- Given the system language is `de` and reminders are on, When the daily reminder fires, Then its title, text and channel name are German.
- Given the system language is unsupported (e.g. `hu`), When the reminder fires, Then it is English, not Russian.
- Given a new language is selected, When onboarding runs, Then the demo word is a 5-letter word of that language, and the tutorial text names its letters 1, 3 and 4.

## Data model sketch

- **Language** (existing enum, extended): `code` (ISO 639-1, stored in DataStore and used as the locale tag), keyboard layout (ordered rows of letters, 3 or 4 rows). Relations: 1–1 dictionary asset, 1–1 `values-<code>` string set, 1–1 display name (endonym).
- **Dictionary asset** (new, one per language, versioned): `version`, `language` (must match the file's language), `words[]` of `{ word, hint }`, with room for optional future fields (e.g. `translations` map) that older parsers ignore.
- **WordEntry** (existing domain-internal model): `word` (5 chars, already upper-case, letters ⊂ keyboard layout), `hint` (same language, correct orthography with accents).
- **User preference `language`** (existing, unchanged): code string in DataStore, null means "follow the system language".
- **Saved game state** (existing, unchanged): `Language.name` in `SavedStateHandle`, EN on failure.

## API contract sketch

No network API. The app is offline `[fact]` — the only word source is `LocalWordRepository.kt`. The internal contract stays unchanged `[fact]` — `WordRepository.kt:5-8`:
- `getRandomWord(language) -> String`: a random 5-letter word, or an empty string on failure. The UI then shows `failed_load_word` (`GameViewModel.kt:182-191`).
- `getHint(word, language) -> String?`: the hint, or `null`.

New internal surfaces (shape left to the developer): reading a dictionary asset per language, with lazy loading and an in-memory cache, and a way for a JVM test to validate the assets against the keyboard layouts.

## Edge cases & error scenarios

- **ß**: `"…ß".uppercase()` becomes "SS" and changes the length, while `'ß'.uppercaseChar()` stays `ß`. The word becomes unguessable or gets filtered out `[inference]` — `GameViewModel.kt:182,308`, `LocalWordRepository.kt:341`. Covered by FR-5 and the "word == uppercase(word)" check.
- **Accent not on the keyboard** (e.g. "É" left in an FR word): the word can't be guessed. The integrity test must catch it `[inference]`.
- **Silent filtering**: a malformed entry (wrong length) is dropped silently today `[fact]` — `LocalWordRepository.kt:341`. Only a test catches content errors.
- **Missing or corrupt asset** for a language: `getRandomWord` must return the failure value and not crash, so the game shows `failed_load_word` `[inference]` — `GameViewModel.kt:182-191`.
- **Migration loss**: an EN/RU/UK entry lost or garbled during the JSON migration. The user reviews the diff (D6), and a test checks entry counts against the old lists.
- **Release minification**: `isMinifyEnabled = true` (`app/build.gradle.kts:43-44`) `[fact]`. JSON DTOs must survive R8 `[inference]`. `core:navigation` already uses serialization in release, per `02-development-plan.md:60`.
- **4-row PL keyboard on 320x640**: without height adaptation, grid cells drop below the 24 dp floor `[inference]` — `02-development-plan.md:95`, `GameScreen.kt:353-354`.
- **Long labels**: `ENTRÉE`/`ENVIAR` in a 1.5-weight key at 12 sp with `maxLines = 1` may clip `[inference]` — `Keyboard.kt:111,199-206`.
- **Phone landscape**: the grid and keyboard do not fit today. The feature must not crash or overlap there, and a two-pane layout is out of scope `[user]` — `02-development-plan.md:173,214`.
- **Per-app locale vs DataStore desync**: the system per-app language picker (now with 8 entries) and the in-app setting are independent. This is existing behaviour, out of scope, flagged for QA `[inference]` — `locales_config.xml`, `MainActivity.kt:142-148`.
- **Language switch mid-game** resets the game. Hints already spent are not refunded `[fact]` — `GameViewModel.kt:55-60` (existing behaviour, unchanged).
- **Default `values/` switch to English** changes the fallback for `be`, `kk` and similar system locales from Russian to English, for notifications only. In-app they already got EN `[inference]` — `LocalizationUtils.kt:45-48`.
- **Downgrade**: covered under Compatibility in the NFRs.

## Risks & dependencies

- **Content is the bulk of the work**: about 500 new words with hints, plus 5 x 71 strings. A dev-produced draft needs native review before release (D5).
- **New dependency** `kotlinx-serialization-json` and the serialization plugin in `core:data` need the user's consent (D6 / `02-development-plan.md:60`).
- **Hardcoded language lists** in 8 places: `Language.kt:17-21`, `LocalizationUtils.kt:45`, `Keyboard.kt:55-77`, `SettingsScreen.kt:242-246,543-548`, `LocalWordRepository.kt:337-341,355-359`, `app/build.gradle.kts:24`, `locales_config.xml` `[fact]`. The exhaustive `when`s fail compilation, but the list and the configs fail silently.
- **Deleting or replacing existing code and strings** (Kotlin word lists, `lang_*` in 3 files, the Russian `values/`) needs explicit consent `[user]` — global `CLAUDE.md` "do not fix, delete or rename without consent".
- **Visual tuning** of the keyboard height factor needs an emulator and screenshot runs (skills `adaptive`, `android-cli`) `[user]` — `02-development-plan.md:164-167`.
- **Plan path drift**: the earlier plan writes screenshots to `docs/plans/expand-eu-languages/screenshots/` (`02-development-plan.md:167`). This run's slug is `add-eu-languages` `[fact]`, so the dev phase should pick one location.
- **External, post-merge**: CMP/UMP, Play listing, privacy policy, DSA trader status (D3, release checklist).

## Context package for the dev phase

- **Patterns to follow**: Hilt constructor injection; `DispatcherProvider` from `core/common/.../DispatcherProvider.kt` for IO; strings only via `localizedString(...)` / `LocalLocalizedContext`; MVI `*Contract.kt`; `BoxWithConstraints` + 360 dp threshold as already used in `GameScreen.kt:347-354`; ktlint style.
- **Impacted files**: `core/model/.../Language.kt`, `core/model/build.gradle.kts` (test deps), `core/ui/.../Keyboard.kt`, `core/ui/.../LocalizationUtils.kt`, `core/ui/src/main/res/values{,-en,-ru,-uk}/strings.xml` + new `values-{de,fr,es,it,pl}`, `core/data/.../LocalWordRepository.kt`, `core/data/build.gradle.kts`, new `core/data/src/main/assets/words/*.json`, `gradle/libs.versions.toml` (one library line), `feature/game/.../GameScreen.kt`, `feature/settings/impl/.../SettingsScreen.kt`, `app/build.gradle.kts:24`, `app/src/main/res/xml/locales_config.xml`.
- **Not changed**: `WordRepository`, `GameEngine`, `ValidateWordUseCase`, `UserPreferencesRepositoryImpl`, `GameViewModel` logic, `NotificationHelper`, `DailyReminderWorker`, `MainActivity`, `AndroidManifest.xml`, versions `[user]` — `02-development-plan.md:158`.
- **Tests to add or extend**: a Language test (code mapping, system-locale detection, no duplicate keys in layouts); a dictionary integrity test over the real assets for all 8 languages; `GameViewModelTest` EN→DE switch (mirrors `:117-142`); `SettingsViewModelTest` selecting PL; lint `MissingTranslation`/`ExtraTranslation` on `core:ui`.
- **Verification commands**: `./gradlew test`, `./gradlew ktlintCheck`, `./gradlew :core:ui:lintDebug`, `./gradlew :app:assembleDebug`, plus emulator screenshots per Story 4.

## Open questions for stakeholders

1. **Letter policy (FR-5)**: confirm separate keys for Ä Ö Ü / Ñ / Ą Ć Ę Ł Ń Ó Ś Ź Ż, normalization of FR/IT/ES accents, and exclusion of words with ß or ligatures. This decides the layouts and the content rules for every dictionary.
2. **Fallback and names (FR-10)**: may the default `values/` become English, and may `lang_*` be replaced by endonyms (which deletes existing strings in `values-en/ru/uk`)? Without this, a missing key or a notification on an unsupported system language shows Russian.
3. **JSON migration status (D6)**: the plan file still marks it "not yet accepted" (`02-development-plan.md:10`), while the handoff and commit `c94e129` treat it as decided. Confirm migrating EN/RU/UK and removing the Kotlin lists, plus adding `kotlinx-serialization-json` to the catalog.

Lower priority, the planner's proposals with defaults are already in `02-development-plan.md`: settings scroll with the version label moved up (proposal 8); keyboard height range 40–56 dp and the 0.4 factor (proposal 10); layouts in `Language` vs in `Keyboard.kt` (proposal 4, a design choice).

## Estimated complexity

**large**: about 15 files across 6 modules, a data-source migration with a new dependency, adaptive layout work that needs emulator verification on 4+ form factors, and about 500 hint-bearing words plus 355 translated strings of content.
