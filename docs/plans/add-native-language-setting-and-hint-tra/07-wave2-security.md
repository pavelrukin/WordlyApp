# Security Review: Hint translations wave 2 (de, es, fr, it, pl for all 8 dictionaries)

Scope: uncommitted working tree on `feature/translations-wave-2` compared with HEAD (`debded9`).
Changed files: `core/data/src/main/assets/words/{de,en,es,fr,it,pl,ru,uk}.json` (11,640 new
translation values) and `core/data/src/test/kotlin/com/rukinpavel/wordlyapp/core/data/repository/WordDictionaryTest.kt`.
Untracked: `docs/plans/add-native-language-setting-and-hint-tra/06-wave2-translations-*.md`.

**Tooling limitation.** This review had no shell: no git, no Node, no Gradle. Everything was done
by reading files and running ripgrep (Grep tool). Checks that need `git show HEAD:` are marked
**UNVERIFIED** below, and the commands to close them are in the section "Checks that need a shell".

## Summary
- Critical: 0 (handed to the fix pass)
- High: 0 (handed to the fix pass)
- Medium: 2 (recommendations only): answer leaks in translated hints; the leak test cannot see them
- Out of scope (Low/Info): 7

No content is unsafe for a child-directed app: no profanity, slurs, sexual content, drugs,
graphic violence, or political or religious advocacy. No formatting hazards and no secrets.
The structure is consistent. The real problem is game integrity: about 26 entries have translations
that give away the answer through a cognate or transliteration, and about 33 more swap the
descriptive hint for the plain native-language name of the answer.

## Critical findings (for the fix pass)

None.

## High findings (for the fix pass)

None.

## Medium recommendations (not fixed this run)

### 1. Translations that give away the answer (cognates, transliterations, direct equivalents) — words/*.json, see the list

**Issue:** A player sees the hint translated into their native language. In the entries below, the
translation does not translate the riddle. Instead it names the answer, either as a near-identical
cognate (Tier A: the translation spells almost the same word as the answer, often across scripts
or accents, so it defeats the riddle outright) or as the plain equivalent word (Tier B: a
descriptive hint becomes a dictionary lookup). Most are not in the source hint. The translator
"improved" a description into a name. The density is highest in the Polish translations of the
Ukrainian and Russian dictionaries, where Slavic cognates are common.

The leak only affects players whose native language is the leaking key. For example,
`uk.json КАЛЮЖА pl` affects Polish-native players learning Ukrainian.

**Tier A: cognate or transliteration leaks (recommended to fix before release)**

| File | Word | Key | Leaking text |
|---|---|---|---|
| uk.json:133 | КАЛЮЖА | pl | "...kałuża" |
| uk.json:241 | КАПЕЛЮХ | pl, it | "Kapelusz z rondem", "Cappello..." |
| uk.json:228 | ВІТРИНА | it, pl | "Vetrina di vetro...", "Szklana witryna" |
| uk.json:221 | БУЛОЧКА | pl | "...bułeczka..." |
| uk.json:193 | СТОЛИК | pl | "Mały stolik" |
| uk.json:220 | БУДИНОК | pl | "Budynek..." |
| uk.json:321 | ЦУКЕРКА | pl | "Mały cukierek w papierku" |
| uk.json:126 | ДОРОГА | pl | "Droga, po której jeżdżą samochody" |
| uk.json:30 | БЕРЕГ | pl | "Brzeg lądu przy wodzie" |
| uk.json:130 | ЗАДАЧА | pl | "Zadanie matematyczne" |
| uk.json:198 | ТРЕНЕР | de, pl (es, fr, it weaker) | "...trainiert...", "...trenująca...", "entrena", "entraîne", "allena" |
| uk.json:233 | ДЗВІНОК | pl | "...dzwoni..." |
| uk.json:301 | СМЕТАНА | pl | "...śmietanki..." |
| uk.json:28 | АТАКА | es | "...ataque..." |
| uk.json:270 | ПАКУНОК | pl, de, es, it (moderate) | "Zapakowana paczka", "Paket", "paquete", "pacco" |
| ru.json:10 | АТАКА | es, pl | "Ataque repentino", "...atak..." |
| ru.json:51 | БИТВА | pl | "Wielka bitwa wojsk" |
| ru.json:306 | СМЕТАНА | pl | "Gęsta kwaśna śmietana" |
| ru.json:224 | БУЛОЧКА | pl | "...bułka..." |
| ru.json:20 | АНТИК | es, it | "...antiguo...", "...antico..." |
| ru.json:101 | ГЛАДЬ | pl | "...gładka..." |
| ru.json:104 | ГРАНЬ | pl | "...granica..." |
| en.json:292 | PERFUME | fr, it | "...parfum...", "...profumo..." |
| en.json:270 | KITCHEN | es, it | "...se cocina...", "...si cucina..." (es "cocina" is the Spanish word for kitchen) |
| en.json:143 | FLOWER | fr | "Fleur..." |
| pl.json:260 | KARAFKA | fr | "Carafe en verre pour l'eau" |

