# Development plan: Native language setting and hint translations (step C)

> task_slug: `add-native-language-setting-and-hint-tra` · branch: `feature/native-language-translations` (from `main` after PR 18 and PR 19) · date: 2026-12-18
> Inputs: `01-business-analysis.md` (this folder), `_brief.md`, `docs/plans/word-length-learning-mode/02-development-plan.md` ("Шаг C", proposals 1, 2, 4, 9), `docs/plans/add-selectable-word-length-5-7-letters-6/02-development-plan.md` and `02-development.md` (step B conventions).
> Stack: Android, Kotlin 2.4.21, Compose BOM 2026.09.00 (material3 1.4.0, foundation/animation/ui 1.12.1, material-icons-extended 1.7.8), Hilt, DataStore Preferences 1.2.1, kotlinx.serialization 1.11.0. No new dependencies, no version bumps, no CI or `versionCode`/`versionName` changes.
> No `openspec/`, no project `CLAUDE.md`: the user's global rules apply.

## Facts re-verified for this plan (beyond the BA)

All line references below were re-read on this branch on 2026-12-18.

- `WordEntryDto(val word: String, val hint: String)` and `Json { ignoreUnknownKeys = true }` (`core/data/.../WordDictionary.kt:10,12`); mapping `WordEntry(word = it.word, hint = it.hint)` (`:18`). `data class WordEntry(val word: String, val hint: String)` (`LocalWordRepository.kt:20`).
- `getHint` is an interface method with default `= null` (`core/domain/.../WordRepository.kt:7`); impl at `LocalWordRepository.kt:45-46`; cache + `Mutex` + IO read at `:52-73`.
- Parser test feeds `"translations": {}` and expects `WordEntry("WORTE", "h")` (`WordDictionaryTest.kt:111-117`). With `translations: Map<String, String> = emptyMap()` on `WordEntry`, data-class equality still holds, so this test stays green **unchanged**.
- `AppPreferencesRepository` has 7 flows / 7 updates, no native language (`AppPreferencesRepository.kt:10-26`). Only one implementation: `UserPreferencesRepositoryImpl` (Grep `AppPreferencesRepository` in `*.kt`). Keys at `UserPreferencesRepositoryImpl.kt:26-34`; `language` returns `null` when unset (`:36-38`) and both view models resolve the system language themselves (`GameViewModel.kt:56`, `SettingsViewModel.kt:35`).
- `Language.fromCode` falls back to `EN`; `getSystemLanguage()` = `fromCode(Locale.getDefault().language)` (`core/model/.../Language.kt:15-22`).
- `GameUiState` (`GameContract.kt:18-34`) has `wordHint: String?` only; `GameUiEvent` (`:36-50`) has no card event. `OnHintClick` is the lamp.
- `GameViewModel.init`: restore (`:49-53`), `combine(language, wordLength)` resets when settings differ or `targetWord` is empty (`:55-64`), then vibration/hintCount/premium subscriptions (`:66-79`). `restoreStateFromHandle()` (`:111-181`) builds `GameUiState` without `wordHint` (`:167-178`). The hint is loaded only in `loadNewWord()` (`:192-193`). `resetGame()` (`:296-311`) builds a fresh `GameUiState` and keeps only language, length, vibration, hintCount, premium. Saved-state keys `:424-436`. `loadNewWord` catches `Exception` broadly (`:195`) — pre-existing, not touched.
- **Defect confirmed:** after process death the hint card is gone for the rest of the restored game (restore does not set `wordHint`; the `combine` does not reset because `targetWord` is non-empty).
- Hint card: `Surface` (surfaceVariant α0.75, 16 dp corners, `widthIn(max = 350.dp)`) → `Row(padding 12/8 dp)` → `Text(bodyMedium)`; shown only if `wordHint` not blank; not clickable (`GameScreen.kt:195-214`). Previews `:396-457`; `GameScreenPreviewContent` passes no `wordHint`, so no preview shows the card today.
- Material3 1.4.0 `Surface(onClick = …)` applies `minimumInteractiveComponentSize()` + `clickable(onClick)` **without** `role` or `onClickLabel` (read from `material3-android-1.4.0-sources.jar`, `Surface.kt:196-240`). So the card needs `Modifier.clickable(onClickLabel = …, role = Role.Button, onClick = …)` on a non-clickable `Surface`, plus an explicit `heightIn(min = 48.dp)`.
- `Icons.Filled.Translate` exists in `material-icons-extended` 1.7.8 (`androidx/compose/material/icons/filled/TranslateKt.class` in the cached AAR).
- Compose UI text 1.12.1 maps `SpanStyle.localeList` to a `LocaleSpan` in the accessibility text (`AndroidAccessibilitySpannableString.android.kt:44,186`). Whether TalkBack then switches the TTS voice is device/engine-dependent `[hypothesis]`.
- Settings: `LanguageSetting` (`SettingsScreen.kt:241-293`) = clickable header (title 18 sp SemiBold + value 14 sp primary) + `AnimatedVisibility` list of `LanguageItem`; `WordLengthSetting` (`:295-335`); column scrolls (`:159`). `LanguageItem` is a public composable (`:604-654`) used only inside this file; `languageNameRes` is private (`:591-602`). The list items use `.clickable {}` without a role (pre-existing, not changed).
- Strings: 9 files `core/ui/src/main/res/values{,-en,-ru,-uk,-de,-fr,-es,-it,-pl}/strings.xml`; existing descriptions are impersonal noun phrases (e.g. DE "Buchstaben pro Wort. Eine Änderung startet ein neues Spiel."); FR escapes apostrophes as `\'`. Language endonyms only in default `values` (`UiResourcesTest.kt:70-80`). Key parity `UiResourcesTest.kt:24-30`.
- Tests: `GameViewModelTest` strict `mockk()` with stubs in `setup()` (`:44-55`), `StandardTestDispatcher`; `SettingsViewModelTest` stubs in `createViewModel()` (`:28-39`). A new interface flow breaks both until stubbed. `getHintTranslation` will only be invoked when a native language is selected and differs from the dictionary language, so stubbing `nativeLanguage` as `Off` is enough for all existing tests.
- Dictionaries: one entry per line, `{ "word": "…", "hint": "…" }`; `uk.json` uses the ASCII apostrophe `'` (12 occurrences), no escaped quotes anywhere. Sizes 22-33 KB per file today. Node v24 is available for throwaway validation scripts. Step B content landed as one commit per language (`git log -- core/data/src/main/assets/words`: `feat: add 6 and 7 letter words for {Language}` × 8).

