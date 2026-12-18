# Development plan: Add DE, FR, ES, IT, PL languages (UI, dictionaries, keyboards)

> task_slug: `add-eu-languages` · mode: plan only · date: 2026-12-18 · branch `feature/add-eu-languages` from `release-2.0.3(13)`
> Input: `01-business-analysis.md` (this run) and the earlier plan `docs/plans/expand-eu-languages/02-development-plan.md` (revision 2). There is no `openspec/` directory, so no `tasks.md` is kept.
> Stack: Android, Kotlin, Compose, **Hilt**, Navigation3, DataStore. Code follows the project style. Koin is not introduced, and navigation is not touched.
> Proposal numbers are the same as in the earlier plan, so the user's references to them ("proposal 5", "proposal 10") still hold. Only 1 and 9 are accepted (✓). All other proposals are open.

## Re-verified facts this plan relies on

- `LocalWordRepository` is bound as `@Singleton` in `core/data/.../di/DataModule.kt:26-28`, so an in-memory cache inside it lives for the whole process.
- `core:data` already depends on `core:common` (`core/data/build.gradle.kts:14`), so `DispatcherProvider` is available there. `@ApplicationContext Context` injection is already used in `UserPreferencesRepositoryImpl.kt:22`.
- The Kotlin word lists hold 300 `WordEntry(...)` entries: `enWords` (`:20`), `ruWords` (`:125`), `uaWords` (`:230`), about 100 each.
- The version catalog has `kotlinxSerialization = "1.11.0"`, `kotlinx-serialization-core` and the `kotlinSerialization` plugin alias (`gradle/libs.versions.toml:43,104,121`). `core:navigation` applies `org.jetbrains.kotlin.plugin.serialization` (`core/navigation/build.gradle.kts:4`).
- `core:data` and `core:model` have no test dependencies. The pattern to copy is `testImplementation(libs.junit)` from `core/domain/build.gradle.kts:11`.
- `app/proguard-rules.pro` has no serialization rules. kotlinx.serialization 1.11 ships its own consumer R8 rules for `@Serializable` classes, and release already minifies `core:navigation` routes with it.
- In `values-ru` and `values-uk` the `lang_*` strings are already endonyms. Only `values-en` translates them ("Russian", "Ukrainian") (`values-en/strings.xml:61-63`).
- The keyboard sits in a `Surface` under a `weight(1f)` grid box (`GameScreen.kt:163-222`). The grid cell size comes from `BoxWithConstraints` and is clamped to 24..64 dp (`GameScreen.kt:347-354`). Key height is hardcoded at `56.dp` (`Keyboard.kt:180`).

## Proposals

### 1. ✓ First wave is DE, FR, ES, IT, PL. The language stays one setting that drives UI, dictionary and keyboard together, as today
Accepted by the user (BA D1, D2). PT and NL follow later with the same checklist.
**Why not split the UI language from the dictionary language now?** A "native language" setting belongs to the future learning mode (see "Future work"). It needs its own DataStore migration and settings UI, and nothing in this feature blocks it.
Alternatives: rejected by the user (1a: 7 languages at once, 1b: only DE, FR, ES).

### 2. Diacritics: only standalone alphabet letters get their own key (DE Ä Ö Ü, ES Ñ, PL Ą Ć Ę Ł Ń Ó Ś Ź Ż). FR, IT and ES accents are normalized to the base letter when the dictionary is written. Words with ß or ligatures (Œ, Æ) are left out
Closes BA open question 1 (FR-5 is tagged `[inference]`). Per language:
- **DE**: keys Ä, Ö, Ü. No words with ß, because `"…ß".uppercase()` gives "SS" and changes the length (`GameViewModel.kt:182`).
- **ES**: key Ñ. Á, É, Í, Ó, Ú, Ü become the base vowel.
- **FR**: É, È, Ê, Ë, À, Â, Î, Ï, Ô, Û, Ù, Ç become base letters. No words with Œ or Æ.
- **IT**: À, È, É, Ì, Ò, Ù become base letters.
- **PL**: keys Ą, Ć, Ę, Ł, Ń, Ó, Ś, Ź, Ż.

