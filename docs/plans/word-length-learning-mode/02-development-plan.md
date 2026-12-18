# План разработки: слова длиной 5-7 букв, подсказка на родном языке, стабильный фон и анимации

> task_slug: `word-length-learning-mode` · режим: только план · дата: 2026-12-18 · рабочая ветка сейчас `feature/add-eu-languages`
> Вход: `01-business-analysis.md` (этот прогон), `_brief.md`, `docs/plans/add-eu-languages/02-development-plan.md`. Каталога `openspec/` нет, `tasks.md` не ведётся.
> Стек: Android, Kotlin, Compose, **Hilt**, Navigation3, DataStore Preferences, kotlinx.serialization. Koin не вводится. Новые зависимости не нужны.
> Convention skills на реализации: нет (список пуст). Для шага A используется проектный скилл `.agent/skills/android-cli/SKILL.md` (эмулятор, `android run`, `android screen capture`, `android layout`).

## Перепроверенные факты, на которые опирается план

- `GameViewModel` хранит длину 5 в шести местах: `saveStateToHandle` (`CharArray(30)`, циклы `0 until 6`/`0 until 5`, индекс `r * 5 + c`, `:90-99`), `restoreStateFromHandle` (`List(6) { List(5) }`, `:138-150`), `pickHintIndex(5, …)` (`:236`), `5 - revealedHints.size` (`:306`), `List(5)` (`:329`), `val wordLength = 5` (`:350`). Плюс `currentRow == 5` как последняя попытка (`:386`) и `List(6) { List(5) }` по умолчанию в `GameContract.kt:15`.
- `ValidateWordUseCase` проверяет только длину (`word.length == 5`), по словарю не проверяет (`ValidateWordUseCase.kt:8`). Строка `not_in_word_list` при этом никогда не покажется для слова правильной длины. Это существующее поведение, план его не меняет.
- `GameEngine.pickHintIndex(wordLength, …)` и `buildFullGuess(…, wordLength)` уже параметризованы. `WordGrid` берёт длину из доски (`GameScreen.kt:360`).
- **После смерти процесса подсказка-определение пропадает.** `restoreStateFromHandle` не сохраняет и не перезагружает `wordHint`, а поток языка не вызывает `resetGame`, потому что `targetWord` уже восстановлен (`GameViewModel.kt:57,162-172`). Это существующий дефект рядом с задачей (см. предложение 9).
- `WordRepository` имеет метод с реализацией по умолчанию `getHint(...) = null` (`WordRepository.kt:7`). Этот же приём подходит для нового метода перевода.
- `WordEntryDto(word, hint)` и `ignoreUnknownKeys = true` (`WordDictionary.kt:6-12`). Тест парсера сравнивает с `WordEntry("WORTE", "h")` при `"translations": {}` (`WordDictionaryTest.kt:75-81`). Если у `WordEntry.translations` значение по умолчанию `emptyMap()`, тест остаётся зелёным без правок.
- Фон рисуется дважды: `WordlyTheme` → `FloralBackground` (`Theme.kt:67`) и `GameScreen` → свой `FloralBackground` (`GameScreen.kt:117`). Других вызовов `FloralBackground(` в коде нет. `Scaffold` игры и `TopAppBar` уже прозрачные (`GameScreen.kt:119,156`), у Настроек `Scaffold` берёт `colorScheme.background = Color.Transparent` (`Theme.kt:31,41`). Если убрать второй фон, игра покажет фон темы без других правок.
- Анимированные цвета и углы в `FloralBackground` читаются только внутри лямбды `Canvas` (делегат `by` читается при обращении), поэтому фон перерисовывается без рекомпозиции. Причина «пересборки» не в этом, а в том, что `rememberInfiniteTransition` начинает с фазы 0 при каждом входе в композицию.
- `LetterTile` передаёт `scale` в `Modifier.scale(...)` (`LetterTile.kt:72`): значение читается в композиции, плитка рекомпозируется на каждом кадре пружины. В `KeyItem` уже сделано правильно, через `graphicsLayer { }` (`Keyboard.kt:178-181`).
- `material-icons-extended` подключён (`libs.versions.toml:86`, используются `Lightbulb`, `AutoAwesome`). Иконка `Icons.Default.Translate` доступна без новых зависимостей.
- `localizedString(id, vararg args)` есть (`LocalizationUtils.kt:61-64`). Паритет ключей `values-*` проверяет `UiResourcesTest.kt:24-30`.
- Новые члены `AppPreferencesRepository` требуют стабов `every { … }` в `GameViewModelTest.kt:42-47` и `SettingsViewModelTest.kt:29-32` (оба на `mockk()` без `relaxed`).
- `android` CLI не умеет записывать экран, а `android layout` отдаёт дерево view/semantics, где `Canvas` без семантики не виден. Для Story 5 нужны `adb shell screenrecord` и Layout Inspector (см. «Риски»).

## Proposals

