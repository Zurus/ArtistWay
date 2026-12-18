package com.zurus.cinethread.di

import javax.inject.Qualifier

/**
 * D24 (docs/debugging.md): режим работы приложения (`test` / `prod`)
 * из `BuildConfig.APP_MODE` (local.properties `appMode`, default `test`;
 * release-сборка — принудительно `prod`).
 *
 * `test` — фиксированные демо-данные без сети (DemoPairSource +
 * DemoRepository); `prod` — прежний путь (pairSource: auto/online/bank/
 * remote, TMDB-проверка).
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AppMode
