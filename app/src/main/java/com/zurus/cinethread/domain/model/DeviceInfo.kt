package com.zurus.cinethread.domain.model

/**
 * Тип сети для экрана «О пользователе» (D14, docs/debugging.md).
 */
enum class NetworkType {
    WIFI,
    MOBILE,
    ETHERNET,
    NONE,
    UNKNOWN,
}

/**
 * D14 (docs/debugging.md): вся информация, которую приложение может
 * получить об устройстве и анонимной идентичности **без разрешений**.
 *
 * «Пользователь» Android-приложения = устройство + анонимные ID
 * ([appUuid] + [androidId]) + аккаунт (не реализован). Жёсткие
 * идентификаторы (IMEI, MAC, серийный номер) закрыты ОС, контакты/гео
 * сознательно не собираем — экран показывает это явно.
 *
 * @property androidId системный анонимный ID (живёт через переустановку).
 * @property appUuid UUID приложения — создаётся при первом запуске
 *   (Room `app_settings`), умирает при удалении приложения.
 * @property firstLaunchMillis дата первого запуска, мс с эпохи.
 * @property batteryLevel заряд 0..100; `-1` — неизвестно.
 * @property pairSourceMode `BuildConfig.PAIR_SOURCE` (auto/online/bank/remote).
 * @property appMode `BuildConfig.APP_MODE` (test/prod, D24).
 * @property bankVersion версия банка из assets (0 — банка нет/бит).
 */
data class DeviceInfo(
    // Идентичность
    val androidId: String?,
    val appUuid: String,
    val firstLaunchMillis: Long,
    // Устройство
    val manufacturer: String,
    val model: String,
    val androidVersion: String,
    val securityPatch: String,
    val locale: String,
    val timeZone: String,
    val screenWidthPx: Int,
    val screenHeightPx: Int,
    val screenDpi: Int,
    val networkType: NetworkType,
    val batteryLevel: Int,
    // Приложение
    val appVersionName: String,
    val appBuildNumber: Long,
    val pairSourceMode: String,
    val appMode: String,
    val bankVersion: Int,
    val sessionCount: Int,
    // Разрешения
    val declaredPermissions: List<String>,
)