Normalization happens once, when the content is written. The JSON holds the finished upper-case word, and the hint keeps the correct spelling. There is no runtime normalization, so `GameEngine` and `ValidateWordUseCase` stay unchanged. The dictionary test (step 5) enforces the rule: every letter of every word must be on that language's keyboard.
**Why not a key for every accented letter?** French alone would need about 13 extra keys. The rows would not fit a 320 dp width, and guessing would be painful. Native speakers treat Ñ, Ł, Ä as separate letters, so normalizing those would look like a mistake.
Alternatives:
- 2a — a key for every diacritic: most accurate spelling, overloaded FR and PL keyboards.
- 2b — normalize everything, including Ñ, Ä and the Polish letters: simplest keyboard, but native speakers will see it as an error.
- 2c — keep ß and show it as "ẞ" (U+1E9E): ß words stay, but no familiar layout has that key.

### 3. About 100 words with hints per new language. The dev phase writes the draft, and native-speaker review blocks the release, not the merge
Words follow the existing dictionaries (`LocalWordRepository.kt:20,125,230`): common, 5 letters after normalization, no profanity or sensitive words because ads are G-rated (`AdManagerImpl.kt:81`). Hints are in the same language. Nothing is copied from Wiktionary, Hunspell or similar lists, so no license question arises. The user organizes the native review (BA D5).
**Why not take an open word list?** Those are CC BY-SA, GPL or LGPL, which needs attribution and a legal check. They have no hints either, and hints are the main content.
Alternatives:
- 3a — an open, licensed list: more words, attribution and legal check needed, hints still to be written.
- 3b — 300+ words per language: more replay value, 3x the content and review.
- 3c — the user supplies the content: dev builds only the skeleton and integrity tests.

### 4. Keyboard layouts move into `Language` as `keyboardRows: List<String>`, and `Keyboard.kt` reads it instead of its `when`
`core:model` is pure Kotlin. The dictionary test in `core:data` needs the layouts to check that every letter is on the keyboard (Story 3), and `core:data` cannot see `core:ui`. This also removes one of the hardcoded language lists (`Keyboard.kt:55-77`). The row count (`keyboardRows.size`) also feeds the adaptive key height in proposal 10.
**Why not add branches to the `when` in `Keyboard.kt`?** The test would then need a copy of the layouts, or a new `core:data` → `core:ui` dependency. A copied layout drifts from the real one sooner or later.
Alternatives:
- 4a — add branches to `Keyboard.kt` and copy the layouts into the test: smallest diff, drift risk.
- 4b — a separate `object KeyboardLayouts` in `core:model`: same as proposal 4, without touching the enum.

### 5. Dictionaries for all 8 languages are JSON files in `core/data/src/main/assets/words/{code}.json`, read with kotlinx.serialization. EN, RU and UK move there 1:1, and the Kotlin lists are removed from `LocalWordRepository.kt`. The catalog gets one new line, `kotlinx-serialization-json`, on the existing version ref
Closes BA open question 3. The commit `c94e129` and the handoff treat this as decided, but the earlier plan still marks it as not accepted, so it is listed here for formal consent. It deletes existing code and adds a dependency, and both need consent under the global `CLAUDE.md`. File format, version 1:
```json
{ "version": 1, "language": "de", "words": [ { "word": "WORTE", "hint": "…" } ] }
```
- **Future translations** become an optional entry field, e.g. `"translations": { "ru": "…" }`. The parser uses `ignoreUnknownKeys = true`, so older builds skip new fields. No `translations` field is added in this feature (YAGNI). The `WordRepository` contract does not change.
- **Future word length** comes from the word itself. The repository keeps the `word.length == 5` filter (`LocalWordRepository.kt:341`).
- **Design:** `@Serializable` DTOs and `parseWordDictionary(json: String): List<WordEntry>` in `core:data`. `LocalWordRepository` gets `@ApplicationContext Context` and `DispatcherProvider`. It reads `words/{code}.json` from assets on `dispatchers.io` on first use of a language and caches the list in a `Map<Language, List<WordEntry>>` guarded by a `Mutex`. A missing or corrupt file makes `getRandomWord` return `""` and `getHint` return `null` (the game then shows `failed_load_word`, `GameViewModel.kt:182-191`). `CancellationException` is rethrown, not swallowed. The parser is a pure function, so the JVM test reads the same files from `src/main/assets/words/` with `File`, without Robolectric.
- **Dependencies:** `kotlinx-serialization-json` in `libs.versions.toml` with `version.ref = "kotlinxSerialization"` (no new version). The `org.jetbrains.kotlin.plugin.serialization` plugin in `core/data/build.gradle.kts`, applied the same way as `core/navigation/build.gradle.kts:4`.

