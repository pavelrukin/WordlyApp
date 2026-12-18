# План разработки: расширение языков для выхода на рынок ЕС

> task_slug: `expand-eu-languages` · режим: только план · дата: 2026-12-18
> Вход: `01-business-analysis.md`. Каталога `openspec/` нет, поэтому `tasks.md` не ведётся.
> Стек: Android, Kotlin, Compose, **Hilt**, Navigation3, DataStore. Код пишется в стиле проекта, Koin не вводим.

## Proposals

### 1. Первая волна: DE, FR, ES, IT, PL. Язык остаётся одной настройкой: интерфейс, словарь и клавиатура вместе, как сейчас
Состав языков в брифе не указан. Этот список взят из гипотезы BA (`[hypothesis]`, FR-1, открытые вопросы 1 и 2) по размеру рынков ЕС. Одна настройка повторяет текущую модель (`values/strings.xml:4`, `SettingsScreen.kt:238`).
**Why not сразу DE, FR, ES, IT, PL, PT, NL?** Основной объём работы это контент: словарь, подсказки и проверка носителем. Семь языков за раз почти в полтора раза увеличивают объём и риск ошибок в контенте, а код при этом одинаковый. PT и NL можно добавить следующей волной по тому же чек-листу.
Alternatives:
- 1a — DE, FR, ES, IT, PL, PT, NL сразу: больше охват, примерно +40% контента и ревью.
- 1b — только DE, FR, ES: самый быстрый выход, без Польши и Италии.
- 1c — разделить язык интерфейса и язык словаря: новая настройка, миграция DataStore и UI, это отдельная фича.

### 2. Буквы с диакритикой: отдельная клавиша только для самостоятельных букв алфавита, ударения нормализуются при подготовке словаря, слова с «ß» в словарь не берутся
Правила по языкам:
- **DE**: отдельные клавиши Ä, Ö, Ü. Слова с ß исключаются (это «STRASS», 6 символов после `uppercase()`, `GameViewModel.kt:182`).
- **ES**: отдельная клавиша Ñ. Á, É, Í, Ó, Ú, Ü сводятся к базовой гласной.
- **FR**: все диакритики (É, È, Ê, À, Ç, Œ…) сводятся к базовым буквам, слова с лигатурами исключаются.
- **IT**: À, È, É, Ì, Ò, Ù сводятся к базовым.
- **PL**: отдельные клавиши Ą, Ć, Ę, Ł, Ń, Ó, Ś, Ź, Ż.

Нормализацию делаем один раз при подготовке контента: в словаре хранится готовое слово в верхнем регистре. Подсказка пишется с правильной орфографией. Рантайм-нормализации нет, `GameEngine` и `ValidateWordUseCase` не меняются. Основание: BA, FR-6 и открытый вопрос 3 (`[inference]`).
**Why not отдельная клавиша для каждой буквы с диакритикой?** Во французском это около 13 дополнительных клавиш. Ряды не поместятся на ширине 320 dp (`Keyboard.kt:216`), а угадывать будет мучительно. Самостоятельные буквы (Ñ, Ł, Ä) носители воспринимают как другие буквы, поэтому их нормализация выглядела бы ошибкой.
Alternatives:
- 2a — клавиши для всех диакритик: максимальная орфографическая точность, перегруженная клавиатура в FR и PL.
- 2b — полная нормализация, включая Ñ, Ä и польские буквы: самая простая клавиатура, но носители увидят в этом ошибку.
- 2c — оставить ß и показывать её как «ẞ» (U+1E9E): слова с ß останутся в словаре, но такой клавиши нет на привычных раскладках.

### 3. Словари: около 100 слов с подсказкой на язык, черновик готовит dev-фаза, перед релизом обязательна проверка носителем
Слова подбираются так же, как в существующих словарях (`LocalWordRepository.kt:19,124,229`): частотные, 5 букв после нормализации, без нецензурных и чувствительных слов, потому что реклама имеет рейтинг G (`AdManagerImpl.kt:81`). Подсказки пишутся на том же языке. Списки не копируются из Wiktionary, Hunspell и подобных источников, поэтому вопрос лицензий (`[hypothesis]` в BA) не возникает. Проверка носителем вынесена в блокер релиза, а не в код.
**Why not взять готовые открытые списки слов?** Они идут под CC BY-SA, GPL или LGPL, и это требует атрибуции и юридической проверки. К тому же в них нет подсказок, а подсказки здесь главная часть контента.
Alternatives:
- 3a — открытый список с лицензией: больше слов, нужны атрибуция и юридическая проверка, подсказки всё равно писать.
- 3b — 300 и больше слов на язык: больше реиграбельности, в 3 раза больше контента и ревью.
- 3c — контент готовит заказчик: dev-фаза делает только каркас и тесты целостности.

