package com.zurus.cinethread.data.device

import android.content.ContentResolver
import android.content.Context
import android.provider.Settings
import android.os.Build
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.zurus.cinethread.BuildConfig
import com.zurus.cinethread.core.common.Clock
import com.zurus.cinethread.data.bank.AssetReader
import com.zurus.cinethread.data.bank.PairBankLoader
import com.zurus.cinethread.data.local.database.AppDatabase
import com.zurus.cinethread.data.local.entity.GameSessionEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowSettings
import org.robolectric.util.ReflectionHelpers
import java.io.ByteArrayInputStream
import java.io.FileNotFoundException
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

/**
 * D14 (docs/debugging.md): DeviceInfoProvider — идентичность, системные
 * поля, манифест, Room-подсчёт. Robolectric (без Hilt: двойники собираем
 * руками).
 */
@RunWith(RobolectricTestRunner::class)
class DeviceInfoProviderTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun database(): AppDatabase =
        Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

    private fun provider(
        db: AppDatabase,
        bankJson: String? = null,
        clock: Clock = Clock { FIXED_MILLIS },
    ) = DeviceInfoProviderImpl(
        context,
        db.appSettingDao(),
        db.gameSessionDao(),
        PairBankLoader(true) { name ->
            bankJson?.let { ByteArrayInputStream(it.toByteArray()) }
                ?: throw FileNotFoundException("assets/$name: нет банка в тесте")
        },
        clock,
    )

    @Test
    fun `first call creates identity and second call returns the same values (D14)`() {
        val db = database()
        val first = runBlocking { provider(db).getDeviceInfo() }
        val second = runBlocking { provider(db).getDeviceInfo() }

        assertEquals(first.appUuid, second.appUuid)
        assertEquals(first.firstLaunchMillis, second.firstLaunchMillis)
        assertEquals(FIXED_MILLIS, second.firstLaunchMillis)
        // UUID v4 — валидный UUID.
        UUID.fromString(first.appUuid)
    }

    @Test
    fun `system identity and build fields (D14)`() {
        // Robolectric 4.14: ANDROID_ID по умолчанию null; putString в
        // ShadowSettings.ShadowSecure — protected, ставим через рефлексию.
        ReflectionHelpers.callStaticMethod<Boolean>(
            ShadowSettings.ShadowSecure::class.java,
            "putString",
            ReflectionHelpers.ClassParameter(ContentResolver::class.java, context.contentResolver),
            ReflectionHelpers.ClassParameter(String::class.java, Settings.Secure.ANDROID_ID),
            ReflectionHelpers.ClassParameter(String::class.java, "test-android-id-123"),
        )
        val info = runBlocking { provider(database()).getDeviceInfo() }

        assertEquals("test-android-id-123", info.androidId)
        assertEquals(Build.MANUFACTURER, info.manufacturer)
        assertEquals(Build.MODEL, info.model)
        assertEquals(Build.VERSION.RELEASE, info.androidVersion)
        assertEquals(Locale.getDefault().toLanguageTag(), info.locale)
        assertEquals(TimeZone.getDefault().id, info.timeZone)
        assertTrue(info.screenWidthPx > 0)
        assertTrue(info.screenHeightPx > 0)
    }

    @Test
    fun `declared permissions come from manifest (D14)`() {
        val info = runBlocking { provider(database()).getDeviceInfo() }

        assertTrue(
            "INTERNET должен быть заявлен в манифесте: ${info.declaredPermissions}",
            "android.permission.INTERNET" in info.declaredPermissions,
        )
        assertTrue(
            "ACCESS_NETWORK_STATE должен быть заявлен в манифесте",
            "android.permission.ACCESS_NETWORK_STATE" in info.declaredPermissions,
        )
        // Больше ничего не запрашиваем (D14; авто-разрешение
        // DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION отбрасывается провайдером).
        assertEquals(2, info.declaredPermissions.size)
    }

    @Test
    fun `session count comes from room (D14)`() {
        val db = database()
        runBlocking {
            db.gameSessionDao().upsert(
                GameSessionEntity(
                    sessionId = "s1",
                    startPersonId = 1,
                    targetPersonId = 2,
                    currentPersonId = 1,
                    status = "in_progress",
                    startedAtMillis = 0,
                    updatedAtMillis = 0,
                    finishedAtMillis = null,
                    stepCount = 0,
                    shortestPathJson = null,
                    generationSeed = null,
                ),
            )
        }
        val info = runBlocking { provider(db).getDeviceInfo() }

        assertEquals(1, info.sessionCount)
    }

    @Test
    fun `bank version and pair source mode (D14)`() {
        val withBank = runBlocking {
            provider(
                database(),
                """{"version":1,"pool":[1,2],"names":{"1":"A","2":"B"},"pairs":[]}""",
            ).getDeviceInfo()
        }
        val withoutBank = runBlocking { provider(database()).getDeviceInfo() }

        assertEquals(1, withBank.bankVersion)
        assertEquals(0, withoutBank.bankVersion)
        assertEquals(BuildConfig.PAIR_SOURCE, withBank.pairSourceMode)
    }

    @Test
    fun `network type and battery are sane (D14)`() {
        val info = runBlocking { provider(database()).getDeviceInfo() }

        assertNotNull(info.networkType)
        assertTrue(
            "batteryLevel вне диапазона -1..100: ${info.batteryLevel}",
            info.batteryLevel in -1..100,
        )
        assertTrue(info.appVersionName.isNotBlank())
    }

    private companion object {
        const val FIXED_MILLIS = 1_700_000_000_000L
    }
}