### 1. Перевод показывается по нажатию на карточку-определение над сеткой. Карточка переключается между оригиналом и переводом, это бесплатно. Лампочка остаётся открытием буквы за счётчик. Само загаданное слово не переводится
Закрывает открытый вопрос 1 BA. В карточке справа маленькая иконка `Icons.Default.Translate`, карточка кликабельна (`Role.Button`, `onClickLabel` из ресурсов, высота не меньше 48 dp). За раз показывается один текст: оригинал или перевод. Поэтому высота карточки не растёт, и расчёт FR-6 (клетка ≥ 28 dp на 320x640 с PL) остаётся в силе. Для каждого нового слова карточка снова показывает оригинал. Флаг показа сохраняется в `SavedStateHandle`, поэтому поворот и смерть процесса его не сбрасывают. Если перевода нет или родной язык совпадает с языком словаря, иконки нет, карточка не кликабельна и выглядит как сейчас.
**Почему не лампочка с переводом за счётчик (1b)?** Тогда перевод становится платным, а это и есть смысл режима изучения языка. Пользователь пишет «при нажатии на hint», а в UI «hint» выглядит как карточка с текстом. Лампочка подписана как «открыть одну букву» (`values-ru/strings.xml:50`).
Alternatives:
- 1a — карточка показывает оригинал и перевод одновременно, двумя строками: не нужно нажимать, но на 320x640 с PL клетка падает ниже 28 dp (расчёт BA FR-6).
- 1b — лампочка показывает перевод и тратит счётчик: перевод монетизируется, открытие буквы придётся переносить на другую кнопку.
- 1c — дополнительно перевод самого слова в диалоге конца игры («APFEL — яблоко»): обучающий эффект сильнее, но нужен второй слой контента (`wordTranslations`) и ещё ~6 000 строк.

### 2. «Родной язык» — отдельная настройка: один из 8 языков или «Выключено». Язык UI по-прежнему совпадает с языком словаря (D4 сохраняется). Если настройка не задана, родным считается системный язык
Закрывает первую половину открытого вопроса 2 (FR-4 помечен `[inference]`). DataStore: новый ключ `native_language` (строка). Нет значения → `Language.getSystemLanguage()`. Значение `"off"` → выключено. Иначе `Language.fromCode`. Домен видит `Flow<Language?>`, где `null` означает «выключено». Миграция не нужна: отсутствующий ключ даёт значение по умолчанию, как у `hint_count` (`UserPreferencesRepositoryImpl.kt:54-56`). Если язык системы и словаря совпадают (так у большинства игроков после установки), перевод не предлагается, и игра выглядит как сейчас. Игрок с русской системой, который переключил словарь на DE, сразу видит иконку перевода. `getAppLocale`, `MainActivity`, `LocalizationUtils` и уведомления не меняются.
**Почему не переключать UI на родной язык (2a)?** Это отменяет D4 и требует правок в `MainActivity`, `getAppLocale`, `AppViewModel` и логике уведомлений. Для режима изучения это не нужно: игрок, который учит немецкий, справится с немецкими кнопками «Einstellungen» и «Nochmal», а подсказка ему всё равно доступна на родном языке.
Alternatives:
- 2a — UI на родном языке, словарь и клавиатура отдельно: полноценный «режим ученика», но отменяет D4 и затрагивает app-модуль.
- 2b — по умолчанию «Выключено»: никаких изменений, пока игрок сам не включит, но функцию сложнее найти.

### 3. Длина слова 5, 6 или 7 выбирается в Настройках, по умолчанию 5. Попыток всегда 6. Смена длины сразу начинает новую игру, так же как смена языка
Закрывает открытый вопрос 3 (длины и способ выбора). Длины 5-7: при 7 клетках на 320 dp клетка ≈ 40 dp, при PL и 320x640 высота ограничивает клетку раньше ширины (BA FR-6). 6 попыток — классика Wordle, и сетка 6 строк уже посчитана под все экраны. Сброс при смене длины повторяет существующее поведение при смене языка (`GameViewModel.kt:56-60`) и не требует хранить «отложенную» длину. Константы `WordLength.DEFAULT = 5`, `WordLength.SUPPORTED = listOf(5, 6, 7)` и `MAX_ATTEMPTS = 6` живут в `core:model`, их видят домен, data-тест и UI.
**Почему не случайная длина в каждой игре (3a)?** Игрок не выбирает сложность, а текущие игроки внезапно получают 7 букв. BA требует, чтобы по умолчанию для текущих игроков поведение не менялось.
Alternatives:
- 3a — случайная длина 5-7 в каждой игре: больше разнообразия, нельзя играть «как раньше».
- 3b — длины 5-8: больше сложности, на 320 dp клетка ≈ 35 dp, и словарей нужно на 800 слов больше.
- 3c — новая длина применяется со следующей игры, текущая доигрывается: прогресс не теряется, но нужно хранить и показывать «ожидающую» длину.

