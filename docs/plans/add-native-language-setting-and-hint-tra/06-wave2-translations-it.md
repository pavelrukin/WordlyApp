# Wave 2 hint translations: Italian dictionary (it.json)

File: `core/data/src/main/assets/words/it.json`

## Counts
- Entries: 373, all processed.
- Added per target language: de 373, es 373, fr 373, pl 373 (it is the file's own language, so it is skipped). That is 1492 new strings.
- Key order per entry: en, ru, uk (existing), then de, es, fr, pl.
- Existing word, hint, wave-1 translations, version and language are unchanged. The layout is one entry per line, as before.

## Validation (Node script, no Gradle)
- Valid JSON.
- Version and language unchanged.
- Every word, hint and pre-existing translation is identical to git HEAD.
- Every entry has exactly the keys en, ru, uk, de, es, fr, pl.
- All values are non-blank and at most 60 characters.
- No value contains the entry's word, compared case-insensitively.
- Result: OK. The first run found one over-length string (GIOSTRA de, 64 characters). It was shortened and the script was re-run.

## Flagged for the native reviewer
Possible answer leaks: none found by the substring check. The entries below are the ones I would review by eye.

Reworded for meaning (hints that are tied to Italian wording):
- PIANETA: "Die Erde oder der Mars" and its equivalents. The Italian hint itself is only an example.
- CLASSE, COLORE, NUMERO, ORARIO: close cognates exist in es and fr but are not used in the strings.
- MAMMA: de "Die weibliche Elternperson" and pl/fr "the woman who gave birth to us" are paraphrases, not literal translations.
- VESTITO: fr "Habit que l'on porte" and es "Prenda que se lleva puesta" avoid the cognate of the answer.
- GIOSTRA: de was cut down to "Dreht sich, mit Pferdchen im Vergnügungspark" to fit 60 characters. It is a little terse.
- PIANTA, PIANO: the generic de/fr/es words for these are not used in the strings.

Weak or ambiguous fits:
- PRIMA ("Il contrario di dopo"): the translations use "danach" / "después" / "après" / "potem" as the contrast word.
- BRAVO: the praise word is rendered as a description ("Das sagt man, wenn jemand etwas gut macht").
- NIPOTE ("Figlio del figlio, per il nonno"): the translations keep the grandfather's point of view, which sounds a bit stiff in de and pl.
- VINCERE: pl "Zająć pierwsze miejsce w zawodach" is a looser rendering of "arrive first".
- SCOOTER: de/es/fr/pl describe "small motorbike with a footboard" without naming the vehicle, to avoid the leak.
- ZEBRA, TIGRE, MUSEO, MAGIA, RADIO, PIZZA, PASTA, BANDA, DANZA: the target-language hints do not use the answer's cognate, but the answer is easy to guess in es and fr.
- Wordplay and onomatopoeia: ANATRA ("qua qua" becomes "quak" / "cuac" / "coin-coin" / "kwa"), CAMPANA ("din don" becomes "Bim-Bam" / "din don" / "ding dong" / "bim-bam").

Flagged entries total: 21 (the list above).
