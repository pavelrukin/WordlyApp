# Wave 2 hint translations: pl.json

File: core/data/src/main/assets/words/pl.json (language pl, 340 entries).

## Result
- Added de, es, fr, it translations to every entry (pl is the file's own language, so skipped), appended after the existing en/ru/uk keys on the same line. 340 strings per language: de 340, es 340, fr 340, it 340 (1360 new strings).
- Words, hints, existing translations, version and language are unchanged. LF line endings as in git HEAD.
- Validator (throwaway Node script, outside the repo): valid JSON, no CR, meta unchanged, word/hint/old translations identical to HEAD, exact key set and order (en, ru, uk, de, es, fr, it), non-blank, trimmed, <= 60 chars, no answer word as substring (case-insensitive). Result: OK, no findings.

## Flagged for the native reviewer (answer-leak or loose wording)
- BALKON, STRAŻAK, STRYCH: hints depend on description; translations stay close to the Polish hint.
- OWOCE, WARZYWA, ZWIERZĘ, ZABAWKA: example-list hints, translated literally (Apples/pears/plums etc.).
- PĄCZEK: "Fettdonnerstag / Jueves Lardero / Jeudi gras / Giovedì grasso" are cultural equivalents; check naturalness.
- KASZTAN: "Männchen / muñecos / bonshommes / omini" (chestnut figures) may read oddly.
- BOROWIK, KAPUSTA (bigos), SERNIK (quark/requesón/fromage blanc/ricotta): food terms with no exact equivalents.
- WIEWIÓR ("Roter Springer", "Saltarín rojizo", "Sauteur roux", "Saltatore rossiccio"): literal rendering of a playful hint.
- CIASTO: "name day" rendered as Namenstag / onomástico / fête / onomastico.
- ŻÓŁTEK, WIECZÓR, ZEGAREK: mild paraphrase to avoid obvious equivalents.
- CHMURA, GRZYBEK, KOCIAK: vague Polish hints; translations kept equally vague.
