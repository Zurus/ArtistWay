package com.zurus.cinethread.data.pairsource

import com.zurus.cinethread.core.common.Result
import com.zurus.cinethread.data.bank.BankPair
import com.zurus.cinethread.data.bank.PairBank
import com.zurus.cinethread.data.bank.PairBankLoader
import com.zurus.cinethread.data.remote.TmdbConfigurationProvider
import com.zurus.cinethread.data.remote.TmdbImageUrls
import com.zurus.cinethread.domain.model.Actor
import com.zurus.cinethread.domain.model.ChainStep
import com.zurus.cinethread.domain.model.GamePair
import com.zurus.cinethread.domain.repository.PairGenerationError
import com.zurus.cinethread.domain.repository.PairSource
import com.zurus.cinethread.domain.util.PairGenConfig
import javax.inject.Inject
import java.util.concurrent.ThreadLocalRandom
import kotlin.random.Random

/**
 * D8 (docs/debugging.md): банк-источник — строгий контракт.
 *
 * Пара берётся из оффлайн-банка (D4/D7): подбор пары — 0 сетевых
 * запросов, актёры-концы — из `names` банка, цепочка — из `p`.
 * D13: фото актёров-концов — из опционального раздела `photos` банка
 * (`profile_path` + базовый URL изображений TMDB, как в `PersonMapper`);
 * банка/пути нет — `null` (плейсхолдер, как в D7).
 *
 * **Без фолбэка**: запрошенная глубина не покрыта банком (или банк пуст —
 * ассет отсутствует/бит, флаг `pairSource`/авто-режим решают выше) —
 * [PairGenerationError.NoValidPair].
 */
class BankPairSource @Inject constructor(
    private val pairBankLoader: PairBankLoader,
    private val configurationProvider: TmdbConfigurationProvider,
) : PairSource {

    override suspend fun pick(
        config: PairGenConfig,
        seed: Long?,
    ): Result<GamePair, PairGenerationError> {
        val depth = config.maxSteps
        val bank = pairBankLoader.load()
        if (!bank.coversDepth(depth)) {
            return Result.failure(PairGenerationError.NoValidPair)
        }
        val rng = Random(seed ?: ThreadLocalRandom.current().nextLong())
        val pair = bank.random(depth, rng) ?: return Result.failure(PairGenerationError.NoValidPair)
        return Result.Success(bankToDomain(bank, pair, seed))
    }

    /**
     * BankPair → GamePair (D7/D13): актёры-концы из `names` банка;
     * фото — из `photos` банка (опционально, D13), как в `PersonMapper.toDomain`:
     * `TmdbImageUrls.compose(base, w185, path)`. Промежуточные актёры
     * экраны игры разрешают через `ChainResolver`.
     */
    private suspend fun bankToDomain(bank: PairBank, pair: BankPair, seed: Long?): GamePair {
        val names = bank.names
        val base = configurationProvider.getImageBaseUrl()
        return GamePair(
            startActor = endActor(pair.startId, bank, names, base),
            targetActor = endActor(pair.targetId, bank, names, base),
            shortestPath = bankPath(pair),
            seed = seed,
        )
    }

    /** Актёр-конец из банка: имя из `names`, фото из `photos` (нет — null). */
    private fun endActor(id: Int, bank: PairBank, names: Map<Int, String>, base: String): Actor =
        Actor(
            tmdbId = id,
            name = names[id] ?: "Актёр $id",
            photoUrl = TmdbImageUrls.compose(base, TmdbImageUrls.PROFILE_SIZE, bank.photos[id]),
        )

    /**
     * `p` = 2d−1 ID: [фА₁, фильм₁, фА₂, …, фильм_{d−1}, фА_d]
     * (D4, docs/pair_sources.md §2). ШАГ i (1-based):
     * `from = i == 1 ? startId : p[2i−3]`, `movie = p[2i−2]`,
     * `to = i == d ? targetId : p[2i−1]`.
     */
    private fun bankPath(pair: BankPair): List<ChainStep> =
        (1..pair.depth).map { step ->
            val from = if (step == 1) pair.startId else pair.path[2 * step - 3]
            val movie = pair.path[2 * step - 2]
            val to = if (step == pair.depth) pair.targetId else pair.path[2 * step - 1]
            ChainStep(step, from, movie, to)
        }
}