Low Tier A (stem overlap only): ru.json:13 АРМИЯ fr "armées" / es "armadas" (standard phrase
for "armed forces"), es.json:325 VITRINA fr "Devanture vitrée", ru.json:91 ВЫЗОВ pl "Wezwanie".

**Tier B: the translation is the plain name of the answer instead of a description (product decision)**

| File | Word | Key(s) | Text |
|---|---|---|---|
| uk.json:133 | КАЛЮЖА | de, es, fr, it | "Wasserlache", "charco", "flaque", "pozza" (source hint is "розлив води") |
| uk.json:241 | КАПЕЛЮХ | de, es, fr | "Hut mit Krempe", "Sombrero", "Chapeau" |
| uk.json:228 | ВІТРИНА | de, es | "Schaufenster", "Escaparate" |
| uk.json:221 | БУЛОЧКА | de, es, it | "Brötchen", "Panecillo", "Panino" |
| uk.json:254 | КУРЧАТА | de, es, fr, it | "Küken", "Pollitos", "poussins", "pulcini" |
| uk.json:307 | ТАРІЛКА | es, it | "Plato", "Piatto" |
| uk.json:33 | БУКЕТ | es | "...en un ramo" |
| uk.json:119 | ГАЗЕТА | de | "Zeitung" |
| uk.json:247 | КИЛИМОК | es, fr, it | "alfombra", "tapis", "tappeto" |
| uk.json:235 | ЕКЗАМЕН | de | "Wissensprüfung" |
| uk.json:168 | ОЦІНКА | de, es, it (low) | "Note", "Nota", "Voto" |
| ru.json:131 | КАРМАН | es, fr, it, pl | "Bolsillo", "poche", "Taschino", "kieszonka" |
| ru.json:252 | КОНВЕРТ | es, it, pl | "Sobre", "Busta", "koperta" (source hint is "Бумажный пакет") |
| ru.json:72 | ВАФЛЯ | fr | "Gaufrette" |
| ru.json:17 | АЛЛЕЯ | it | "Viale" |
| ru.json:326 | ШАХМАТЫ | it | "scacchiera" |
| ru.json:98 | ГЕРОЙ | pl | "bohaterskiego" |
| en.json:222 | BLANKET | de, fr, it | "Decke", "Couverture", "Coperta" |
| en.json:143 | FLOWER | pl | "kwiat" |
| en.json:223 | BLOSSOM | de | "Blüte" |
| en.json:137 | DRAWER | it | "Cassetto" |
| en.json:250 | FASHION | fr | "à la mode" |
| en.json:324 | UNIFORM | it | "divisa" |
| en.json:165 | MIRROR | de | "Spiegelbild" |
| en.json:330 | WEDDING | pl | "...bierze ślub" |
| en.json:287 / :278 | PANCAKE / MAILBOX | it (low) | "Frittella", "Cassetta" |
| fr.json:76 | FILLE | es, it | "Niña...", "Bambina..." |
| fr.json:156 | GARCON | es, it | "Niño...", "Bambino..." |
| fr.json:299 | PISCINE | pl | "...basen..." |
| it.json:137 | FIOCCO | es, pl | "Lazo", "kokarda" |
| de.json:130 | FÜLLER | es, pl (borderline) | "Pluma", "Pióro" |
| es.json:179 | PERCHA | pl | "Wieszak na ubrania" |

