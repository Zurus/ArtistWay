# Мокапы экранов (рецептура)

Как агенту показывать экраны приложения **без запуска телефона** — реконструкция из
кода + статичная HTML-галерея в артефакте. Проверено: цикл «экраны на старте и
загрузке» (галерея из 17 кадров).

## Источники (где что брать)

| Что | Откуда |
|---|---|
| Список экранов (маршруты) | `app/src/main/java/com/zurus/cinethread/ui/navigation/AppNavHost.kt` (12 маршрутов) |
| Все тексты (подписи, ошибки, кнопки) | `app/src/main/res/values/strings.xml` — **дословно, без выдумок** |
| Состояния Loading/Error/Empty | `app/src/main/java/com/zurus/cinethread/ui/components/LoadingState.kt` (там же `UiStateView`, `ErrorBox`, `EmptyState` из `EmptyState.kt`) |
| Карточки/размеры | `ui/components/ActorCard.kt` (портрет `ActorPhoto`), `MovieCard.kt` (постер), `ui/components/OfflineBanner.kt` |
| Вёрстка конкретных экранов | `app/src/main/java/com/zurus/cinethread/feature/*/…Screen.kt` |
| Палитра | `ui/theme/Color.kt` + `Theme.kt` |

Скриншоты из `debugging/*.PNG` — ground truth для человека; текущая модель агента
**не видит картинки**, поэтому опирается только на код.

## Правила

1. Текст — только из `strings.xml`. Форматные строки (`%1$s`, `%1$d`) — подставить
   примерные значения и пометить, что данные примерные.
2. Размеры брать из компонентов/экранов на момент работы (меняются, например D21).
3. Цвета — fallback тёмная тема M3 (ниже). На Android 12+ включён dynamic color —
   в галерее это пометить одной строкой.
4. Аватар без фото = серый круг с силуэтом (как placeholder приложения).
5. Каждый кадр подписывать: `маршрут · состояние` (например `Setup · загрузка`).
6. Экраны, чей composable не читался, помечать как «по образцу» (единый паттерн:
   TopAppBar + Card + кнопки + UiStateView).

## Палитра (M3 dark fallback, из Color.kt)

```
surface        #1C1B1F   surface-2 (card) #2B2930   surface-3 (placeholder) #36343B
on-surface     #E6E0E9   on-surface-variant #CAC4D0  outline #938F99
primary        #D0BCFF   on-primary #4F378B
secondary      #CCC2DC   tertiary #EFB8C8
оффлайн-баннер  фон #3C3021, текст #ECC87A
успех (TMDB ок) #A5D6A7
```

## Матрица экранов и состояний

Маршруты: `HOME`, `RULES`, `ABOUT`, `GAME_SETUP`, `GAME`, `MOVIE_PICKER`,
`ACTOR_PICKER`, `TRANSITION`, `RESULT`, `RESULT_NONWIN`, `CHAIN`, `ERROR`.

Общие состояния (обёртка `UiStateView`): **Loading** — спиннер + «Загрузка…»,
**Error** — заголовок/текст + «Повторить», **Empty** — текст + кнопка действия,
**Content** — список/контент. Плюс **OfflineBanner** («Нет сети — показываются
сохранённые данные») над контентом и диалоги (DeadEnd, Сдаться, Transition-ошибка).

## Формат результата

HTML-артефакт: сетка phone-фреймов **248×470px**, скругление 26px, чёрная рамка 6px.
Группы по смыслу («Старт», «Игра и состояния»). Вся CSS-база — в
`debugging/screens_template.html`; мокап = шаблон + подставленные тексты/кадры.

## Быстрый прогон (для следующего цикла)

1. Прочитать `docs/ui_mockups.md` + `debugging/screens_template.html`.
2. Перечитать `strings.xml` (всегда) и **только изменённые** `feature/*/…Screen.kt`
   (список даёт пользователь или берётся из `git diff`/сводки).
3. Собрать HTML по шаблону, подписать кадры, выдать артефакт.

## Команда для запуска визуализации

> **Покажи экраны по `docs/ui_mockups.md`** (что: все | список маршрутов |
> «что изменилось в D..»; изменились файлы: …)