### 4. Первая волна переводов: подсказка каждого словаря переводится на RU, UK и EN (кроме своего языка). Остальные пары показывают оригинал без ошибки. Переводы хранятся внутри записи словаря в поле `translations`, `version` остаётся 1
Закрывает вторую половину открытого вопроса 2 (покрытие, FR-5 `[inference]`). Объём: EN→RU,UK; RU→EN,UK; UK→EN,RU; DE/FR/ES/IT/PL → RU,UK,EN. При ~300 словах на язык (предложение 5) это 300 × 21 ≈ 6 300 строк, а не ~17 000. Формат записи:
```json
{ "word": "APFEL", "hint": "Eine runde Frucht, die am Baum wächst", "translations": { "ru": "Круглый фрукт, растущий на дереве", "uk": "…", "en": "…" } }
```
Поле уже предусмотрено предыдущим планом (`add-eu-languages/02-development-plan.md:61`), старые сборки его пропускают, поэтому `version` не меняется. В Настройках «Родной язык» предлагает все 8 языков: для DE/FR/ES/IT/PL как родного перевода пока нет, и карточка просто не кликабельна. Тест проверяет полное покрытие пар первой волны. Машинный черновик допустим, ревью носителем блокирует релиз, а не мерж (D2).
**Почему не все 8 × 7 пар сразу (4a)?** Это ~17 000 строк контента и ревью носителями пяти дополнительных языков. Код от покрытия не зависит, поэтому пары добавляются потом только правкой JSON.
Alternatives:
- 4a — все пары 8 × 7: полная функция с первого релиза, примерно втрое больше контента и ревью.
- 4b — только → RU: минимум контента (~2 100 строк), но украинские и англоязычные игроки ничего не получают.
- 4c — переводы в отдельных файлах `translations/{src}-{dst}.json`: словарь не растёт, но появляется второй источник, который может разойтись со словами.

### 5. Около 100 новых слов с подсказкой на каждую новую длину и язык (8 языков × 2 длины ≈ 1 600 слов). Все длины лежат в том же файле `words/{code}.json`, длина определяется самим словом
Закрывает часть вопроса 3 про объём (FR-2 `[inference]`). Правила контента как в предыдущей фиче: только буквы с клавиатуры языка, верхний регистр, без ß и лигатур, без нецензурного и чувствительного (реклама G-rated), ничего не копируется из списков под CC BY-SA/GPL. Новое правило теста: подсказка и её переводы не содержат само слово (без учёта регистра). Репозиторий фильтрует `word.length == length` вместо `== 5` (`LocalWordRepository.kt:34`). Один файл на язык читается один раз и кэшируется, как сейчас.
**Почему не отдельные файлы на длину (`de_6.json`) (5a)?** Тогда репозиторию нужен второй ключ кэша и вторая обработка ошибок, а при ~300 записях и ~50 КБ на файл (с переводами) выгода от раздельного чтения не измерима.
Alternatives:
- 5a — файл на язык и длину: меньше чтения на старте, больше файлов и ключей кэша.
- 5b — 200+ слов на длину: реже повторы, вдвое больше контента и ревью.
- 5c — новые длины только для EN/RU/UK в первой волне: втрое меньше контента, но длина 6/7 недоступна для 5 языков, и Настройкам нужно знать, какие длины есть у языка.

### 6. Поставка в три независимых шага, каждый отдельным коммитом (и при желании отдельным PR): A — фон и анимации, B — длина слова 5-7 и словари, C — родной язык и переводы
Отвечает на вопрос о порядке поставки. A не зависит от B и C и снимает видимый дефект, поэтому идёт первым и может уйти в релиз раньше фичи. B меняет `GameViewModel`, `WordRepository` и словари. C опирается на формат словаря и на `GameUiState` после B, поэтому идёт последним. Контент (слова в B, переводы в C) пишется внутри своего шага, но в отдельном коммите от кода, чтобы ревью кода не тонуло в JSON.
**Почему не один большой PR (6a)?** Он смешивает исправление дефекта, который хочется выпустить быстро, с фичей, у которой есть блокирующее ревью контента носителем (D2). Откатить одну часть тоже было бы трудно.
Alternatives:
- 6a — один PR на всё: меньше ветвления, медленнее ревью, фикс фона ждёт контент.
- 6b — порядок A → C → B: перевод появляется раньше, но C пришлось бы делать на 5-буквенной доске, а потом трогать те же места `GameViewModel` второй раз.

