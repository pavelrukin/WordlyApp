# Wave 2 hint translations: ru.json

File: `core/data/src/main/assets/words/ru.json` (324 entries). Added de, es, fr, it, pl (in that order) after the existing en and uk keys on each entry line. Word, hint, existing translations, header, layout and LF line endings are unchanged.

## Counts

| Language | Strings |
|----------|---------|
| de | 324 |
| es | 324 |
| fr | 324 |
| it | 324 |
| pl | 324 |

Total: 1620 new strings. Existing en and uk: 324 each.

## Validation (Node script, no Gradle)

Result: 0 errors. Checked:
- valid JSON; version and language unchanged;
- every word, hint and pre-existing translation identical to git HEAD;
- every entry has exactly the keys en, uk, de, es, fr, it, pl, in that order;
- values non-blank, trimmed, at most 60 characters, no control characters or markup;
- no value contains the entry's word (case-insensitive);
- no CR characters in the file (LF, as in HEAD).

## Flagged for the native reviewer (6)

- ВЕПРЬ: the Russian hint is essentially the answer ("wild boar"). The translations avoid the word and describe "wild pig with tusks"; fr "Porc sauvage aux grandes défenses" and it "Maiale selvatico..." come close to the answer equivalent.
- БАТАТ: translations use "sweet tuber vegetable with orange flesh", not "sweet potato", to avoid giving away the answer; check wording (pl and de especially).
- БРОНЬ: two meanings (reservation or metal protection); the translations keep both.
- ЧЕМОДАН: "big bag for trip things" is loose in es ("Gran bolso") and fr ("Grand bagage"); a native speaker may prefer a different phrasing.
- ВОЛОК, БАКЕН, АСПИД, БАРИН: rare or historical Russian terms; the translations are descriptive and may read slightly stilted.
- ГРЕЧКА: de, es, fr, it and pl describe it as "brown grain/cereal for porridge"; buckwheat itself is not named.