**Recommended fix:** Rewrite the Tier A values as descriptions that avoid the cognate. Examples:
`uk.json КАЛЮЖА pl` → "Woda zebrana na drodze po deszczu", `uk.json СТОЛИК pl` → "Niewielki mebel
z blatem", `en.json KITCHEN es` → "Habitación donde se preparan las comidas". Each new value should
still meet the existing test rules (60 characters or fewer, trimmed, not equal to the hint). Decide
whether Tier B is acceptable for a learning app (it helps comprehension but makes the riddle trivial).
If it is not, rewrite those too. Before release, have a native reviewer re-check the `pl` values of
ru.json and uk.json and the Latin values of every Cyrillic answer.

**Why deferred:** This is game integrity and content quality, not a security exploit. Rewriting
about 60 values needs a linguist pass, and this phase is report-only.

### 2. The "translations do not contain the word" test cannot catch these leaks — WordDictionaryTest.kt

**Issue:** The test is a case-insensitive `contains` of the answer in each translation. It is blind
to accent variants (`CAFE` vs "café", `FLECHE` vs "flèche"), cross-script cognates (`АТАКА` vs
"ataque"/"atak", `СТОЛИК` vs "stolik"), inflected stems (`СМЕТАНА` vs "śmietanki") and same-language
cognates (KITCHEN vs "cocina"). So a green test (17/17, local XML 2026-12-18T21:35:56Z) says
nothing about Medium #1.

**Recommended fix:** Add a heuristic, warning-level or allow-listed test in `WordDictionaryTest.kt`:
(a) accent-fold both strings (NFD, then strip `\p{Mn}`, then map ł→l) before `contains`;
(b) for Cyrillic answers, transliterate the answer to Latin (simple table: к→k, ц→c, ш→sz/sh,
ж→ż/zh, ч→cz/ch, and so on) and check whether the first `min(5, len-1)` letters appear as a word
prefix in any Latin value;
(c) keep an explicit allow-list for accepted cases (for example "armées").
Expect false positives. That is why an allow-list is needed rather than a hard failure on day one.

**Why deferred:** A new test design with a tuning loop. It needs an architect decision on the
allow-list policy.

## Scan results by category

### 1. Content safety (all 11,640 new values; multilingual stem lists over the `de|es|fr|it|pl` keys, every hit read)

| Category | Genuine hits | Notes |
|---|---|---|
| Profanity / slurs | 0 | False positives only: "bicchiere", "scacchiera" (match "chier"), "sandwichs" |
| Sexual | 0 | "sexo/sexe/sesso" in the neutral gender sense: fr.json:76 FILLE es/it, fr.json:156 GARCON es/it, uk.json:49 ЖІНКА es/fr/it, de.json:317 TOCHTER fr. See Out of scope |
| Drugs | 0 | Polish "droga" = road |
| Alcohol / tobacco (new) | 0 | Known and excluded: ru.json БОКАЛ, ВОДКА, uk.json ТЮТЮН. en.json:296 POPCORN es "Aperitivo..." means snack (Info). pl.json:260 KARAFKA is water |
| Graphic violence | 0 | Neutral definitions of existing words only: АТАКА, АРМИЯ, БИТВА, БОМБА ("Sprengkörper", "Artefacto explosivo"), ВЗРЫВ, АРЕСТ, ЗБРОЯ, SPADA, MIECZ, SCUDO, ТОПІР, НОЖИК, KNIFE, ARROW/FLECHE/СТРІЛА, BLOOD. No gore, no harm to people |
| Fear / monsters | 0 problematic | MONSTER "Criatura imaginaria que da miedo", DRAGON, ГИДРА, fairy tale "brujas y hadas". Age-appropriate |
| Religion | 0 advocacy | АНГЕЛ/ЯНГОЛ/ANGEL "heavenly winged being", uk.json:56 ІКОНА "religious image of a saint", FAITH "strong belief or trust". Descriptive |
| Political / sensitive | 0 | uk.json:158 МАЙДАН "large open square", uk.json:55 ІВРИТ "language spoken in Israel", ПРАПОР/DRAPEAU "country's colours", ВОЖДЬ "leader of a tribe", БАРИН "landowner in old Russia", LIBERTE "not imprisoned". All factual and neutral |
| Body / diet | 0 | ДІЄТА "restricted way of eating", "gordo/gruby" only for animals or fabric (bumblebee, carp, rope, carpet) |