## Proposals

### 1. The dev phase drafts all 7,022 translation strings itself with 8 parallel content agents, one per dictionary file (2-3 targets each). Agents never run Gradle; each validates its file with a throwaway Node script in the scratchpad. After all agents finish, the developer runs the Gradle dictionary test once, then the content lands as one commit per language. Machine-drafted text is a draft: the user's native-speaker review blocks the release, not the merge
Batching per file rather than per (source, target) pair means no two agents ever write the same file (per-pair batching would put 3 agents on `de.json` at once). Each agent processes its file in three chunks (5-, 6-, 7-letter blocks) to keep one edit pass manageable (~320-370 entries × 2-3 targets). Agents do not run Gradle because parallel Gradle invocations contend for the daemon and the shared `build/` directories, and one red test in another file would mislead them; instead the validator replicates the CI rules (proposal 4) plus "words and hints unchanged versus `git show HEAD:<file>`" and "one entry per line, line count unchanged". Each agent also returns a review list: entries it reworded hard to fit 60 characters, entries where the target-language equivalent of the answer or a close cognate was hard to avoid, entries whose meaning it was unsure of. The developer merges these lists into `02-development.md` for the user's review. Suggested commit sequence (commits only when the user asks): `fix: reload the word hint after process death` (proposal 3), `feat: add native language setting and hint translation`, `test: cover native language and hint translation`, then `feat: add hint translations for {Language}` × 8, then the docs commit.
**Why not one sequential author for all 8 files (1a)?** About 7,000 strings in one session is slow and its context fills with JSON; per-file agents are independent and the validator makes their output mechanically checkable before Gradle runs.
Alternatives:
- 1a — one sequential author, Gradle gate after each language (step B style): simplest coordination, several times slower.
- 1b — one agent per (source, target) pair (21 agents): smaller batches, but 2-3 agents edit the same file and need a merge step.
- 1c — ship code first with an empty `translations` field and add content in a later PR: the code PR merges sooner, but the feature is invisible until the content PR, and the coverage test (proposal 4) has to be deferred.

### 2. The native language is a new sealed type `NativeLanguage { Off; Selected(language) }` in `core:model`. The repository exposes `Flow<NativeLanguage>` that is never null; `null` never means Off in any layer
The BA flags that `language` already uses `null` for "unset, resolve the system language" (`UserPreferencesRepositoryImpl.kt:36-38`), so `Language?` with `null` = Off (old plan C2) would give one nullable convention two meanings in the same view models. With the sealed type: DataStore key `native_language` (string), stored `"off"` → `Off`, a known code → `Selected(language)`, absent or unknown → `Selected(Language.getSystemLanguage())` (proposal 9). The mapping is a small `internal fun nativeLanguageFromStored(stored: String?, system: Language): NativeLanguage` in `UserPreferencesRepositoryImpl.kt` so it can be unit-tested without DataStore. `updateNativeLanguage(NativeLanguage)` writes `"off"` or `language.code`. `SettingsState.nativeLanguage: NativeLanguage? = null` uses `null` only for "not loaded yet", exactly like `SettingsState.language`. `GameUiState.nativeLanguage: NativeLanguage = NativeLanguage.Off`.
**Why not `Flow<Language?>` with `null` = Off (2a, old plan)?** It compiles to the same shape as `language: Flow<Language?>` where `null` means "system", which is the bug source the BA names; a sealed type makes the compiler enforce the difference and matches the global rule "sealed interface for states".
Alternatives:
- 2a — `Flow<Language?>`, `null` = Off: one file less, two meanings of `null` side by side.
- 2b — `Flow<Language?>`, `null` = unset, and a separate `Flow<Boolean>` "translation enabled": two keys to keep consistent, and Settings needs two controls.