### 7. Шаг A: второй `FloralBackground` убирается из `GameScreen`. Фаза анимации фона считается от часов кадра, а не от `rememberInfiniteTransition`, поэтому фон продолжается с той же фазы после перехода между экранами и пересоздания Activity. При выключенных системных анимациях фон статичный. Визуал (градиент и цветы) не меняется
Закрывает вопрос 5 BA («сделать какую-то графику» = стабилизация текущей) и находки A1, A2, A3. В `FloralBackground` вместо пяти `infiniteTransition.animate*` используется время кадра из `withFrameMillis` (часы `Choreographer`, монотонные в пределах загрузки устройства). Из него в фазе отрисовки считаются: доля градиента (треугольная волна с периодом 18 с, как сейчас), угол цветов (60 с) и покачивание (10 с). Цвета интерполируются через `lerp`. Цикл кадров запускается в `LaunchedEffect`. Если `coroutineContext[MotionDurationScale]?.scaleFactor == 0f` (системное «Удалить анимацию»), цикл не запускается и рисуется кадр с фазой 0. Покачивание переводится из `20f` px в `20.dp.toPx()` (A4). Как именно Compose передаёт `MotionDurationScale` в эффекты, разработчик проверяет по документации (Context7) перед кодом.
**Почему не только убрать дубликат (7a)?** Тогда фон всё ещё прыгает на фазу 0 при каждом пересоздании Activity: смена темы, fold/unfold, поворот на планшете (A3). А поведение при «Удалить анимацию» остаётся непроверенным `[hypothesis]`.
Alternatives:
- 7a — только убрать второй фон из `GameScreen`: минимальный дифф (−3 строки), A3 и reduce-motion остаются.
- 7b — `android:configChanges` в манифесте, чтобы Activity не пересоздавалась: меняет поведение всего приложения (ресурсы, локаль, ориентация), побочные эффекты сложно проверить.
- 7c — новый дизайн фона (статичная иллюстрация или новый шейдер): нужен дизайн, которого нет в запросе.

### 8. Шаг A, ревизия Composable: в игре появляется flip плиток при проверке строки (как в онбординге), `LetterTile` читает анимацию в `graphicsLayer`, `TutorialBoard` действительно анимирует появление, `Keyboard` кэширует ряды через `remember(language)`. `key(...)` в `WordGrid` и `Keyboard` не добавляется
Закрывает вопросы 4 и 6 BA (A5-A8). Объём ревизии: игра, фон, клавиатура, плитки, `TutorialBoard`. Настройки и остальной онбординг не трогаются.
- **A5:** `LetterTile` получает `revealDelayMillis: Int = 0`. Когда `state` меняется с `INITIAL` на итоговый, плитка переворачивается по `rotationX` через `Animatable` с задержкой `col * 250 мс`. При первой композиции с уже итоговым состоянием (восстановление, рестарт) переворота нет. Масштаб «pop» и поворот читаются в `graphicsLayer { }`.
- **A6:** `AnimatedVisibility(visible = true)` заменяется на `AnimatedVisibility(visibleState = remember { MutableTransitionState(false).apply { targetState = true } })`.
- **A7:** не меняется. Ключ по индексу колонки совпадает с позиционным, поэтому ничего не даёт. Вернёмся к этому, только если эмулятор покажет артефакт.
- **A8:** `remember(language) { language.keyboardRows.map { it.toList() } }`.
**Почему не только чинить то, что подтвердится на эмуляторе (8a)?** A5 и A6 видны уже по коду (`[fact]`), а «устаревшая анимация» из запроса, скорее всего, и есть мгновенная смена цвета вместо flip `[hypothesis]`.
Alternatives:
- 8a — исправлять только находки, подтверждённые на эмуляторе: меньше изменений, flip не появляется.
- 8b — flip без задержки по колонкам: проще, но вся строка переворачивается одновременно, и эффект слабее.

### 9. Подсказка-определение (и перевод) после смерти процесса перезагружаются из словаря по восстановленному слову
Существующий дефект рядом с задачей: сейчас после восстановления карточка пропадает (см. «Факты»). Без этого исправления Story 3 («процесс убит → перевод сохранён») не выполнится. Решение: в `init`, если состояние восстановлено, запускается `loadHints()` (`getHint` + `getHintTranslation`). Текст подсказки в `SavedStateHandle` не кладётся: словарь всё равно в кэше или читается за миллисекунды.
**Почему не сохранять текст подсказки в `SavedStateHandle` (9a)?** Бандл растёт на 2 строки, а при смене родного языка после восстановления перевод всё равно нужно перечитывать.
Alternatives:
- 9a — сохранять `wordHint` и перевод в `SavedStateHandle`: без обращения к словарю, но перевод может устареть после смены родного языка.
- 9b — не исправлять: карточка и перевод пропадают после смерти процесса, как сейчас.

### 10. Существующие тесты адаптируются, а не отключаются: в `WordDictionaryTest` «ровно 5 букв» становится «длина из `WordLength.SUPPORTED` и не меньше 100 слов на каждую длину», в `GameViewModelTest` и `SettingsViewModelTest` добавляются стабы новых потоков, моки `getRandomWord(any())` становятся `getRandomWord(any(), any())`
Правка существующих тестов требует согласия (глобальный CLAUDE.md). Без неё B и C не скомпилируются или упадут. Проверка «по 100 слов в EN/RU/UK» (`WordDictionaryTest.kt:69-73`) заменяется проверкой «≥ 100 на каждую длину в каждом языке», которая её покрывает. Тест «демо-слово онбординга из 5 букв» (`UiResourcesTest.kt:33-42`) не меняется: онбординг остаётся на 5 буквах.
**Почему не оставить старые тесты и добавить новые рядом (10a)?** Тест «ровно 5 букв» противоречит фиче и упадёт на первом 6-буквенном слове.
Alternatives:
- 10a — оставить `5 letters` и положить 6/7 в отдельные файлы, которые старый тест не читает: тест живёт, но формат словаря раздваивается (см. 5a).

