package com.zurus.cinethread.di

import com.zurus.cinethread.data.demo.DemoRepository
import com.zurus.cinethread.data.repository.ActorRepositoryImpl
import com.zurus.cinethread.data.repository.MovieRepositoryImpl
import com.zurus.cinethread.data.remote.TmdbAvailabilityChecker
import com.zurus.cinethread.domain.repository.ActorRepository
import com.zurus.cinethread.domain.repository.DataAvailabilityChecker
import com.zurus.cinethread.domain.repository.MovieRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * D24 (docs/debugging.md): выбор реализации data layer по режиму
 * `@AppMode` (local.properties `appMode`, default `test`;
 * release — принудительно `prod`).
 *
 * `test` — [DemoRepository] (один объект закрывает все три контракта:
 * фиксированные демо-данные, сети нет вовсе); `prod` — реальные
 * TMDB-реализации. Отдельный модуль (а не [RepositoryModule]): Hilt
 * не поддерживает условные @Binds, а @Provides нужны @Provides-модуль.
 */
@Module
@InstallIn(SingletonComponent::class)
object DataModeModule {

    @Provides
    @Singleton
    fun provideActorRepository(
        @AppMode appMode: String,
        demo: DemoRepository,
        tmdb: ActorRepositoryImpl,
    ): ActorRepository = if (appMode == APP_MODE_TEST) demo else tmdb

    @Provides
    @Singleton
    fun provideMovieRepository(
        @AppMode appMode: String,
        demo: DemoRepository,
        tmdb: MovieRepositoryImpl,
    ): MovieRepository = if (appMode == APP_MODE_TEST) demo else tmdb

    @Provides
    @Singleton
    fun provideDataAvailabilityChecker(
        @AppMode appMode: String,
        demo: DemoRepository,
        tmdb: TmdbAvailabilityChecker,
    ): DataAvailabilityChecker = if (appMode == APP_MODE_TEST) demo else tmdb

    private const val APP_MODE_TEST = "test"
}
