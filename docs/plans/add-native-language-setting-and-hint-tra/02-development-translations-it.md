# Hint translations: it.json (wave 1: en, ru, uk)

## Result
- Entries: 373. Translations: en 373, ru 373, uk 373 (1,119 strings).
- Validator (throwaway Node script, scratchpad `it/build.mjs`): valid JSON, version/language unchanged, all words and hints identical to `git show HEAD`, line count unchanged, keys exactly `en, ru, uk` in that order, values non-blank, <= 60 characters, no entry word as a case-insensitive substring. Result: OK, zero violations.
- Gradle was not run (per instructions).

## Weak, ambiguous or possibly leaking entries (for the native reviewer)
- NIPOTE (all targets): the source "Figlio del figlio, per il nonno" is awkward; the translations are literal ("A grandfather's son's child" / "Ребёнок сына, если смотреть глазами деда"), and the English form is clumsy.
- LAGHI: plural source; translations are plural ("Big stretches of water ...").
- PIANO, MUSICA, CINEMA, RADIO, TIGRE, ZEBRA, BANANA, CACTUS, CAMION, COMETA, GIRAFFA, DELFINO, ORIGANO, VULCANO, GARAGE, SCOOTER, MOTORE, PIANETA: hints avoid the answer word, but the answer is close to the obvious cognate in en/ru/uk (for example "Musical instrument with keys" invites "piano"). This is inherent in the source hint, not added by the translation. Checked that no translation spells the answer or its target-language equivalent directly.
- SCOOTER: EN "Small motorbike with a footboard", RU/UK use "мотороллер"/"моторолер"; source says "motorino", which is looser.
- GIOSTRA: RU "лошадках в парке аттракционов" and UK "на конику" (singular, slightly colloquial); the source is a "carousel" sense.
- MAESTRA / MAESTRO: gender cannot be kept in the RU/UK translations (RU/UK use "Учит"/"Навчає" for MAESTRA and "Учитель/Вчитель" for MAESTRO); in EN the two are close to each other.
- SALSA, PENTOLA, LASAGNE, PASTA-related hints: I used "noodles"/"макароны" for "pasta" to avoid giving away answers (PASTA); a reviewer may prefer "pasta" for these entries since PASTA is not the answer there.
- MERENDA UK "полуденок" is a regional but valid word; "перекус" could be an alternative.
- Translations of ARANCIA, ROSSO, VERDE, VIOLA avoid the color names; those are the weakest in naturalness ("The color of a tomato").
- Dictionary hints with a colloquial register ("Fa le uova nel pollaio", "Dà la lana") were rendered as short clause fragments without a subject, matching the original style.
