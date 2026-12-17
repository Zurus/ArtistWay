package com.zurus.cinethread.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zurus.cinethread.R
import com.zurus.cinethread.core.ui.UiState
import com.zurus.cinethread.core.ui.UiText
import com.zurus.cinethread.ui.theme.Ink
import com.zurus.cinethread.ui.theme.Muted

/**
 * Индикатор загрузки (docs/05_roadmap.md, пункт 4, компонент LoadingState).
 *
 * D23 (debugging/s1.html): neo-спиннер 32dp (серое кольцо + дуги ink/yellow),
 * подпись 12sp/700.
 */
@Composable
fun LoadingState(
    modifier: Modifier = Modifier,
    text: String? = null,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        NeoSpinner()
        if (text != null) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = text,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Ink,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * Отображает текстовое состояние: литерал или строковый ресурс.
 */
@Composable
fun UiText.resolve(): String =
    when (this) {
        is UiText.Literal -> value
        is UiText.Resource -> stringResource(id)
    }

/**
 * Единый рендер sealed-состояния экрана (docs/02_architecture.md, §4):
 * [UiState.Loading] → спиннер, [UiState.Error] → заголовок/текст + «Повторить»,
 * [UiState.Empty] → [EmptyState] с текстом и действием,
 * [UiState.Content] → [content].
 *
 * [modifier] применяется ко ВСЕМ состояниям, включая Content (D11,
 * docs/debugging.md): без этого инсеты Scaffold'а (под TopAppBar) терялись
 * и контент рендерился под шапкой — «уезжающий верх» на экране партии.
 *
 * @param onRetry показывать кнопку «Повторить» при ошибке, если задана.
 * @param errorTitle заголовок над текстом ошибки (например, «Не удалось
 *   загрузить фильмы актёра», docs/01_concept.md §6.11/6.12).
 * @param emptyText текст пустого состояния (docs/01_concept.md §6.5/6.6).
 * @param emptyActionLabel кнопка действия в пустом состоянии («Назад»).
 */
@Composable
fun <T> UiStateView(
    state: UiState<T>,
    modifier: Modifier = Modifier,
    loadingText: String? = null,
    emptyText: String? = null,
    emptyHint: String? = null,
    emptyActionLabel: String? = null,
    onEmptyAction: (() -> Unit)? = null,
    errorTitle: String? = null,
    onRetry: (() -> Unit)? = null,
    content: @Composable (T) -> Unit,
) {
    when (val currentState = state) {
        is UiState.Loading -> LoadingState(modifier, loadingText ?: stringResource(R.string.common_loading))

        is UiState.Empty -> {
            if (emptyText != null) {
                EmptyState(
                    text = emptyText,
                    hint = emptyHint,
                    actionLabel = emptyActionLabel,
                    onAction = onEmptyAction,
                    modifier = modifier,
                )
            } else {
                LoadingState(modifier, loadingText)
            }
        }

        is UiState.Error -> ErrorBox(
            modifier = modifier,
            title = errorTitle,
            text = currentState.text.resolve(),
            onRetry = onRetry,
        )

        is UiState.Content -> Box(modifier = modifier) { content(currentState.value) }
    }
}

/**
 * Состояние ошибки экрана (docs/01_concept.md §6.11/6.12): заголовок
 * 12sp/800, текст 11sp/600, «Повторить» (spec: кадр «movie_picker · ошибка»).
 */
@Composable
private fun ErrorBox(
    modifier: Modifier,
    text: String,
    title: String? = null,
    onRetry: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (title != null) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = text,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Muted,
                textAlign = TextAlign.Center,
            )
        } else {
            Text(
                text = text,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
                textAlign = TextAlign.Center,
            )
        }
        if (onRetry != null) {
            Spacer(Modifier.height(12.dp))
            NeoButton(text = stringResource(R.string.common_retry), onClick = onRetry, small = true)
        }
    }
}