**Why not Kotlin files per language (5a)?** They work for 100 words but scale badly for the user's future ideas. Translations into 7 native languages multiply each entry, and 6-7 letter dictionaries reach thousands of entries. A big `listOf(...)` compiles into one static initializer, and the JVM caps a method at 64 KB of bytecode ("Method too large"). Translators also edit JSON more easily than Kotlin. EN, RU and UK move now because the learning mode needs them first. Otherwise the repository has two data sources and the migration comes back later.
Alternatives:
- 5a — Kotlin files per language (`repository/words/GermanWords.kt` etc.), EN/RU/UK untouched: smallest diff, no new dependency, JSON migration postponed.
- 5b — JSON only for the 5 new languages, EN/RU/UK stay in Kotlin: smaller diff, two data sources in one repository.
- 5c — everything in `LocalWordRepository.kt`: one place, about 900 lines, same scaling limits as 5a.

### 6. The default `core/ui/src/main/res/values/` becomes English (a copy of `values-en`). Notifications keep using the system locale
Closes the first half of BA open question 2 (FR-10, `[inference]`). With `values-de`, a reminder on a German system is German. On an unsupported system (`hu`, `be`, `kk`) it is English, not Russian. A key missing from a `values-xx` file also falls back to English. `values-ru` already has all 71 keys, so Russian users lose nothing. `NotificationHelper` and `DailyReminderWorker` are not changed.
**Why not also send notifications in the in-app language (6a)?** That needs changes in `DailyReminderWorker` and `MainActivity`, because the channel is created before the language is known, and the channel name would then switch between system and app language. It is a separate behaviour change, and Story 5 passes without it.
Alternatives:
- 6a — English `values/` plus notifications in the app language (`localizedContext` in the worker): more accurate, touches more code.
- 6b — leave `values/` Russian: an unsupported system language and any missing key show Russian.

### 7. Language names are shown as endonyms ("English", "Русский", "Українська", "Deutsch", "Français", "Español", "Italiano", "Polski"). All 8 `lang_*` keys live once in `values/` with `translatable="false"`, the `lang_*` lines are removed from `values-en`, `values-ru` and `values-uk`, and the two duplicated `when`s in `SettingsScreen.kt` become one private function
Closes the second half of BA open question 2 (`[inference]`). RU and UK already show endonyms; only EN shows "Russian" and "Ukrainian". With 8 languages, endonyms are the norm: a user stuck in a wrong UI language still finds their own. Removing 9 lines from three files needs consent, so it is stated here.
**Why not translate the names in every file (7a)?** That is 8 x 8 = 64 strings that drift easily, and a user stuck in German would have to recognize "Russisch".
Alternatives:
- 7a — names translated in each `values-xx`: as EN does today, 64 strings.
- 7b — endonyms, but only add new `lang_*` and keep the old lines: no deletions, duplicated strings.

