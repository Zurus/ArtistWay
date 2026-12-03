package com.zurus.cinethread.di

import android.content.Context
import androidx.room.Room
import com.zurus.cinethread.data.local.dao.ActorDao
import com.zurus.cinethread.data.local.dao.ActorMovieCreditDao
import com.zurus.cinethread.data.local.dao.AppSettingDao
import com.zurus.cinethread.data.local.dao.GameSessionDao
import com.zurus.cinethread.data.local.dao.MovieCastDao
import com.zurus.cinethread.data.local.dao.MovieDao
import com.zurus.cinethread.data.local.database.AppDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Room-база и DAO (docs/03_data_layer.md §2).
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, DATABASE_NAME)
            // MVP: миграции не сохраняются, схема меняется деструктивно
            // (v2 — D14: таблица app_settings; реальных пользователей ещё нет).
            // После релиза v0.1.0 — реальные Migration-объекты.
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideActorDao(database: AppDatabase): ActorDao = database.actorDao()

    @Provides
    fun provideMovieDao(database: AppDatabase): MovieDao = database.movieDao()

    @Provides
    fun provideMovieCastDao(database: AppDatabase): MovieCastDao = database.movieCastDao()

    @Provides
    fun provideActorMovieCreditDao(database: AppDatabase): ActorMovieCreditDao = database.actorMovieCreditDao()

    @Provides
    fun provideGameSessionDao(database: AppDatabase): GameSessionDao = database.gameSessionDao()

    @Provides
    fun provideAppSettingDao(database: AppDatabase): AppSettingDao = database.appSettingDao()

    private const val DATABASE_NAME = "cinethread.db"
}