## Порядок реализации

Каждый шаг, который меняет Kotlin, заканчивается командами `./gradlew ktlintFormat`, затем `./gradlew ktlintCheck` (правило пользователя), затем `./gradlew test` и `./gradlew :app:assembleDebug`. Шаги A, B, C можно мержить по отдельности (предложение 6).

### Шаг A. Фон и анимации (не зависит от B и C)

A0. **Базовая линия на эмуляторе до правок** (только наблюдение, код не меняется):
- AVD: 320x640 (mdpi, small phone), 360x800, foldable, tablet. `android emulator list` / `create` / `start`.
- `./gradlew :app:assembleDebug`, затем `android run --apks=app/build/outputs/apk/debug/app-debug.apk`.
- Сценарии: Игра → Настройки → кнопка «Назад»; системный жест назад; predictive back (удержание жеста); светлая и тёмная тема; `adb shell settings put global animator_duration_scale 0`; fold/unfold на foldable.
- Сбор данных: `android screen capture` на каждом шаге, `adb shell screenrecord` на переходах (у `android` CLI нет записи экрана), `android layout -p -o …` для дерева. Layout Inspector (Recomposition counts) в Studio для A5 и для числа `Canvas` фона.
- Результат: таблица A1-A8 со статусом «подтверждена / не подтверждена» и ссылками на артефакты в `docs/plans/word-length-learning-mode/qa-artifacts/` (Story 5, AC4).

A1. `feature/game/.../GameScreen.kt`: убрать обёртку `FloralBackground(darkTheme = isSystemInDarkTheme()) { … }` вокруг `Scaffold` и неиспользуемые импорты (`FloralBackground`, `isSystemInDarkTheme`). Превью уже обёрнуты в `WordlyTheme`, фон в них сохранится.

A2. `core/ui/.../FloralBackground.kt` (предложение 7): заменить `rememberInfiniteTransition` и пять `animate*` на фазу от часов кадра. Чтение времени происходит в лямбде `Canvas`, чтобы не было рекомпозиции на кадр. Отдельные приватные функции фазы: `trianglePhase(timeMs, periodMs)` и `loopPhase(timeMs, periodMs)`. Покачивание в dp. Сигнатура `FloralBackground(modifier, darkTheme, content)` не меняется.

A3. `core/ui/.../LetterTile.kt` (предложение 8, A5): параметр `revealDelayMillis: Int = 0`, flip через `Animatable` и `LaunchedEffect(state)`, `scale` и `rotationX` в `graphicsLayer`. Цвет фона и текста меняется на середине переворота (как в `TutorialTile`, `rotation > 90f`). Переворот запускается только при переходе `INITIAL → итоговое` внутри одной композиции. `GameScreen.WordGrid` передаёт `revealDelayMillis = colIndex * 250`.

A4. `feature/onboarding/.../TutorialBoard.kt` (A6): `MutableTransitionState(false)` с `targetState = true`.

A5. `core/ui/.../Keyboard.kt` (A8): `remember(language)` для рядов.

A6. Повторить сценарии A0, приложить скриншоты и записи «после». Критерии Story 5: на записи перехода нет скачка цвета, на экране игры один `Canvas` фона (Layout Inspector), при `animator_duration_scale 0` фон статичный и нет зависания.

A7. `ktlintFormat` → `ktlintCheck` → `test` → `:app:assembleDebug`. Lint на `core:ui` (`./gradlew :core:ui:lintDebug`) для проверки устаревших API (A9).

### Шаг B. Длина слова 5-7 (после A или параллельно)

B1. `core/model/.../WordLength.kt` (новый): `object WordLength { const val DEFAULT = 5; val SUPPORTED: List<Int> = listOf(5, 6, 7); const val MAX_ATTEMPTS = 6 }`.

B2. Домен:
- `WordRepository.getRandomWord(language: Language, length: Int): String`. Параметр без значения по умолчанию: компилятор найдёт все места вызова.
- `AppPreferencesRepository`: `val wordLength: Flow<Int>`, `suspend fun updateWordLength(length: Int)`.

B3. Data:
- `LocalWordRepository.getRandomWord`: фильтр `it.word.length == length`.
- `UserPreferencesRepositoryImpl`: ключ `intPreferencesKey("word_length")`. По умолчанию `WordLength.DEFAULT`. Значение вне `SUPPORTED` тоже даёт `DEFAULT`.

