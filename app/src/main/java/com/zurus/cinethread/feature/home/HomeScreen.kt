package com.zurus.cinethread.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.zurus.cinethread.BuildConfig
import com.zurus.cinethread.R
import com.zurus.cinethread.core.ui.UiState
import com.zurus.cinethread.ui.components.CineThreadLogo
import com.zurus.cinethread.ui.components.NeoButton
import com.zurus.cinethread.ui.components.NeoDot
import com.zurus.cinethread.ui.components.NeoOutlineButton
import com.zurus.cinethread.ui.components.NeoSpinner
import com.zurus.cinethread.ui.components.NeoTextButton
import com.zurus.cinethread.ui.navigation.NavRoutes
import com.zurus.cinethread.ui.theme.ErrorText
import com.zurus.cinethread.ui.theme.Green
import com.zurus.cinethread.ui.theme.Ink
import androidx.compose.ui.graphics.Color
import com.zurus.cinethread.ui.theme.Muted
import com.zurus.cinethread.ui.theme.Yellow

/**
 * Экран запуска (docs/01_concept.md, §2.1; D23 — debugging/s1.html, секция
 * «Home»): логотип, название с жёлтой нижней подсветкой, слоган,
 * индикатор доступности TMDB (спиннер / точка ok / точка err +
 * «Повторить подключение»), кнопки: «Начать игру» (жёлтая; зелёная, если
 * есть активная партия, тогда сверху «Продолжить игру»), «Как играть»,
 * «О пользователе».
 */
@Composable
fun HomeScreen(
    navController: NavHostController,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(Unit) { viewModel.load() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CineThreadLogo()
        Spacer(Modifier.height(10.dp))
        HeroTitle(stringResource(R.string.app_name))
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.home_tagline),
            fontSize = (11.5).sp,
            fontWeight = FontWeight.SemiBold,
            color = Muted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        StatusLine(state, viewModel::retryAvailability)
        Spacer(Modifier.height(8.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val activeSessionId = (state as? UiState.Content)?.value?.activeSessionId
            if (activeSessionId != null) {
                NeoButton(
                    text = stringResource(R.string.home_continue),
                    onClick = { navController.navigate(NavRoutes.game(activeSessionId)) },
                    fullWidth = true,
                )
            }
            NeoButton(
                text = stringResource(R.string.home_start_game),
                onClick = {
                    navController.navigate(NavRoutes.GAME_SETUP) {
                        popUpTo(NavRoutes.HOME) { inclusive = true }
                    }
                },
                fullWidth = true,
                color = if (activeSessionId != null) Green else Yellow,
            )
            NeoOutlineButton(
                text = stringResource(R.string.home_how_to_play),
                onClick = { navController.navigate(NavRoutes.RULES) },
                fullWidth = true,
            )
            // D14 (docs/debugging.md): экран «О пользователе» — всегда виден.
            NeoTextButton(
                text = stringResource(R.string.home_about_user),
                onClick = { navController.navigate(NavRoutes.ABOUT) },
                fullWidth = true,
                verticalPadding = 7.dp,
            )
        }
    }
}

/**
 * Название в hero (spec `.big`): 26sp/900, жёлтая подсветка нижней части
 * строки (CSS: `background: linear-gradient(transparent 68%, yellow 68%)`).
 */
@Composable
private fun HeroTitle(title: String) {
    Box(Modifier.padding(horizontal = 4.dp)) {
        Text(
            text = title,
            fontSize = 26.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-0.5).sp,
            lineHeight = 27.sp,
            color = Ink,
        )
        Box(
            Modifier
                .matchParentSize()
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(9.dp)
                .background(Yellow),
        )
    }
}

/**
 * Статус-строка (spec `.sline`): loading — спиннер 16dp + «Проверяем
 * подключение…»; ok — зелёная точка + «Данные TMDB доступны»;
 * err — розовая точка + текст ошибки + «Повторить подключение».
 */
@Composable
private fun StatusLine(state: UiState<HomeUiState>, onRetry: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (state) {
            is UiState.Loading -> {
                NeoSpinner(diameter = 16.dp, strokeWidth = 2.5.dp)
                Spacer(Modifier.width(8.dp))
                StatusText(stringResource(R.string.home_checking), color = Muted)
            }
            is UiState.Content -> {
                if (BuildConfig.APP_MODE == "test") {
                    NeoDot(ok = true)
                    Spacer(Modifier.width(8.dp))
                    StatusText(stringResource(R.string.home_demo_mode), color = Muted)
                } else if (state.value.tmdbAvailable) {
                    NeoDot(ok = true)
                    Spacer(Modifier.width(8.dp))
                    StatusText(stringResource(R.string.home_tmdb_available), color = Ink)
                } else {
                    StatusError(onRetry)
                }
            }
            is UiState.Empty -> Unit
            is UiState.Error -> StatusError(onRetry)
        }
    }
}

@Composable
private fun RowScope.StatusText(text: String, color: Color) {
    Text(
        text = text,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = color,
        textAlign = TextAlign.Start,
        modifier = Modifier.weight(1f),
    )
}

@Composable
private fun RowScope.StatusError(onRetry: () -> Unit) {
    NeoDot(ok = false)
    Spacer(Modifier.width(8.dp))
    Text(
        text = stringResource(R.string.home_tmdb_unavailable),
        fontSize = 11.sp,
        fontWeight = FontWeight.ExtraBold,
        color = ErrorText,
        modifier = Modifier.weight(1f),
    )
    NeoTextButton(
        text = stringResource(R.string.home_retry_connection),
        onClick = onRetry,
        verticalPadding = 3.dp,
    )
}
