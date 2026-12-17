package com.zurus.cinethread.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zurus.cinethread.R
import com.zurus.cinethread.domain.model.Actor
import com.zurus.cinethread.domain.model.ChainStep
import com.zurus.cinethread.domain.model.Movie
import com.zurus.cinethread.ui.theme.Coral
import com.zurus.cinethread.ui.theme.Green
import com.zurus.cinethread.ui.theme.Ink
import com.zurus.cinethread.ui.theme.Muted
import com.zurus.cinethread.ui.theme.Pink
import com.zurus.cinethread.ui.theme.Purple
import com.zurus.cinethread.ui.theme.Yellow

/**
 * Читаемая цепочка `Старт → Фильм → Актёр → … → Цель`
 * (docs/05_roadmap.md, пункт 4, компонент ChainView;
 * docs/01_concept.md §2.11 — каждый переход отдельно).
 *
 * D23 (debugging/s1.html): neo-стиль — аватары 56dp (чередуются
 * yellow/pink/green по спеке `.cnode:nth-child`), постеры 32×48dp
 * (purple/coral по `.fnode`), метки «СТАРТ»/«ЦЕЛЬ» — лаймовые чипы,
 * номер шага — чип `.snum` (белый, рамка 1dp).
 *
 * Имена резолвятся из карт [actors]/[movies]; для неизвестных ID
 * показываются заглушки вида «Актёр 12».
 *
 * @param collapsedLimit свёрнутый вид (docs/01_concept.md §6.18): если цепочка
 *   длиннее [collapsedLimit], показываются только последние шаги + кнопка
 *   «Показать всё»; `null` — всегда полная цепочка.
 */
@Composable
fun ChainView(
    chain: List<ChainStep>,
    actors: Map<Int, Actor>,
    movies: Map<Int, Movie>,
    startActorId: Int,
    targetActorId: Int,
    modifier: Modifier = Modifier,
    collapsedLimit: Int? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    val fullyVisible = expanded || collapsedLimit == null || chain.size <= (collapsedLimit ?: Int.MAX_VALUE)
    val visibleSteps = if (fullyVisible) chain else chain.takeLast(collapsedLimit)
    val hiddenCount = if (fullyVisible) 0 else chain.size - (collapsedLimit ?: 0)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ChainActorNode(
            actor = actors[startActorId],
            name = actors[startActorId]?.name ?: stringResource(R.string.common_unknown_actor, startActorId),
            mark = stringResource(R.string.chain_mark_start),
            position = 1,
        )
        if (!fullyVisible) {
            Text(
                text = stringResource(R.string.chain_collapsed_hint, hiddenCount),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Muted,
                modifier = Modifier.padding(start = 28.dp),
            )
            NeoButton(
                text = stringResource(R.string.chain_show_all),
                onClick = { expanded = true },
                small = true,
                modifier = Modifier.padding(start = 28.dp),
            )
        }
        visibleSteps.forEachIndexed { index, step ->
            val stepNumber = (if (fullyVisible) 0 else chain.size - visibleSteps.size) + index + 1
            ChainMovieNode(
                movie = movies[step.movieId],
                title = movies[step.movieId]?.title
                    ?: stringResource(R.string.common_unknown_movie, step.movieId),
                movieIndex = stepNumber,
            )
            ChainActorNode(
                actor = actors[step.toActorId],
                name = actors[step.toActorId]?.name
                    ?: stringResource(R.string.common_unknown_actor, step.toActorId),
                mark = if (step.toActorId == targetActorId) {
                    stringResource(R.string.chain_mark_target)
                } else {
                    null
                },
                stepNumber = stepNumber,
                position = 1 + stepNumber * 2,
            )
        }
    }
}

/**
 * Цвет аватар-заглушки узла цепочки (spec `.cnode:nth-child(4n+1)` → yellow,
 * `4n+3` → pink, `4n` → green; `4n+2` — фильм). [position] — 1-индексный
 * порядковый номер узла в колонке цепочки.
 */
private fun chainAvatarColor(position: Int): Color =
    when (position % 4) {
        1 -> Yellow
        3 -> Pink
        0 -> Green
        else -> Yellow
    }

/** Актёрский узел цепочки (spec `.cnode`): аватар 56dp, имя, метка/номер. */
@Composable
private fun ChainActorNode(
    actor: Actor?,
    name: String,
    mark: String?,
    stepNumber: Int? = null,
    position: Int,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        NeoAvatar(
            photoUrl = actor?.photoUrl,
            modifier = Modifier.size(56.dp),
            size = 56.dp,
            color = chainAvatarColor(position),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = name,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (stepNumber != null) {
                Text(
                    text = stringResource(R.string.chain_step_number, stepNumber),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        if (mark != null) {
            NeoMark(text = mark)
        }
    }
}

/** Узел фильма (spec `.fnode`): «↳» + постер 32×48dp + название 11sp/600. */
@Composable
private fun ChainMovieNode(movie: Movie?, title: String, movieIndex: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        // Отступ 28dp — под центр фото 56dp в ActorNode (spec `.fnode`).
        modifier = Modifier.padding(start = 28.dp),
    ) {
        Text(
            text = "↳",
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Ink,
        )
        Spacer(Modifier.width(8.dp))
        if (movie != null) {
            NeoPoster(
                posterUrl = movie.posterUrl,
                modifier = Modifier,
                width = 32.dp,
                height = 48.dp,
                color = if (movieIndex % 2 == 1) Coral else Purple,
                placeholderGlyphSize = 12f,
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = title,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = Muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}
