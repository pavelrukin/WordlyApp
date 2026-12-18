# Hint translations: es.json (wave 2: de, fr, it, pl)

## Counts
- Entries: 322. Added 322 strings per target: de 322, fr 322, it 322, pl 322 (1288 new strings). `es` is the file's own language, so it is skipped.
- Resulting key order per entry: en, ru, uk, de, fr, it, pl. Existing data untouched; one entry per line, LF endings, line count unchanged.
- Validator (throwaway Node script in the scratchpad): valid JSON, version/language unchanged, all words, hints and wave-1 translations identical to `git show HEAD:...`, exact key set per entry, values non-blank, trimmed, <= 60 characters, no value contains the answer word (case-insensitive), no copy of the original hint. Result: 0 violations. Gradle was not run, as instructed.

## Weak, ambiguous or possibly leaking (for the native reviewer)
- Rephrased to avoid the direct equivalent of the answer: BANDERA (de/fr/it/pl "cloth/fabric in a country's colours" instead of flag), CAMPANA (metal object that rings), VOLANTE (fr/it "turned to drive"), VESTIDO (garment, no "dress"), SENDERO (narrow road through the mountains), BEBER (pl "Przyjmować płyn", de/fr/it "take a liquid"; stiff), COMER (take food), PASEAR (de/fr/it/pl "at leisure"), PINTURA ("coloured substance"; slightly stilted), PISCINA ("basin for swimming"), VITRINA (fr "devanture vitrée", it "esposizione"), TOBOGAN ("ramp ... for sliding").
- Possible near-answer in the hint: PINCEL (dipped in paint: Farbe/peinture/colore/farba), PINTOR (works with brushes), PLANETA (Earth, Mars or Venus listed), INSECTO (fly, bee, butterfly), MUEBLE (chair, table, wardrobe), CAMPO-related BOTAS (de/fr/it/pl "countryside"/"wieś" for campo).
- Meaning-shifted: PLAZA/PUEBLO ("Platz"/"localité" wording), MANOS (five fingers), FAMILIA (grandparents), COMIDA (midday meal), HERMANA/HERMANO ("same parents"), MUÑECA ("toy in girl shape"), TRIGO/CASAS fine.
- Register/grammar worth a native check: PL "Przyjmować płyn" (BEBER), PL "Wieszak na ubrania" (PERCHA, close to the answer's meaning), PL "Okno wystawowe sklepu" (VITRINA), DE "Zum Vergnügen gemütlich gehen" (PASEAR), IT "Frutto viola con il nocciolo" (CIRUELA), FR "Devanture vitrée d'une boutique" (VITRINA), DE "Gegenstand, der beim Hineinblasen ertönt" (SILBATO), IT "Pulsante alla porta che fa suonare" (TIMBRE, awkward).
- Ambiguous in the target language: CAPITAL (city), CARTERA vs CARTERO (both mapped to bag/letter wording), CANTO ("voice with melody"), PUNTO ("small round sign").
