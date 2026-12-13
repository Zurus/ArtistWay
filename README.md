# КиноНить

Мобильная игра «степени кино» для Android: построить цепочку
«актёр → фильм → актёр» от стартового актёра до целевого.
Данные — [TMDB](https://www.themoviedb.org/).

MVP — локальная игра: пара генерируется и проверяется на устройстве
игрока. Бэкенд-сервис (TMDB-краул → Postgres → API) строится отдельно
(сервисный репо `D:/study/ArtistWayService`, контракт —
`api/openapi/v1.yaml`); приложение подключится к нему в фазе 5.

**Текущее состояние:** MVP выполнен по коду — все 6 этапов
`docs/05_roadmap.md` (прогресс и завершённые циклы — в
`docs/debugging.md` / `docs/debugging_archive.md`), приёмка —
`docs/QA_CHECKLIST.md` (финальный смоук и тег `v0.1.0-mvp` — после
переработки визуала, D9-финал).
Приложение: полная игровая петля (генерация пары → переходы → победа/сдача/тупик),
офлайн-режим, восстановление партии, R8-минифицируемый release-билд.

---

## Возможности (MVP)

- Генерация гарантированно решаемой пары актёров (BFS по графу
  «актёр ↔ фильм», бюджет запросов/узлов/времени).
- Игровая петля: выбор фильма → выбор актёра → подтверждение перехода
  с превью и валидацией цепочки; отмена не фиксирует шаг.
- Проверка тупика после каждого шага (локально + через TMDB), подсказка
  «цель достижима одним переходом», «Отменить шаг» (undo).
- Экраны победы и проигрыша (сдача/тупик/ошибка) с итоговой цепочкой.
- Офлайн: баннер «нет сети», кэш TMDB-данных в Room, сохранённые данные
  доступны без сети; ошибки — понятные тексты и «Повторить».
- Активная партия переживает перезапуск приложения (восстановление из Room).
- Release-сборка с R8 (`isMinifyEnabled` + `isShrinkResources`), правила в
  `app/proguard-rules.pro`.

## Ограничения (осознанные, MVP)

- **Пул актёров зашит** (data-driven): 117 TMDB-актёров (107
  сгенерированных по пересечению составов 97 популярных фильмов +
  10 legacy-звёзд, эпоха D10; скрипты-генераторы и файлы пула удалены
  из репо 2026-12-11 — в git-истории), список —
  `PairGenerator.PAIR_ACTORS`; пары — все N×(N−1) = 13,572
  комбинации. Расширение списка — пост-MVP (P4).
- **Локаль TMDB = `en-US`**: интерфейс на русском, названия фильмов/актёров
  — английские (решение зафиксировано в `docs/01_concept.md`).
- **TMDB заблокирован в РФ**: разработка и игра — через VPN; после
  поднимания бэкенд-сервиса приложение не будет обращаться к TMDB
  напрямую (вырез `online` и ключа — фаза 6, TD1).
- **Без лимита шагов у игрока**: `maxSteps` — только глубина BFS при
  генерации; проиграть можно сдачей или тупиком.
- **Тесты на Robolectric** (JVM), не instrumented: в CI нет устройства;
  отклонение документировано (`docs/QA_CHECKLIST.md`, A6/A7).
- **Room-тесты** — через Robolectric, не instrumented (то же отклонение).
- **Release-APK не подписан** (`app-release-unsigned.apk`) — подпись
  ключом дистрибуции не входит в MVP.
- Ключ TMDB лежит в `BuildConfig` (обычный APK — извлекаем); вырез
  вместе с `online`-режимом — фаза 6 (TD1), когда поднимется
  бэкенд-сервис.

---

## Требования

| Компонент | Версия | Где взять |
|---|---|---|
| JDK | **17** (LTS) | [Eclipse Temurin](https://adoptium.net/temurin/releases/) — `JAVA_HOME` должен указывать на него |
| Android Studio | **2024.x (Ladybug) или новее** | [developer.android.com/studio](https://developer.android.com/studio) |
| Android SDK | платформа **35**, build-tools **35.0.1**, platform-tools | ставятся автоматически (SDK Manager) |
| ОС | Windows 10+, macOS, Linux | — |
| ОЗУ | **8 ГБ минимум** | IDE + Gradle |
| Интернет | нужен для первой сборки | Gradle 8.9, зависимости |

Версии стека (каталог `gradle/libs.versions.toml`): AGP 8.7.3, Kotlin 2.1.21
(KSP2), Compose BOM 2024.12.01, Hilt 2.54, Room 2.7.2, Retrofit 2.11.0,
OkHttp 4.12.0, kotlinx-serialization 1.7.3, detekt 1.23.7.

---

## Ключ TMDB

1. Зарегистрируйтесь на [themoviedb.org](https://www.themoviedb.org/)
   (если в РФ — через VPN).
2. **Settings → API** → **Basic (v3)** → скопируйте ключ.
3. Впишите в файл **`local.properties`** в корне проекта:

   ```properties
   TMDB_API_KEY=ваш_ключ
   ```

   Файл создаётся Android Studio автоматически (в нём же путь к SDK).
   Если его нет — создайте вручную, сохранив `sdk.dir=`.
4. Пересоберите проект (Gradle подхватит значение при синхронизации).

Ключ попадает в `BuildConfig.TMDB_API_KEY` только в вашу локальную
сборку: `local.properties` находится в `.gitignore` и в репозиторий
не коммитится.

> Без ключа сборка и unit/UI-тесты проходят (тесты используют in-memory
> двойники репозиториев), но приложение не сможет загрузить реальные
> данные TMDB.

### Отладочные параметры `local.properties`

| Свойство | Дефолт | Назначение |
|---|---|---|
| `TMDB_API_KEY` | — | ключ TMDB (выше); попадает только в локальную сборку |
| `tmdb.logging` | `false` | `true` — писать каждый запрос/ответ TMDB в `tmdb_requests.log` на устройстве (D6): время, метод, URL с замаскированным ключом (`api_key=***`), HTTP-код, длительность, размеры, body (обрезка 200 КБ); ротация 10 МБ |
| `pairSource` | `auto` | источник пары: `auto` \| `online` \| `bank` \| `remote` (D8; разобрано в «Способ подбора пар» ниже) |
| `serverBaseUrl` | — (пусто) | базовый URL микросервиса пар (фаза 5, D24+): `http://192.168.1.50:8080` (LAN) или `http://<vps-ip>:8080`. Пусто — `remote` выключен (как сейчас). Действует после пересборки |

Флаг/значение действуют после пересборки. Файл запросов забрать так:

```bash
adb pull /sdcard/Android/data/com.zurus.cinethread/files/tmdb_requests.log
```

---

## Способ подбора пар

На старте игра должна выдать пару актёров с гарантированно решаемой
цепочкой. «Откуда взять пару» — сменный источник (стратегия);
подробно — `docs/pair_sources.md`.

| `pairSource` | Поведение |
|---|---|
| `auto` (по умолчанию) | если глубина покрыта банком — из предгенерированного банка (мгновенно, 0 запросов), иначе — онлайн-поиск (BFS) |
| `online` | только онлайн-поиск (BFS по TMDB) |
| `bank` | только банк; глубина не покрыта — «Подходящей пары не найдено» |
| `remote` | микросервис пар (фаза 5, D24+; URL — `serverBaseUrl` в `local.properties`); пока — заглушка D8 |

Переключение — в `local.properties` (рядом с ключом TMDB):

```properties
pairSource=auto
```

Значение читается на время сборки в `BuildConfig.PAIR_SOURCE` — после
изменения проект пересобрать. Неизвестное значение трактуется как
`auto` (предупреждение в логе). Переключателя в UI нет — это
настройка разработчика.

### Куда класть `pairs_bank_v1.json`

Приложение читает банк **только из assets** — единственный путь:

```
app/src/main/assets/pairs_bank_v1.json
```

Скрипт-генератор D4 (`tools/generate_pair_bank.py`) удалён из репо
2026-12-11 (заменён бэкенд-сервисом; git-история: `08ff9ac`).
Перегенерация не планируется: банк-ассет живёт до выреза TD1 (фаза 6).

Файл из assets шьётся в APK при сборке — после замены файла APK
пересобрать, иначе приложение будет работать со старым банком.

> Текущее состояние: в assets лежит **smoke-банк** (20 актёров,
> глубина 2, 190 пар) — для проверки механики на телефоне;
> перегенерации не планируется — банк живёт до выреза TD1 (фаза 6).
> Формат файла — контракт D4/D7/D13:
> `{version, pool, names, pairs, photos?}` (`photos` — опциональные
> пути фото актёров; без него банк валиден — фото null);
> имена — реальные (D13: фолбэк `person/{id}`, счётчик заглушек в
> сводке прогона); ключ TMDB в файл не попадает.
> Без ассета `auto` и `bank` деградируют gracefully: `auto` — в онлайн
> (без ошибки), `bank` — «Подходящей пары не найдено».

---

## Сборка

```bash
./gradlew assembleDebug    # debug-APK:  app/build/outputs/apk/debug/
./gradlew assembleRelease  # release-APK с R8: app/build/outputs/apk/release/app-release-unsigned.apk
```

Gradle не нужен в системе — используется обёртка `./gradlew`
(при первом запуске скачает Gradle 8.9).

## Тесты и анализ

```bash
./gradlew test        # unit-тесты: domain, data, ViewModel, Compose UI (Robolectric)
./gradlew detekt      # статический анализ (конфиг detekt.yml)
./gradlew lint        # Android Lint
```

- **Compose UI-тесты** (`app/src/test/.../ui/MainActivityUiTest.kt`):
  happy path до победы, отмена перехода, тупик, ошибка сети в MoviePicker.
  Hilt-граф в тестах подменяет `RepositoryModule` in-memory двойниками
  (`UiTestRepositoriesModule`, `@TestInstallIn(replaces=…)`), поэтому
  сценарии детерминированы и не зависят от сети.
- **Room-поведение** (восстановление сессии, undo) покрыто Robolectric-
  тестами `GameSessionRepositoryTest`/`GameViewModelTest`.
- Полный чеклист приёмки — `docs/QA_CHECKLIST.md` (включая ручной смоук
  на реальных данных TMDB и замер бюджета на 10 генерациях).

---

## Структура пакетов

Одно модульное приложение `:app`, пакет `com.zurus.cinethread`
(`docs/02_architecture.md`):

| Пакет | Назначение |
|---|---|
| `core/common` | `Result`, `AppError`, `Clock`, диспатчеры |
| `core/ui` | `UiState`, маппер ошибок, `ChainResolver` |
| `data/remote` | TMDB: Retrofit API, DTO, маппинг ошибок, rate-limit, ApiKey-интерцептор |
| `data/bank` | офлайн-банк пар (assets: `pairs_bank_v1.json`) |
| `data/pairsource` | стратегия источника пары: `auto`/`online`/`bank`/`remote` (D8) |
| `data/local` | Room: сущности, DAO, база, конвертеры |
| `data/repository` | реализации репозиториев домена (TMDB + Room + генератор пар) |
| `data/cache` | in-memory кэш и политика freshness |
| `data/network` | конфигурация сети, наблюдатель офлайна |
| `domain/model` | `Actor`, `Movie`, `GameSession`, `GamePair`, `ChainStep`, `GameResult` |
| `domain/usecase` | игровые UseCase (старт, переход, undo, победа/сдача, тупик) |
| `domain/util` | `Bfs`, `PairGenerator`, `ChainValidator`, `Budget`, `GenCache` |
| `feature/*` | MVVM-фичи: home, rules, game (+setup), moviepicker, actorpicker, transition, chain, result, error |
| `ui/navigation` | маршруты и `NavHost` (аргументы в стеке — переживают process death) |
| `ui/components` | переиспользуемые Compose-компоненты |
| `ui/theme` | Material 3 тема |
| `di` | Hilt-модули (App, Database, Network, Mapper, Repository, PairSource, Device) |

---

## Документация

| Файл | Назначение |
|---|---|
| `docs/QA_CHECKLIST.md` | чеклист приёмки MVP (автоматика + ручной смоук + бюджет) |
| `docs/01_concept.md` | концепция игры (источник правды по геймплею) |
| `docs/02_architecture.md` | архитектура (Compose, Hilt, Clean Architecture, пакеты) |
| `docs/03_data_layer.md` | data layer (TMDB, Room, офлайн) |
| `docs/04_algorithms.md` | алгоритмы (BFS, генерация пар, тупики) |
| `docs/pair_sources.md` | источники пар на старте: `online`/`bank`/`remote`/`auto`, `PAIR_SOURCE` |
| `docs/bank_spec.md` | банк пар: формат файла, пул, проверка, история |
| `docs/05_roadmap.md` | план MVP: 6 этапов, файлы, критерии приёмки |
| `docs/backend_spec.md` (+ `backend_spec_discuss.md`, `backend_debugging.md`) | бэкенд: спека + лог решений + протокол; **зеркала** — владелец сервисный репо |
| `docs/session_protocol.md` | протокол сессии (эстафета, коммиты, правила) |
| `docs/ui_change_rules.md` | правила изменений UI |
| `docs/post_mvp_prompts.md` | бэклог приложения после MVP: P10 (дизайн), P11 (дистрибуция) — актуальны; P1–P9 — архив | 
| `docs/debugging_archive.md` | архив: завершённые циклы D1–D21, промты MVP, заменённые P1–P9 |

> `docs/` — материалы спецификаций (в т.ч. для ИИ); человеческая документация
> — корневые файлы (`README.md`, `docs/QA_CHECKLIST.md`).
