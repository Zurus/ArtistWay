package com.zurus.cinethread.data.demo

import com.zurus.cinethread.core.common.Result
import com.zurus.cinethread.domain.repository.PairGenerationError
import com.zurus.cinethread.domain.util.PairGenConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * D24 (docs/debugging.md): демо-источник режима `test` — глубина 2
 * (и ниже) отдаёт фиксированную пару, 3/4 — понятная ошибка-заглушка.
 */
class DemoPairSourceTest {

    private val source = DemoPairSource()

    @Test
    fun `depth 2 - fixed demo pair`() {
        val result = kotlinx.coroutines.runBlocking { source.pick(PairGenConfig().forDepth(2), null) }
        val pair = (result as Result.Success).value
        assertEquals(DemoData.a1.tmdbId, pair.startActor.tmdbId)
        assertEquals(DemoData.a2.tmdbId, pair.targetActor.tmdbId)
        assertEquals(DemoData.DEMO_PAIR_ID.toLong(), pair.seed)
        // Гарантированное решение: один переход.
        assertEquals(1, pair.shortestPath.size)
        val step = pair.shortestPath.first()
        assertEquals(1, step.fromActorId)
        assertEquals(2, step.toActorId)
        assertTrue(step.movieId in listOf(DemoData.m11.tmdbId, DemoData.m12.tmdbId))
    }

    @Test
    fun `depth 3 and 4 - understandable placeholder error`() {
        for (depth in listOf(3, 4)) {
            val result = kotlinx.coroutines.runBlocking { source.pick(PairGenConfig().forDepth(depth), null) }
            val error = (result as Result.Failure).error
            assertIs<PairGenerationError.BudgetExceeded>(error)
            assertTrue("глубина 2" in error.reason, "reason: ${error.reason}")
        }
    }
}
