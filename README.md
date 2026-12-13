# Структуры белков — приложение на Compose Multiplatform

Кроссплатформенное приложение для исследования пространственных структур белков и макромолекул на базе публичного API Protein Data Bank (RCSB PDB).  
**Веха В3 (ЛР5 — Платформа):** персистентное key-value хранилище (`expect`/`actual`), офлайн-режим с избранным, адаптивная вёрстка по ширине экрана, синхронизация адресной строки в Web, экспорт избранного в CSV и единые ресурсы на трёх таргетах.

---

## Предметная область

Каталог пространственных структур макромолекул. Источник данных — официальное REST API [RCSB Protein Data Bank](https://search.rcsb.org/index.html):
- **Search API v2:** `https://search.rcsb.org/rcsbsearch/v2/query` (полнотекстовый поиск, фильтрация по атрибутам, пагинация, полимерные сущности).
- **Data API v1 Core:** `https://data.rcsb.org/rest/v1/core` (детальные метаданные структур `entry/{id}` и полимерных сущностей `polymer_entity/{entry_id}/{entity_id}`).

### Сущности домена

| Сущность | Что описывает | Ключевые поля |
|---|---|---|
| `Protein` | Пространственная структура белка / макромолекулы | PDB ID, краткое и полное название, организм-источник, классификация, метод исследования, разрешение, масса (кДа), число мономеров, дата релиза, авторы, цитирование, связанные PDB ID |
| `ProteinMethod` | Метод экспериментального определения структуры | `XRAY` (Рентгеноструктурный анализ), `ELECTRON_MICROSCOPY` (Крио-ЭМ), `NMR` (ЯМР-спектроскопия), `NEUTRON` (Нейтронография), `OTHER` |

### Экраны приложения

- **Список белков (Каталог):**
  - Бесконечный скролл (пагинация) с динамической подгрузкой следующих страниц при прокрутке.
  - Поиск в реальном времени по PDB ID, названию белка или организму (последний запрос переживает перезапуск).
  - Быстрый фильтр **«Все» / «Избранное (N)»**, работающий как онлайн, так и без сети.
  - На карточке отображаются: PDB ID, человекочитаемое название, организм, масса, количество мономеров, цветной бейдж метода, бейдж разрешения со шкалой качества и кнопка добавления в избранное.
  - Состояния: начальная загрузка (`CircularProgressIndicator`), офлайн-баннер при показе кэшированных данных с кнопкой «Обновить», пустая поисковая/избранная выдача, индикатор дозагрузки следующей страницы внизу сетки, экран сетевой ошибки с кнопкой «Повторить» (при пустом кэше).
- **Детали структуры (Карточка белка):**
  - Подробные параметры: PDB ID, кнопка избранного, полное наименование, классификация, организм, метод, разрешение (Å), молекулярная масса (кДа), количество аминокислотных остатков, дата депонирования.
  - Блок авторов исследования и название первичной публикации.
  - Блок «Связанные структуры» (полимерные сущности, полученные запросом `return_type: "polymer_entity"`): родственные субъединицы и комплексы, каждый из которых открывается как самостоятельный экран в бэкстеке навигации.

---

## Архитектура и технические решения (Вехи В1–В3)

### Веха В3: Платформа, персистентность и адаптив

1. **Собственное key-value хранилище (`expect`/`actual` под все объявленные таргеты):**
   - Интерфейс `KeyValueStore` (`getString`, `putString`, `remove`) и фабрика `expect fun createKeyValueStore()` в `commonMain` без использования SQLDelight и сторонних БД:
     - **Android (`androidMain`):** `SharedPreferences` (контекст передаётся через `AndroidStorageHolder.init(this)` в `MainActivity.onCreate` с безопасным фоллбэком для Compose Preview).
     - **Desktop JVM (`jvmMain`):** потокобезопасное файловое UTF-8 хранилище в `~/.proteinstructure/storage/` (без ограничения `Preferences` в 8 КБ).
     - **WebAssembly (`wasmJsMain`):** `window.localStorage` через `@OptIn(ExperimentalWasmJsInterop::class)` JS-интероп.
     - **JS (`jsMain`):** `window.localStorage` через JS-интероп.
     - **iOS (`iosMain`):** `NSUserDefaults.standardUserDefaults`.

2. **Персистентность настроек, избранного и офлайн-режим:**
   - **Переживают перезапуск:** выбранная тема (светлая/тёмная), язык интерфейса (`RU`/`EN`), список избранных структур (`favoriteIds`), режим фильтра «Только избранное» и последний поисковый запрос (`AppSettingsStore`). Отдельного окна настроек нет — переключатели в шапке сохраняют выбор сразу.
   - **Офлайн-кэш структур:** загруженные структуры и порядок стартовой ленты сериализуются в JSON через `kotlinx.serialization` (`CachedProteinDto`, отдельно от домена) в `KeyValueStore`.
   - При потере сети приложение отдаёт сохранённые данные из кэша (сопровождая их компактным баннером офлайн-режима), а карточки и их детали открываются без интернета. При пустом кэше и отсутствии сети отображается экран ошибки с кнопкой «Повторить».
   - **Устойчивость к битому кэшу:** любое чтение/декодирование из `KeyValueStore` обёрнуто в `try/catch` — повреждённые записи считаются отсутствующими и не роняют приложение при старте.

3. **Адаптивная вёрстка по ширине экрана (`BoxWithConstraints`):**
   - Логика перестроения завязана строго на реальную доступную ширину окна/контейнера (`maxWidth`), а не на тип ОС или платформу — десктопное окно динамически перестраивается при сужении, а планшет — при повороте:
     - **Compact (`< 600.dp`):** однопанельная навигация (`AppNavDisplay`), каталог в 1 колонку, вертикальная карточка деталей.
     - **Medium (`600.dp .. < 840.dp`):** 2-колоночная сетка карточек в каталоге (`LazyVerticalGrid`), двухколоночное расположение секций параметров и связанных структур на экране деталей.
     - **Expanded (`>= 840.dp`):** двухпанельный режим **Master-Detail** (слева каталог `40%` ширины с подсветкой активной карточки, справа вертикальный разделитель и детали выбранной структуры `60%`, либо подсказка-заглушка). При сужении окна ниже `840.dp` активная структура сохраняется и бесшовно переходит в однопанельный режим.

4. **Ресурсы и платформенная интеграция на трёх таргетах:**
   - Векторные иконки (`ic_favorite`, `ic_favorite_border`, `ic_offline`, `ic_theme`, `ic_export`, `ic_arrow_back`, `ic_protein`) и локализованные строки (`values/strings.xml`, `values-en/strings.xml`) упакованы через `composeResources`.
   - На Desktop и Android ресурсы загружаются синхронно из JAR/APK, а в WasmJS подгружаются и применяются асинхронно вместе с динамическим JS-интеропом `navigator.languages` и восстановлением сохранённой локали после перезагрузки страницы (`F5`).
   - В Web (`wasmJsMain`/`jsMain`) реализована синхронизация адресной строки браузера (`#/`, `#/protein/{id}`) и реакции на `hashchange` (без добавления `intent-filter` в `AndroidManifest.xml`).

5. **Экспорт избранного в CSV (платформенная фича В3):**
   - В шапке приложения есть кнопка **«Экспорт избранного»**; она активна, когда в избранном есть структуры, и показывает индикатор во время записи файла. Экспортируется весь список избранного, независимо от текущего фильтра и поискового запроса.
   - CSV содержит `pdb_id`, название, организм, классификацию, метод, разрешение (Å), молекулярную массу (кДа), число остатков и дату релиза. Запятые, кавычки и переводы строк в названиях экранируются по правилам CSV.
   - **Desktop JVM:** файл `protein_favorites.csv` записывается в `~/Downloads` (если папки нет — в домашний каталог), а в снекбаре показывается абсолютный путь к файлу.
   - **Android:** файл пишется в доступную приложению папку `Android/data/<package>/files/Download`; путь так же показывается на экране.
   - **Web (WasmJS/JS):** файл собирается в памяти (`Blob`) и отдаётся браузеру на скачивание; приложение не знает, куда браузер его сохранил, поэтому просит проверить «Загрузки».
   - **iOS:** файл записывается в `Documents`.
   - Любой исход экспорта (успех, пустое избранное, неподдерживаемая платформа, ошибка записи) показывается сообщением на экране — экспорт не «молчит».

### Сетевой и UI-слои (Вехи В1–В2)

- **HTTP-клиент (Ktor 3):** `expect`/`actual` движки (`OkHttp` для Android/Desktop, `Js` для Web, `Darwin` для iOS), конфигурация URL через `gradle.properties` + автогенерация `BuildConfig`.
- **Асинхронность и `CancellationException`:** корутины на `Dispatchers.Default` (запросы, парсинг, склейка страниц пагинации), `StateFlow` наружу, явный проброс `CancellationException`.
- **Стабильность UI (`restartable skippable`):** `@Immutable` состояния и UI-модели, MVI с передачей в экраны только состояния и колбэка намерений.

---

## Быстрый запуск

Требуется JDK 17 или выше (протестировано на JDK 17 и OpenJDK 21).

### 1. Запуск десктопного приложения (Desktop JVM)
```bash
./gradlew :desktopApp:run
```
*(на Windows: `.\gradlew.bat :desktopApp:run`)*

### 2. Запуск с английской локализацией (English)
```bash
./gradlew :desktopApp:run -Plocale=en
```

### 3. Запуск веб-приложения (WasmJS / WebAssembly)
```bash
./gradlew :webApp:wasmJsBrowserDevelopmentRun
```
или на JS:
```bash
./gradlew :webApp:jsBrowserDevelopmentRun
```

### 4. Сборка Android-приложения (APK)
```bash
./gradlew :androidApp:assembleDebug
```
*Собранный APK: `androidApp/build/outputs/apk/debug/androidApp-debug.apk`*

---

## Демонстрация работы

| WebApp |
| :---: |
|<img width="700" height="480" alt="web-" src="https://github.com/user-attachments/assets/7eb99266-548e-4ed5-a8cd-fb5bdb8e1ae5" />  |

| DesktopApp |
| :---: |
|<img width="640" height="400" alt="desctop-app" src="https://github.com/user-attachments/assets/fe3e2c49-c5b4-46f4-957d-71c53154adc5" />|

| AndroidApp |
| :---: |
|<img width="480" height="854" alt="android-app" src="https://github.com/user-attachments/assets/883b9797-f781-47c0-8e17-60d6f868cccb" />|

---

## Проверки и качество кода

Паритет строковых ресурсов в локалях (0 расхождений):
```bash
python tools/check-strings.py
```

Запуск unit-тестов (проверка `KeyValueStore`, восстановления при битом кэше, офлайн-выдачи, маршрутизации хэшей, DTO и маппинга):
```bash
./gradlew :shared:jvmTest
```

Компиляция всех таргетов:
```bash
./gradlew :desktopApp:compileKotlin :androidApp:assembleDebug :webApp:compileKotlinWasmJs :webApp:compileKotlinJs
```

---

## Структура проекта

| Модуль / Каталог | Назначение |
|---|---|
| `shared/src/commonMain/kotlin/.../domain` | Сущности `Protein`, `ProteinMethod`, `ProteinsPage` и контракт `ProteinRepository` |
| `shared/src/commonMain/kotlin/.../data` | Реализация `ProteinRepositoryImpl` (сеть RCSB, пагинация, in-memory и key-value кэш) |
| `shared/src/commonMain/kotlin/.../data/storage` | Контракт `KeyValueStore`, `expect fun createKeyValueStore()`, `AppSettingsStore` |
| `shared/src/*/kotlin/.../data/storage` | Платформенные реализации `actual fun createKeyValueStore()` для Android, JVM, WasmJS, JS, iOS |
| `shared/src/commonMain/kotlin/.../data/export` | `ExportResult`, сборка CSV избранного `buildFavoritesCsv`, `expect fun exportTextFile()` |
| `shared/src/*/kotlin/.../data/export` | Платформенные реализации экспорта: файл на диск (JVM, Android, iOS) и скачивание через Blob (WasmJS, JS) |
| `shared/src/commonMain/kotlin/.../data/network` | Фабрика `HttpClientFactory` и `expect fun createHttpClientEngine()` |
| `shared/src/*/kotlin/.../data/network` | Платформенные движки Ktor (`actual fun createHttpClientEngine()`: OkHttp / Js / Darwin) |
| `shared/src/commonMain/kotlin/.../data/dto` | Сетевые DTO и DTO кэша (`CachedProteinDto`), мапперы `Mappers.kt` |
| `shared/src/commonMain/kotlin/.../list`, `.../detail` | Состояния `ProteinListState`, `ProteinDetailState`, интенты и ViewModel (MVI) |
| `shared/src/commonMain/kotlin/.../ui/screens` | Адаптивные Composable-экраны каталога и деталей с избранным и офлайн-баннером |
| `shared/src/commonMain/kotlin/.../ui/navigation` | `Navigator`, `AppNavDisplay` (однопанельный / двухпанельный адаптив по ширине) |
| `shared/src/*/kotlin/.../PlatformNavigation.*.kt` | `expect`/`actual` синхронизация URL-хэша браузера на Web (`wasmJs` / `js`) |
| `shared/src/commonMain/kotlin/.../ui/model` | `@Immutable` UI-модели `ProteinCardUi`, `ProteinDetailUi` |
| `shared/src/commonMain/kotlin/.../ui/components` | `AppScaffold`, `CardSurface`, `MethodBadge`, `ResolutionBadge`, `FactItem`, `SectionHeader` |
| `shared/src/commonMain/composeResources` | Строки локалей (`values/strings.xml`, `values-en/strings.xml`) и векторная графика |
| `androidApp/` | Точка входа Android (`MainActivity` с инициализацией `AndroidStorageHolder`, без `intent-filter`) |
| `desktopApp/` | Точка входа Desktop JVM (`main.kt`) |
| `webApp/` | Точка входа WebAssembly WasmJS и JS (`main.kt`, `index.html`) |
| `tools/check-strings.py` | Скрипт проверки паритета ключей локализации |
