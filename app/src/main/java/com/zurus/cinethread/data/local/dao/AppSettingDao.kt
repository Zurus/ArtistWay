package com.zurus.cinethread.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.zurus.cinethread.data.local.entity.AppSettingEntity

/**
 * D14 (docs/debugging.md): доступ к таблице `app_settings` (key/value).
 */
@Dao
interface AppSettingDao {

    @Query("SELECT value FROM app_settings WHERE key = :key")
    suspend fun getValue(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(setting: AppSettingEntity)
}
