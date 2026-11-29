package com.zurus.cinethread.ui

/**
 * Тестовые теги для Compose UI-тестов (docs/05_roadmap.md, Этап 6).
 *
 * Теги нужны там, где нода не находится по тексту (контейнеры,
 * шапки) — например, D11-регрессия «уезжающий верх»: позиция
 * контента проверяется относительно низа TopAppBar.
 */
object TestTags {

    /** TopAppBar экрана партии (D11, GameScreen). */
    const val GAME_APP_BAR = "game_app_bar"
}
