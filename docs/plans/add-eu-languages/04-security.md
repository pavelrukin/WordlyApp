# Security Review: Add DE, FR, ES, IT, PL languages (UI, dictionaries, keyboards)

Scope: the uncommitted working tree on `feature/add-eu-languages` as described in `02-development.md`. All changed and new files listed there were re-read from disk. No shell was available, so `git diff` was not run. Where "pre-existing" is claimed, it is based on the plan and BA documents and on the dev report's file list, not on a diff.

## Summary
- Critical: 0 (none handed to the fix pass)
- High: 0 (none handed to the fix pass)
- Medium: 1 (documented as a recommendation)
- Out of scope (Low/Info): 5

The change adds no network surface, no new permissions, no user-controlled input path and no secrets. The only new parser reads JSON assets that ship inside the signed APK. The asset path comes from a closed enum. Ad configuration and AdMob IDs are not part of this change.

## Critical findings (for the fix pass)

None.

## High findings (for the fix pass)

None.

## Medium recommendations (not fixed this run)

### 1. A dictionary load failure is swallowed without logging, so a field outage can't be diagnosed. See `core/data/src/main/kotlin/com/rukinpavel/wordlyapp/core/data/repository/LocalWordRepository.kt:60-74`

**Issue:** `readWords` catches every `Exception` around the asset open and the JSON decode and returns `emptyList()`. It doesn't log anything and drops `e`. `getRandomWord` turns the empty list into `""` (`:36`). `GameViewModel.loadNewWord` then throws a new `Exception("Empty word received")` with no cause and shows the generic `failed_load_word` snackbar (`feature/game/.../GameViewModel.kt:183-191`). The user does see an error, so this isn't a wrong-answer failure. But the original exception is lost. The cause could be a missing asset, a `SerializationException` from a schema change, or a serializer that R8 stripped. Before this change the words were Kotlin lists and couldn't fail at runtime. This change adds that failure mode, and the path that would trigger it was not checked at runtime: the dev report (`02-development.md:46,49`) says the minified release build was not run. If it breaks in production, that language's game won't load for every user, and the app produces no logcat line, crash report or stack trace.

A smaller related point: the catch also covers the `version` field, which the parser reads but never checks (`WordDictionary.kt:7`). A future schema-v2 asset therefore fails in the same silent way.

**Recommended fix:**
- In `LocalWordRepository.readWords`, keep the existing `CancellationException` rethrow.
- Narrow the second catch to the two expected failures, `java.io.IOException` (missing or unreadable asset) and `kotlinx.serialization.SerializationException` (malformed JSON or schema mismatch). Anything else should propagate.
- In both branches, log before returning `emptyList()`:
  `android.util.Log.e(TAG, "Failed to load words/${language.code}.json", e)`. `TAG` is a private const in the companion. `Log` is already used in this style by `UpdateManager.kt` and `AdManagerImpl.kt`.
- Optionally, add the cause in `GameViewModel.loadNewWord`. That code is pre-existing and outside this diff.
- Before release, launch the minified release build once on a device for each new language. That is the check the dev report says was skipped.

Note: `android.util.Log` throws in plain JVM unit tests unless `unitTests.isReturnDefaultValues = true`. No current test instantiates `LocalWordRepository` (the tests call `parseWordDictionary` directly), so nothing breaks today.

**Why deferred:** This is a reliability and diagnosability gap, not an exploitable vulnerability. Assets are bundled, and `WordDictionaryTest` validates all 8 files at build time. The R8 seeds evidence in `02-development.md:46` also suggests the serializers are kept. The remaining risk is mainly the unverified release runtime.

## Areas checked with no finding

