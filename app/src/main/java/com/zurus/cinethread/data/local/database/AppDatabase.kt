package com.zurus.cinethread.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.zurus.cinethread.data.local.dao.ActorDao
import com.zurus.cinethread.data.local.dao.ActorMovieCreditDao
import com.zurus.cinethread.data.local.dao.AppSettingDao
import com.zurus.cinethread.data.local.dao.GameSessionDao
import com.zurus.cinethread.data.local.dao.MovieCastDao
import com.zurus.cinethread.data.local.dao.MovieDao
import com.zurus.cinethread.data.local.entity.ActorEntity
import com.zurus.cinethread.data.local.entity.ActorMovieCreditEntity
import com.zurus.cinethread.data.local.entity.AppSettingEntity
import com.zurus.cinethread.data.local.entity.ChainStepEntity
import com.zurus.cinethread.data.local.entity.GameSessionEntity
import com.zurus.cinethread.data.local.entity.MovieCastEntity
import com.zurus.cinethread.data.local.entity.MovieEntity

/**
 * Room-база «КиноНить» (docs/03_data_layer.md §2).
 * v1: схема целиком сразу (без миграций в MVP).
 * v2 (D14): таблица `app_settings` (анонимная идентичность — UUID и
 * дата первого запуска); до релиза апгрейд деструктивный
 * (`fallbackToDestructiveMigration` в `di/DatabaseModule`), после
 * релиза — реальные Migration-объекты.
 */
@Database(
    entities = [
        ActorEntity::class,
        MovieEntity::class,
        MovieCastEntity::class,
        ActorMovieCreditEntity::class,
        GameSessionEntity::class,
        ChainStepEntity::class,
        AppSettingEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun actorDao(): ActorDao

    abstract fun movieDao(): MovieDao

    abstract fun movieCastDao(): MovieCastDao

    abstract fun actorMovieCreditDao(): ActorMovieCreditDao

    abstract fun gameSessionDao(): GameSessionDao

    abstract fun appSettingDao(): AppSettingDao
}
