package com.zurus.cinethread.data.pairsource

import com.zurus.cinethread.core.common.Result
import com.zurus.cinethread.data.bank.PairBankLoader
import com.zurus.cinethread.data.remote.TmdbConfigurationProvider
import com.zurus.cinethread.domain.model.ChainStep
import com.zurus.cinethread.domain.repository.PairGenerationError
import com.zurus.cinethread.domain.util.PairGenConfig
import java.io.ByteArrayInputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

/**
 * D8/D13 (docs/debugging.md): BankPairSource — строгий контракт:
 * пара только из банка (0 сетевых запросов на подбор), имена — из
 * `names`, фото — из опционального `photos` (D13: URL собирается
 * как в `PersonMapper`), глубина не покрыта —
 * [PairGenerationError.NoValidPair], **без фолбэка на онлайн**.
 */
class BankPairSourceTest {

    /** Тестовый базовый URL изображений TMDB (как `TmdbImageUrls.DEFAULT_BASE_URL`). */
    private val imageBaseUrl = "https://image.tmdb.org/t/p/"

    private val configProvider = object : TmdbConfigurationProvider {
        override suspend fun getImageBaseUrl(): String = imageBaseUrl
    }

    private val bankJson = """
        {
          "version": 1,
          "pool": [31, 38],
          "names": {"31": "Tom Hanks", "38": "Harrison Ford"},
          "photos": {"31": "/hanks.jpg"},
          "pairs": [
            {"s": 31, "t": 38, "d": 2, "p": [101, 900, 102]},
            {"s": 38, "t": 31, "d": 2, "p": [103, 901, 104]}
          ]
        }
    """.trimIndent()

    /** Тот же банк, но без опционального раздела `photos` (формат до D13). */
    private val bankJsonWithoutPhotos = """
        {
          "version": 1,
          "pool": [31, 38],
          "names": {"31": "Tom Hanks", "38": "Harrison Ford"},
          "pairs": [
            {"s": 31, "t": 38, "d": 2, "p": [101, 900, 102]},
            {"s": 38, "t": 31, "d": 2, "p": [103, 901, 104]}
          ]
        }
    """.trimIndent()

    private val source = BankPairSource(
        PairBankLoader(true) { ByteArrayInputStream(bankJson.toByteArray(Charsets.UTF_8)) },
        configProvider,
    )

    @Test
    fun `covered depth — pair from bank, names from bank, zero network`() = runTest {
        val result = source.pick(PairGenConfig().forDepth(2), seed = 42L)
        val pair = (result as Result.Success).value
        assertEquals(31, pair.startActor.tmdbId, "старт — из банка")
        assertEquals(38, pair.targetActor.tmdbId, "цель — из банка")
        assertEquals("Tom Hanks", pair.startActor.name, "имена — из names банка")
        assertEquals("Harrison Ford", pair.targetActor.name)
        assertEquals(
            "https://image.tmdb.org/t/p/w185/hanks.jpg",
            pair.startActor.photoUrl,
            "D13: фото — базовый URL + w185 + путь из photos банка",
        )
        assertNull(pair.targetActor.photoUrl, "актёра нет в photos — null (как в D7)")
        assertEquals(
            listOf(
                ChainStep(1, 31, 101, 900),
                ChainStep(2, 900, 102, 38),
            ),
            pair.shortestPath,
            "цепочка из p: A→fA→X→fB→B",
        )
        assertEquals(42L, pair.seed)
    }

    @Test
    fun `deterministic by seed`() = runTest {
        val first = (source.pick(PairGenConfig().forDepth(2), seed = 7L) as Result.Success).value
        val second = (source.pick(PairGenConfig().forDepth(2), seed = 7L) as Result.Success).value
        assertEquals(first, second, "один seed — одна пара банка")
        val other = (source.pick(PairGenConfig().forDepth(2), seed = 8L) as Result.Success).value
        assertNotEquals(first, other, "разные seed — разные пары (2 пары в банке)")
    }

    @Test
    fun `uncovered depth — NoValidPair, no online fallback (strict contract)`() = runTest {
        val result = source.pick(PairGenConfig().forDepth(3), seed = 1L)
        assertTrue(result is Result.Failure)
        assertEquals(PairGenerationError.NoValidPair, (result as Result.Failure).error)
    }

    @Test
    fun `empty bank — NoValidPair even for covered-by-name depth`() = runTest {
        val empty = BankPairSource(
            PairBankLoader(true) { ByteArrayInputStream("{}".toByteArray()) },
            configProvider,
        )
        val result = empty.pick(PairGenConfig().forDepth(2), seed = 1L)
        assertTrue(result is Result.Failure)
        assertEquals(PairGenerationError.NoValidPair, (result as Result.Failure).error)
    }

    @Test
    fun `bank without photos section — names kept, photos null (D13)`() = runTest {
        val oldStyle = BankPairSource(
            PairBankLoader(true) {
                ByteArrayInputStream(bankJsonWithoutPhotos.toByteArray(Charsets.UTF_8))
            },
            configProvider,
        )
        // Оба seed’а — обе пары; ищем пару со старт=31 (единственный с фото-записью в новом формате).
        val pair = (1L..8L).map { (oldStyle.pick(PairGenConfig().forDepth(2), seed = it) as Result.Success).value }
            .first { it.startActor.tmdbId == 31 }
        assertEquals("Tom Hanks", pair.startActor.name)
        assertNull(pair.startActor.photoUrl, "старый банк (без photos) — фото null")
    }
}