### 3. Fix the existing defect inside step C: after process death the restored game reloads its word hint from the dictionary (and its translation through the native-language subscription). This changes behaviour outside the strict feature and needs the user's explicit yes at the approval gate
Today the hint card disappears after process death (facts above). Without the fix, Story 4 AC2/AC3 and FR-5 cannot pass. Implementation: in `init`, when `restoreStateFromHandle()` returned a state, launch `reloadRestoredHint(word, language)` which calls `getHint` and applies the result only if `_uiState.value.targetWord` still equals `word` (the `combine` may have reset the game meanwhile). Hint and translation texts are not stored in the bundle; only a `show_translation` Boolean is (proposal 5). The fix is its own commit with its own test, so it can be reviewed or reverted separately.
**Why not store `wordHint` and the translation text in `SavedStateHandle` (3a)?** The translation must be re-read anyway when the native language changes after restore, and the dictionary is cached or read in milliseconds; the bundle stays small.
Alternatives:
- 3a — save hint and translation text in the bundle: no dictionary read on restore, but the translation can go stale after a native-language change.
- 3b — do not fix (keep current behaviour): Story 4 fails; the card is missing after every restore, with or without translations.

### 4. Translation rules are hard CI tests in `WordDictionaryTest`: keys are `Language` codes other than the file's own; every entry has all wave-1 targets (`en`, `ru`, `uk` minus its own); values are non-blank, at most 60 characters, and do not contain the answer word (case-insensitive substring)
Same strength as the existing hint rules (`WordDictionaryTest.kt:64-109`), so CI blocks merge on a violation. The drafts are written by the dev phase, which can reword to satisfy the rules before committing; a soft rule would let violations pile up silently. The coverage check is "contains all wave-1 targets", not "exactly", so a later wave that adds DE/FR/… keys does not break it; the wave-1 set is one constant `WAVE_1_TARGETS = listOf(Language.EN, Language.RU, Language.UK)`. Like step B's "at least 100 words" gate, the coverage test is red between the code commit and the last content commit; this is expected on the branch and must be green before the PR. The "target-language equivalent of the answer" leak (DE `APFEL` → EN "apple") cannot be tested without word translations and stays a review item (agent review lists + the user's review).
**Why not review-only guidance (4a)?** Machine drafts of RU/UK from short Romance/German hints often exceed 60 characters `[hypothesis]` from the BA, and RU↔UK / Latin→EN cognates leak exact answers `[inference]`; both are cheap to check mechanically and expensive to find by eye across 7,022 strings.
Alternatives:
- 4a — rules only as review guidance: drafts merge faster, violations reach the release review.
- 4b — hard length/leak rules, but no coverage test: tolerates partially translated files, so a dropped batch goes unnoticed.

### 5. The toggle state lives in `GameUiState` (`nativeLanguage`, `hintTranslation`, `showTranslation`) and `showTranslation` is persisted under a new `SavedStateHandle` key `show_translation`. It resets to the original on every new word; a native-language change re-reads the translation without restarting the game
Fields: `nativeLanguage: NativeLanguage = Off`, `hintTranslation: String? = null`, `showTranslation: Boolean = false`, plus computed `canTranslate = !wordHint.isNullOrBlank() && !hintTranslation.isNullOrBlank()` and `displayedHint = if (showTranslation && canTranslate) hintTranslation else wordHint`. New event `GameUiEvent.OnHintCardClick` flips `showTranslation` only when `canTranslate` (also after WON/LOST; harmless) and saves state; it never touches `hintCount`, `revealedHints` or the ad dialog. One private path `refreshTranslation()` loads translations:
- it cancels the previous `translationJob`; if there is no word, or the native language is `Off`, or equals the dictionary language, it sets `hintTranslation = null, showTranslation = false` and returns;
- otherwise it launches `getHintTranslation(word, language, target)` and applies the result only if `targetWord` and `nativeLanguage` are still the ones it started with; `showTranslation` stays true only if the new translation exists (FR-4 fallback);
- it is called after `loadNewWord()` sets the word, and from the `nativeLanguage` subscription, which uses `distinctUntilChanged()` (DataStore re-emits on every key change) and always handles its first emission, so a restored `show_translation = true` is kept when the stored native language still has a translation and dropped when it is Off.
`resetGame()` copies `nativeLanguage` into the fresh state (it is a preference, not per-word); `hintTranslation` and `showTranslation` reset with the rest. `saveStateToHandle` writes `show_translation`; restore reads it with default `false`, so bundles from 2.0.4 and step B restore with the original shown.
**Why not keep `showTranslation` only in `GameUiState` without the bundle (5a)?** Rotation survives through the ViewModel, but process death would always fall back to the original, which fails Story 4 AC2.
Alternatives:
- 5a — no saved-state key: simpler, translation choice lost on process death.
- 5b — load the translation inline in `loadNewWord()` together with the hint: the affordance appears in the same frame as the hint, but needs a second race path for a native-language emission arriving mid-load.

### 6. `translations` is an optional `Map<String, String>` (default `emptyMap()`) on both `WordEntryDto` and `WordEntry`; the parser keeps `ignoreUnknownKeys = true`, `version` stays 1. The domain gets `getHintTranslation(word, language, target): String? = null` with a default like `getHint`
JSON shape per entry, keys in the fixed order `en`, `ru`, `uk` minus the file's own:
```json
{ "word": "APFEL", "hint": "Eine runde Frucht, die am Baum wächst", "translations": { "en": "A round fruit that grows on a tree", "ru": "Круглый плод, который растёт на дереве", "uk": "Круглий плід, що росте на дереві" } }
```
`LocalWordRepository.getHintTranslation` returns `null` when `target == language`, when the entry or key is missing, or when the value is blank (`takeIf { it.isNotBlank() }`). Keys are kept as `String` codes in the map; unknown keys are simply never looked up. Translations ride in the same file and cache, so there is no extra I/O.
**Why not a separate file per pair, `translations/{src}-{dst}.json` (6a)?** A second source can drift from the word list, needs its own cache and error handling, and the user already chose the in-entry field (C-D3).
Alternatives:
- 6a — separate translation files: dictionaries stay small, two sources to keep in sync.
- 6b — `Map<Language, String>` with a custom serializer: typed keys, but a custom serializer for no practical gain and failure on unknown codes.