Total flagged for content safety: **0**.

### 2. Answer leaks

- Systematic sample read in full: about 351 entries (en 105–149 and 216–255, fr 108–149,
  de 107–146, es 107–146, it 105–144, pl 106–145, ru 105–136, uk 216–247), each checking all 5 new keys.
- Plus: every entry the 06 reports flagged as risky (de ROBBE/SEEHUND, TOCHTER, PERLEN; es BANDERA,
  PINCEL; fr NAVIRE, PISCINE; it MAMMA, GIOSTRA; pl PĄCZEK, CIASTO; ru ВЕПРЬ, БАТАТ, БРОНЬ, ЧЕМОДАН,
  ГРЕЧКА; uk ПЛАТТЯ, МАЙДАН, ТЕЛЕФОН/КОНЦЕРТ/МОНІТОР; the en cognate list), about 40 cognate-prone
  de entries, and cognate-stem greps across all en, ru and uk lines.
- Result: Tier A 26 entries (plus 3 low), Tier B 33 entries, listed in Medium #1. de.json, es.json,
  fr.json and it.json as dictionaries are largely clean. The de cognate-prone entries (KAMERA,
  TELEFON, KLAVIER...) avoided cognates.
- The 06-flagged items are acceptable: it.json:38 MAMMA es "La mujer que te dio la vida" (the manual
  rewording) is fine.
- Leaks already in the source hint are not translation defects (see Out of scope).

### 3. Formatting hazards: all clean

- 0 C0/C1 control characters, CR, NBSP (U+00A0), soft hyphen, zero-width (U+200B–U+200F,
  U+2060), BOM, or U+FFFD in any of the 8 files.
- 0 new values containing `< > & \ @ % { } $ | * # ~ ^ _ = + [ ]` or `http`/`www`: no markup, format
  specifiers, escapes or URLs.
- 0 leading or trailing spaces, 0 empty values, 0 values over 60 characters (about 50 are 56–60).
- 0 Cyrillic or Greek letters in new values; no wrong-language diacritics per key.
- Digits only in pl.json:13 ("24-Stunden", "24 horas").
- Typographic quotes only in it.json ANATRA/CAMPANA onomatopoeia („quak“, «cuac», « coin-coin »),
  rendered fine by Compose `Text`.

### 4. Structure

- An anchored per-line regex with the exact expected key order matched **every** entry: de 326,
  en 329, es 322, fr 329, it 373, pl 340, ru 324, uk 323 = **2,666 entries × 7 keys = 18,662 values**
  (11,640 new = 2,666 × 7 − 7,022 pre-existing).
- Headers (`"version": 1`, `"language": "xx"`, `"words": [`) and footers are intact. Exactly one
  entry per file has no trailing comma (the last one). Line count = entries + 6. The JSON is valid by layout.
- The existing key in the entry's own language is absent in every entry, as the test requires.
- **UNVERIFIED (no git):** that `word`, `hint`, `en`, `ru`, `uk` are byte-identical to HEAD.
  Evidence for: the 06 validators' claims, the structural match, and the 17/17 green local test run.
  Close it with the script below.

### 5. Size and cold start

