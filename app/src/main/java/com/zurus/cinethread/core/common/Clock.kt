package com.zurus.cinethread.core.common

/**
 * Источник времени для доменных операций и data layer
 * (завершение партии, кэширование, TTL, метки времени).
 *
 * Пространство `core.common` — общий для всех слоёв, поэтому домен
 * и data-слой зависят от [Clock], не нарушая правило «в domain нет
 * Android/Room/Retrofit» (docs/05_roadmap.md, Этап 3).
 * Дубль `data.time.Clock` удалён (D22-рефакторинг, волна 1).
 *
 * В продакшене — системные часы (`di/AppModule`); в unit-тестах —
 * фиксированное/управляемое значение для детерминизма.
 */
fun interface Clock {

    /** Текущее время, мс с эпохи. */
    fun nowMillis(): Long
}
