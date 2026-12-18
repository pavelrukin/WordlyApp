# Dictionary content batch: FR and ES

## Counts (after append)

| Language | 5 letters (existing) | 6 letters | 7 letters |
|----------|----------------------|-----------|-----------|
| fr.json  | 103                  | 115       | 111       |
| es.json  | 102                  | 110       | 110       |

Existing lines are unchanged except that the former last 5-letter line of each file gained a trailing comma (JSON requirement). Each new block (6, then 7) is sorted alphabetically.

## Validation

A throwaway Node script (kept in the scratchpad, not in the repo) checked, for both files: valid JSON, `version` and `language` intact, counts per length, uppercase, uniqueness within the file, letters only from the Language.kt keyboard rows, non-blank hint, hint length at most 60 characters, and hint not containing the word (case-insensitive). Result: no errors. Gradle was not run, as instructed.

## Hint changes to existing lines

None in this batch (the MOUNT and НИТКА changes belong to the en and uk batches).

## Conventions applied

- FR: no accents in words (ECOLE style); hints keep normal French accents.
- ES: no accents except Ñ (BAÑERA-style words like CABAÑA, MUÑECA, PIÑATA, MONTAÑA, REBAÑO are kept; Ñ is on the ES keyboard); hints keep normal Spanish accents.
- Some candidate words were dropped during trimming (body terms, fire, doubtful meanings) to land near 110 per block.

## Entries flagged for the native reviewer

FR:
- SOURIS: also the computer device; hint points to the animal only.
- JOUEUR, COPAIN, BARQUE, NAVIRE, OURSON: hints are loose or near-synonyms of other entries (NAVIRE vs BATEAU, OURSON hint is indirect).
- MONTRE and HORLOGE hints are close to each other; MONTRE hint is generic ("Petit appareil qui donne l'heure").
- MARCHER and VOYAGE: hints plain, check for naturalness.
- HORAIRE: hint mentions "trains", fine for the test, but may read as too specific.
- COMETE, MARRON (colour vs chestnut): marron hint covers the colour only.

ES:
- PINTAR, PINTOR, PINTURA: three related words; possible overlap for players.
- PLATANO and BANANA: same fruit, hints nearly identical in meaning; consider dropping one.
- MAESTRA, HERMANA, HERMANO, ABUELA: gendered hints; confirm acceptable.
- MEDICO, JUGADOR, TURISTA, VIAJERO: person-noun hints are generic.
- MUÑECA: also "wrist"; hint covers the toy only.
- CHALET, CAMARA, TIMBRE: regional/meaning variants; hints chosen for the common sense.
- TARJETA and MENSAJE: hints reference each other loosely.
- ESPUMA, FOGATA-free list: no fire entries were kept.

Total flagged: about 25 (soft flags, none failing the validator).