B4. `feature/game`:
- `ValidateWordUseCase.invoke(word: String, length: Int): Boolean = word.length == length`.
- `GameContract.kt`: `GameUiState.wordLength: Int = WordLength.DEFAULT`. Доска по умолчанию `List(MAX_ATTEMPTS) { List(WordLength.DEFAULT) { BoardLetter() } }`. Приватная функция-построитель `emptyBoard(length)` рядом с контрактом.
- `GameViewModel`:
  - вместо отдельной подписки на `language` используется `combine(language, wordLength)`. Сброс игры происходит, если изменился язык или длина либо `targetWord` пуст. Так при старте не бывает двойного сброса;
  - `resetGame()` строит `GameUiState(wordLength = …, board = emptyBoard(wordLength), …)`;
  - `loadNewWord()` вызывает `getRandomWord(language, wordLength)`;
  - все жёсткие 5/6 заменяются на `state.wordLength` и `WordLength.MAX_ATTEMPTS`: `pickHintIndex`, `maxTypedLetters`, `List(wordLength)` в `updateBoardWithCurrentGuess`, `handleEnterClick`, `isLastAttempt = currentRow == MAX_ATTEMPTS - 1`;
  - сохранение: массивы `MAX_ATTEMPTS * wordLength`, индекс `r * wordLength + c`;
  - восстановление: `wordLength = savedTargetWord.length`. Старое сохранение (5 букв, 30 ячеек) даёт ту же раскладку индексов, новый ключ в бандле не нужен.
- `GameScreen.kt`: превью для длины 7 на 320x640 (PL) рядом с существующими. `WordGrid` не меняется, длину он берёт из доски.

B5. `feature/settings/impl`:
- `SettingsContract`: `SettingsState.wordLength: Int = WordLength.DEFAULT`, `SettingsIntent.OnWordLengthChange(length: Int)`.
- `SettingsViewModel`: подписка на `wordLength`, вызов `updateWordLength`.
- `SettingsScreen`: приватный `WordLengthSetting` под `LanguageSetting`: заголовок и ряд из трёх `FilterChip` (5, 6, 7) с подписью `localizedString(word_length_value, n)`. `HorizontalDivider` между блоками, как у соседних настроек.

B6. Строки во всех `core/ui/src/main/res/values{,-en,-ru,-uk,-de,-fr,-es,-it,-pl}/strings.xml`: `word_length` («Длина слова»), `word_length_value` («%1$d букв»). Для 5-7 во всех 8 языках форма множественного числа одна («букв», «літер», «liter», «letters», «Buchstaben», «lettres», «letras», «lettere»), поэтому `plurals` не нужен (см. «Риски»).

B7. Контент (отдельный коммит): по ~100 слов длиной 6 и 7 с подсказкой на языке словаря в каждый из 8 файлов `core/data/src/main/assets/words/*.json`, по правилам предложения 5.

B8. Тесты (предложение 10):
- `WordDictionaryTest`: длина из `SUPPORTED`; не меньше 100 слов на каждую длину и язык; подсказка не содержит слово.
- `GameViewModelTest`: стаб `wordLength`, `getRandomWord(any(), any())`. Новые тесты: игра длиной 7 (ввод ограничен 7 буквами, ENTER при 6 буквах даёт `not_enough_letters`, подсказка открывает позиции 5 и 6); восстановление доски 7 букв; восстановление старого 5-буквенного бандла на 30 ячеек; смена длины сбрасывает игру.
- `SettingsViewModelTest`: стаб `wordLength`, тест `OnWordLengthChange` вызывает `updateWordLength`.
- `GameEngineTest`: уже параметризован, без изменений.

B9. `ktlintFormat` → `ktlintCheck` → `test` → `:app:assembleDebug`. На эмуляторе: 320x640 с PL и длиной 7, 360x800 с длиной 5 (вид не изменился), tablet. Скриншоты для FR-6.

### Шаг C. Родной язык и перевод подсказки (после B)

C1. Data-формат:
- `WordDictionary.kt`: `WordEntryDto.translations: Map<String, String> = emptyMap()`, маппинг в `WordEntry`.
- `LocalWordRepository.kt`: `data class WordEntry(val word: String, val hint: String, val translations: Map<String, String> = emptyMap())`. Метод `getHintTranslation(word, language, target)` возвращает `entry.translations[target.code]?.takeIf { it.isNotBlank() }`.

C2. Домен:
- `WordRepository`: `suspend fun getHintTranslation(word: String, language: Language, target: Language): String? = null`, по образцу `getHint`.
- `AppPreferencesRepository`: `val nativeLanguage: Flow<Language?>` (`null` = выключено), `suspend fun updateNativeLanguage(language: Language?)`.

C3. `UserPreferencesRepositoryImpl`: ключ `stringPreferencesKey("native_language")`. Нет значения → `Language.getSystemLanguage()`, `"off"` → `null`, иначе `Language.fromCode`. При записи `null` → `"off"`.

