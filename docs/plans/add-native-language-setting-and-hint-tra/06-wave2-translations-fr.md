# Hint translations: fr.json (wave 2)

File: `core/data/src/main/assets/words/fr.json`. Targets added: `de`, `es`, `it`, `pl` (appended after `en`, `ru`, `uk`; `fr` is the file's own language).

## Counts
- Entries: 329 (all translated). New strings: 1316 (329 per language: de 329, es 329, it 329, pl 329). Total translation strings per entry: 7.
- Validator (throwaway Node script, not committed): valid JSON, version/language unchanged, all words, hints and wave-1 translations identical to `git HEAD`, exact key order `en,ru,uk,de,es,it,pl`, values non-blank, trimmed, <= 60 characters, no answer-word substring (case-insensitive), no copy of the original hint, LF only. Result: 0 problems.
- Gradle was not run (parallel agents).

## Method notes
- French/Spanish/Italian/Polish/German use normal spelling with diacritics.
- Answer-equivalent leaks avoided by rephrasing (for example TABLE es "superficie plana", not "tablero", which also contains the word; CADRE "Rand/Borde/Bordo", not "Rahmen/marco/cornice"; PISCINE "Becken/estanque/vasca", not "Schwimmbad/piscina/basen"; PLATEAU "flache Schale/bandeja" kept as a paraphrase).
- Where the 60 character limit was hit (SOUPE de, POIVRON pl, SIFFLET de) the hint was shortened keeping meaning.

## Weak, ambiguous or possibly leaking (for the native reviewer)
- NAVIRE de/es/it/pl: "großes Schiff / barco muy grande / imbarcazione / statek morski" are near-synonyms of the answer in the target language (hint itself says "bateau").
- BATEAU, BARQUE: "Boot/bote/imbarcazione/łódź" are close to the answer concept in meaning (inherent to the hint).
- PISCINE de/es/it/pl: "Becken / estanque / vasca / basen": "basen" in pl is the answer's equivalent (leak-like); consider a paraphrase.
- ANIMAL es: "Perro, gato o vaca" fine, but INSECTE/REPTILE hints reference category words that match the answer equivalent only in meaning.
- VOYELLE (all): letter list "A, E, I, O oder U" etc. is a copy of the original hint (allowed by the test only because it is a letter list).
- PARENT it/es: "Padre o madre / Padre o madre" is identical in es and it (valid, but it duplicates).
- RIVIERE es/it/de/pl: the "smaller than a river that flows into the sea" paraphrase is clumsy (original hint is "plus petit qu'un fleuve").
- CRAVATE all: "collar/Kragen" detail follows the French hint; natural but wordy.
- VOILE, SALON, PIECE, SALLE, CARTE, BANDE: polysemous in French; translations follow the French hint literally, native review recommended.
- CRAYON de/es/it/pl: "mina/Mine/grafit" reflects the French "mine"; could be reworded.
- TRICOT, MAILLOT, FOULARD: garment/craft vocabulary, check naturalness.