### 4. Раскладки клавиатуры переносятся в `Language` как свойство `keyboardRows: List<String>`, а `Keyboard.kt` читает его вместо `when`
`core:model` это чистый Kotlin. Раскладка там нужна тесту целостности в `core:data`: проверить, что каждая буква каждого слова есть на клавиатуре своего языка (Story 3). Сейчас `core:data` не видит `core:ui`. Заодно уходит одно из мест, где список языков захардкожен (`Keyboard.kt:55-77`).
**Why not просто добавить ветки в `when` в `Keyboard.kt`?** Тогда тест «все буквы словаря есть на клавиатуре» придётся делать с дублированием раскладок в тесте или с новой зависимостью `core:ui` → `core:data`. Дубль раскладки в тесте рано или поздно разойдётся с настоящей.
Alternatives:
- 4a — дописать ветки в `when` в `Keyboard.kt`, а в тесте держать копию раскладок: минимальный дифф, риск расхождения.
- 4b — отдельный `object KeyboardLayouts` в `core:model`: то же, что предложение 4, но без правки enum.

### 5. Словари новых языков лежат в отдельных Kotlin-файлах по одному на язык (`core/data/.../repository/words/`); EN, RU и UK остаются в `LocalWordRepository.kt` без изменений
`LocalWordRepository` получает новые ветки в двух `when`, которые ссылаются на `internal val deWords: List<WordEntry>` и т.д. Контракт `WordRepository` не меняется.
**Why not дописать всё в `LocalWordRepository.kt`?** Файл вырастет с 363 до примерно 900 строк, и ревью контента по языкам станет неудобным. Переносить существующие словари без запроса не стоит: это правка соседнего кода.
Alternatives:
- 5a — всё в `LocalWordRepository.kt`: в одном месте, но файл огромный.
- 5b — JSON в `assets` с парсингом через kotlinx.serialization: меньше dex, но это новый паттерн, нужен I/O на диспатчере и тесты с Robolectric или assets.
- 5c — вынести в отдельные файлы и EN, RU, UK: единообразно, но лишний дифф.

### 6. Папка `core/ui/src/main/res/values/` становится английской (копия `values-en`); уведомления по-прежнему берут системную локаль
Это закрывает FR-7 и Story 4 без изменений в коде уведомлений. С `values-de` на немецкой системе напоминание будет на немецком, на неподдерживаемой системе на английском, а не на русском. Решение по BA FR-7 (`[inference]`) и открытому вопросу 6. `values-ru` уже содержит все 71 ключ, поэтому русские пользователи ничего не теряют.
**Why not ещё и перевести уведомления на язык, выбранный в приложении?** Нужны правки `DailyReminderWorker` и `MainActivity` (канал создаётся до того, как известен язык), и тогда имя канала будет переключаться между системным языком и языком приложения. Это отдельное изменение поведения, без него Story 4 тоже выполняется.
Alternatives:
- 6a — английский `values` плюс уведомления на языке приложения (`localizedContext` в worker): точнее, но затрагивает больше кода.
- 6b — ничего не менять: на немецкой системе без перевода будет русский fallback, а при пропущенном ключе в `values-xx` строка тоже окажется русской.

### 7. Названия языков в списке показываются эндонимами («Deutsch», «Français», «Polski»…): ключи `lang_*` один раз в `values/` с `translatable="false"`, строки `lang_*` удаляются из `values-en`, `values-ru`, `values-uk`; два дублирующихся `when` в `SettingsScreen.kt` сводятся в одну приватную функцию
Сейчас в EN показывается «Russian» и «Ukrainian», а в RU и UK эндонимы (`values-en/strings.xml:61-63`). При 8 языках принятый стандарт — эндоним: пользователь находит свой язык, даже если интерфейс на чужом. Удаление строк требует согласия (глобальный `CLAUDE.md`), поэтому оно вынесено сюда явно.
**Why not перевести названия на язык интерфейса в каждом файле?** Это 8 × 8 = 64 строки, которые легко рассинхронизировать. А человек с немецким интерфейсом, выбранным по ошибке, не найдёт «Русский» в виде «Russisch».
Alternatives:
- 7a — переводы названий в каждом `values-xx`: как сейчас в EN, 64 строки.
- 7b — эндонимы, но `lang_*` во всех файлах не трогать, только добавлять новые: без удаления, зато дублирование.

