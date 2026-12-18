# Hint translations: uk.json (wave 1: en, ru)

- File: core/data/src/main/assets/words/uk.json, 323 entries, each with `translations` keys `en`, `ru` (in that order). 323 EN + 323 RU strings.
- Validator (throwaway script in scratchpad `uk/validate.mjs`): valid JSON; version/language intact; all words and hints identical to git HEAD; exact keys `en,ru`; non-blank; <= 60 characters; no occurrence of the word (case-insensitive); LF endings, line count unchanged. Result: 0 violations.
- One leak found and fixed: ПОНЧИК (RU "пончик" contained the word), reworded to "лакомство".

## Entries for native review
- Weak or loose renderings (original hint is itself loose): ЗАМОК, КАНАЛ, ЛАСКА, САЛОН, МІСЯЦЬ, ПЕРЕЦЬ (double meanings kept in both languages).
- Close to the answer in the target language (EN): ЗАМОК ("fortress"), ВІТРИЛО (no "sail"), ГЛЕЧИК ("clay vessel"), ТРАМВАЙ ("rails"); acceptable, no direct equivalent used.
- RU shares roots with the UK word: БІЛКА/ЯЛИНКА/ШКОЛЯР/КАЛЮЖА hints avoid the RU equivalent, but "рыжий пушистый зверёк", "лужица" in КАЛЮЖА RU are close; reviewer should confirm.
- Reworded to fit meaning: БАТАРЕЯ, КЕНГУРУ, МУРАХА RU ("в лесу" kept from original), БІНОКЛЬ RU ("для дали").
- Meaning unsure: ТРАКТ, МАЙДАН (kept as "long road or route", "large open square").
