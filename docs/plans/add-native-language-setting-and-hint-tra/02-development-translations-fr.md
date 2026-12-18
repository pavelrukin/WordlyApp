# Hint translations: fr.json (wave 1)

File: `core/data/src/main/assets/words/fr.json`. Targets: `en`, `ru`, `uk` (key order en, ru, uk).

## Counts
- Entries: 329 (all translated). Translation strings: 987 (329 x 3).
- Validator (throwaway Node script, not committed): valid JSON, version/language and all 329 words and hints identical to `git HEAD`, exact keys `en,ru,uk` per entry, values non-blank, <= 60 characters, no answer-word substring (case-insensitive), LF only. Result: 0 problems.
- Gradle was not run (parallel agents).

## Method notes
- Answer-equivalent leaks were avoided on purpose in all three languages (for example CADRE not "frame/рамка", FILET not "net/сеть", PLATEAU not "tray/поднос", TIROIR not "drawer/ящик", PEINTRE not "painter/художник", VITESSE not "speed/скорость", MARMITE not "кастрюля").
- Original hint meaning is kept; a few were reworded to dodge the answer's translation.

## Weak, ambiguous or possibly leaking (for the native reviewer)
- CADRE ru/uk: "Обрамление по краям картины" is stilted (original "bordure"); no natural word without the leak "рамка".
- CARTE ru/uk: "листок/аркуш ... ориентирования" is vague; original covers both playing card and map.
- JOUER ru/uk: "Развлекаться с помощью игры" shares the root with "играть".
- CERCLE ru/uk: "Форма без углов, как колесо" is loose (avoids "круг").
- TIROIR ru/uk: "Выдвижная секция стола или комода" is a paraphrase, not a natural definition.
- TABLEAU ru/uk: "Живопись в раме на стене" (original "Peinture encadrée au mur"); the word "рамка/рама" appears, which is the CADRE answer in ru/uk (a different entry, harmless).
- NAVIRE ru/uk: "морское судно" is a near-synonym of the answer "корабль".
- PEINTRE ru/uk: "Мастер, создающий картины кистями" is awkward.
- PISCINE ru/uk/en: "large tank/ёмкость с водой" is a paraphrase to avoid "pool/бассейн".
- PLATEAU ru/uk: "плоская ёмкость для переноски стаканов" is a paraphrase to avoid "поднос".
- PORTAIL ru/uk: "Широкий вход в сад" does not convey that it is a gate.
- SENTIER ru/uk: "Узкий путь в лесу" paraphrases "тропа".
- MARMITE ru/uk: "ёмкость для варки супа" is a paraphrase to avoid "кастрюля".
- BLOUSON ru/uk/en: "short outer garment" is vaguer than the original "Veste courte" (avoids "jacket/куртка").
- BISCUIT ru/uk: "выпечка" instead of "печенье" (leak avoidance); weaker.
- DOSSIER ru/uk/en: "Обложка/cover that holds documents" is loose (original "Chemise" = folder).
- OUVRIER en: "manual labor on a building site"; ru/uk "физическим трудом" avoids "рабочий".
- TRAVAIL ru/uk: "Занятие, приносящее средства к существованию" is stilted.
- CLAVIER ru/uk: "клавиш" is close to the answer "клавиатура" (not a substring, but a shared root).
- GUITARE en/ru/uk: "strum" versus "перебирают струны" is not identical in meaning.
- CRAPAUD ru/uk: "Родственник лягушки" / "Родич жаби"; in Ukrainian "жаба" can mean the toad itself, so the hint may give the answer away.
- ROUES ru/uk: "Благодаря им автомобиль едет" is more abstract than the original.
- ROUTE en/ru/uk: "A path for cars" vs "Путь для автомобилей" is loose (road).
- BAGAGES, CAMPING, SIFFLET, SPIRALE: slight paraphrase, acceptable.
- VOYELLE ru/uk: uses Latin letters "A, E, I, O" as in the original French (the Cyrillic alphabet would differ).
- Possible obvious-equivalent hits to check: PATTE ("Нога животного" fine), QUEUE (no "tail/хвост"), COMETE ru/uk uses "хвостом" (not the answer).

Flagged entries: about 25 (listed above).