| File | After (UTF-8 bytes, computed) | Before (estimated) |
|---|---|---|
| de.json | 146,761 | ≈ 88,400 |
| en.json | 150,319 | ≈ 75,500 |
| es.json | 135,692 | ≈ 81,800 |
| fr.json | 142,758 | ≈ 86,700 |
| it.json | 155,056 | ≈ 94,000 |
| pl.json | 137,082 | ≈ 82,400 |
| ru.json | 143,771 | ≈ 73,600 |
| uk.json | 146,458 | ≈ 75,300 |
| **Total** | **1,157,897 (≈ 1.16 MB)** | **≈ 658,000 (≈ 0.66 MB)** |

After sizes come from character counts plus 2-byte and 3-byte character counts (ripgrep). The
before sizes are estimates from the wave-1 character counts plus the unchanged Cyrillic. Exact
figures need `git cat-file -s`.

- **APK/AAB:** `app/build.gradle.kts` has no `noCompress` for json, so assets are deflated. The
  estimated download and install growth is about +130–170 KB. Negligible.
- **Runtime:** `LocalWordRepository` is a `@Singleton` (DataModule `@Binds @Singleton`). It reads
  and parses **one** language file on first `loadWords`, on `dispatchers.io`, inside `cacheMutex`, then
  caches `List<WordEntry>` for the life of the process. The work per language is: read about 145 KB,
  `readText` about 130k chars (about 260 KB of UTF-16), kotlinx.serialization parse. Estimated tens of
  milliseconds on low-end devices, off the main thread, once per language per process. Retained heap
  is about 0.4–0.5 MB per cached language (peak about 1 MB during the parse). The worst case, where a
  user plays all 8 languages in one session, is about 4 MB. Only 1 of 7 translation strings per entry
  is ever used. `getHintTranslation`'s linear `firstOrNull` over 320–373 entries is trivial.
- **Verdict:** No cold-start problem. The parse is lazy, not at app start, runs on IO, and is cached. The only
  user-visible effect would be a slightly longer first load of a game screen. Optional
  optimisation for the future, not needed now: deserialize only the native-language key, or split
  translations per target language.

### 6. Secrets, paths and e-mails

