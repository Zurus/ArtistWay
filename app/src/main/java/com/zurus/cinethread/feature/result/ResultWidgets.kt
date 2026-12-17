package com.zurus.cinethread.feature.result

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zurus.cinethread.R
import com.zurus.cinethread.ui.components.NeoStatChip
import com.zurus.cinethread.ui.theme.Green
import com.zurus.cinethread.ui.theme.Yellow

/** Форматирование длительности партии: `мм:сс`. */
fun formatGameDuration(startedAtMillis: Long, finishedAtMillis: Long?): String {
    val end = finishedAtMillis ?: System.currentTimeMillis()
    val totalSeconds = ((end - startedAtMillis) / 1000L).coerceAtLeast(0L)
    return "%02d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}

/**
 * Метрики партии: шаги и время (docs/01_concept.md, §2.8).
 * D23 (debugging/s1.html): два чипа `.mchip` — жёлтый и зелёный, поровну.
 */
@Composable
fun ResultMetrics(
    stepCount: Int,
    startedAtMillis: Long,
    finishedAtMillis: Long?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        NeoStatChip(
            text = stringResource(R.string.result_steps, stepCount),
            modifier = Modifier.weight(1f),
            color = Yellow,
            expand = true,
        )
        NeoStatChip(
            text = stringResource(R.string.result_time, formatGameDuration(startedAtMillis, finishedAtMillis)),
            modifier = Modifier.weight(1f),
            color = Green,
            expand = true,
        )
    }
}
