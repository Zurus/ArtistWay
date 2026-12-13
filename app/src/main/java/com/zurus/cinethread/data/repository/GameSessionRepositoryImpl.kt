package com.zurus.cinethread.data.repository

import com.zurus.cinethread.core.common.AppError
import com.zurus.cinethread.core.common.Clock
import com.zurus.cinethread.core.common.Result
import com.zurus.cinethread.data.local.dao.ActorDao
import com.zurus.cinethread.data.local.dao.GameSessionDao
import com.zurus.cinethread.data.local.entity.ActorEntity
import com.zurus.cinethread.data.local.entity.ChainStepEntity
import com.zurus.cinethread.data.local.entity.GameSessionEntity
import com.zurus.cinethread.data.mapper.GameSessionMapper
import com.zurus.cinethread.data.mapper.PersonMapper
import com.zurus.cinethread.data.remote.TmdbConfigurationProvider
import com.zurus.cinethread.data.remote.TmdbImageUrls
import com.zurus.cinethread.data.remote.api.TmdbPersonApi
import com.zurus.cinethread.domain.model.Actor
import com.zurus.cinethread.domain.model.ChainStep
import com.zurus.cinethread.domain.model.GamePair
import com.zurus.cinethread.domain.model.GameResult
import com.zurus.cinethread.domain.model.GameResultReason
import com.zurus.cinethread.domain.model.GameSession
import com.zurus.cinethread.domain.model.GameSessionStatus
import com.zurus.cinethread.domain.repository.GameSessionRepository
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import javax.inject.Singleton
import timber.log.Timber
import java.util.UUID

/**
 * Реализация [GameSessionRepository] (docs/03_data_layer.md §2, §8):
 * партия и цепочка шагов в Room, восстановление после перезапуска
 * приложения, Undo последнего хода (docs/01_concept.md §6.16).
 *
 * `sessionId` (UUID) генерируется здесь, в момент создания партии,
 * и хранится в Room как первичный ключ.
 *
 * D17 (docs/debugging.md): фолбэк фото для актёров без фото (банк без
 * раздела `photos`) — один запрос TMDB `person/{id}` при старте и при
 * загрузке («продолжение»); результат кэшируется в Room.
 */