### 8. The settings column gets `verticalScroll(rememberScrollState())`. The version label follows the content instead of sitting at the bottom
With 8 languages the expanded list takes about 450 dp and does not fit 320x640 dp (Story 2). In a scrolling column `Spacer(Modifier.weight(1f))` (`SettingsScreen.kt:201`) gets zero height, so the label moves up under "Replay tutorial". `rememberScrollState()` keeps the position across rotation and fold/unfold.
**Why not keep the label at the bottom with `BoxWithConstraints` + `heightIn(min = maxHeight)` (8a)?** It adds one more nesting level for the version label only. It is easy to switch if the user prefers it.
Alternatives:
- 8a — `BoxWithConstraints` + `heightIn(min)`: label stays at the bottom when content fits.
- 8b — cap only the language list height (`heightIn(max)` with its own scroll): nested scroll, worse on small screens.

### 9. ✓ Out of scope, as separate tasks: GDPR consent (UMP/CMP) goes to the EU release checklist; guess validation against a dictionary (`not_in_word_list`) and Play listing and privacy-policy localization are also out
Accepted by the user (BA D3). Without a CMP, AdMob serves only limited ads in EEA/UK/CH (Google AdMob Help 13554116), so languages are not blocked.
Alternatives: rejected (9a: UMP in this task, 9b: dictionary validation in this task).

### 10. Keyboard and game screen adapt to the window: key height comes from the available height (40 to 56 dp), spacing shrinks below 360 dp width, and on wide windows the keyboard is capped at 600 dp and centered. PL keeps 4 rows and DE keeps 11 keys per row
Answers the user's request that all 8 languages fit every window (BA D4). On 320x640 dp (about 504 dp of content after status bar, navigation bar and top bar) the EN keyboard takes 3 x 56 + 2 x 8 + 16 + 24 ≈ 224 dp today and the grid cell is about 32 dp. PL with 4 rows of 56 dp would take 288 dp and push the cell to about 22 dp, below the 24 dp floor (`GameScreen.kt:353-354`).
Changes:
- `Keyboard` gets `keyHeight: Dp = 56.dp` and passes it to `KeyItem` instead of the hardcoded `56.dp` (`Keyboard.kt:180`). The default keeps today's behaviour and previews.
- `GameScreen` wraps the game column in `BoxWithConstraints` (same technique as `WordGrid`) and computes `keyHeight = ((maxHeight * 0.4f - fixedPadding) / rows).coerceIn(40.dp, 56.dp)`, with `rows = language.keyboardRows.size`. A phone with 700+ dp of content gets 56 dp, so nothing changes there. Factor and bounds are tuned with emulator screenshots (step 3).
- Below 360 dp width, key spacing is 3 dp instead of 4 and the keyboard's outer padding 4 dp instead of 8 (the same 360 dp threshold as `WordGrid`). A DE letter key gets about 25.6 dp instead of 24 dp, wider than RU/UK keys today (12 per row, about 22 dp).
- `Keyboard` gets `Modifier.widthIn(max = 600.dp)` and is centered, so keys don't stretch to 80-100 dp on tablets and unfolded foldables.
- No new dependency: `BoxWithConstraints` and `widthIn` are in Compose foundation, and `core:ui` does not get `material3-adaptive`.

**Why not fit Polish into 3 rows (drop Q, V, X, or long-press for Ą, Ć…) (10a, 10b)?** Without Q, V, X, 32 letters on 3 rows means 11 keys per row and about 20 dp per key unit at 320 dp, worse than 4 shorter rows. Long-press is hard to discover, and a letter hidden in a popup cannot show its green/yellow/grey state, which breaks a core game hint. Shrinking key height to 40-44 dp only affects small screens.
Alternatives:
- 10a — PL without Q, V, X, Polish letters on 3 rows: shorter keyboard, narrower keys (about 20 dp).
- 10b — Polish and German letters via long-press on the base letter: 3 rows, letter state hidden.
- 10c — in addition: Compose Preview Screenshot Testing for size regressions. Needs a new plugin and consent; for now verification is manual.

## Decisions without alternatives (plan body)