### 7. The card becomes a button only when a translation exists: `Role.Button`, `onClickLabel` "Show translation" / "Show original" from resources, `heightIn(min = 48.dp)`, a decorative `Icons.Filled.Translate` icon, a cross-fade of the text, and the translation text tagged with the native language's locale
Extract the inline card (`GameScreen.kt:195-214`) into a private `HintCard(text, isTranslatable, isTranslationShown, textLocaleTag, onClick, modifier)`. When not translatable it renders exactly as today (same `Surface`, padding, text; no click, no icon, no min height). When translatable: `Modifier.widthIn(max = 350.dp).heightIn(min = 48.dp).clip(RoundedCornerShape(16.dp)).clickable(onClickLabel = localizedString(if (shown) cd_show_original else cd_show_translation), role = Role.Button, onClick = onClick)` on a non-clickable `Surface`; `Row` with the `Text` (`Modifier.weight(1f, fill = false)`) and an 18 dp `Icons.Filled.Translate` icon (`contentDescription = null`, tint `primary` when the translation is shown, `onSurfaceVariant` otherwise) after an 8 dp spacer. `AnimatedContent(targetState = isTranslationShown, transitionSpec = { fadeIn() togetherWith fadeOut() })` swaps the text; its default `SizeTransform` animates a height change instead of jumping. The translated text is an `AnnotatedString` with `SpanStyle(localeList = LocaleList(nativeCode))` so the accessibility text carries a `LocaleSpan` (verified in ui-text 1.12.1); the card gets `liveRegion = LiveRegionMode.Polite` so the new text is announced after a double-tap. Action labels are in the UI (= dictionary) language per C-D5.
**Why not a separate "Translate" icon button next to the card (7a)?** A 48 dp icon button takes width from the text on 320 dp screens and is a second tap target near the lamp; the user asked for "tap on the hint" (C-D2).
Alternatives:
- 7a — separate translate `IconButton`: smaller tap target logic, less text width, extra control.
- 7b — `Surface(onClick = …)`: built-in 48 dp minimum, but no `role` or `onClickLabel` (verified in material3 1.4.0), so TalkBack would not say what the tap does.

### 8. Settings gets "Native language" directly below "Language & Dictionary": a collapsible header (title, current value, one-line description) that expands to "Off" plus the 8 endonyms. The shared row UI is extracted from `LanguageItem` into a private `SettingsChoiceItem(label, isSelected, onClick)`; `LanguageItem` keeps its public signature and delegates to it
`NativeLanguageSetting(selected: NativeLanguage, onChange)` copies the `LanguageSetting` pattern (`clickable` header, `AnimatedVisibility` with the same `expandVertically`/`shrinkVertically` specs, reselect does nothing, the list collapses after a choice). Header value: `native_language_off` or the endonym via `languageNameRes`. The extraction of `SettingsChoiceItem` touches existing code in `LanguageItem` (behaviour and visuals unchanged); it is listed here so the user can reject it, in which case the "Off" row duplicates the ~40 lines of `LanguageItem` (8a). Shown via `state.nativeLanguage?.let { … }` like the language row, with a `HorizontalDivider` before `WordLengthSetting`. Changing the native language never restarts the game (Game reacts only through proposal 5).
**Why not a segmented control or a dropdown menu (8b)?** Nine options do not fit a segmented row on 320 dp, and an `ExposedDropdownMenu` is a new pattern in this screen; the expandable list already exists and the column scrolls.
Alternatives:
- 8a — duplicate `LanguageItem` as a private "Off" row: zero edits to existing composables, ~40 duplicated lines.
- 8b — `ExposedDropdownMenuBox`: compact, new pattern, `@OptIn(ExperimentalMaterial3Api)` surface.
- 8c — put the setting below "Word length": no reordering of related items, but the two language settings are separated.

### 9. Unset native language = `Language.getSystemLanguage()`, so a system language outside the 8 (for example Hungarian) resolves to EN; an unknown stored code (for example from a future build) is treated like unset
Consistent with C-D1 ("system language if unset") and with how the app already picks the dictionary and UI language for such players (`Language.fromCode` → EN). For them the default dictionary is EN too, so nothing changes until they switch dictionaries; then the card offers English, which is opt-in (one tap) and never replaces the original by itself. `Language.kt` is not changed; the repository resolves an unknown stored code with `Language.entries.find { it.code == stored }` and falls back to the system language, not silently to EN via `fromCode` for a stored value.
**Why not Off for unsupported system languages (9a)?** It needs a new `Language` lookup that distinguishes "unsupported" from EN, and it hides the feature from the players most likely to use English as a bridge language `[inference]`.
Alternatives:
- 9a — Off when the system language is not one of the 8: no assumption about English, feature hidden until chosen.
- 9b — unknown stored code → Off: conservative, but a downgrade would silently switch translation off.

