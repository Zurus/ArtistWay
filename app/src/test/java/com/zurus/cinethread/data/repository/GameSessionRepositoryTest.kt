package com.zurus.cinethread.data.repository

import com.zurus.cinethread.core.common.AppError
import com.zurus.cinethread.core.common.Result
import com.zurus.cinethread.data.local.entity.ChainStepEntity
import com.zurus.cinethread.domain.model.Actor
import com.zurus.cinethread.domain.model.ChainStep
import com.zurus.cinethread.domain.model.GamePair
import com.zurus.cinethread.domain.model.GameResult
import com.zurus.cinethread.domain.model.GameResultReason
import com.zurus.cinethread.domain.model.GameSession
import com.zurus.cinethread.domain.model.GameSessionStatus
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Unit-тесты `GameSessionRepositoryImpl` (docs/05_roadmap.md, Этап 2):
 * сохранение/восстановление активной партии, сортировка шагов по
 * `stepIndex`, commit/undo, завершение.
 */
@RunWith(RobolectricTestRunner::class)
class GameSessionRepositoryTest : TmdbRepositoryTest() {

    @Test
    fun startSession_savesSessionActorsAndReturnsDomain() = runBlocking {
        val result = gameSessionRepository().startSession(pair())

        val session = (result as Result.Success).value
        assertEquals(GameSessionStatus.IN_PROGRESS, session.status)
        assertEquals(0, session.stepCount)
        assertEquals(START_ID, session.currentActor.tmdbId)
        assertEquals(pair().shortestPath, session.shortestPath)

        val entity = gameSessionDao.getActive(GameSessionStatus.IN_PROGRESS.name)
        assertNotNull("Партия сохранена в Room", entity)
        assertEquals(START_ID, entity!!.startPersonId)
        assertEquals(TARGET_ID, entity.targetPersonId)
        assertEquals(42L, entity.generationSeed)
        assertNotNull(entity.shortestPathJson)
        assertNotNull(actorDao.getById(START_ID))
        assertNotNull(actorDao.getById(TARGET_ID))
    }

    @Test
    fun startSession_keepsProfilePathFromPhotoUrl() = runBlocking {
        gameSessionRepository().startSession(
            GamePair(
                startActor = Actor(START_ID, "Start", "${imageBaseUrl}w185/start.jpg"),
                targetActor = actor(TARGET_ID, "Target"),
                shortestPath = emptyList(),
                seed = null,
            )
        )

        assertEquals("/start.jpg", actorDao.getById(START_ID)?.profilePath)
    }

    @Test
    fun findSession_photoFetchFailed_keepsBankNamesAndNullPhotos() = runBlocking {
        // D13/D17: банк-пара не несёт фото, fallback-запрос D17 провалился (404) —
        // фото остаётся null (заглушка в UI), но имена из `names` банка обязаны
        // выжить через Room и попасть в UI стартового экрана.
        val repository = gameSessionRepository()
        enqueueError(404) // D17: fallback при старте (start)
        enqueueError(404) // D17: fallback при старте (target)
        enqueueError(404) // D17: повторный fallback при загрузке
        enqueueError(404)
        val session = repository.startSession(pair()).getOrThrow()

        val loaded = repository.findSession(session.sessionId)

        assertNotNull("Партия найдена", loaded)
        assertEquals("Имя стартового актёра из банка", "Start", loaded!!.startActor.name)
        assertEquals("Имя целевого актёра из банка", "Target", loaded.targetActor.name)
        assertEquals("Имя текущего актёра (== старт)", "Start", loaded.currentActor.name)
        assertNull("У банк-актёра нет фото (заглушка в UI)", loaded.startActor.photoUrl)
        assertEquals("Fallback-запрос выполнен (по 1 на актёра)", 4, requestCount())
    }

    @Test
    fun findSession_bankStylePair_photoFetchFailed_keepsNamesAndNullPhotos() = runBlocking {
        val repository = gameSessionRepository()
        enqueueError(404) // D17: fallback при старте (start)
        enqueueError(404) // D17: fallback при старте (target)
        enqueueError(404) // D17: повторный fallback при загрузке
        enqueueError(404)
        val bankPair = GamePair(
            startActor = Actor(START_ID, "Кира Найтли", null),
            targetActor = Actor(TARGET_ID, "Том Хиддлстон", null),
            shortestPath = listOf(step(1, START_ID, 11, MID_ID), step(2, MID_ID, 12, TARGET_ID)),
            seed = null,
        )
        val started = repository.startSession(bankPair).getOrThrow()

        val loaded = repository.findSession(started.sessionId)

        assertNotNull("Партия найдена", loaded)
        assertEquals("Имя старта из банка сохранено", "Кира Найтли", loaded!!.startActor.name)
        assertEquals("Имя цели из банка сохранено", "Том Хиддлстон", loaded.targetActor.name)
        assertEquals("Текущий актёр = старт, имя сохранено", "Кира Найтли", loaded.currentActor.name)
        assertNull("Банк не хранит фото, запрос провалился", loaded.startActor.photoUrl)
        assertNull("Банк не хранит фото, запрос провалился", loaded.targetActor.photoUrl)
    }