### 8. Экран настроек получает `verticalScroll`; номер версии идёт сразу за контентом, а не прижат к низу
При 8 языках раскрытый список занимает около 450 dp и на экране 320×640 dp не помещается (Story 2). `Spacer(Modifier.weight(1f))` (`SettingsScreen.kt:201`) в прокручиваемой колонке получает 0 высоты, поэтому версия поднимется под кнопку «Повторить обучение».
**Why not сохранить версию внизу через `BoxWithConstraints` + `heightIn(min = maxHeight)`?** Это ещё один уровень вложенности ради подписи с версией. Если это важно, переключиться легко.
Alternatives:
- 8a — `BoxWithConstraints` + `heightIn(min)`: версия остаётся внизу, когда контент помещается.
- 8b — ограничить высоту только списка языков (`heightIn(max)` + свой скролл): вложенный скролл, хуже на маленьких экранах.

### 9. Вне scope, отдельными задачами: GDPR-согласие (UMP/CMP), проверка догадки по словарю (`not_in_word_list`), локализация листинга Google Play и политики конфиденциальности
UMP это новая зависимость, изменение потока запуска рекламы и настройка сообщений в AdMob. Проверка по словарю это новый контракт репозитория и большие списки допустимых слов. Листинг делается в Play Console. Ответы на открытые вопросы BA 5, 8 и 9.
**Why not включить UMP сюда же?** Языки и рекламное согласие независимы, их можно выпускать по отдельности, а UMP меняет поток запуска рекламы и требует отдельного QA. Без CMP реклама в EEA продолжит работать, только в ограниченном режиме (Google AdMob Help 13554116), поэтому языки не блокируются.
Alternatives:
- 9a — включить UMP в эту задачу: один релиз «для ЕС», но scope и риск примерно вдвое больше.
- 9b — включить проверку по словарю: нужны списки допустимых слов на каждый язык, это тысячи слов.

## Решения без альтернатив (тело плана)

- **Автоопределение языка.** `Language.getSystemLanguage()` = `fromCode(Locale.getDefault().language)`. `fromCode` уже возвращает EN для неизвестного кода, а `Locale.language` региона не содержит, так что `de-AT` и `de-CH` дают DE. `getAppLocale(null)` в `LocalizationUtils.kt` использует `Language.getSystemLanguage().code` вместо `listOf("en","ru","uk")`. Список языков остаётся только в enum.
- **Демо-слово онбординга** для каждого языка: 5 букв, буквы на позициях 0, 2 и 3 разные и есть на клавиатуре языка (`TutorialExplanation.kt:67-77`). Черновик: DE `WORTE`, FR `LIVRE`, ES `LETRA`, IT `LIBRO`, PL `SŁOWA`.
- **Подпись ENTER** не длиннее 6 символов (12 sp, `maxLines = 1`, `Keyboard.kt:199-206`): DE `ENTER`, FR `ENTRÉE`, ES `ENVIAR`, IT `INVIO`, PL `ENTER`.
- **Раскладки** (черновик, сверяется с предложением 2):
  - DE: `QWERTZUIOPÜ` / `ASDFGHJKLÖÄ` / `YXCVBNM`
  - FR: `AZERTYUIOP` / `QSDFGHJKLM` / `WXCVBN`
  - ES: `QWERTYUIOP` / `ASDFGHJKLÑ` / `ZXCVBNM`
  - IT: `QWERTYUIOP` / `ASDFGHJKL` / `ZXCVBNM`
  - PL: `QWERTYUIOP` / `ASDFGHJKLŁ` / `ZXCVBNM` / `ĄĆĘŃÓŚŹŻ`. Последний ряд получает ENTER и DEL, это уже работает для любого числа рядов (`Keyboard.kt:102-138`). Итого 4 ряда, см. риски.
- **Версионирование и релизный workflow** не трогаем. `app/build.gradle.kts` меняется только в `localeFilters`.