### 10. Existing tests are edited only by adding one stub each: `every { appPreferencesRepository.nativeLanguage } returns flowOf(NativeLanguage.Off)` in `GameViewModelTest.setup()` and in `SettingsViewModelTest.createViewModel()` (plus the import). No existing assertion changes; everything else is new tests
Without the stub both strict mocks throw on the new flow and every existing test in both classes fails. With `Off`, `getHintTranslation` is never invoked, so no other stub is needed; the restore test (`GameViewModelTest.kt:88-119`) now also triggers `getHint`, which `setup()` already stubs with `any()`. The parser test (`WordDictionaryTest.kt:111-117`) stays unchanged (default `emptyMap()`). New tests are added to the existing files `WordDictionaryTest`, `LocalWordRepositoryTest`, `UiResourcesTest`, `GameViewModelTest`, `SettingsViewModelTest`, `GameScreenTest` (androidTest), plus one new `NativeLanguagePreferenceTest` in `core:data`. Editing existing tests needs the user's consent (global rules).
**Why not a fake `AppPreferencesRepository` instead of the strict mock (10a)?** It would rewrite the setup of 30+ existing tests; the one-line stub is the minimal diff and follows step B's precedent.
Alternatives:
- 10a — shared fake repository in `core:testing`: sturdier against future interface growth, large edit of existing tests.

## Implementation order

Every step that changes Kotlin ends with `./gradlew ktlintFormat` then `./gradlew ktlintCheck` (user rule). Do not reformat neighbouring code by hand.

### Step 1. `core:model`
- Create `core/model/src/main/kotlin/com/rukinpavel/wordlyapp/core/model/NativeLanguage.kt`:
  ```kotlin
  sealed interface NativeLanguage {
      data object Off : NativeLanguage
      data class Selected(val language: Language) : NativeLanguage
  }
  ```

### Step 2. `core:domain`
- `WordRepository.kt`: `suspend fun getHintTranslation(word: String, language: Language, target: Language): String? = null`.
- `AppPreferencesRepository.kt`: `val nativeLanguage: Flow<NativeLanguage>` (after `wordLength`), `suspend fun updateNativeLanguage(nativeLanguage: NativeLanguage)` (after `updateWordLength`).

### Step 3. `core:data`
- `WordDictionary.kt`: `WordEntryDto(val word: String, val hint: String, val translations: Map<String, String> = emptyMap())`; mapping `WordEntry(word = it.word, hint = it.hint, translations = it.translations)`. `ignoreUnknownKeys` unchanged.
- `LocalWordRepository.kt`: `data class WordEntry(val word: String, val hint: String, val translations: Map<String, String> = emptyMap())`; override
  ```kotlin
  override suspend fun getHintTranslation(word: String, language: Language, target: Language): String? =
      if (target == language) null
      else loadWords(language).firstOrNull { it.word == word }?.translations?.get(target.code)?.takeIf { it.isNotBlank() }
  ```
  (exact formatting by ktlint). Update the KDoc of `WordEntry` with one line about `translations`.
- `UserPreferencesRepositoryImpl.kt`: key `NATIVE_LANGUAGE = stringPreferencesKey("native_language")`; `override val nativeLanguage = data.map { nativeLanguageFromStored(it[NATIVE_LANGUAGE], Language.getSystemLanguage()) }`; `updateNativeLanguage` writes `NATIVE_LANGUAGE_OFF = "off"` for `Off`, `language.code` for `Selected`. File-level `internal fun nativeLanguageFromStored(stored: String?, system: Language): NativeLanguage` (`"off"` → `Off`; known code → `Selected(it)`; `null`/unknown → `Selected(system)`).

### Step 4. `feature:game`
- `GameContract.kt`: fields and computed properties of proposal 5; `object OnHintCardClick : GameUiEvent` (the file declares its events as plain `object`; follow it).
- `GameViewModel.kt`:
  - Commit-able separately first (proposal 3): `reloadRestoredHint(word, language)` launched from the `restored != null` branch of `init`; applies `wordHint` only if `targetWord` unchanged.
  - `private var translationJob: Job? = null`; `refreshTranslation()` as in proposal 5; call it at the end of the success path of `loadNewWord()` (after the existing update and save).
  - New subscription after the `combine` block: `appPreferencesRepository.nativeLanguage.distinctUntilChanged().onEach { native -> _uiState.update { it.copy(nativeLanguage = native) }; refreshTranslation() }.launchIn(viewModelScope)`.
  - `onEvent`: `GameUiEvent.OnHintCardClick -> toggleTranslation()` which flips `showTranslation` when `canTranslate` and calls `saveStateToHandle`.
  - `resetGame()`: add `nativeLanguage = it.nativeLanguage` to the fresh state.
  - `saveStateToHandle`: `savedStateHandle[KEY_SHOW_TRANSLATION] = state.showTranslation`; `restoreStateFromHandle`: `showTranslation = savedStateHandle.get<Boolean>(KEY_SHOW_TRANSLATION) ?: false`; `KEY_SHOW_TRANSLATION = "show_translation"` in the companion.
  - No `!!`; no hardcoded dispatcher (all work is in `viewModelScope`, the repository already switches to `dispatchers.io`).
- `GameScreen.kt`: private `HintCard` (proposal 7) used where the inline card was, driven by `displayedHint`, `canTranslate`, `showTranslation` and the locale tag `(nativeLanguage as? NativeLanguage.Selected)?.language?.code`. Imports: `clickable`, `clip`, `heightIn`, `Role`, `semantics`/`liveRegion`/`LiveRegionMode`, `AnimatedContent`/`fadeIn`/`fadeOut`/`togetherWith`, `Icons.Filled.Translate`, `AnnotatedString`/`SpanStyle`/`withStyle`, `LocaleList` (`androidx.compose.ui.text.intl`). `GameScreenPreviewContent` gets optional `wordHint`, `hintTranslation`, `showTranslation`, `nativeLanguage` parameters with defaults (existing previews unchanged). New previews: `"DE hint translatable 320x640"` (DE dictionary, native RU, original shown) and `"PL 7 letters translation shown 320x640"` (PL, length 7, native UK, a 60-character UK translation shown), plus the latter with `uiMode = UI_MODE_NIGHT_YES` for dark contrast.