    @Test
    fun commitStep_updatesCurrentActorAndStepCount() = runBlocking {
        val repository = gameSessionRepository()
        val session = repository.startSession(pair()).getOrThrow()

        val afterFirst = repository.commitStep(session, step(1, START_ID, 11, MID_ID)).getOrThrow()
        val afterSecond = repository.commitStep(afterFirst, step(2, MID_ID, 12, TARGET_ID)).getOrThrow()

        assertEquals(1, afterFirst.stepCount)
        assertEquals(MID_ID, afterFirst.currentActor.tmdbId)
        assertEquals(2, afterSecond.stepCount)
        assertEquals(TARGET_ID, afterSecond.currentActor.tmdbId)
        assertEquals(2, gameSessionDao.getSteps(activeSessionId()).size)
    }

    @Test
    fun commitStep_wrongStepIndex_rejected() = runBlocking {
        val repository = gameSessionRepository()
        val session = repository.startSession(pair()).getOrThrow()

        val result = repository.commitStep(session, step(2, START_ID, 11, MID_ID))

        assertEquals(AppError.DataInvalid::class, (result as Result.Failure).error::class)
        assertEquals(0, gameSessionDao.getSteps(activeSessionId()).size)
    }

    @Test
    fun undoLastStep_revertsCurrentActorAndStepCount() = runBlocking {
        val repository = gameSessionRepository()
        val session = repository.startSession(pair()).getOrThrow()
        repository.commitStep(session, step(1, START_ID, 11, MID_ID)).getOrThrow()
        repository.commitStep(session, step(2, MID_ID, 12, TARGET_ID)).getOrThrow()

        val afterUndo = repository.undoLastStep(session).getOrThrow()

        assertEquals(1, afterUndo.stepCount)
        assertEquals(MID_ID, afterUndo.currentActor.tmdbId)
        assertEquals(1, gameSessionDao.getSteps(activeSessionId()).size)
    }

    @Test
    fun undoLastStep_emptyChain_rejected() = runBlocking {
        val repository = gameSessionRepository()
        val session = repository.startSession(pair()).getOrThrow()

        val result = repository.undoLastStep(session)

        assertEquals(AppError.DataInvalid::class, (result as Result.Failure).error::class)
    }

    @Test
    fun finishSession_won_setsStatusAndFinishedAt() = runBlocking {
        val repository = gameSessionRepository()
        val session = repository.startSession(pair()).getOrThrow()
        repository.commitStep(session, step(1, START_ID, 11, MID_ID)).getOrThrow()
        val result = gameResult(session, GameResultReason.WIN)

        val finished = repository.finishSession(session, result).getOrThrow()

        assertEquals(GameSessionStatus.WON, finished.status)
        assertEquals(result.finishedAtMillis, finished.finishedAtMillis)
        assertNull("Завершённая партия больше не активна", repository.restoreActiveSession())
    }

    @Test
    fun finishSession_newGame_mapsToSurrendered() = runBlocking {
        val repository = gameSessionRepository()
        val session = repository.startSession(pair()).getOrThrow()
        val result = gameResult(session, GameResultReason.NEW_GAME)

        val finished = repository.finishSession(session, result).getOrThrow()

        assertEquals(GameSessionStatus.SURRENDERED, finished.status)
    }

    @Test
    fun restoreActiveSession_returnsSessionWithStepsSortedByIndex() = runBlocking {
        val repository = gameSessionRepository()
        repository.startSession(pair()).getOrThrow()
        // Шаги записаны в Room вразнобой — восстановление должно отсортировать.
        val entity = gameSessionDao.getActive(GameSessionStatus.IN_PROGRESS.name)!!
        gameSessionDao.upsertSteps(
            listOf(
                stepEntity(entity.sessionId, 2, MID_ID, 12, TARGET_ID),
                stepEntity(entity.sessionId, 1, START_ID, 11, MID_ID),
            )
        )
        gameSessionDao.upsert(entity.copy(stepCount = 2, currentPersonId = TARGET_ID))

        val restored = repository.restoreActiveSession()

        assertNotNull("Активная партия восстановлена", restored)
        assertEquals(listOf(1, 2), restored!!.chain.map { it.stepIndex })
        assertEquals(TARGET_ID, restored.currentActor.tmdbId)
        assertEquals(2, restored.stepCount)
    }