- **System-language detection.** `Language.getSystemLanguage()` becomes `fromCode(Locale.getDefault().language)`. `fromCode` already returns EN for unknown codes, and `Locale.language` has no region, so `de-AT` and `de-CH` give DE. `getAppLocale(null)` in `LocalizationUtils.kt:45` uses `Language.getSystemLanguage().code` instead of `listOf("en", "ru", "uk")`. The enum becomes the only language list in code.
- **Onboarding demo word** per language: 5 letters, letters at positions 1, 3 and 4 distinct and on the keyboard (`TutorialExplanation.kt:67-77`). Draft: DE `WORTE`, FR `LIVRE`, ES `LETRA`, IT `LIBRO`, PL `SŁOWA`.
- **ENTER label** at most 6 characters (12 sp, `maxLines = 1`, `Keyboard.kt:199-206`): DE `ENTER`, FR `ENTRÉE`, ES `ENVIAR`, IT `INVIO`, PL `ENTER`. `ENTRÉE` and `ENVIAR` are checked for clipping in step 3.
- **Layouts** (draft, must match proposal 2):
  - DE: `QWERTZUIOPÜ` / `ASDFGHJKLÖÄ` / `YXCVBNM`
  - FR: `AZERTYUIOP` / `QSDFGHJKLM` / `WXCVBN`
  - ES: `QWERTYUIOP` / `ASDFGHJKLÑ` / `ZXCVBNM`
  - IT: `QWERTYUIOP` / `ASDFGHJKL` / `ZXCVBNM`
  - PL: `QWERTYUIOP` / `ASDFGHJKLŁ` / `ZXCVBNM` / `ĄĆĘŃÓŚŹŻ`. ENTER and DEL go on the last row; this already works for any row count (`Keyboard.kt:102-138`).
  - EN, RU, UK: copied unchanged from `Keyboard.kt:55-77`.
- **Migration count guard.** Before the Kotlin lists are deleted, the developer records the raw entry counts of `enWords`, `ruWords`, `uaWords` (300 total today) and hardcodes them in `WordDictionaryTest`. Entries that the current 5-letter filter would drop are migrated as they are and reported, not silently fixed (global `CLAUDE.md`: no fixes without consent).
- **Versioning and the release workflow** are not touched. `app/build.gradle.kts` changes only in `localeFilters`.
- **Screenshots** go to `docs/plans/add-eu-languages/screenshots/`.

## Files to create

| Path | Purpose |
|---|---|
| `core/ui/src/main/res/values-de/strings.xml` | All `core/ui` keys in German (without `lang_*` if proposal 7 is accepted) |
| `core/ui/src/main/res/values-fr/strings.xml` | Same, French |
| `core/ui/src/main/res/values-es/strings.xml` | Same, Spanish |
| `core/ui/src/main/res/values-it/strings.xml` | Same, Italian |
| `core/ui/src/main/res/values-pl/strings.xml` | Same, Polish |
| `core/data/src/main/assets/words/{en,ru,uk,de,fr,es,it,pl}.json` | Dictionaries, schema version 1 (proposal 5). EN, RU, UK moved 1:1, new ones about 100 entries |
| `core/data/src/main/kotlin/com/rukinpavel/wordlyapp/core/data/repository/WordDictionary.kt` | `@Serializable` DTOs (`version`, `language`, `words`) and `parseWordDictionary(json: String): List<WordEntry>` |
| `core/model/src/test/kotlin/com/rukinpavel/wordlyapp/core/model/LanguageTest.kt` | `fromCode` (known, unknown, empty), `getSystemLanguage` via `Locale.setDefault` for `de`, `de-CH`, `hu` → EN (locale restored in `@After`), unique codes, no duplicate letters within a layout |
| `core/data/src/test/kotlin/com/rukinpavel/wordlyapp/core/data/repository/WordDictionaryTest.kt` | For each `Language`, reads `src/main/assets/words/{code}.json` via `parseWordDictionary`: file exists, `language` matches, not empty, every word is 5 chars and `word == word.uppercase()` (catches ß and lower case), no duplicates, every letter is in `language.keyboardRows`, no blank hints. EN, RU, UK counts equal the old Kotlin lists |

