package com.zurus.cinethread.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * D14 (docs/debugging.md): простое key/value-хранилище настроек приложения
 * в Room (таблица `app_settings`). Используется для анонимной идентичности:
 * UUID приложения и дата первого запуска (см. `DeviceInfoProviderImpl`).
 */
@Entity(tableName = "app_settings")
data class AppSettingEntity(
    @PrimaryKey val key: String,
    val value: String,
)
