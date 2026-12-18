# Development: native language setting and hint translations (step C, part 1 of 2: code, tests, strings)

Branch `feature/native-language-translations`. Nothing committed. No `words/*.json` file was touched.

## Files created
- `core/model/src/main/kotlin/com/rukinpavel/wordlyapp/core/model/NativeLanguage.kt` - `Off` / `Selected(language)`.
- `core/data/src/test/kotlin/com/rukinpavel/wordlyapp/core/data/repository/NativeLanguagePreferenceTest.kt` - stored-value mapping (4 tests).

## Files modified
- `core/domain/.../WordRepository.kt` - `getHintTranslation(word, language, target): String? = null`.
- `core/domain/.../AppPreferencesRepository.kt` - `nativeLanguage: Flow<NativeLanguage>`, `updateNativeLanguage`.
- `core/data/.../WordDictionary.kt` - optional `translations` (default `emptyMap()`) on DTO and mapping.
- `core/data/.../LocalWordRepository.kt` - `WordEntry.translations`, `getHintTranslation` (null for same language, missing entry/key, blank value).
- `core/data/.../UserPreferencesRepositoryImpl.kt` - `native_language` key, `"off"` marker, `internal fun nativeLanguageFromStored`, `updateNativeLanguage`.
- `feature/game/.../GameContract.kt` - `nativeLanguage`, `hintTranslation`, `showTranslation`, computed `canTranslate` / `displayedHint`, event `OnHintCardClick`.
- `feature/game/.../GameViewModel.kt` - `reloadRestoredHint` (process-death fix, proposal 3), `refreshTranslation` + `translationJob`, `nativeLanguage` subscription (`distinctUntilChanged`), `toggleTranslation`, `show_translation` saved-state key, `resetGame` keeps `nativeLanguage`.
- `feature/game/.../GameScreen.kt` - private `HintCard` / `HintText` (button semantics only when translatable, `onClickLabel`, `Role.Button`, 48 dp min height, translate icon, cross-fade, locale span, polite live region); preview helper takes optional hint/translation/native params; 2 new previews (3 renders incl. dark).
- `feature/settings/impl/.../SettingsContract.kt`, `SettingsViewModel.kt` - `nativeLanguage` state (`null` = not loaded), `OnNativeLanguageChange`.
- `feature/settings/impl/.../SettingsScreen.kt` - `NativeLanguageSetting` below the language row; `SettingsChoiceItem` extracted from `LanguageItem` (public signature unchanged, delegates).
- `core/ui/src/main/res/values{,-en,-ru,-uk,-de,-fr,-es,-it,-pl}/strings.xml` - 5 keys after `word_length_value`.
- Tests: `WordDictionaryTest` (6 new), `LocalWordRepositoryTest` (6 new), `UiResourcesTest` (1 new), `GameViewModelTest` (+1 stub line in `setup`, 12 new tests), `SettingsViewModelTest` (+1 stub line in `createViewModel`, 4 new tests), androidTest `GameScreenTest` (2 new, compile-checked only).

## Key design decisions
1. Followed the approved plan; the three consent items (proposals 3, 8, 10) are implemented exactly as agreed (only one stub line added to each existing test class).
2. `refreshTranslation()` is the single path for translation loading; results are applied only if `targetWord` and `nativeLanguage` still match, the previous job is cancelled, and `showTranslation` survives only when a translation exists. It also persists the flag to the saved-state handle.
3. `reloadRestoredHint` applies the hint only when `uiState.targetWord` still equals the restored word, so a reset caused by a settings mismatch is not overwritten.
4. Card is a plain `Surface` with `Modifier.clickable(onClickLabel, role = Button)` only when `canTranslate`; otherwise it renders as before (no click, no icon, no min height).
5. `SettingsState.nativeLanguage` is nullable only for "not loaded", like `language`; `Off` is a real value.

## Deviations from the plan
- `NativeLanguageSetting` shows the one-line description and the current value as two separate lines under the title (plan said "title, current value, one-line description" without order).
- The new Settings test "stored native language is reflected in state" builds a second `SettingsViewModel` after `createViewModel()` instead of changing `createViewModel`, to keep the edit to existing test code at one line.
- androidTest reads the expected label via `InstrumentationRegistry.targetContext` (lint rule `LocalContextGetResourceValueCall` rejected `LocalContext.current.getString`). No new dependency was needed.
- The 60-character UK preview string is 56 characters (preview text only).

## Commands and results (in the plan's order)
- `./gradlew ktlintFormat` - success (reformatted import order in `GameScreen.kt`, `NativeLanguage.kt` and some tests).
- `./gradlew ktlintCheck` - success (re-run after the last edit: success).
- `./gradlew test --continue` - 1 failure, as expected: `WordDictionaryTest > every entry has translations for all wave 1 targets` (no translations in the dictionaries yet). Passing: `feature:game` 46/46, `feature:settings:impl` 9/9, `core:data` 35/36. Other modules green.
- `./gradlew :app:assembleDebug` - success.
- `./gradlew :core:ui:lintDebug :feature:settings:impl:lintDebug :feature:game:lintDebug` - first run failed on one error in my androidTest (`LocalContextGetResourceValueCall`); fixed; second run success.
- `./gradlew :feature:game:compileDebugAndroidTestKotlin` - success (only the existing `createComposeRule` deprecation warning).

## Emulator and device checks
Not run in this dispatch. To be run by the user (plan step 10): the 9 emulator checks (fresh install on UK system, DE+RU toggle on 320x640, PL 7 letters + UK translation layout light/dark, native Off/EN mid-game and persistence, tablet rotation, `adb shell am kill` restore showing the RU translation, dictionary/length change shows original, TalkBack, low-end cold start with `it.json`), the three new previews in Android Studio, and `GameScreenTest` on a device.

## Part 2 (content) pending
- Produce `translations` for all 7,022 entries in `words/{de,en,es,fr,it,pl,ru,uk}.json` (keys `en`, `ru`, `uk` minus the file's own language, <= 60 chars, no answer word, same line layout), validate with the throwaway script, then run `WordDictionaryTest` (the coverage test turns green).
- Merge the agents' review lists here for the user's native-speaker review (blocks release, not merge).
- Pre-existing issues noted, not changed: `catch (e: Exception)` in `loadNewWord` swallows `CancellationException`; `hints[colIndex]!!` in `GameViewModel`; settings list rows have no `Role`.

## Open issues for QA
- Between a native-language change and the new translation arriving, the previously loaded translation stays displayed for a moment (if it was shown); it is replaced or dropped when the load finishes.
- System-language change while the setting is unset applies only after a DataStore write or app restart (plan risk, unchanged).

## Security fix pass

- Fixed (Low): `GameViewModel.reloadRestoredHint` now applies the restored hint only when `it.targetWord == word && it.language == language`, so a late hint loaded for the previous dictionary language cannot overwrite the state after the language changed to one that yields the same word.
- Test added: `a late hint of a restored game is not applied after the dictionary language changed` in `GameViewModelTest` (real engine; delayed EN hint, language switched to FR returning the same word, asserts the FR hint is kept).
- Commands: ktlintFormat, ktlintCheck, test, :app:assembleDebug all succeeded.