With alternative 5a, `repository/words/{German,French,Spanish,Italian,Polish}Words.kt` replace the JSON files and DTOs, and the test uses the lists directly.

## Files to modify

| Path | Change and reason |
|---|---|
| `core/model/src/main/kotlin/com/rukinpavel/wordlyapp/core/model/Language.kt` | Add `DE("de")`, `FR("fr")`, `ES("es")`, `IT("it")`, `PL("pl")`; add `keyboardRows: List<String>` (proposal 4); `getSystemLanguage()` via `fromCode` |
| `core/model/build.gradle.kts` | `testImplementation(libs.junit)`, as in `core/domain/build.gradle.kts:11` |
| `core/ui/src/main/kotlin/com/rukinpavel/wordlyapp/core/ui/Keyboard.kt` | `language.keyboardRows.map { it.toList() }` instead of the `when`; `keyHeight: Dp = 56.dp` in `Keyboard` and `KeyItem`; smaller spacing below 360 dp; `widthIn(max = 600.dp)` (proposal 10). Previews: DE and PL at `widthDp = 320`, PL on `Devices.FOLDABLE` and `Devices.TABLET` |
| `core/ui/src/main/kotlin/com/rukinpavel/wordlyapp/core/ui/LocalizationUtils.kt` | `getAppLocale(null)` uses `Language.getSystemLanguage().code` (`:45`) |
| `core/ui/src/main/res/values/strings.xml` | English content from `values-en` (proposal 6); 8 `lang_*` endonyms with `translatable="false"` (proposal 7) |
| `core/ui/src/main/res/values-en/strings.xml`, `values-ru/strings.xml`, `values-uk/strings.xml` | Remove `lang_en/ru/uk` (only if proposal 7 is accepted) |
| `core/data/src/main/kotlin/com/rukinpavel/wordlyapp/core/data/repository/LocalWordRepository.kt` | Proposal 5: Kotlin lists removed; constructor gets `@ApplicationContext Context` and `DispatcherProvider`; lazy asset load with `Mutex`-guarded cache. `getRandomWord`/`getHint` signatures and the 5-letter filter unchanged. `WordEntry` stays in this file |
| `core/data/build.gradle.kts` | Serialization plugin, `implementation(libs.kotlinx.serialization.json)`, `testImplementation(libs.junit)` |
| `gradle/libs.versions.toml` | One new library line `kotlinx-serialization-json`, `version.ref = "kotlinxSerialization"`. No version changes |
| `feature/game/src/main/kotlin/com/rukinpavel/wordlyapp/feature/game/GameScreen.kt` | `BoxWithConstraints` around the game column, `keyHeight` from `maxHeight` and `language.keyboardRows.size`, passed to `Keyboard` (proposal 10). `GameScreen` previews for PL and DE at 320x640 dp, `Devices.FOLDABLE`, `Devices.TABLET` |
| `feature/settings/impl/src/main/kotlin/com/rukinpavel/wordlyapp/feature/settings/impl/presentation/SettingsScreen.kt` | The two `when`s (`:242-246`, `:543-548`) become one private `@StringRes fun languageNameRes(language: Language): Int` with an exhaustive `when` over 8 languages; `verticalScroll(rememberScrollState())` on the column (`:145-152`) (proposal 8) |
| `app/build.gradle.kts` | `localeFilters += listOf("en", "ru", "uk", "de", "fr", "es", "it", "pl")` (`:24`) |
| `app/src/main/res/xml/locales_config.xml` | `<locale android:name="de|fr|es|it|pl"/>` |
| `feature/game/src/test/kotlin/com/rukinpavel/wordlyapp/feature/game/GameViewModelTest.kt` | New case: switching `languageFlow` from EN to DE restarts the game with a German word (mirrors EN → RU, `:117-142`) |
| `feature/settings/impl/src/test/kotlin/com/rukinpavel/wordlyapp/feature/settings/impl/presentation/SettingsViewModelTest.kt` | Case: `OnLanguageChange(Language.PL)` calls `updateLanguage(Language.PL)` |

