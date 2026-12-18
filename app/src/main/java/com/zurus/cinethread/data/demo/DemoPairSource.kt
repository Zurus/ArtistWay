package com.zurus.cinethread.data.demo

import com.zurus.cinethread.core.common.Result
import com.zurus.cinethread.domain.model.GamePair
import com.zurus.cinethread.domain.repository.PairGenerationError
import com.zurus.cinethread.domain.repository.PairSource
import com.zurus.cinethread.domain.util.PairGenConfig
import javax.inject.Inject

/**
 * D24 (docs/debugging.md): источник демо-пары для режима `test`.
 *
 * Без сети: глубина 2 — фиксированная пара из [DemoData] (happy path:
 * один переход до цели); глубины 3/4 — понятная ошибка-заглушка
 * (решение пользователя 2026-12-17: заглушка, не молчаливый успех).
 */
class DemoPairSource @Inject constructor() : PairSource {

    override suspend fun pick(config: PairGenConfig, seed: Long?): Result<GamePair, PairGenerationError> {
        return if (config.maxSteps <= 2) {
            Result.Success(DemoData.pair)
        } else {
            Result.failure(
                PairGenerationError.BudgetExceeded(
                    "demo: в тестовом режиме доступна только глубина 2",
                ),
            )
        }
    }
}