## Files to create

| Путь | Назначение |
|---|---|
| `core/ui/src/main/res/values-de/strings.xml` | 71 ключ на немецком (без `lang_*`, если предложение 7 принято) |
| `core/ui/src/main/res/values-fr/strings.xml` | то же, французский |
| `core/ui/src/main/res/values-es/strings.xml` | то же, испанский |
| `core/ui/src/main/res/values-it/strings.xml` | то же, итальянский |
| `core/ui/src/main/res/values-pl/strings.xml` | то же, польский |
| `core/data/src/main/kotlin/com/rukinpavel/wordlyapp/core/data/repository/words/GermanWords.kt` | `internal val deWords: List<WordEntry>`, около 100 записей |
| `.../repository/words/FrenchWords.kt` | `frWords` |
| `.../repository/words/SpanishWords.kt` | `esWords` |
| `.../repository/words/ItalianWords.kt` | `itWords` |
| `.../repository/words/PolishWords.kt` | `plWords` |
| `core/model/src/test/kotlin/com/rukinpavel/wordlyapp/core/model/LanguageTest.kt` | `fromCode` (известный, неизвестный и пустой код), `getSystemLanguage` с `Locale.setDefault` для `de`, `de-CH`, `hu` → EN (с восстановлением локали в `@After`), уникальность кодов, в каждой раскладке нет дублей букв |
| `core/data/src/test/kotlin/com/rukinpavel/wordlyapp/core/data/repository/LocalWordRepositoryTest.kt` | для каждого `Language`: словарь не пуст, все слова длиной 5 и `word == word.uppercase()` (ловит ß и строчные), нет дублей, каждая буква есть в `language.keyboardRows`, подсказки не пустые, `getHint(getRandomWord(l), l) != null` |

## Files to modify

| Путь | Что меняется и зачем |
|---|---|
| `core/model/src/main/kotlin/.../core/model/Language.kt` | Новые значения `DE("de")`, `FR("fr")`, `ES("es")`, `IT("it")`, `PL("pl")`; свойство `keyboardRows: List<String>` (предложение 4); `getSystemLanguage()` через `fromCode` |
| `core/model/build.gradle.kts` | `testImplementation(libs.junit)` по образцу `core/domain/build.gradle.kts:11`, нужно для `LanguageTest` |
| `core/ui/src/main/kotlin/.../core/ui/Keyboard.kt` | `val rows = language.keyboardRows.map { it.toList() }` вместо `when`; дополнительное `@Preview` 320 dp для самой широкой раскладки (DE) и самой высокой (PL) |
| `core/ui/src/main/kotlin/.../core/ui/LocalizationUtils.kt` | `getAppLocale(null)` → `Locale.forLanguageTag(Language.getSystemLanguage().code)` |
| `core/ui/src/main/res/values/strings.xml` | Контент заменяется английским из `values-en`; `lang_*` для всех 8 языков в виде эндонимов с `translatable="false"` (предложения 6 и 7) |
| `core/ui/src/main/res/values-en/strings.xml`, `values-ru/strings.xml`, `values-uk/strings.xml` | Удаляются строки `lang_en/ru/uk` (только если принято предложение 7) |
| `core/data/src/main/kotlin/.../repository/LocalWordRepository.kt` | Ветки `DE/FR/ES/IT/PL` в двух `when` (`:337-341`, `:355-359`). Существующие списки не трогаем |
| `feature/settings/impl/src/main/kotlin/.../presentation/SettingsScreen.kt` | Два `when` (`:242-246`, `:543-548`) заменяются вызовом одной приватной `@StringRes fun languageNameRes(language: Language): Int` с исчерпывающим `when` по 8 языкам; `Modifier.verticalScroll(rememberScrollState())` на колонке (`:145-152`) (предложение 8) |
| `app/build.gradle.kts` | `localeFilters += listOf("en", "ru", "uk", "de", "fr", "es", "it", "pl")` (`:24`) |
| `app/src/main/res/xml/locales_config.xml` | `<locale android:name="de|fr|es|it|pl"/>` |
| `feature/game/src/test/kotlin/.../GameViewModelTest.kt` | Новый кейс: смена `languageFlow` с EN на DE перезапускает партию с немецким словом (по образцу теста EN → RU, `:117-142`) |
| `feature/settings/impl/src/test/kotlin/.../SettingsViewModelTest.kt` | Кейс: `OnLanguageChange(Language.PL)` вызывает `updateLanguage(Language.PL)` |

