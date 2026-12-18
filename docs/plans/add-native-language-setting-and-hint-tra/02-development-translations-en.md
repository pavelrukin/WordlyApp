# Hint translations: en.json (ru, uk)

## Result
- File: `core/data/src/main/assets/words/en.json`; 329 entries, each with `"translations": { "ru": ..., "uk": ... }` (658 strings: 329 ru, 329 uk).
- Validator (throwaway Node script in the scratchpad `en/` folder): valid JSON, version/language unchanged, all words and hints identical to `git show HEAD:` and in the same order, keys exactly `ru,uk` in that order, values non-blank, at most 60 characters, no case-insensitive occurrence of the word. Result: OK, 0 violations.
- Line count unchanged (335), one entry per line, working-tree line endings preserved (the checkout uses CRLF like the other dictionaries; the index is LF).
- Gradle was not run.

## Entries for the native reviewer
Latin-script leaks cannot occur in RU/UK, so the risk is a near-equivalent of the answer inside the translation:
- Hint sense kept ambiguous on purpose (as in the original): BLOCK, BOARD, BREAK, CLEAR, LIGHT, MARCH, MODEL, MOUSE, ORANGE, LEVEL, MOUNT.
- Mild leak risk (the translation is close to the target-language word for the answer): ANGEL ("Небесное крылатое существо" is fine), CENTURY ("Сто лет"/"Сто років"), PICTURE ("Фотография или живопись"), CHAPTER ("Одна часть книги"), CAPTAIN ("Руководитель корабля или команды"), HUMAN ("Личность; представитель нашего вида"), EXACT, BASIC.
- Reworded because the literal translation would give the answer or be too long: BALANCE, BATTERY ("Хранит энергию..."), PLANET, HIGHWAY, LIGHT, METAL, MOUSE, FIREFLY, HOLIDAY, PEACOCK, COCONUT, SNOWMAN.
- Wording to check for naturalness: HAIRCUT (hint is a joke "get shorter locks"), GLASSES, GUITAR ("по которому бренчат"/"награють"), FRIEND (UK), ADULT (UK "Повністю вирослий чоловік чи жінка"), CARAMEL, DOLPHIN, SALMON, TURKEY (Thanksgiving rendered as "День благодарения"/"День подяки"), PUMPKIN (Halloween rendered as "Хэллоуин"/"Гелловін").
- Spelling: UK uses the ASCII apostrophe (e.g. "п'ють", "комп'ютер", "в'язана"); RU uses "ё" only where standard.
