package com.zurus.cinethread.data.demo

import com.zurus.cinethread.core.common.AppError
import com.zurus.cinethread.core.common.Result
import com.zurus.cinethread.domain.model.Actor
import com.zurus.cinethread.domain.model.Movie
import com.zurus.cinethread.domain.repository.ActorRepository
import com.zurus.cinethread.domain.repository.DataAvailabilityChecker
import com.zurus.cinethread.domain.repository.MovieRepository
import javax.inject.Inject

/**
 * D24 (docs/debugging.md): фиктивные репозитории режима `test` —
 * единый объект для трёх контрактов (сети нет вовсе, TMDB не участвует).
 *
 * Данные — [DemoData]. Чужие ID (не демо) — не «ошибка, а пустой результат»:
 * [ActorRepository.getActor] для неизвестного ID возвращает нейтрального
 * актёра (UI не упирается в DataInvalid на краевых переходах).
 */
class DemoRepository @Inject constructor() :
    ActorRepository,
    MovieRepository,
    DataAvailabilityChecker {

    // --- ActorRepository ---------------------------------------------------

    override suspend fun getActor(actorId: Int): Result<Actor, AppError> =
        Result.Success(DemoData.actorById(actorId))

    override suspend fun getActorMovies(actorId: Int): Result<List<Movie>, AppError> =
        Result.Success(DemoData.moviesFor(actorId))

    // --- MovieRepository ---------------------------------------------------

    override suspend fun getMovie(movieId: Int): Result<Movie, AppError> =
        Result.Success(DemoData.movieById(movieId))

    override suspend fun getMovieCast(movieId: Int): Result<List<Actor>, AppError> =
        Result.Success(DemoData.castOf(movieId))

    // --- DataAvailabilityChecker -------------------------------------------
    // Режим test «доступен» всегда: индикатор на Home показывает зелёную
    // точку + текст «Демо-режим: данные фиксированные, сети нет»
    // (решение пользователя 2026-12-17: «покажи всё»).

    override suspend fun check(): Result<Unit, AppError> = Result.Success(Unit)
}
