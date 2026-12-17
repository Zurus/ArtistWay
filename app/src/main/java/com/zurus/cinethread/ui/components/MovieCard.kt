package com.zurus.cinethread.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zurus.cinethread.R
import com.zurus.cinethread.domain.model.Movie
import com.zurus.cinethread.ui.theme.CardBg
import com.zurus.cinethread.ui.theme.Coral
import com.zurus.cinethread.ui.theme.Green
import com.zurus.cinethread.ui.theme.Ink
import com.zurus.cinethread.ui.theme.Muted
import com.zurus.cinethread.ui.theme.Pink
import com.zurus.cinethread.ui.theme.Purple

/**
 * Карточка фильма в списке (docs/05_roadmap.md, пункт 4, компонент MovieCard;
 * D23 — neo-стиль по debugging/s1.html, кадр «movie_picker · список»):
 * постер 72×108dp (2:3, D21c), название 12sp/800, год 11sp/600.
 *
 * @param index позиция в списке — цвет заглушки постера по спеке
 *   (`.poster-card:nth-of-type(odd)` → pink, `:nth-of-type(3n)` → green).
 */
@Composable
fun MovieCard(
    movie: Movie,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    index: Int = 0,
) {
    NeoPressable(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        enabled = true,
        baseShadow = 2.dp,
        background = CardBg,
        radius = 12.dp,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        bodyModifier = Modifier.fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            NeoPoster(
                posterUrl = movie.posterUrl,
                modifier = Modifier,
                width = 72.dp,
                height = 108.dp,
                color = posterPlaceholderColor(index),
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = movie.title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = movie.year?.toString() ?: stringResource(R.string.movie_picker_unknown_year),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Muted,
                )
            }
        }
    }
}

/** Цвет заглушки постера по позиции (spec: odd → pink, 3n → green, иначе purple). */
private fun posterPlaceholderColor(index: Int): Color =
    if ((index % 2) == 1) Pink else if ((index % 3) == 0) Green else Purple
