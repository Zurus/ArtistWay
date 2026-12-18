package com.zurus.cinethread.data.demo

import com.zurus.cinethread.domain.model.Actor
import com.zurus.cinethread.domain.model.ChainStep
import com.zurus.cinethread.domain.model.GamePair
import com.zurus.cinethread.domain.model.Movie

/**
 * D24 (docs/debugging.md): фиксированные демо-данные для режима `test`.
 *
 * Самый простой сценарий (решение пользователя 2026-12-17): один фильм
 * на всех актёров — любой актёр виден в списке любого другого.
 *
 * Инварианты:
 * - путь 1→2 (1 шаг) существует: happy path до победы одним переходом;
 *   старт 1 сразу даёт «Цель в шаге!» (targetNear);
 * - актёр 3 «тупиковый»: каст его фильма — только он сам (NO_OTHER_ACTORS);
 * - фото нет (`photoUrl = null`) — проверяются neo-плейсхолдеры.
 *
 * ID — простые числа (1..4, 10..13): на экране выбора «свой» фильм
 * (фильм перехода) легко отличить от остального списка.
 */
object DemoData {

    /** ID демо-пары глубины 2. */
    const val DEMO_PAIR_ID: Int = 4242

    val a1: Actor = Actor(1, "Актёр 1", null)

    val a2: Actor = Actor(2, "Актёр 2", null)

    val a3: Actor = Actor(3, "Актёр 3", null)

    val a4: Actor = Actor(4, "Актёр 4", null)

    /** Единый фильм для актёров 1/2/4 — в касте три актёра. */
    val m11: Movie = Movie(11, "Фильм 1", null, null)

    /** Единый фильм для актёров 2/3/4 — в касте три актёра. */
    val m12: Movie = Movie(12, "Фильм 2", null, null)

    /** Фильм актёра 3: единственный, в касте только он (тупик). */
    val m13: Movie = Movie(13, "Фильм 3", null, null)

    /** Демо-пара: старт 1 → цель 2, гарантированное решение — 1 шаг. */
    val pair: GamePair =
        GamePair(
            startActor = a1,
            targetActor = a2,
            shortestPath = listOf(ChainStep(1, 1, 11, 2)),
            seed = DEMO_PAIR_ID.toLong(),
        )

    /** Фильмография: 1, 2 и 4 — по два фильма; 3 — тупик (один, только он). */
    private val actorMovies: Map<Int, List<Movie>> =
        mapOf(
            1 to listOf(m11, m12),
            2 to listOf(m11, m12),
            3 to listOf(m13),
            4 to listOf(m11, m12),
        )

    /** Касты: m11/m12 — по три актёра; m13 — только актёр 3. */
    private val movieCast: Map<Int, List<Actor>> =
        mapOf(
            11 to listOf(a1, a2, a4),
            12 to listOf(a2, a3, a4),
            13 to listOf(a3),
        )

    fun moviesFor(actorId: Int): List<Movie> = actorMovies[actorId].orEmpty()

    fun castOf(movieId: Int): List<Actor> = movieCast[movieId].orEmpty()

    fun actorById(id: Int): Actor =
        when (id) {
            1 -> a1
            2 -> a2
            3 -> a3
            4 -> a4
            else -> Actor(id, "Актёр $id", null)
        }

    fun movieById(id: Int): Movie =
        when (id) {
            11 -> m11
            12 -> m12
            13 -> m13
            else -> Movie(id, "Фильм $id", null, null)
        }
}
