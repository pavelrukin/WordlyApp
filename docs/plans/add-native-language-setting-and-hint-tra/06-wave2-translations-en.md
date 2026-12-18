# Wave 2 hint translations: en.json (de, es, fr, it, pl)

## Result
- File: `core/data/src/main/assets/words/en.json`; 329 entries, each now has `translations` in the order ru, uk, de, es, fr, it, pl.
- Strings added: 329 per target language (de 329, es 329, fr 329, it 329, pl 329), 1645 in total.
- Layout: one entry per line, same indentation, existing keys untouched, new keys appended on the same line; LF line endings as in git HEAD; line count unchanged (335).
- Validator (throwaway Node script in the scratchpad `w2-en/` folder, no Gradle): valid JSON, version/language unchanged, every word, hint and ru/uk translation identical to git HEAD, keys exactly ru,uk,de,es,fr,it,pl, values non-blank and trimmed, at most 60 characters, no case-insensitive occurrence of the word, not equal to the hint. Result: 0 violations.
- Gradle was not run.

## Entries for the native reviewer
- Hint sense kept ambiguous on purpose (as in the original): BLOCK, BOARD, BREAK, CLEAR, LEVEL, LIGHT, MARCH, MODEL, MOUNT, MOUSE, ORANGE.
- Close cognate of the answer in some target language (possible mild leak): CAMERA, CANDLE, DOLLAR, CAPTAIN, CENTURY, CIRCLE, COTTON, DRAGON, FAMILY, GLOBE, HOTEL, MAGNET, MAGIC, METAL, PIANO, ROCKET, VIOLIN, TUNNEL, COCONUT, GIRAFFE, ENGINE; TURKEY keeps Thanksgiving, which may be unfamiliar in some locales.
- Reworded to avoid containing or echoing the answer or its translation: IMAGE (es "figura"), GRAND (fr), MARCH (fr), MODEL (fr "Réplique réduite"), TRAFFIC (it), WHISTLE (de), STUDENT, TOURIST, PATIENT, SURFACE, UNIFORM, VILLAGE, STATION, DESSERT, CARAMEL, THEATER, MONSTER, HAMSTER, MACHINE.
- Wording to check for naturalness:
  - HAIRCUT: joke-style original ("get shorter locks"), rendered literally in de ("kürzere Locken"), fr ("raccourcir ses mèches"), es/it/pl simplified.
  - GLASSES, GUITAR (strum verbs: es "rasguea", it "strimpella", pl "brzdąka"), MUFFIN (pl "papilotka"), BUTTER (pl "tłuszcz do smarowania").
  - CARTOON, CHANNEL (fr "zapper"), POPCORN (de "Knabberzeug"), SWEATER (es/fr/pl generic "knitted top"), DRESS (es/fr/it/pl "worn by women" rendered as generic garment).
  - PICKLES (brine), OATMEAL (de/pl porridge wording), CRAYONS (wax sticks), CANDY/COOKIE/BISCUIT (similar sweet-treat wordings, check they remain distinct in each language).
  - FIREFLY (it "si accende"), PUMPKIN (Halloween kept), TURKEY (pl "Święto Dziękczynienia").
- Spelling: es/fr/it use full accents and diacritics; apostrophes are ASCII; fr uses a plain space before ";".
