package com.zurus.cinethread.ui

import com.zurus.cinethread.data.pairsource.OnlinePairSource
import com.zurus.cinethread.di.PairSourceModule
import com.zurus.cinethread.domain.repository.GamePairRepository
import com.zurus.cinethread.domain.repository.PairSource
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton

/**
 * Подмена источника пары в Compose UI-тестах.
 *
 * Реальный [PairSourceModule] выбирает стратегию по
 * `BuildConfig.PAIR_SOURCE` (дефолт `auto`). С D7 в assets лежит
 * `pairs_bank_v1.json`, и `auto` на глубине 2 отдаёт пару из банка —
 * с реальными TMDB-именами актёров. UI-тесты этого source set обязаны
 * быть детерминированными (двойники [UiTestDoubles]: «Актёр 1» →
 * «Актёр 3», «Фильм 101»), поэтому стратегия жёстко на онлайн-ветке:
 * [OnlinePairSource] поверх тестового [GamePairRepository].
 *
 * Поведение банка в тестах по-прежнему покрыто отдельно:
 * PairBankLoaderTest, BankPairSourceTest, AutoPairSourceTest.
 */
@Module
@TestInstallIn(
    components = [SingletonComponent::class],
    replaces = [PairSourceModule::class],
)
object UiTestPairSourceModule {

    /** D24: режим в UI-тестах — prod-путь не выбирается (модуль весь
     * заменён), но биндинг нужен для сборки графа. */
    @Suppress("FunctionOnlyReturningConstant")
    @Provides
    @Singleton
    @com.zurus.cinethread.di.AppMode
    fun provideAppMode(): String = "prod"

    @Provides
    @Singleton
    fun providePairSource(gamePairRepository: GamePairRepository): PairSource =
        OnlinePairSource(gamePairRepository)
}
