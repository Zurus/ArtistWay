package com.zurus.cinethread.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.zurus.cinethread.data.local.entity.ChainStepEntity
import com.zurus.cinethread.data.local.entity.GameSessionEntity

@Dao
interface GameSessionDao {

    @Query(
        "SELECT * FROM game_sessions " +
            "WHERE status = :activeStatus " +
            "ORDER BY updatedAtMillis DESC LIMIT 1",
    )
    suspend fun getActive(activeStatus: String): GameSessionEntity?

    @Query("SELECT * FROM game_sessions WHERE sessionId = :sessionId")
    suspend fun getById(sessionId: String): GameSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: GameSessionEntity)

    @Query("DELETE FROM game_sessions WHERE sessionId = :sessionId")
    suspend fun deleteSession(sessionId: String)

    @Query("SELECT * FROM chain_steps WHERE sessionId = :sessionId ORDER BY stepIndex ASC")
    suspend fun getSteps(sessionId: String): List<ChainStepEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSteps(steps: List<ChainStepEntity>)

    /** D14: количество сессий в БД (экран «О пользователе»). */
    @Query("SELECT COUNT(*) FROM game_sessions")
    suspend fun count(): Int

    /** Удаляет один шаг (Undo, docs/01_concept.md §6.16). */
    @Query("DELETE FROM chain_steps WHERE sessionId = :sessionId AND stepIndex = :stepIndex")
    suspend fun deleteStep(sessionId: String, stepIndex: Int)

    @Query("DELETE FROM chain_steps WHERE sessionId = :sessionId")
    suspend fun deleteSteps(sessionId: String)
}
