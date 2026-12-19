# Wave 2 hint translations: uk.json

File: `core/data/src/main/assets/words/uk.json` (323 entries).

## Result
- Added `de`, `es`, `fr`, `it`, `pl` hint translations to every entry, appended after the existing `en`, `ru` keys on the same line. Line layout, indentation and LF endings are unchanged from HEAD.
- Strings added: 323 per target language (1615 total). Totals per key now: en 323, ru 323, de 323, es 323, fr 323, it 323, pl 323.
- Existing word, hint and translations are untouched (verified against `git show HEAD`).

## Validator (Node script, no Gradle)
Checks: valid JSON; version and language unchanged; word, hint and existing translations identical to HEAD; line prefixes byte-identical; exact key set and order (en, ru, de, es, fr, it, pl); non-blank; trimmed single line; at most 60 characters; no case-insensitive occurrence of the word; no markup characters; no CR.
Result: 0 errors (one German string initially exceeded 60 chars and was shortened).

## Flagged for native review
Answer-leak risk is low overall because the answer words are Cyrillic. Items worth a native look:
- ПЛАТТЯ (de): shortened to "Einteiliges Frauengewand von den Schultern abwärts"; "Gewand" is slightly formal.
- ПАСТИЛА: pastila is not a common treat in de/es/fr/it/pl; the "fruit purée sweet" description is generic.
- СИРНИКИ: "pancakes from curd" (de Quark, es requesón, fr fromage blanc, it ricotta, pl twaróg) are approximate equivalents.
- МАЙДАН, ХАТИНА, ТАБУРЕТ, ТЕЛЯТКО, КУРЧАТА, ЗУБИК, ВОВЧИК: diminutive or culture-specific wording rendered neutrally.
- ЗАРЯДКА: "morning warm-up" (physical exercise) may read differently than the Ukrainian sense.
- МІСЯЦЬ, ЗАМОК, КАНАЛ, САЛОН, ЛАСКА: two-meaning hints preserved with "or".
- ТЕЛЕФОН (pl "na odległość"), КОНЦЕРТ, МОНІТОР: descriptions avoid the cognate answer, but are close to it in sense.
