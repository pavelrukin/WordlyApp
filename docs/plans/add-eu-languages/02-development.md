# Development: Add DE, FR, ES, IT, PL languages (UI, dictionaries, keyboards)

Plan: `02-development-plan.md` (all proposals 1-10 approved as written). No git operations were run; all changes are in the working tree.

## Files created
- `core/model/src/test/kotlin/com/rukinpavel/wordlyapp/core/model/LanguageTest.kt` - fromCode, getSystemLanguage (de, de-CH, hu), unique codes, no duplicate letters per layout
- `core/data/src/main/kotlin/com/rukinpavel/wordlyapp/core/data/repository/WordDictionary.kt` - `@Serializable` DTOs and `parseWordDictionary`
- `core/data/src/test/kotlin/com/rukinpavel/wordlyapp/core/data/repository/WordDictionaryTest.kt` - dictionary integrity per language (file, language field, 5 chars, upper case, unique, letters on keyboard, hints, EN/RU/UK counts == 100), parser test
- `core/data/src/main/assets/words/{en,ru,uk,de,fr,es,it,pl}.json` - dictionaries, schema version 1 (EN/RU/UK 100 each migrated 1:1; DE 102, FR 103, ES 102, IT 100, PL 101)
- `core/ui/src/main/res/values-{de,fr,es,it,pl}/strings.xml` - 68 keys each (same keys as `values-en` minus `lang_*`)
- `docs/plans/add-eu-languages/screenshots/*.png` - emulator screenshots (see verification)

## Files modified
- `core/model/.../Language.kt` - DE, FR, ES, IT, PL; `keyboardRows`; `getSystemLanguage()` via `fromCode`
- `core/model/build.gradle.kts` - `testImplementation(libs.junit)`
- `core/ui/.../Keyboard.kt` - rows from `language.keyboardRows`; `keyHeight: Dp = 56.dp`; 3 dp key spacing and 4 dp outer padding below 360 dp; `widthIn(max = 600.dp)` centered; previews for DE/PL (320 dp, PL foldable/tablet)
- `core/ui/.../LocalizationUtils.kt` - `getAppLocale(null)` uses `Language.getSystemLanguage()`
- `core/ui/src/main/res/values/strings.xml` - now English; 8 endonym `lang_*` with `translatable="false"`
- `core/ui/src/main/res/values-{en,ru,uk}/strings.xml` - `lang_*` removed
- `core/data/.../LocalWordRepository.kt` - Kotlin lists removed; reads `words/{code}.json` from assets on `dispatchers.io`, `Mutex`-guarded cache; failed load not cached
- `core/data/build.gradle.kts` - serialization plugin, `kotlinx-serialization-json`, `testImplementation(libs.junit)`
- `gradle/libs.versions.toml` - one new library line `kotlinx-serialization-json` (existing `kotlinxSerialization` ref; no versions touched)
- `feature/game/.../GameScreen.kt` - outer `Box` -> `BoxWithConstraints`; `keyHeight` from available height and row count, coerced to 40..56 dp; previews for DE/PL
- `feature/settings/impl/.../SettingsScreen.kt` - one `languageNameRes` function replaces two `when`s; settings column gets `verticalScroll(rememberScrollState())`
- `app/build.gradle.kts` - `localeFilters` extended (only change)
- `app/src/main/res/xml/locales_config.xml` - 5 new locales
- `feature/game/.../GameViewModelTest.kt` - EN -> DE language-switch test
- `feature/settings/impl/.../SettingsViewModelTest.kt` - `OnLanguageChange(PL)` persists