@Singleton
class GameSessionRepositoryImpl @Inject constructor(
    private val gameSessionDao: GameSessionDao,
    private val actorDao: ActorDao,
    private val personApi: TmdbPersonApi,
    private val configurationProvider: TmdbConfigurationProvider,
    private val gameSessionMapper: GameSessionMapper,
    private val clock: Clock,
) : GameSessionRepository {

    override suspend fun startSession(pair: GamePair): Result<GameSession, AppError> = runInRoom {
        val now = clock.nowMillis()
        // D17: актёры без фото (банк без `photos`) — fallback-запрос TMDB,
        // не более 1 на актёра (старт может совпадать с целью по ID).
        val (startActor, targetActor) = fillPhotos(listOf(pair.startActor, pair.targetActor))
        actorDao.upsertAll(
            listOf(
                startActor.toEntity(now),
                targetActor.toEntity(now),
            )
        )
        val session = GameSession(
            sessionId = newSessionId(),
            startActor = startActor,
            targetActor = targetActor,
            currentActor = startActor,
            chain = emptyList(),
            status = GameSessionStatus.IN_PROGRESS,
            startedAtMillis = now,
            updatedAtMillis = now,
            finishedAtMillis = null,
            stepCount = 0,
            shortestPath = pair.shortestPath,
            generationSeed = pair.seed,
        )
        gameSessionDao.upsert(gameSessionMapper.toEntity(session, now))
        Result.success(session)
    }

    override suspend fun commitStep(session: GameSession, step: ChainStep): Result<GameSession, AppError> =
        runInRoom {
            val entity = activeSessionEntityFor(session)
                ?: return@runInRoom Result.failure(
                    AppError.DataInvalid("Активная партия не найдена в Room"),
                )
            val expectedIndex = entity.stepCount + 1
            if (step.stepIndex != expectedIndex) {
                Timber.w("Коммит шага %d, ожидался %d (партия %s)", step.stepIndex, expectedIndex, entity.sessionId)
                return@runInRoom Result.failure(
                    AppError.DataInvalid("Ожидался шаг $expectedIndex, получен ${step.stepIndex}"),
                )
            }
            val now = clock.nowMillis()
            gameSessionDao.upsertSteps(
                listOf(
                    ChainStepEntity(
                        sessionId = entity.sessionId,
                        stepIndex = step.stepIndex,
                        fromPersonId = step.fromActorId,
                        movieId = step.movieId,
                        toPersonId = step.toActorId,
                        createdAtMillis = now,
                    )
                )
            )
            val updated = entity.copy(
                currentPersonId = step.toActorId,
                stepCount = expectedIndex,
                updatedAtMillis = now,
            )
            gameSessionDao.upsert(updated)
            Result.success(loadDomainSession(updated))
        }

    override suspend fun undoLastStep(session: GameSession): Result<GameSession, AppError> = runInRoom {
        val entity = activeSessionEntityFor(session)
            ?: return@runInRoom Result.failure(AppError.DataInvalid("Активная партия не найдена в Room"))
        if (entity.stepCount <= 0) {
            return@runInRoom Result.failure(AppError.DataInvalid("Цепочка пуста, отменять нечего"))
        }
        val lastStep = gameSessionDao.getSteps(entity.sessionId).lastOrNull()
            ?: return@runInRoom Result.failure(AppError.DataInvalid("Последний шаг партии не найден"))
        gameSessionDao.deleteStep(entity.sessionId, lastStep.stepIndex)
        val updated = entity.copy(
            currentPersonId = lastStep.fromPersonId,
            stepCount = entity.stepCount - 1,
            updatedAtMillis = clock.nowMillis(),
        )
        gameSessionDao.upsert(updated)
        Result.success(loadDomainSession(updated))
    }

    override suspend fun finishSession(
        session: GameSession,
        result: GameResult,
    ): Result<GameSession, AppError> = runInRoom {
        val entity = activeSessionEntityFor(session)
            ?: return@runInRoom Result.failure(AppError.DataInvalid("Активная партия не найдена в Room"))
        val updated = entity.copy(
            status = result.reason.toSessionStatus().name,
            finishedAtMillis = result.finishedAtMillis,
            updatedAtMillis = clock.nowMillis(),
        )
        gameSessionDao.upsert(updated)
        Result.success(loadDomainSession(updated))
    }

    @Suppress("TooGenericExceptionCaught")
    override suspend fun restoreActiveSession(): GameSession? {
        val entity = try {
            gameSessionDao.getActive(GameSessionStatus.IN_PROGRESS.name)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            Timber.e(e, "Не удалось прочитать активную партию, восстанавливать нечего")
            return null
        }
        if (entity == null) {
            return null
        }
        return try {
            loadDomainSession(entity)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            Timber.e(e, "Не удалось восстановить активную партию %s", entity.sessionId)
            null
        }
    }

    @Suppress("TooGenericExceptionCaught")
    override suspend fun findSession(sessionId: String): GameSession? {
        val entity = try {
            gameSessionDao.getById(sessionId)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            Timber.e(e, "Не удалось прочитать партию %s", sessionId)
            return null
        }
        if (entity == null) {
            return null
        }
        return try {
            loadDomainSession(entity)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            Timber.e(e, "Не удалось восстановить партию %s", entity.sessionId)
            null
        }
    }

    // --- Вспомогательные функции ---

    private suspend fun activeSessionEntityFor(session: GameSession): GameSessionEntity? {
        val entity = gameSessionDao.getActive(GameSessionStatus.IN_PROGRESS.name) ?: return null
        if (entity.sessionId == session.sessionId) {
            return entity
        }
        Timber.w("Активная партия в Room (%s) не совпадает с переданной (%s)", entity.sessionId, session.sessionId)
        return null
    }

    private suspend fun loadDomainSession(entity: GameSessionEntity): GameSession {
        val steps = gameSessionDao.getSteps(entity.sessionId)
        val session = gameSessionMapper.toDomain(
            sessionEntity = entity,
            startActor = actorOrPlaceholder(entity.startPersonId),
            targetActor = actorOrPlaceholder(entity.targetPersonId),
            currentActor = actorOrPlaceholder(entity.currentPersonId),
            steps = steps,
            imageBaseUrl = configurationProvider.getImageBaseUrl(),
        )
        // D17: «продолжение» (и любая загрузка): дозаполняем фото актёров
        // без фото (банк без `photos`); дедупликация по ID — текущий актёр
        // на старте совпадает со стартовым.
        val (startActor, targetActor, currentActor) =
            fillPhotos(listOf(session.startActor, session.targetActor, session.currentActor))
        return session.copy(
            startActor = startActor,
            targetActor = targetActor,
            currentActor = currentActor,
        )
    }

    // --- D17: фолбэк фото для актёров без фото (docs/debugging.md) ---

    /**
     * Дозаполняет фото у актёров без него ([Actor.fillMissingPhoto]),
     * дедупликация по `tmdbId`: не более 1 запроса на актёра.
     */
    private suspend fun fillPhotos(actors: List<Actor>): List<Actor> {
        val filled = LinkedHashMap<Int, Actor>()
        return actors.map { actor -> filled.getOrPut(actor.tmdbId) { actor.fillMissingPhoto() } }
    }

    /**
     * D17: актёр без фото — иерархия источников:
     * 1. фото уже в Room (`profilePath`) — URL собирается, 0 запросов
     *    (результат прошлых запросов кэшируется: следующие старты — без запроса);
     * 2. иначе один запрос TMDB `person/{id}`; ошибка — плейсхолдер (`null`),
     *    краша нет; успех пишется в Room.
     */
    private suspend fun Actor.fillMissingPhoto(): Actor {
        if (photoUrl != null) return this
        val storedPath = actorDao.getById(tmdbId)?.profilePath
        if (!storedPath.isNullOrBlank()) {
            return copy(photoUrl = composeProfileUrl(storedPath))
        }
        val fetchedPath = fetchProfilePath(tmdbId) ?: return this
        actorDao.upsert(toEntity(clock.nowMillis()).copy(profilePath = fetchedPath))
        return copy(photoUrl = composeProfileUrl(fetchedPath))
    }

    /**
     * Один запрос TMDB `person/{id}` ради фото (`profile_path`).
     * Ошибка (нет сети / 404 / таймаут) — `null` (плейсхолдер), без краша
     * и без долгой блокировки старта; отмена корутины пробрасывается.
     */
    @Suppress("TooGenericExceptionCaught")
    private suspend fun fetchProfilePath(personId: Int): String? =
        try {
            personApi.getPerson(personId).profilePath?.takeIf { it.isNotBlank() }
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            Timber.w(e, "D17: TMDB person/%d недоступен, фото — плейсхолдер", personId)
            null
        }

    /** Полный URL фото из относительного пути (рецепт `PersonMapper.toDomain`). */
    private suspend fun composeProfileUrl(path: String): String? =
        TmdbImageUrls.compose(
            configurationProvider.getImageBaseUrl(),
            TmdbImageUrls.PROFILE_SIZE,
            path,
        )

    private fun newSessionId(): String = UUID.randomUUID().toString()

    private suspend fun actorOrPlaceholder(personId: Int): ActorEntity =
        actorDao.getById(personId) ?: run {
            Timber.w("Актёр %d отсутствует в кэше, использую заглушку", personId)
            ActorEntity(
                personId = personId,
                name = PersonMapper.UNKNOWN_NAME,
                profilePath = null,
                knownForDepartment = null,
                popularity = null,
                fetchedAtMillis = clock.nowMillis(),
            )
        }

    /**
     * Ошибки Room переводятся в `DataInvalid`.
     * Намеренно ловит широкий `Exception`: Room может бросать разные
     * SQLite-исключения в зависимости от версии драйвера; отмена
     * корутины пробрасывается наружу. Сетевые ошибки D17-фолбэка
     * обрабатываются сами ([fetchProfilePath]) и сюда не доходят.
     */
    @Suppress("TooGenericExceptionCaught")
    private inline fun <T> runInRoom(block: () -> Result<T, AppError>): Result<T, AppError> {
        return try {
            block()
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            Timber.e(e, "Room: ошибка базы данных")
            Result.failure(AppError.DataInvalid("Ошибка базы данных"))
        }
    }

    private fun GameResultReason.toSessionStatus(): GameSessionStatus = when (this) {
        GameResultReason.WIN -> GameSessionStatus.WON
        GameResultReason.SURRENDER -> GameSessionStatus.SURRENDERED
        GameResultReason.DEAD_END -> GameSessionStatus.DEAD_END
        GameResultReason.ERROR -> GameSessionStatus.ERROR
        // Игрок бросил партию, начав новую — ближайший статус: «сдался».
        GameResultReason.NEW_GAME -> GameSessionStatus.SURRENDERED
    }

    private fun Actor.toEntity(fetchedAtMillis: Long): ActorEntity =
        ActorEntity(
            personId = tmdbId,
            name = name.ifBlank { PersonMapper.UNKNOWN_NAME },
            // Доменная модель несёт готовый URL; относительный путь извлекаем
            // обратно, чтобы Room продолжал хранить `profilePath`
            // (симметрично `PersonMapper.toDomain` — без префикса размера).
            profilePath = photoUrl?.takeIf { it.contains(PROFILE_URL_MARKER) }
                ?.substringAfterLast(PROFILE_URL_MARKER),
            knownForDepartment = null,
            popularity = null,
            fetchedAtMillis = fetchedAtMillis,
        )

    private companion object {
        /** Маркер фото профиля: базовый URL TMDB + размер (путь идёт следом, с `/`). */
        const val PROFILE_URL_MARKER = "/t/p/${TmdbImageUrls.PROFILE_SIZE}"
    }
}