C4. `feature/game`:
- `GameUiState`: `nativeLanguage: Language? = null`, `hintTranslation: String? = null`, `showTranslation: Boolean = false`. Вычисляемое свойство `canTranslate = hintTranslation != null`.
- `GameUiEvent.OnHintCardClick`: переключает `showTranslation`, только если `canTranslate`.
- `GameViewModel`: подписка на `nativeLanguage` (игра не сбрасывается, только перечитывается перевод). `loadHints()` берёт `getHint` и `getHintTranslation`; если `nativeLanguage == null` или совпадает с `language`, перевод `null`. Вызывается после `loadNewWord`, после восстановления (предложение 9) и при смене родного языка. `showTranslation` хранится в `SavedStateHandle` (`KEY_SHOW_TRANSLATION`) и сбрасывается в `resetGame`.
- `GameScreen`: карточка подсказки показывает `if (showTranslation) hintTranslation else wordHint`. Если `canTranslate`: `Modifier.clickable(role = Role.Button, onClickLabel = …)`, `heightIn(min = 48.dp)`, иконка `Icons.Default.Translate` с `contentDescription` из ресурсов. Смена текста через `AnimatedContent` с `fadeIn togetherWith fadeOut`, чтобы при разной высоте текста не было скачка. Превью: DE, родной RU, перевод показан, 320x640, PL длиной 7.

C5. `feature/settings/impl`:
- `SettingsState.nativeLanguage: Language?`, `SettingsIntent.OnNativeLanguageChange(language: Language?)`.
- `SettingsViewModel`: подписка и запись.
- `SettingsScreen`: приватный `NativeLanguageSetting` по образцу `LanguageSetting` (раскрывающийся список через `AnimatedVisibility`). Пункт «Выключено» и 8 `LanguageItem`. Описание под заголовком: «Подсказку можно перевести нажатием». Колонка уже прокручивается (`SettingsScreen.kt:153`), поэтому два раскрытых списка на 320x640 доступны.

C6. Строки во всех 9 файлах `values*`: `native_language`, `native_language_description`, `native_language_off`, `cd_show_translation`, `cd_show_original`.

C7. Контент (отдельный коммит, предложение 4): поле `translations` с RU/UK/EN для всех записей всех 8 словарей.

C8. Тесты:
- `WordDictionaryTest`: каждая запись содержит переводы для пар первой волны (`ru`, `uk`, `en` минус свой язык); ключи `translations` являются кодами из `Language`; переводы непустые и не содержат загаданное слово. Тест парсера (`:75-81`) остаётся без изменений.
- `GameViewModelTest`: стаб `nativeLanguage`. Новые тесты: перевод загружается для DE→RU; при равных языках перевод `null`; `OnHintCardClick` без перевода ничего не делает; смена родного языка не сбрасывает игру; после восстановления подсказка и перевод загружены (предложение 9); новое слово сбрасывает `showTranslation`.
- `SettingsViewModelTest`: стаб `nativeLanguage`, тест `OnNativeLanguageChange(null)`.
- `GameScreenTest` (androidTest): клик по карточке вызывает `OnHintCardClick`; без перевода иконки нет.

C9. `ktlintFormat` → `ktlintCheck` → `test` → `:app:assembleDebug`. На эмуляторе: DE + родной RU на 320x640, переключение карточки, поворот на планшете, `adb shell am kill` в фоне и возврат, TalkBack читает карточку.

## Файлы

### Создаются
- `core/model/src/main/kotlin/com/rukinpavel/wordlyapp/core/model/WordLength.kt` — поддерживаемые длины, значение по умолчанию, число попыток (B1).
- `docs/plans/word-length-learning-mode/qa-artifacts/` — скриншоты, записи и дампы `android layout` до и после шага A (A0, A6).

### Изменяются
- `core/ui/.../FloralBackground.kt` — фаза от часов кадра, reduce-motion, покачивание в dp (A2).
- `core/ui/.../LetterTile.kt` — flip, `graphicsLayer` (A3).
- `core/ui/.../Keyboard.kt` — `remember(language)` (A5).
- `feature/onboarding/.../components/TutorialBoard.kt` — рабочая анимация появления (A4).
- `feature/game/.../GameScreen.kt` — без второго фона (A1), задержка flip (A3), превью длины 7 (B4), кликабельная карточка перевода (C4).
- `core/domain/.../WordRepository.kt` — `length` (B2), `getHintTranslation` (C2).
- `core/domain/.../AppPreferencesRepository.kt` — `wordLength` (B2), `nativeLanguage` (C2).
- `core/data/.../LocalWordRepository.kt` — фильтр длины (B3), `WordEntry.translations`, `getHintTranslation` (C1).
- `core/data/.../WordDictionary.kt` — `translations` в DTO (C1).
- `core/data/.../UserPreferencesRepositoryImpl.kt` — ключи `word_length`, `native_language` (B3, C3).
- `core/data/src/main/assets/words/{de,en,es,fr,it,pl,ru,uk}.json` — слова 6/7 (B7), переводы (C7).
- `feature/game/.../GameContract.kt` — `wordLength`, `emptyBoard`, поля перевода, `OnHintCardClick` (B4, C4).
- `feature/game/.../GameViewModel.kt` — переменная длина, `combine`, сохранение и восстановление, `loadHints` (B4, C4).
- `feature/game/.../domain/usecase/ValidateWordUseCase.kt` — проверка против длины текущего слова (B4).
- `feature/settings/impl/.../SettingsContract.kt`, `SettingsViewModel.kt`, `SettingsScreen.kt` — настройки длины и родного языка (B5, C5).
- `core/ui/src/main/res/values{,-en,-ru,-uk,-de,-fr,-es,-it,-pl}/strings.xml` — 2 ключа (B6) и 5 ключей (C6).
- Тесты: `core/data/src/test/.../WordDictionaryTest.kt`, `feature/game/src/test/.../GameViewModelTest.kt`, `feature/settings/impl/src/test/.../SettingsViewModelTest.kt`, `feature/game/src/androidTest/.../GameScreenTest.kt`.