### Step 5. `feature:settings:impl`
- `SettingsContract.kt`: `val nativeLanguage: NativeLanguage? = null` (comment-free; `null` = not loaded, same as `language`); `data class OnNativeLanguageChange(val nativeLanguage: NativeLanguage) : SettingsIntent`.
- `SettingsViewModel.kt`: subscription `appPreferencesRepository.nativeLanguage.onEach { … copy(nativeLanguage = it) }` after the language subscription; intent → `viewModelScope.launch { appPreferencesRepository.updateNativeLanguage(intent.nativeLanguage) }`.
- `SettingsScreen.kt`: `state.nativeLanguage?.let { NativeLanguageSetting(…) }` + `HorizontalDivider()` between `LanguageSetting` and `WordLengthSetting`; private `NativeLanguageSetting`; private `SettingsChoiceItem` extracted from `LanguageItem` (proposal 8).

### Step 6. Strings (all 9 files, same keys; default `values` = English)
| Key | en / default | ru | uk | de | fr | es | it | pl |
|---|---|---|---|---|---|---|---|---|
| `native_language` | Native language | Родной язык | Рідна мова | Muttersprache | Langue maternelle | Idioma nativo | Lingua madre | Język ojczysty |
| `native_language_description` | Translate the word definition with a tap | Перевод определения слова по нажатию | Переклад визначення слова натисканням | Wortdefinition per Tippen übersetzen | Traduire la définition du mot d\'un appui | Traducir la definición de la palabra con un toque | Tradurre la definizione della parola con un tocco | Tłumaczenie definicji słowa po dotknięciu |
| `native_language_off` | Off | Выключено | Вимкнено | Aus | Désactivé | Desactivado | Disattivato | Wyłączone |
| `cd_show_translation` | Show translation | Показать перевод | Показати переклад | Übersetzung anzeigen | Afficher la traduction | Mostrar traducción | Mostra traduzione | Pokaż tłumaczenie |
| `cd_show_original` | Show original | Показать оригинал | Показати оригінал | Original anzeigen | Afficher l\'original | Mostrar original | Mostra originale | Pokaż oryginał |

"Definition" is used on purpose: in this app "hint" already names the lamp's letter reveal (`hint_message`). Placement: after `word_length_value` in each file. Language names reuse the endonyms. Drafts; reviewed by the user with the content.

### Step 7. Tests (proposal 10: only the two stub lines touch existing tests)
- `core/data/.../WordDictionaryTest.kt` (new tests): `translation keys are supported languages other than the dictionary's own`; `every entry has translations for all wave 1 targets`; `translations are not blank`; `translations are at most 60 characters`; `translations do not contain the word`; `parser maps translations` (inline JSON with `{ "en": "x", "xx": "y" }` → map kept as-is). Constant `WAVE_1_TARGETS`. Messages include code, word, target and value.
- `core/data/.../LocalWordRepositoryTest.kt` (new tests, inline JSON): translation found; missing key → `null`; blank value → `null`; entry without `translations` → `null`; `target == language` → `null`; unknown word → `null`.
- `core/data/.../NativeLanguagePreferenceTest.kt` (new file): `null` → `Selected(system)`; `"off"` → `Off`; `"de"` → `Selected(DE)`; `"hu"` → `Selected(system)`.
- `core/data/.../UiResourcesTest.kt` (new test): the 5 keys exist and are non-blank in all 9 folders.
- `feature/game/.../GameViewModelTest.kt`: stub in `setup()`; new tests with `MutableStateFlow<NativeLanguage>` and `coEvery { getHintTranslation(…) }`:
  1. DE dictionary + native RU: after load `hintTranslation` set, `canTranslate`, `showTranslation == false`.
  2. native == dictionary language and native `Off`: `getHintTranslation` never called (`coVerify(exactly = 0)`), `OnHintCardClick` leaves `showTranslation` false.
  3. `OnHintCardClick` twice: true then false; `updateHintCount` never called; `revealedHints` unchanged.
  4. new game after toggle (`OnPlayAgainClick`): `showTranslation == false`, translation of the new word.
  5. native RU → EN mid-game: `getRandomWord` exactly once (no reset), translation re-read, flag kept; RU → PL (no translation): `hintTranslation == null`, flag dropped.
  6. **restore (proposal 3):** bundle without hint → `wordHint` reloaded via `getHint(word, language)`.
  7. restore with `show_translation = true` and native RU: translation shown; with native `Off`: flag dropped; bundle without the key: `false`.
  8. stale result: `getHintTranslation` suspended (`coAnswers { delay(…) }`) while the native language changes → only the latest language's translation is applied.
  9. restored game reset by a stored-length mismatch: the late `getHint` of the old word does not overwrite the new word's hint.
  10. dictionary language change while translation shown → new game shows the original.