## Key design decisions
1. Keyboard height formula: `keyHeight = ((maxHeight * 0.4 - 40 dp - 8 dp * (rows - 1)) / rows).coerceIn(40, 56)`. 40 dp = surface paddings (16+8) + keyboard outer padding (16). Starting values from the plan kept; they passed the criteria on the emulator so no retuning was needed.
2. `BoxWithConstraints` replaced the existing outer `Box` instead of adding a wrapper, keeping the diff small (all `Modifier.align` calls still resolve).
3. Parser DTOs are `internal` with `ignoreUnknownKeys = true`; `WordEntry` stays public in `LocalWordRepository.kt`.
4. Dictionary content was written as drafts per plan: accents normalized in the word, correct spelling kept in the hint; no ß/ligature words; hints in the same language and not containing the word. Entries with wrong length or leaking hints were dropped by a validation script, then the test enforces the rules.
5. Migration guard: EN/RU/UK raw entry counts were 100/100/100 (300), all 5 letters, no duplicates, nothing dropped or fixed.

## Deviations from the plan
- The dictionary files hold 100-103 entries per new language (plan: about 100). IT is exactly 100.
- `PL` keyboard preview for `Devices.FOLDABLE`/`TABLET` was added on the `Keyboard` and `GameScreen` previews; DE has only the 320 dp preview.
- `values-pl` etc. contain the key `wordly_title`, same as `values-en` (68 keys); no deviations in key sets.

## Manual verification done
- `./gradlew test`: all pass (LanguageTest 6, WordDictionaryTest 7, GameViewModelTest 4, SettingsViewModelTest 3, plus existing).
- `./gradlew :app:assembleDebug`: success.
- `./gradlew :core:ui:lintDebug`: passes, no MissingTranslation/ExtraTranslation findings.
- `./gradlew :app:minifyReleaseWithR8`: success; `WordDictionaryDto` and `WordEntryDto` (and their serializers) are listed in R8 `seeds.txt`, i.e. kept by the serialization consumer rules. A full signed release build and a runtime check of the minified app were not done.
- `./gradlew ktlintCheck`: my files clean. One failure remains and is PRE-EXISTING in an untouched file: `app/src/main/java/.../ads/AdManagerImpl.kt` (import-ordering at line 3, trailing-comma at line 88). Not fixed (outside scope, needs your consent).
- Emulator `Small_Phone` (API 36), debug APK installed, per-app locale switched with `cmd locale set-app-locales`. `wm size 640x1280` at density 320 (= 320x640 dp): PL, DE, FR, ES game screens: all 6 grid rows visible, PL cell about 36 dp, key height about 40 dp, keyboard above the navigation bar, ENTER/ENTRÉE/ENVIAR visible (ENVIAR tight), Ą Ć Ę Ń Ó Ś Ź Ż Ł Ü Ö Ä Ñ glyphs render; FR hint wrapping to two lines does not push the grid out. PL tutorial and settings screen shown in the target language; game words and hints are loaded from the JSON assets. Settings with 8 languages: list expanded then scrolled down, version label at the end. 360x640 dp FR: fine. 800x1000 dp window (`wm size 1600x2000`): keyboard capped at 600 dp and centered, state (hint) kept across the resize. After the run `wm size reset` and `wm density reset` were done (verified 720x1280 / 320) and the emulator was killed.
- NOT verified: foldable/tablet AVDs and real fold/unfold, rotation, phone landscape, IT on a device, onboarding demo word letters for all languages (one dump showed the old WORDS board while in PL; I could not confirm whether it is a stale dump or a real issue, see below), runtime check of the release build.

## Open issues / blockers for next phases
- Native-speaker review of the five dictionaries and string files is required before release (plan: blocks release, not merge).
- Onboarding: the first PL run's UI dump showed `WORDS` letters on the tutorial board although `values-pl` has `tutorial_demo_word = SŁOWA`. `OnboardingContract.kt` has the default `"WORDS"` and updates it via `UpdateTutorialWord`. QA should check the tutorial board in each new language on a clean install.
- Pre-existing ktlint failure in `AdManagerImpl.kt` (see above).
- `ENVIAR` (ES) and `ENTRÉE` (FR) fit with little margin at 320 dp; consider a shorter label if translators object.
- Per-app locale vs DataStore desync is existing behavior and is more visible with 8 entries.
