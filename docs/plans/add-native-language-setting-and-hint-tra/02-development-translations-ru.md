# Hint translations: ru.json (targets: en, uk)

## Counts
- Entries: 324 (5-, 6- and 7-letter blocks, order unchanged).
- Translation strings: 324 en + 324 uk = 648.
- Validator (throwaway Node script, outside the repo): valid JSON, LF endings, version/language and every word/hint identical to `git show HEAD`, keys exactly `en`, `uk` in that order, non-blank, at most 60 characters, answer word not contained (case-insensitive). Result: 0 violations.

## Entries for the native reviewer
Possible answer leaks through an obvious target-language equivalent (the word itself is not contained):
- ВЕПРЬ: uk "Дикий кабан" (the hint itself says this), en "A tusked wild pig".
- БАТАТ: uk "Солодка картопля" (mirrors the hint), en reworded to "A sweet root vegetable, similar to a potato".
- БИТВА, КАРМАН, КАРТИНА, ДЕРЕВНЯ, СВЕЧКА: reworded so the direct equivalent (battle, pocket, picture, village, candle) does not appear.
- ГУСЕНОК, КОТЕНОК, ТЕЛЕНОК, ЯГНЕНОК: "baby/young of X" is close to the answer meaning by design (same as the original hint).
- ПРИЧАЛ / ВОДОПАД / ПАЛАТКА: en wording avoids "pier", "waterfall", "tent".

Weak or ambiguous meaning:
- БАРИН, АСПИД, ВОЛОК, БАКЕН, БАБКА (colloquial), АНТИК: archaic or niche terms, check register.
- БРОНЬ, ВЫЗОВ, ГРАНЬ: two-meaning hints, both senses kept.
- КОСМОС, КОНФЕТА, КАЧЕЛИ: reworded ("sweet treat", "rocking back and forth") to avoid the equivalent.
- uk "Дикий кабан", "Бура крупа" (ГРЕЧКА), "Ласощі" (КОНФЕТА): check naturalness.
- Cases where uk shares a word with the ru answer were avoided; no entry needed more than rewording to pass.
