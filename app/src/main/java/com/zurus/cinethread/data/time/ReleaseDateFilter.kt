package com.zurus.cinethread.data.time

import java.time.LocalDate
import java.time.Year
import java.time.format.DateTimeParseException
import timber.log.Timber

/**
 * D20 (docs/debugging.md): фильтр невышедших фильмов (release_date в будущем).
 *
 * TMDB отдаёт releaseDate строкой: «ГГГГ-ММ-ДД», редко — только «ГГГГ»,
 * либо null/пусто. Неизвестная или нераспарсенная дата — ОСТАВЛЯЕТСЯ
 * (неизвестность ≠ невышедший); фильм отсекается только если известная
 * дата строго позже [today]. Год-только («2026» при today = 2026) —
 * неизвестно, вышел ли фильм в этом году → оставляем.
 *
 * Точка применения — [com.zurus.cinethread.data.repository.ActorRepositoryImpl]
 * `getActorMovies` (обе ветки: сеть и Room-кэш): из этого же списка
 * работают и подборка для игрока (MoviePicker), и граф генерации пар
 * (BFS/д=2 через [com.zurus.cinethread.domain.util.GenCache]) — пути не
 * могут идти через невышедшие фильмы.
 */
object ReleaseDateFilter {

    /** @return `true` — фильм уже вышел или дата выхода неизвестна. */
    fun isReleased(releaseDate: String?, today: LocalDate): Boolean {
        val raw = releaseDate?.trim().orEmpty()
        if (raw.isEmpty()) return true
        return if (raw.length == 4) {
            try {
                Year.parse(raw).value <= today.year
            } catch (e: DateTimeParseException) {
                unparseable(releaseDate, e)
            }
        } else {
            try {
                LocalDate.parse(raw) <= today
            } catch (e: DateTimeParseException) {
                unparseable(releaseDate, e)
            }
        }
    }

    private fun unparseable(releaseDate: String?, e: DateTimeParseException): Boolean {
        Timber.w(e, "Не распарсился releaseDate=%s — считаю вышедшим", releaseDate)
        return true
    }
}