| Area | Result |
|---|---|
| A03 Injection / path traversal | The asset path is `"words/${language.code}.json"` (`LocalWordRepository.kt:65`). `language` is a `Language` enum value. The stored preference goes through `Language.fromCode`, which falls back to `EN` for unknown values (`UserPreferencesRepositoryImpl.kt:35`, `Language.kt:15`), so no free-form string reaches the path. No SQL, shell or WebView is involved. |
| A08 Insecure deserialization | `Json { ignoreUnknownKeys = true }` decodes into two flat, non-polymorphic `@Serializable` DTOs through an explicit `WordDictionaryDto.serializer()` (`WordDictionary.kt:6-15`). There is no class discriminator and no reflection-based type selection. The input comes only from APK assets, whose integrity the APK signature protects. `Json` is not used anywhere else in the project. |
| R8 / release shrinking | The explicit `serializer()` reference keeps the companion and the generated `$$serializer`. The generated descriptors hold JSON keys as string literals, so obfuscated field names don't break decoding. The dev report confirms both DTOs are in `seeds.txt`. The `-keep class ...Language { *; }` rule (`app/proguard-rules.pro:28-33`) already covers the new `keyboardRows` property. No keep rule is missing. |
| Format strings (crash / DoS) | All 5 new `values-xx/strings.xml` use the same single `%s` placeholders as `values/` and `values-en` (`word_was`, `hint_message`, `tutorial_*_desc`). No positional mismatch could throw `MissingFormatArgumentException` at `getString(id, *args)`. Apostrophes are escaped, and lint passed. |
| Asset content | No URLs, markup, `%` or escape sequences were found in `assets/words/*.json`. Hints are plain text rendered through Compose `Text`. |
| Secrets / ad config | `app/build.gradle.kts` currently has Google sample IDs for debug and the publisher IDs for release (`:39-40,51-52`). AdMob app and unit IDs are public by design (they ship in the APK) and are not secrets. The plan and dev report state that `localeFilters` (`:24`) is the only change to this file. `AdManagerImpl.kt` (child-directed config, `:79-92`) is not part of this change. `versionCode`/`versionName` are untouched (`libs.versions.toml:3-4`). |
| Locale handling | `getAppLocale` builds a `Locale` only from enum codes (`LocalizationUtils.kt:40-45`). `String.uppercase()` in Kotlin is locale-invariant, so there is no Turkish-i style mismatch between keyboard letters and dictionary words. |
| A09 Logging | The new code logs nothing, so it leaks nothing. The gap in the other direction is covered by Medium 1. |
| Concurrency | The word cache is guarded by a `Mutex`, and the repository is `@Singleton` (`DataModule.kt:26-28`). Failed loads are not cached, and a later call retries. |

## Out of scope

1. **Known CVE in the new JSON dependency (Low/Info).** `kotlinx-serialization-json` uses version `1.11.0` (`libs.versions.toml:43,105`, added to `core/data/build.gradle.kts:24`). CVE-2026-135271 (published 2026-11-23) describes stack exhaustion during recursive JSON decoding in kotlinx.serialization before 1.12.0. CVSS vector: AV:N/AC:H, availability impact Low. It is not exploitable here because the only decoded input is bundled assets, which an attacker can't change without breaking the APK signature. Any bump to 1.12.0 is your call: per the global rules, no versions were changed and no update is proposed as a fix. Keep this in mind if `Json` is ever used on network or deep-link data.
2. **EEA consent (CMP/UMP) is missing (Info, user-accepted).** The release now targets EEA languages, and the app has no certified IAB TCF CMP. Without one, AdMob serves only limited ads in the EEA, UK and CH. This was explicitly deferred by decision D3 (`01-business-analysis.md:18,60`; `02-development-plan.md:93-94,189`) and belongs on the EU release checklist. It is not re-raised as a new finding.
3. **Debug-only ad configuration override (Info, pre-existing).** `MainActivity.kt:124-128` calls `MobileAds.setRequestConfiguration` with only test device IDs in debug builds. If `AdManagerImpl` (Hilt `@Singleton`) was already constructed, this replaces its `AgeRestrictedTreatment.CHILD` / `MAX_AD_CONTENT_RATING_G` configuration in debug builds. Release builds are not affected. It's outside this diff.
4. **`CancellationException` swallowed in `GameViewModel.loadNewWord` (Info, pre-existing).** `catch (e: Exception)` at `GameViewModel.kt:189` also catches cancellation, which goes against the global rules. `getRandomWord` now really suspends (`withContext` plus `Mutex`), so this path can be reached when the ViewModel is cleared mid-load. The effect is harmless (a state update and a side-effect emit on a dead scope). It's outside this diff.
5. **Pre-existing ktlint failures in `AdManagerImpl.kt` (Info).** These are style issues with no security effect. The dev report already notes them for the user's decision.

Sources consulted for the dependency and consent notes:
- [CVE-2026-135271 (stack.watch)](https://stack.watch/vuln/CVE-2026-135271/)
- [Google consent management requirements for serving ads in the EEA, UK and Switzerland](https://support.google.com/admanager/answer/13554116)
- [AdMob Android GDPR guidance](https://developers.google.com/admob/android/privacy/gdpr)