### Не меняются
`GameEngine` (уже параметризован), `Language`, `Theme.kt`, `MainActivity`, `LocalizationUtils`, `AndroidManifest.xml`, `UiResourcesTest` (онбординг остаётся на 5 буквах), `versionCode`/`versionName`, workflow релиза, `libs.versions.toml`.

## Contract for frontend

No frontend contract

(Аспект `none`, сетевого API нет. Внутренние контракты между слоями описаны в шагах B2, C2 и C4.)

## Риски и пограничные случаи

- **Объём контента.** Около 1 600 слов с подсказками (B7) и ~6 300 переводов (C7). Это основная трудоёмкость. Ревью носителем блокирует релиз (D2). Черновик пишет dev-фаза, тесты ловят формальные ошибки (длина, клавиатура, дубликаты, слово в подсказке), но не качество перевода.
- **Пропущенная жёсткая «5».** Тихий баг, а не ошибка компиляции. Защита: изменение сигнатур `getRandomWord` и `ValidateWordUseCase` без значений по умолчанию плюс тесты ViewModel на длину 7 (ввод, ENTER, подсказка, сохранение и восстановление).
- **Совместимость сохранённой игры.** Старый бандл без ключа длины: длина берётся из `target_word.length`, индексы `r * 5 + c` совпадают. Отдельный тест в B8.
- **Двойной сброс при старте.** Две независимые подписки (`language`, `wordLength`) могли бы вызвать `resetGame` дважды и дважды загрузить слово. Решение: `combine`, сравнение с текущим состоянием.
- **ß и uppercase.** `"…ß".uppercase()` меняет длину. Тест «слово == uppercase(слово)» уже это ловит. Для длины 7 правило то же.
- **Подсказка выдаёт ответ.** Новая проверка теста по подстроке ловит только точное вхождение. Однокоренные слова остаются задачей ревью.
- **Высота 320x640.** С длиной 7 сетку ограничивает высота, а не ширина. Перевод показывается вместо оригинала, а не вместе с ним. `heightIn(min = 48.dp)` добавляет до ~12 dp только однострочной карточке. Проверить скриншотом на AVD 320x640 с PL (B9, C9).
- **`withFrameMillis` и `MotionDurationScale`.** Цикл кадров не учитывает системный масштаб анимаций автоматически, отсюда явная проверка `scaleFactor == 0f`. Как `MotionDurationScale` попадает в контекст эффекта, проверить по документации Compose до написания кода. Если ключа в контексте нет, запасной вариант — `Settings.Global.ANIMATOR_DURATION_SCALE` через `LocalContext`.
- **Бесконечный цикл кадров на экране игры** (как и сейчас) держит Choreographer активным. Энергопотребление не растёт: был один или два бесконечных перехода, остаётся один цикл. После A1 фон один на всё приложение.
- **Проверка Story 5 через Android CLI.** `android layout` не покажет `Canvas` без семантики, а записи экрана в CLI нет. Нужны `adb shell screenrecord` и Layout Inspector. Если `android` CLI или AVD недоступны на машине разработчика, шаг A0/A6 выполняет пользователь, а в отчёте это фиксируется как блокер, а не как «проверено».
- **Flip и восстановление.** Переворот не должен запускаться при восстановлении доски и при пересоздании Activity. Это обеспечивает `Animatable`, инициализированный текущим состоянием, плюс `LaunchedEffect(state)` только на смену `INITIAL → итог`. Покрывается ручной проверкой на эмуляторе (поворот на планшете посреди игры).
- **Формы множественного числа.** «%1$d букв» корректно для 5-7 во всех 8 языках. Если позже появятся длины 2-4 или 21+, понадобится `plurals` и новая функция `localizedPluralString`.
- **Родной язык = язык словаря по умолчанию.** Сразу после обновления у большинства игроков перевод не предлагается (системный язык = язык словаря). Это ожидаемо (Story 3, AC2), но функцию игрок найдёт только через Настройки или смену словаря. Описание настройки (C6) это объясняет.
- **Пары без перевода.** Родной DE/FR/ES/IT/PL в первой волне не даёт переводов. Карточка не кликабельна, ошибки нет. Это осознанное следствие предложения 4.
- **Существующий дефект `ValidateWordUseCase`** (нет проверки по словарю) остаётся вне задачи. Отмечено, не исправляется без отдельного решения.
- **Ревью носителем и листинг Play** — внешние зависимости после мержа. CMP/UMP вне скоупа (D1).