    @Test
    fun restoreActiveSession_noActiveSession_null() = runBlocking {
        assertNull(gameSessionRepository().restoreActiveSession())
    }

    @Test
    fun restoreActiveSession_afterFinish_null() = runBlocking {
        val repository = gameSessionRepository()
        val session = repository.startSession(pair()).getOrThrow()
        repository.finishSession(session, gameResult(session, GameResultReason.SURRENDER)).getOrThrow()

        assertNull(repository.restoreActiveSession())
    }

    // --- D17: фолбэк фото для актёров без фото (docs/debugging.md) ---

    @Test
    fun startSession_bankPairWithoutPhotos_backfillsAndSavesPhotos() = runBlocking {
        // D17: банк без `photos` → один запрос `person/{id}` на актёра;
        // результат — в возвращённой сессии и в Room.
        enqueue200(personResponse(START_ID, "/start.jpg"))
        enqueue200(personResponse(TARGET_ID, "/target.jpg"))

        val session = gameSessionRepository().startSession(pair()).getOrThrow()

        assertEquals("${imageBaseUrl}w185/start.jpg", session.startActor.photoUrl)
        assertEquals("${imageBaseUrl}w185/target.jpg", session.targetActor.photoUrl)
        assertEquals("Фото сохранено в Room (profilePath)", "/start.jpg", actorDao.getById(START_ID)?.profilePath)
        assertEquals("/target.jpg", actorDao.getById(TARGET_ID)?.profilePath)
        assertEquals("Не более 1 запроса на актёра без фото", 2, requestCount())
    }

    @Test
    fun startSession_bankPairWithPhotos_noPersonRequests() = runBlocking {
        // D17: банк с `photos` → 0 доп. запросов (подбор и фото — без сети).
        val session = gameSessionRepository().startSession(
            GamePair(
                startActor = Actor(START_ID, "Start", "${imageBaseUrl}w185/start.jpg"),
                targetActor = Actor(TARGET_ID, "Target", "${imageBaseUrl}w185/target.jpg"),
                shortestPath = emptyList(),
                seed = null,
            )
        ).getOrThrow()

        assertEquals("${imageBaseUrl}w185/start.jpg", session.startActor.photoUrl)
        assertEquals("${imageBaseUrl}w185/target.jpg", session.targetActor.photoUrl)
        assertEquals(0, requestCount())
    }

    @Test
    fun startSession_photoFetch404_photoStaysNullNoCrash() = runBlocking {
        // D17: ошибка (404) → плейсхолдер (null), без краша.
        enqueueError(404)
        enqueueError(404)

        val session = gameSessionRepository().startSession(pair()).getOrThrow()

        assertNull(session.startActor.photoUrl)
        assertNull(session.targetActor.photoUrl)
        assertNotNull("Актёр сохранён в Room", actorDao.getById(START_ID))
        assertEquals(2, requestCount())
    }

    @Test
    fun startSession_noNetwork_photoStaysNullNoCrash() = runBlocking {
        // D17: нет сети (connection refused) → плейсхолдер (null), без краша.
        val deadServer = MockWebServer().apply {
            start(0)
            shutdown()
        }

        val session = gameSessionRepository(baseUrl = deadServer.url("/"))
            .startSession(pair()).getOrThrow()

        assertNull(session.startActor.photoUrl)
        assertNull(session.targetActor.photoUrl)
        assertNotNull("Актёр сохранён в Room", actorDao.getById(START_ID))
    }

    @Test
    fun startSession_photoAlreadyInRoom_noRequests() = runBlocking {
        // D17: результат кэшируется в Room — следующие старты тех же актёров — без запроса.
        enqueue200(personResponse(START_ID, "/start.jpg"))
        enqueue200(personResponse(TARGET_ID, "/target.jpg"))
        val repository = gameSessionRepository()
        repository.startSession(pair()).getOrThrow()
        assertEquals(2, requestCount())

        // Новая игра с той же парой: банк фото не несёт, но Room уже знает пути.
        val second = repository.startSession(pair()).getOrThrow()

        assertEquals("${imageBaseUrl}w185/start.jpg", second.startActor.photoUrl)
        assertEquals("Следующий старт — фото из Room, без запросов", 2, requestCount())
    }

