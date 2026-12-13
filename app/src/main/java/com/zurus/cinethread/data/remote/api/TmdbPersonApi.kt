package com.zurus.cinethread.data.remote.api

import com.zurus.cinethread.data.remote.dto.TmdbPersonDto
import com.zurus.cinethread.data.remote.dto.TmdbPersonMovieCreditsResponseDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Эндпоинты TMDB по актёрам (docs/03_data_layer.md §3).
 *
 * Локаль фиксирована `en-US`: параметр вынесен, чтобы в будущем
 * переключить локаль без изменения DTO.
 */
interface TmdbPersonApi {

    @GET("person/{person_id}")
    suspend fun getPerson(
        @Path("person_id") personId: Int,
        @Query("language") language: String = LANGUAGE,
    ): TmdbPersonDto

    @GET("person/{person_id}/movie_credits")
    suspend fun getPersonMovieCredits(
        @Path("person_id") personId: Int,
        @Query("language") language: String = LANGUAGE,
    ): TmdbPersonMovieCreditsResponseDto

    companion object {
        const val LANGUAGE = "en-US"
    }
}