Not changed: `WordRepository`, `GameEngine`, `ValidateWordUseCase`, `UserPreferencesRepositoryImpl`, `GameViewModel`, `NotificationHelper`, `DailyReminderWorker`, `MainActivity`, `AndroidManifest.xml` (no `configChanges`, no `screenOrientation`), `DataModule`, navigation, versions in `libs.versions.toml`.

## Implementation order and dependencies

1. **`core:model`**: enum values, `keyboardRows`, `getSystemLanguage`, junit dependency, `LanguageTest`. The compiler then flags every exhaustive `when` (`LocalWordRepository`, `SettingsScreen`, `Keyboard`), so steps 2, 5 and 6 are needed for the build to pass.
2. **`core:ui` code**: `Keyboard.kt` on `keyboardRows`, `keyHeight`, narrow-window spacing, `widthIn(max)`; `LocalizationUtils.getAppLocale`.
3. **Adaptive keyboard and game screen (proposal 10).** Load skill `adaptive` first, and `android-cli` for the emulator.
   - Implementation: `keyHeight` in `GameScreen` via `BoxWithConstraints`; previews for PL and DE at 320x640 dp, `Devices.FOLDABLE`, `Devices.TABLET`.
   - Check with the `android` CLI: build and install the debug APK, switch to DE and PL, take screenshots of the game screen (with and without a hint) and of Settings with the language list expanded. Get 320x640 dp on a phone AVD with `adb shell wm size 640x1280` and `adb shell wm density 320`, and restore with `wm size reset` and `wm density reset`. Also: foldable AVD (folded and unfolded), tablet in landscape, phone at 360x800 dp. Use a UI dump to read key and cell bounds for the numeric criteria.
   - Tune the factor and bounds until all criteria pass. Before/after screenshots go to `docs/plans/add-eu-languages/screenshots/`.
   - **Acceptance criteria:**
     - All 8 languages pass on every size below. PL and DE are the tightest, not the only ones checked.
     - 320x640 dp portrait, all 8 languages: all 6 grid rows fully visible, cell at least 28 dp; keyboard fully above the navigation bar and not covered; key height at least 40 dp; DE letter key at least 24 dp wide; ENTER labels (`ENTRÉE`, `ENVIAR`) and all glyphs, including Ą, Ę, Ż, Ü, not clipped; a two-line hint does not push the grid out.
     - 360x800 dp and larger: EN, RU, UK look as today (56 dp keys), no visual regression.
     - Foldable folded and unfolded, tablet: keyboard at most 600 dp wide and centered, grid and keyboard don't overlap, cells at most 64 dp. Fold/unfold and rotation keep the game, the typed letters and the settings scroll position.
     - Phone landscape: only checked for crashes and overlap. If the grid does not fit, that is recorded as a finding; a two-pane layout is out of scope.
4. **`core:ui` resources**: English `values/`, endonyms, five new `values-xx`. Completeness: every file has the same keys as `values-en` (minus `lang_*` if moved).
5. **`core:data`**: catalog line and `build.gradle.kts`, `WordDictionary.kt`, record old EN/RU/UK counts, move EN/RU/UK to JSON, write five new dictionaries, rework `LocalWordRepository`, `WordDictionaryTest`. The test checks words against the layouts from step 1, so proposal 2 mistakes are caught here.
6. **`feature:settings`**: `languageNameRes`, scroll, ViewModel test.
7. **`feature:game`**: language-switch test.
8. **`app`**: `localeFilters`, `locales_config.xml`. Without this, `values-de` and the others are stripped from the build.
9. **Verification**: `./gradlew test`, `./gradlew ktlintCheck`, `./gradlew :core:ui:lintDebug` (MissingTranslation, ExtraTranslation), `./gradlew :app:assembleDebug` and a release build (`:app:assembleRelease` if signing allows locally, otherwise `:app:minifyReleaseWithR8`) to confirm the DTOs survive R8. Re-run the step 3 screenshots on the final build: onboarding, game and settings in DE and PL at 320x640 dp and on a foldable.