    @Test
    fun findSession_afterRestart_photosFromRoom_noRequests() = runBlocking {
        // D17: «продолжение» — фото из Room (заполнены при старте), 0 запросов.
        enqueue200(personResponse(START_ID, "/start.jpg"))
        enqueue200(personResponse(TARGET_ID, "/target.jpg"))
        val repository = gameSessionRepository()
        val session = repository.startSession(pair()).getOrThrow()
        assertEquals(2, requestCount())

        val loaded = repository.findSession(session.sessionId)

        assertNotNull("Партия найдена", loaded)
        assertEquals("${imageBaseUrl}w185/start.jpg", loaded!!.startActor.photoUrl)
        assertEquals(
            "Текущий актёр (== старт) — фото из Room",
            "${imageBaseUrl}w185/start.jpg",
            loaded.currentActor.photoUrl,
        )
        assertEquals("Продолжение — без запросов", 2, requestCount())
    }

    @Test
    fun restoreActiveSession_legacySessionWithoutPhotos_backfillsOnceAndCachesInRoom() = runBlocking {
        // D17: сессия без фото в Room (старт без сети / до фикса): «продолжение»
        // запрашивает фото (по 1 на актёра), сохраняет в Room — дальше без запросов.
        val repository = gameSessionRepository()
        enqueueError(404)
        enqueueError(404)
        val session = repository.startSession(pair()).getOrThrow()
        assertNull("Фото при старте нет (нет сети)", session.startActor.photoUrl)

        enqueue200(personResponse(START_ID, "/start.jpg"))
        enqueue200(personResponse(TARGET_ID, "/target.jpg"))
        val restored = repository.restoreActiveSession()

        assertNotNull("Активная партия восстановлена", restored)
        assertEquals("${imageBaseUrl}w185/start.jpg", restored!!.currentActor.photoUrl)
        assertEquals("${imageBaseUrl}w185/target.jpg", restored.targetActor.photoUrl)
        assertEquals("Фото сохранено в Room", "/start.jpg", actorDao.getById(START_ID)?.profilePath)
        assertEquals("2 (стартов, упали) + 2 (fallback) = 4", 4, requestCount())

        val loaded = repository.findSession(session.sessionId)!!
        assertEquals("${imageBaseUrl}w185/start.jpg", loaded.currentActor.photoUrl)
        assertEquals("Повторная загрузка — фото из Room, без запросов", 4, requestCount())
    }

    // --- Фикстуры ---

    private fun actor(id: Int, name: String) = Actor(id, name, null)

    private fun pair(): GamePair =
        GamePair(
            startActor = actor(START_ID, "Start"),
            targetActor = actor(TARGET_ID, "Target"),
            shortestPath = listOf(step(1, START_ID, 11, MID_ID), step(2, MID_ID, 12, TARGET_ID)),
            seed = 42L,
        )

    private fun step(index: Int, fromId: Int, movieId: Int, toId: Int) =
        ChainStep(stepIndex = index, fromActorId = fromId, movieId = movieId, toActorId = toId)

    private fun stepEntity(sessionId: String, index: Int, fromId: Int, movieId: Int, toId: Int) =
        ChainStepEntity(
            sessionId = sessionId,
            stepIndex = index,
            fromPersonId = fromId,
            movieId = movieId,
            toPersonId = toId,
            createdAtMillis = currentNow,
        )

    private fun gameResult(session: GameSession, reason: GameResultReason): GameResult =
        GameResult(
            reason = reason,
            startActor = session.startActor,
            targetActor = session.targetActor,
            lastActor = session.currentActor,
            chain = session.chain,
            stepCount = session.stepCount,
            guaranteedDistance = 2,
            startedAtMillis = session.startedAtMillis,
            finishedAtMillis = currentNow + 60_000,
        )

    private suspend fun activeSessionId(): String =
        gameSessionDao.getActive(GameSessionStatus.IN_PROGRESS.name)!!.sessionId

    /** Ответ `person/{id}` (D17): id + `profile_path`. */
    private fun personResponse(id: Int, profilePath: String? = null): String =
        buildString {
            append("{ \"id\": ").append(id)
            if (profilePath != null) append(", \"profile_path\": \"").append(profilePath).append("\"")
            append(" }")
        }

    private fun <T> Result<T, AppError>.getOrThrow(): T {
        val error = errorOrNull()
        return if (error == null) {
            getOrNull()!!
        } else {
            throw AssertionError("Ожидался успех, получена ошибка: $error")
        }
    }

    private companion object {
        const val START_ID = 1
        const val MID_ID = 2
        const val TARGET_ID = 3
    }
}
