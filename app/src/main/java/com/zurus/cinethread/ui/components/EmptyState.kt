package com.zurus.cinethread.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zurus.cinethread.ui.theme.Ink
import com.zurus.cinethread.ui.theme.Muted

/**
 * Пустое состояние с конкретным действием
 * (docs/05_roadmap.md, Этап 5; docs/01_concept.md §6.5/6.6 —
 * «Назад / Сдаться / Повторить»).
 *
 * D23 (debugging/s1.html): кадр «movie_picker · пусто» — текст 12sp/800,
 * подсказка 11sp/600, кнопка-«pill» (`.btn.sm`, по контентам).
 *
 * @param actionLabel подпись кнопки действия или `null`, если действие не требуется.
 */
@Composable
fun EmptyState(
    text: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Ink,
            textAlign = TextAlign.Center,
        )
        if (hint != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = hint,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Muted,
                textAlign = TextAlign.Center,
            )
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(12.dp))
            NeoButton(text = actionLabel, onClick = onAction, small = true)
        }
    }
}