- `feature/settings/impl/.../SettingsViewModelTest.kt`: stub in `createViewModel()`; new: stored `Off` reflected in state; `OnNativeLanguageChange(Off)` and `OnNativeLanguageChange(Selected(DE))` call `updateNativeLanguage` with the same value.
- `feature/game/src/androidTest/.../GameScreenTest.kt` (new tests): translatable card exposes a click action with label "Show translation" and role Button, click sends `OnHintCardClick`; non-translatable card has no click action. Compiled with `:feature:game:compileDebugAndroidTestKotlin`; run by the user on a device.

### Step 8. Code verification (before content)
`./gradlew ktlintFormat` → `./gradlew ktlintCheck` → `./gradlew test --continue` → `./gradlew :app:assembleDebug` → `./gradlew :feature:game:compileDebugAndroidTestKotlin`. Expected: all green except `WordDictionaryTest > every entry has translations for all wave 1 targets` (no content yet). Record the result in `02-development.md`.

### Step 9. Content (proposal 1)
1. Write `validate-translations.mjs` in the session scratchpad (not committed). Arguments: file path, own code. Checks: JSON parses; `version == 1`, `language == own`; words and hints identical and in the same order as `git show HEAD:<path>`; file line count unchanged and every entry still on one line; `translations` keys exactly `{en, ru, uk} \ {own}` in that order; values non-blank, ≤ 60 characters, no case-insensitive occurrence of the word; no key equals the own code. Prints every violation, exit code ≠ 0 on any.
2. Launch 8 content agents in parallel (one per file: de, en, es, fr, it, pl, ru, uk). Brief for each: edit only its file; add `, "translations": { … }` to each entry line; translate the meaning of the hint, not the answer; one short sentence in the same register and punctuation as the source (no trailing period if the source has none); ≤ 60 characters, reword shorter if needed while keeping the meaning; never the answer word, never its target-language equivalent or an obvious cognate/root (e.g. for IT `PIANO` the EN text must not say "piano"); RU `ё` allowed only where the source language file already uses it, UK apostrophe as ASCII `'` (as in `uk.json`); G-rated; JSON-escape `"` and `\`; process 5-, 6-, 7-letter blocks in turn; run the validator after each block; **do not run Gradle, do not commit, do not touch other files**; return the validator's final output and the review list (reworded, cognate risk, unsure).
3. When all agents report a clean validator run: `./gradlew :core:data:testDebugUnitTest --tests "*WordDictionaryTest*"`; fix failures in place.
4. Record in `02-development.md`: per language the number of translations per target, and the merged review list.
5. Commits on the user's request, one per language: `feat: add hint translations for {Language}`.

### Step 10. Full verification
- `./gradlew ktlintFormat` → `./gradlew ktlintCheck` → `./gradlew test` → `./gradlew :app:assembleDebug` → `./gradlew :core:ui:lintDebug :feature:game:lintDebug :feature:settings:impl:lintDebug`.
- Preview render in Android Studio: the three new `GameScreen` previews (run by the user if the IDE cannot be driven).
- Emulator checks (run by the user unless an AVD and the `android` CLI / `adb` can be driven in this session; otherwise reported as "not verified"):
  1. Fresh install on a UK system: Settings → "Native language" shows Українська; on the UK dictionary the card is not tappable.
  2. Dictionary DE, native RU, 320x640: card shows German + translate icon; tap → Russian; tap → German; hint counter unchanged.
  3. PL, length 7, native UK, 320x640: translation shown → all 6 rows visible, cells ≥ 28 dp, keys ≥ 40 dp, text not clipped (Layout Inspector or `android layout`); light and dark theme.
  4. Native → Off mid-game: card not tappable, game not restarted; native → EN: EN translation; restart app: choice kept.
  5. Tablet rotation with translation shown: still shown.
  6. Translation shown, app in background, `adb shell am kill com.rukinpavel.wordlyapp`, return: board restored, card shows the RU translation (FR-5).
  7. Change dictionary language or word length with translation shown: new game shows the original.
  8. TalkBack: translatable card read as "…, button, double-tap to show translation"; after double-tap the new text is announced; non-translatable card read as text only; note whether the translation is spoken with the native language voice (proposal 7 `[hypothesis]`).
  9. Cold start on a low-end AVD (API 24, 1-2 GB RAM) with the biggest file (`it.json`): first word appears without a visible extra delay versus 2.0.4 (BA NFR performance).

## Files

### Created
- `core/model/src/main/kotlin/com/rukinpavel/wordlyapp/core/model/NativeLanguage.kt` — `Off` / `Selected(language)`.
- `core/data/src/test/kotlin/com/rukinpavel/wordlyapp/core/data/repository/NativeLanguagePreferenceTest.kt` — stored value mapping.

### Modified
- `core/domain/src/main/kotlin/com/rukinpavel/wordlyapp/core/domain/repository/WordRepository.kt` — `getHintTranslation` with default.
- `core/domain/src/main/kotlin/com/rukinpavel/wordlyapp/core/domain/repository/AppPreferencesRepository.kt` — `nativeLanguage`, `updateNativeLanguage`.
- `core/data/src/main/kotlin/com/rukinpavel/wordlyapp/core/data/repository/WordDictionary.kt` — optional `translations` in DTO and mapping.
- `core/data/src/main/kotlin/com/rukinpavel/wordlyapp/core/data/repository/LocalWordRepository.kt` — `WordEntry.translations`, `getHintTranslation`.
- `core/data/src/main/kotlin/com/rukinpavel/wordlyapp/core/data/repository/UserPreferencesRepositoryImpl.kt` — `native_language` key, `nativeLanguageFromStored`, update.
- `core/data/src/main/assets/words/{de,en,es,fr,it,pl,ru,uk}.json` — `translations` on every entry (7,022 strings).
- `feature/game/src/main/kotlin/com/rukinpavel/wordlyapp/feature/game/GameContract.kt` — translation fields, computed properties, `OnHintCardClick`.
- `feature/game/src/main/kotlin/com/rukinpavel/wordlyapp/feature/game/GameViewModel.kt` — hint reload on restore, `refreshTranslation`, native subscription, toggle, saved-state key, `resetGame` keeps native.
- `feature/game/src/main/kotlin/com/rukinpavel/wordlyapp/feature/game/GameScreen.kt` — `HintCard`, previews.
- `feature/settings/impl/src/main/kotlin/com/rukinpavel/wordlyapp/feature/settings/impl/presentation/SettingsContract.kt` — state field, intent.
- `feature/settings/impl/src/main/kotlin/com/rukinpavel/wordlyapp/feature/settings/impl/presentation/SettingsViewModel.kt` — subscription, update.
- `feature/settings/impl/src/main/kotlin/com/rukinpavel/wordlyapp/feature/settings/impl/presentation/SettingsScreen.kt` — `NativeLanguageSetting`, `SettingsChoiceItem` (extracted, proposal 8).
- `core/ui/src/main/res/values{,-en,-ru,-uk,-de,-fr,-es,-it,-pl}/strings.xml` — 5 keys.
- Tests: `core/data/src/test/.../WordDictionaryTest.kt`, `LocalWordRepositoryTest.kt`, `UiResourcesTest.kt` (new tests only); `feature/game/src/test/.../GameViewModelTest.kt`, `feature/settings/impl/src/test/.../SettingsViewModelTest.kt` (one stub line each **[flagged: edits existing setup]** + new tests); `feature/game/src/androidTest/.../GameScreenTest.kt` (new tests).

### Not changed
`Language.kt`, `MainActivity`, `AppViewModel`, `LocalizationUtils` (`getAppLocale`), notifications/`DailyReminderWorker`, `DataModule` (no new bindings), `GameEngine`, `ValidateWordUseCase`, lamp/`handleHintClick`, `LetterTile`, `Keyboard`, `FloralBackground`, onboarding, `gradle/libs.versions.toml`, build scripts, CI workflows, `versionCode`/`versionName`.

## Contract for frontend

No frontend contract

## Risks and edge cases

- **Content volume and quality (main risk).** 7,022 machine-drafted strings. Tests catch format, length, coverage and exact answer leaks only; meaning, tone and target-language equivalents of the answer need the user's review, which blocks the release (C-D6). The merged agent review lists point the review at the risky entries first.
- **Parallel agent failures.** One agent may stop mid-file or reorder lines; the validator compares words/hints/order with `HEAD`, so a broken file is detected and that one file is re-run. No agent runs Gradle, so there is no build-directory contention.
- **Malformed value types.** A `null` or non-string value in `translations` makes the whole file fail to parse → empty list → "failed to load word" for that language. CI parses every file (`WordDictionaryTest`), so this cannot reach a build that passed tests.
- **60-character cap on RU/UK.** Some translations need rewording `[hypothesis]`; the cap keeps card height equal in both states. A 60-character Cyrillic text may wrap to 3 lines at ~254 dp text width (icon takes 26 dp) on 320 dp; checked by the "PL 7 letters translation shown 320x640" preview and emulator check 3. The min height of 48 dp adds up to 12 dp only to one-line translatable cards.
- **Leak via inflection.** The substring rule misses inflected forms (RU `КНИГА` vs "книги") and cognates; review item, not testable.
- **Race conditions.** Covered by `translationJob` cancellation, `(targetWord, nativeLanguage)` guards and tests 8-9. `refreshTranslation` on an empty word only clears fields.
- **System language changes while the setting is unset.** The repository reads `Locale.getDefault()` on each DataStore emission; a locale change is a configuration change, the `GameViewModel` survives it and its flow does not re-emit, so the new system language applies after the next DataStore write or a new ViewModel (app restart). Minor; noted for QA.
- **Discoverability.** Most players have system = dictionary language and see no change until they switch dictionaries or open Settings. Onboarding is out of scope.
- **TalkBack language.** Action labels follow the UI (= dictionary) language by C-D5; whether the `LocaleSpan` switches the TTS voice is unverified `[hypothesis]` (emulator check 8).
- **Interface growth.** New members on `AppPreferencesRepository` break strict mocks; handled by the two flagged stub lines (proposal 10).
- **Coverage test red between commits.** Expected between the code commit and the eighth content commit, as in step B; must be green before the PR.
- **File size.** Each dictionary grows to roughly 3× (estimate 70-110 KB); parsing stays on `dispatchers.io`; emulator check 9 measures cold start instead of assuming.
- **Pre-existing issues reported, not fixed:** `loadNewWord` catches `CancellationException` via `catch (e: Exception)` (`GameViewModel.kt:195`); `hints[colIndex]!!` (`GameViewModel.kt:340`); `LanguageItem` rows have no `Role` (`SettingsScreen.kt:616`); `ValidateWordUseCase` does not check the dictionary.
- **Approval needed at the gate:** proposal 3 (defect fix outside the strict feature), proposal 8 (extraction from `LanguageItem`), proposal 10 (two stub lines in existing tests).
