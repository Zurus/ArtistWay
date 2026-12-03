package com.zurus.cinethread.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.zurus.cinethread.MainActivity
import com.zurus.cinethread.data.device.DeviceInfoProvider
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * D14 (docs/debugging.md): экран «О пользователе» — переход с Home и
 * наличие всех пяти разделов. Полнографный Hilt-тест (реальные Room,
 * PairBankLoader, DeviceInfoProvider — сеть не требуется).
 *
 * Два неочевидных момента (обнаружены при отладке D14):
 * 1. **Пре-ворм провайдера в [setUp]**: холодное первое открытие
 *   Room-файловой БД + загрузка банка в «свежем» JVM идут в
 *   viewModelScope на IO-нити одновременно с активной отрисовкой
 *   (NATIVE-графика, жёсткий polling дерева) и на разных машинах
 *   укладываются от ~0.6 с до >15 с. Один вызов провайдера до UI
 *   снимает дисперсию; сам провайдер покрыт
 *   [com.zurus.cinethread.data.device.DeviceInfoProviderTest].
 * 2. **Дерево без мержинга**: в TopAppBar заголовок «О пользователе»
 *   мержится с contentDescription «Назад» назад-кнопки, и точный
 *   `hasText` по мерженному дереву ноду не находит.
 *
 * Экран выше вьюпорта (контент в verticalScroll): нижние разделы
 * лежат ниже «склада» — [expectVisible] прокручивает ноду в зону
 * видимости (performScrollTo — no-op, если скроллабельного предка
 * нет) и только потом проверяет `isDisplayed`.
 */
@OptIn(ExperimentalTestApi::class)
@HiltAndroidTest
@Config(application = HiltTestApplication::class, qualifiers = "w480dp-h960dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class AboutDeviceUiTest {

    @get:Rule
    val hiltRule: HiltAndroidRule = HiltAndroidRule(this)

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var deviceInfoProvider: DeviceInfoProvider

    @Before
    fun setUp() {
        hiltRule.inject()
        // Пре-ворм: первое открытие Room (таблицы v2) + идентичность +
        // банк выполняются ДО UI — без этого время загрузки экрана в
        // тесте нестабильно (см. KDoc, пункт 1).
        runBlocking { deviceInfoProvider.getDeviceInfo() }
    }

    @Test
    fun `about screen is reachable from home and shows all five sections (D14)`() {
        // Кнопка «О пользователе» на Home (всегда видна, D14).
        waitForText("О пользователе")
        composeRule.onNodeWithText("О пользователе").performClick()

        // Заголовок экрана.
        expectVisible("О пользователе")

        // Пять разделов (D14).
        expectVisible("Идентичность")
        expectVisible("Устройство")
        expectVisible("Приложение")
        expectVisible("Разрешения")
        expectVisible("Не собираем")

        // Ключевые строки: идентичность и «не собираем».
        expectVisible("ANDROID_ID")
        expectVisible("ID приложения (UUID)")
        expectVisible("Аккаунт")
        expectVisible("нет")
        expectVisible("Больше ничего не запрашиваем")
    }

    // --- Хелперы (как в MainActivityUiTest) -------------------------------

    private fun expectVisible(text: String) {
        composeRule.waitUntil(
            "нода «$text» стала видимой",
            WAIT_MS,
            {
                val nodes = composeRule.onAllNodesWithText(text, useUnmergedTree = true)
                val found = runCatching { nodes.fetchSemanticsNodes().size }.getOrDefault(0)
                if (found == 0) return@waitUntil false
                if (!safeDisplayed(nodes.onFirst())) {
                    // Нода ниже вьюпорта — прокручиваем в зону видимости.
                    // После скролла пересоздаём взаимодействие: позиция
                    // ноды в уже полученном объекте не обновляется.
                    safeScrollTo(nodes.onFirst())
                }
                composeRule
                    .onAllNodesWithText(text, useUnmergedTree = true)
                    .onFirst()
                    .let { safeDisplayed(it) }
            },
        )
    }

    private fun safeDisplayed(node: androidx.compose.ui.test.SemanticsNodeInteraction): Boolean =
        runCatching { node.isDisplayed() }.getOrDefault(false)

    private fun safeScrollTo(node: androidx.compose.ui.test.SemanticsNodeInteraction) {
        // no-op для нод без скроллабельного предка и т.п.
        runCatching { node.performScrollTo() }
    }

    private fun waitForText(text: String) {
        composeRule.waitUntilAtLeastOneExists(hasText(text), WAIT_MS)
    }
}

private const val WAIT_MS: Long = 15_000