Не меняются: `WordRepository`, `GameEngine`, `ValidateWordUseCase`, `UserPreferencesRepositoryImpl`, `GameViewModel`, `NotificationHelper`, `DailyReminderWorker`, `MainActivity`, `AndroidManifest.xml`, версии в `libs.versions.toml`.

## Порядок реализации и зависимости

1. **`core:model`**: enum, `keyboardRows`, `getSystemLanguage`, зависимость junit, `LanguageTest`. После этого компилятор покажет все исчерпывающие `when` (`LocalWordRepository`, `SettingsScreen`, `Keyboard`), и шаги 2–4 обязательны, чтобы сборка прошла.
2. **`core:ui` код**: `Keyboard.kt` на `keyboardRows`, `LocalizationUtils.getAppLocale`.
3. **`core:ui` ресурсы**: английский `values`, эндонимы, пять новых `values-xx`. Проверка полноты: 71 ключ в каждом файле (без `lang_*`, если они вынесены).
4. **`core:data`**: пять файлов словарей, ветки в `LocalWordRepository`, `LocalWordRepositoryTest`. Тест проверяет словари на соответствие раскладкам из шага 1, поэтому ошибки предложения 2 ловятся здесь.
5. **`feature:settings`**: `languageNameRes`, прокрутка, тест ViewModel.
6. **`feature:game`**: тест смены языка.
7. **`app`**: `localeFilters`, `locales_config.xml`. Без этого шага ресурсы `values-de` и других вырежутся из сборки.
8. **Проверка**: `./gradlew test`, `./gradlew ktlintCheck`, `./gradlew :core:ui:lintDebug` (MissingTranslation, ExtraTranslation), сборка `:app:assembleDebug`. Вручную на эмуляторе 320×640 dp: настройки, онбординг и игра на DE и PL.

## Convention skills

(none)

## Contract for frontend

No frontend contract

## Risks and edge cases

- **Качество контента — главный риск.** Черновики словарей и переводов от dev-фазы нельзя выпускать без проверки носителем: опечатки, редкие слова, двусмысленные подсказки, неуместная для рейтинга G лексика. Это блокер релиза, а не мержа.
- **Высота клавиатуры PL (4 ряда)** добавляет около 64 dp. На экране 640 dp игровое поле может сжаться или обрезаться. Нужна ручная проверка. Если не помещается, запасной вариант: убрать из PL раскладки Q, V, X (в польских словах их нет) и распределить польские буквы по трём рядам.
- **Ширина рядов DE (11 клавиш)** на 320 dp: клавиша около 25 dp. Кликабельно, но тесно. Проверяется превью.
- **ß и `uppercase()`**: тест `word == word.uppercase()` и длина 5 гарантируют, что такие слова в словарь не попадут.
- **Смена `values/` на английский** меняет fallback для систем вне списка: `be`, `kk` и другие локали СНГ раньше получали русские уведомления, теперь получат английские. Внутри приложения они и так видели английский (`getAppLocale` → EN).
- **Пропущенный ключ в `values-xx`** теперь падает в английский, а не в русский. Это всё равно проверяется через lint `MissingTranslation`.
- **Даунгрейд версии**: код `de` в DataStore у старой сборки превратится в EN (`Language.kt:10`). Это безопасно. В `SavedStateHandle` при восстановлении `valueOf("DE")` в старой версии поймается `catch` → EN (`GameViewModel.kt:112-116`).
- **Per-app locale из системных настроек и язык в DataStore не синхронизированы** (`AndroidManifest.xml:35-42`, `MainActivity.kt:138-149`). Это существующее поведение. Пять новых языков в `locales_config` делают его заметнее, но в scope оно не входит. Отметить для QA.
- **Размер APK**: language split выключен (`app/build.gradle.kts:27-31`), около 500 записей словарей и 5 наборов строк войдут в каждую установку. Это десятки КБ, приемлемо.
- **Прокрутка настроек**: `AnimatedVisibility` со списком языков внутри `verticalScroll` проверить вручную на плавность и на то, что раскрытый список виден целиком.
- **Turkish-like `uppercase`**: Kotlin `String.uppercase()` использует `Locale.ROOT`, для DE, FR, ES, IT, PL проблемы нет.