- The 8 JSON files and WordDictionaryTest.kt: 0 matches for keys/tokens/passwords, URLs, e-mail
  addresses, IPs, absolute paths (`C:\`, `/Users/`, `AppData`), user or host names.
- The 06-wave2 reports: only generic words ("scratchpad", "`w2-en/` folder"). No absolute paths, user
  names or e-mails. They are safe to commit.
- No stray scripts (`.js/.mjs/.cjs/.bak`) in the repo outside Gradle `build/` reports.

## Entry points and callers read

- `LocalWordRepository.loadWords` / `readWords` / `getHintTranslation` (the only consumer of the assets).
- `WordDictionary.kt` (`parseWordDictionaryDto`, `parseWordDictionary`, `Json { ignoreUnknownKeys = true }`).
- `DataModule.bindWordRepository` (Singleton scope). `GameViewModel` is the only injector of `WordRepository`.
- `WordDictionaryTest.kt` (17 tests, `TRANSLATION_TARGETS = Language.entries`, `MAX_HINT_LENGTH = 60`).
- `app/build.gradle.kts` (`androidResources`, no `noCompress`, minify and shrink enabled for release).

## Checks that need a shell (run before merge)

```bash
# 1. Existing data unchanged vs HEAD (expected output: 8 lines "OK")
for l in de en es fr it pl ru uk; do
  git show HEAD:core/data/src/main/assets/words/$l.json > /tmp/old_$l.json
  node -e '
    const fs=require("fs"),[o,n,l]=process.argv.slice(1);
    const a=JSON.parse(fs.readFileSync(o,"utf8")),b=JSON.parse(fs.readFileSync(n,"utf8"));
    let bad=[];
    if(a.version!==b.version||a.language!==b.language||a.words.length!==b.words.length) bad.push("header/count");
    a.words.forEach((w,i)=>{const v=b.words[i]||{};
      if(w.word!==v.word||w.hint!==v.hint) bad.push(i+":"+w.word+" word/hint");
      for(const k of Object.keys(w.translations||{})) if((v.translations||{})[k]!==w.translations[k]) bad.push(i+":"+w.word+" "+k);
    });
    console.log(l, bad.length?("FAIL "+bad.slice(0,20).join(", ")):"OK");
  ' /tmp/old_$l.json core/data/src/main/assets/words/$l.json $l
done

# 2. Exact before/after sizes
for l in de en es fr it pl ru uk; do echo "$l $(git cat-file -s HEAD:core/data/src/main/assets/words/$l.json) $(wc -c < core/data/src/main/assets/words/$l.json)"; done

# 3. Diff shape: en.json was CRLF at wave-1 review time; make sure the diff is not whole-file line-ending churn
git diff --stat
```

Also run `./gradlew :core:data:testDebugUnitTest` again in CI. The XML found locally
(`core/data/build/test-results/testDebugUnitTest`, 17 tests, 0 failures, 2026-12-18T21:35:56Z) is
newer than the last asset edit, but it is local output.

## Out of scope (Low/Info)

1. **Gender phrasing "de sexo femenino / de sexe féminin / di sesso femminile"** (fr.json:76 FILLE es/it,
   fr.json:156 GARCON es/it, uk.json:49 ЖІНКА es/fr/it, de.json:317 TOCHTER fr). Correct and neutral,
   but a children's app may prefer "Niña pequeña", "Une enfant, pas un garçon", and similar. Wording polish only.
2. **en.json:296 POPCORN es "Aperitivo que se come en el cine".** In Spanish "aperitivo" means snack. No alcohol meaning.
3. **Leaks already in the source hint**, faithfully translated: GARBAGE, MOVIE ("film"), WIZARD,
   NOODLES, DRAWING, ENGINE, BARQUE, CARNET, COPAIN, ENFANT, CAMINO, CUADRO, CUENTO, COMIDA, NAVIRE,
   PARENT, ВОРОТА, МАЙДАН, МОНІТОР, ЗУБИК, ЛИПЕНЬ, МОЧАЛКА, НОУТБУК, ПОДОРОЖ, KOSTÜME, ru.json КОЛОКОЛ
   ("звонящий" gives pl "dzwoniący"). Fix in the source hint if at all, not in this wave.
4. **Asset growth of about +0.5 MB (≈ +76%)**, deflated in the APK, lazily parsed and cached. No action needed (section 5).
5. **Pre-existing silent failure:** `LocalWordRepository.readWords` turns any parse or IO exception into
   `emptyList()`. It is not logged and not cached, so every call re-reads the file. A malformed
   translation file would show up as "no words" with no trace. The tests guard the shipped assets, so
   this is Info. Consider `Log.e`/Crashlytics in the catch block in a later change.
6. **EEA consent (CMP/UMP) for AdMob is still deferred.** The user accepted this. It is unrelated to this change and listed for completeness only.
7. **Review performed without a shell.** The unchanged-data check, exact before sizes and diff shape are
   unverified here (commands above).


## Tier A fixes

Applied 39 value rewrites (uk 24, ru 9, en 5, pl 1) as short descriptions that avoid the answer, its cognate stem and the plain target word. TRENER es/fr/it were added as the weaker cases listed in the table above. Validated with a Node script: valid JSON, only these values differ from the pre-edit copy, all non-blank, 60 characters or fewer, no answer or banned stem, 7 keys per entry, none equal to the hint, line count and LF unchanged.

| File | Word | Key | old -> new |
|---|---|---|---|
| uk.json | КАЛЮЖА | pl | Mała kałuża wody na ziemi po deszczu -> Woda zebrana na ziemi po deszczu |
| uk.json | КАПЕЛЮХ | pl | Kapelusz z rondem -> Nakrycie głowy z szerokim rondem |
| uk.json | КАПЕЛЮХ | it | Cappello con la tesa -> Copricapo con la tesa larga |
| uk.json | ВІТРИНА | it | Vetrina di vetro di un negozio con la merce -> Lastra trasparente di un negozio con la merce in mostra |
| uk.json | ВІТРИНА | pl | Szklana witryna sklepu z towarami -> Przeszklone okno sklepu z towarami |
| uk.json | БУЛОЧКА | pl | Mała słodka bułeczka z cukrem -> Mały słodki wypiek z cukrem |
| uk.json | СТОЛИК | pl | Mały stolik -> Niewielki mebel z blatem |
| uk.json | БУДИНОК | pl | Budynek, w którym mieszkają ludzie -> Konstrukcja, w której mieszkają ludzie |
| uk.json | ЦУКЕРКА | pl | Mały cukierek w papierku -> Mała słodycz owinięta w papierek |
| uk.json | ДОРОГА | pl | Droga, po której jeżdżą samochody -> Szlak, po którym jeżdżą samochody |
| uk.json | БЕРЕГ | pl | Brzeg lądu przy wodzie -> Skraj lądu przy wodzie |
| uk.json | ЗАДАЧА | pl | Zadanie matematyczne do rozwiązania -> Ćwiczenie z matematyki do rozwiązania |
| uk.json | ТРЕНЕР | de | Mensch, der Sportler trainiert -> Person, die Sportler anleitet und fördert |
| uk.json | ТРЕНЕР | pl | Osoba trenująca sportowców -> Osoba szkoląca sportowców |
| uk.json | ТРЕНЕР | es | Persona que entrena a deportistas -> Persona que prepara a los deportistas |
| uk.json | ТРЕНЕР | fr | Personne qui entraîne des sportifs -> Personne qui prépare des sportifs |
| uk.json | ТРЕНЕР | it | Persona che allena gli atleti -> Persona che prepara gli atleti |
| uk.json | ДЗВІНОК | pl | Urządzenie przy drzwiach, które dzwoni -> Urządzenie przy drzwiach, które wydaje sygnał |
| uk.json | СМЕТАНА | pl | Biały kwaśny nabiał z tłustej śmietanki -> Biały kwaśny nabiał z tłustej części mleka |
| uk.json | АТАКА | es | Un ataque repentino -> Una embestida repentina |
| uk.json | ПАКУНОК | pl | Zapakowana paczka -> Zawinięta przesyłka |
| uk.json | ПАКУНОК | de | Ein eingewickeltes Paket -> Eine eingewickelte Sendung |
| uk.json | ПАКУНОК | es | Un paquete envuelto -> Un envío envuelto |
| uk.json | ПАКУНОК | it | Un pacco incartato -> Una spedizione incartata |
| ru.json | АТАКА | es | Ataque repentino -> Embestida repentina |
| ru.json | АТАКА | pl | Nagły atak z użyciem siły -> Nagłe natarcie z użyciem siły |
| ru.json | БИТВА | pl | Wielka bitwa wojsk -> Wielkie starcie wojsk |
| ru.json | СМЕТАНА | pl | Gęsta kwaśna śmietana -> Gęsty, kwaśny nabiał z tłustej części mleka |
| ru.json | БУЛОЧКА | pl | Mała słodka bułka z ciasta drożdżowego -> Mały słodki wypiek z ciasta drożdżowego |
| ru.json | АНТИК | es | Objeto antiguo y valioso -> Objeto viejo y valioso |
| ru.json | АНТИК | it | Oggetto antico di valore -> Oggetto vecchio e di valore |
| ru.json | ГЛАДЬ | pl | Spokojna, gładka powierzchnia wody -> Spokojna, równa powierzchnia wody |
| ru.json | ГРАНЬ | pl | Płaski bok wielościanu lub granica czegoś -> Płaski bok wielościanu lub kres czegoś |
| en.json | PERFUME | fr | Liquide au parfum agréable qu'on vaporise -> Liquide odorant agréable qu'on vaporise |
| en.json | PERFUME | it | Liquido dal profumo gradevole da spruzzare -> Liquido dal gradevole aroma da spruzzare |
| en.json | KITCHEN | es | Habitación donde se cocina -> Habitación donde se preparan las comidas |
| en.json | KITCHEN | it | Stanza in cui si cucina -> Stanza in cui si preparano i pasti |
| en.json | FLOWER | fr | Fleur colorée sur une plante -> Partie colorée qui s'épanouit sur une plante |
| pl.json | KARAFKA | fr | Carafe en verre pour l'eau -> Récipient en verre pour servir l'eau |
