package com.zurus.cinethread.feature.error

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.zurus.cinethread.R
import com.zurus.cinethread.core.ui.UiState
import com.zurus.cinethread.ui.components.NeoButton
import com.zurus.cinethread.ui.components.NeoOutlineButton
import com.zurus.cinethread.ui.components.resolve
import com.zurus.cinethread.ui.navigation.NavRoutes
import com.zurus.cinethread.ui.theme.ErrorText
import com.zurus.cinethread.ui.theme.Ink
import com.zurus.cinethread.ui.theme.Muted

/**
 * Экран ошибки (docs/01_concept.md, §2.10; docs/05_roadmap.md, Этап 5):
 * различает «нет сети», «TMDB недоступен», 429, пустой/некорректный ответ
 * и сбой генерации; для каждого — понятный текст без технических деталей
 * и кнопки «Повторить» (если повтор возможен) / «В меню».
 *
 * Тип ошибки задаётся аргументом маршрута `error/{type}` ([ErrorType]).
 * D23 — neo-типографика (заголовок 15sp/900, текст 12sp/600, кнопки).
 */
@Composable
fun ErrorScreen(
    navController: NavHostController,
    viewModel: ErrorViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        when (val currentState = state) {
            is UiState.Loading -> Unit
            is UiState.Empty -> Unit
            is UiState.Error -> Text(
                currentState.text.resolve(),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Muted,
                textAlign = TextAlign.Center,
            )
            is UiState.Content -> {
                val content = currentState.value
                Text(
                    text = content.title.resolve(),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    color = ErrorText,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = content.text.resolve(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 12.dp),
                )
                if (content.canRetry) {
                    NeoButton(
                        text = stringResource(R.string.common_retry),
                        onClick = { navController.popBackStack() },
                        fullWidth = true,
                        modifier = Modifier.padding(top = 32.dp),
                    )
                }
                NeoOutlineButton(
                    text = stringResource(R.string.error_menu),
                    onClick = {
                        navController.navigate(NavRoutes.HOME) {
                            popUpTo(NavRoutes.HOME) { inclusive = true }
                        }
                    },
                    fullWidth = true,
                    modifier = Modifier.padding(top = if (content.canRetry) 12.dp else 32.dp),
                )
            }
        }
    }
}