## Release checklist (not code, before the EU release)

- **CMP/UMP for EEA, UK and CH** (proposal 9): Google UMP or another certified IAB TCF CMP, plus the AdMob message setup.
- Native-speaker review of DE, FR, ES, IT, PL dictionaries and strings (proposal 3).
- Play listing and privacy-policy localization, DSA trader status (Play Console).

## Future work (not in this feature)

- **Learning mode**: a "native language" setting and a translated hint or word. Builds on an optional `translations` field in the JSON (proposal 5) and on splitting UI language from dictionary language. Needs a new repository method or an extended `getHint`, a DataStore migration and settings UI.
- **Words longer than 5 letters**: the JSON format already allows any length. Needs a length parameter instead of the `== 5` filter, `ValidateWordUseCase` (`word.length == 5`), board size in `GameViewModel`, the onboarding demo. `WordGrid` already sizes cells by word length (`GameScreen.kt:345-354`).
- PT and NL in the next wave with the same checklist.

## Convention skills

None from the convention list. Verification skills for step 3 and step 9:
- `adaptive` — form-factor previews, state across fold/unfold and rotation, no `configChanges`.
- `android-cli` — emulator, APK install, screenshots, UI dump.

## Contract for frontend

No frontend contract

## Risks and edge cases

- **Content quality is the main risk.** Dev-written drafts can have typos, rare words, ambiguous hints or wording unfit for G-rated ads. Native review blocks the release, not the merge.
- **`keyHeight` tuning**: 0.4 and 40-56 dp are starting values. If PL cells at 320x640 stay under 28 dp, the next lever is 6 dp instead of 8 dp between keyboard rows on compact height. If that is not enough, fall back to alternative 10a and ask the user.
- **No regression for EN/RU/UK**: criteria are checked for all 8 languages. If EN, RU or UK keys must get shorter on some size, that is shown with before/after screenshots and agreed separately.
- **EN/RU/UK migration (proposal 5)**: an entry may be lost or garbled. The test checks counts; the user reviews the full JSON diff. The first `getRandomWord` after a cold start reads assets on `io` for a few milliseconds, and `GameViewModel` already shows `isLoading`.
- **Missing or corrupt asset**: `getRandomWord` returns `""`, the game shows `failed_load_word`, no crash. A failed load is not cached, so the next call retries.
- **R8**: DTOs must survive minification. kotlinx.serialization ships consumer rules; step 9 confirms with a release build.
- **ß and `uppercase()`**: the `word == word.uppercase()` and length checks keep such words out.
- **English `values/`** changes the notification fallback for `be`, `kk` and other unsupported locales from Russian to English. In-app they already saw English (`LocalizationUtils.kt:45-48`).
- **Missing key in a `values-xx`** now falls back to English; lint `MissingTranslation` still flags it.
- **Downgrade**: code `de` in DataStore becomes EN in an older build (`Language.kt:10`); `valueOf("DE")` in `SavedStateHandle` hits the `catch` → EN (`GameViewModel.kt:111-116`). Safe.
- **Per-app locale vs DataStore desync** (`locales_config.xml`, `MainActivity.kt:142-148`): existing behaviour, more visible with 8 entries in the system picker. Out of scope, flagged for QA.
- **Phone landscape**: grid and keyboard do not fit today. The feature does not make it worse and does not fix it.
- **APK size**: language split is off (`app/build.gradle.kts:27-31`). About 800 dictionary entries and 5 string sets ship in every install, tens of KB.
- **Settings scroll**: `AnimatedVisibility` with the language list inside `verticalScroll` is checked by hand for smoothness and full visibility when expanded.
- **Locale-sensitive `uppercase`**: Kotlin `String.uppercase()` uses `Locale.ROOT`, so the Turkish-I case does not affect DE, FR, ES, IT, PL.
