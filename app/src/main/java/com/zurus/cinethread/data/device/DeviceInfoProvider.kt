package com.zurus.cinethread.data.device

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings
import com.zurus.cinethread.BuildConfig
import com.zurus.cinethread.core.common.Clock
import com.zurus.cinethread.data.bank.PairBankLoader
import com.zurus.cinethread.data.local.dao.AppSettingDao
import com.zurus.cinethread.data.local.dao.GameSessionDao
import com.zurus.cinethread.data.local.entity.AppSettingEntity
import com.zurus.cinethread.domain.model.DeviceInfo
import com.zurus.cinethread.domain.model.NetworkType
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * D14 (docs/debugging.md): источник информации об устройстве и анонимной
 * идентичности для экрана «О пользователе».
 *
 * Всё — **без разрешений** (манифест: только INTERNET и
 * ACCESS_NETWORK_STATE): системные константы [Build], [Settings.Secure],
 * PackageManager, ConnectivityManager, BatteryManager + Room
 * (анонимная идентичность, число сессий) + [PairBankLoader].
 */
interface DeviceInfoProvider {

    /** Собирает [DeviceInfo]; анонимную идентичность создаёт идемпотентно. */
    suspend fun getDeviceInfo(): DeviceInfo
}

@Singleton
class DeviceInfoProviderImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val appSettingDao: AppSettingDao,
    private val gameSessionDao: GameSessionDao,
    private val pairBankLoader: PairBankLoader,
    private val clock: Clock,
) : DeviceInfoProvider {

    override suspend fun getDeviceInfo(): DeviceInfo {
        val (uuid, firstLaunch) = ensureIdentity()
        val metrics = context.resources.displayMetrics
        val packageInfo = packageInfo()
        return DeviceInfo(
            androidId = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ANDROID_ID,
            ),
            appUuid = uuid,
            firstLaunchMillis = firstLaunch,
            manufacturer = Build.MANUFACTURER,
            model = Build.MODEL,
            androidVersion = Build.VERSION.RELEASE,
            securityPatch = Build.VERSION.SECURITY_PATCH,
            locale = Locale.getDefault().toLanguageTag(),
            timeZone = TimeZone.getDefault().id,
            screenWidthPx = metrics.widthPixels,
            screenHeightPx = metrics.heightPixels,
            screenDpi = metrics.densityDpi,
            networkType = networkType(),
            batteryLevel = batteryLevel(),
            appVersionName = packageInfo.versionName.orEmpty(),
            appBuildNumber = versionCodeOf(packageInfo),
            pairSourceMode = BuildConfig.PAIR_SOURCE,
            appMode = BuildConfig.APP_MODE,
            bankVersion = pairBankLoader.load().version,
            sessionCount = gameSessionDao.count(),
            declaredPermissions = declaredPermissions(),
        )
    }

    /**
     * Анонимная идентичность (D14): свой UUID v4 + дата первого запуска,
     * хранятся в Room `app_settings`. Идемпотентно: повторный вызов
     * возвращает сохранённые значения (UUID умирает при удалении
     * приложения, `ANDROID_ID` — живёт; пара даёт «мягкое»
     * восстановление прогресса после переустановки).
     */
    private suspend fun ensureIdentity(): Pair<String, Long> {
        appSettingDao.getValue(KEY_APP_UUID)?.let { uuid ->
            val first = appSettingDao.getValue(KEY_FIRST_LAUNCH)
                ?.toLongOrNull() ?: System.currentTimeMillis()
            return uuid to first
        }
        val uuid = UUID.randomUUID().toString()
        val first = clock.nowMillis()
        appSettingDao.upsert(AppSettingEntity(KEY_APP_UUID, uuid))
        appSettingDao.upsert(AppSettingEntity(KEY_FIRST_LAUNCH, first.toString()))
        return uuid to first
    }

    /** Тип активной сети (ConnectivityManager — без разрешений). */
    private fun networkType(): NetworkType = runCatching {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE)
            as ConnectivityManager
        val network = manager.activeNetwork ?: return NetworkType.NONE
        val capabilities = manager.getNetworkCapabilities(network)
            ?: return NetworkType.UNKNOWN
        when {
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ->
                NetworkType.WIFI
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ->
                NetworkType.MOBILE
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ->
                NetworkType.ETHERNET
            else -> NetworkType.UNKNOWN
        }
    }.getOrDefault(NetworkType.UNKNOWN)

    /** Заряд батареи из sticky-броадкаста (без разрешений); `-1` — неизвестно. */
    private fun batteryLevel(): Int {
        val intent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull() ?: return -1
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        return if (level >= 0 && scale > 0) level * 100 / scale else -1
    }

    private fun packageInfo(): PackageInfo =
        context.packageManager.getPackageInfo(context.packageName, 0)

    private fun versionCodeOf(info: PackageInfo): Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }

    /**
     * Разрешения, заявленные в манифесте (PackageManager — без разрешений).
     * На API 33+ [PackageInfo.requestedPermissions] без флага
     * GET_PERMISSIONS возвращает null. Автоматически сгенерированное
     * `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (Android 14+) отбрасываем:
     * оно не заявлено разработчиком, а добавляется сборщиком.
     */
    private fun declaredPermissions(): List<String> = runCatching {
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            PackageManager.GET_PERMISSIONS
        } else {
            0
        }
        val info = context.packageManager.getPackageInfo(context.packageName, flags)
        info.requestedPermissions
            ?.filter { !it.endsWith("DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION") }
            ?.toList()
            .orEmpty()
    }.getOrDefault(emptyList())

    private companion object {
        const val KEY_APP_UUID = "app_uuid"
        const val KEY_FIRST_LAUNCH = "first_launch_millis"
    }
}
