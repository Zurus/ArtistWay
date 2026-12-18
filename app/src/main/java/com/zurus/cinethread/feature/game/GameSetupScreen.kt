package com.zurus.cinethread.feature.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.zurus.cinethread.core.common.SetupDepthPrefs
import com.zurus.cinethread.core.ui.UiState
import com.zurus.cinethread.ui.components.NeoButton
import com.zurus.cinethread.ui.components.NeoChip
import com.zurus.cinethread.ui.components.NeoOutlineButton
import com.zurus.cinethread.ui.components.NeoSpinner
import com.zurus.cinethread.ui.components.resolve
import com.zurus.cinethread.ui.navigation.NavRoutes
import com.zurus.cinethread.ui.theme.Ink
import com.zurus.cinethread.ui.theme.Muted

/**
 * Экран подготовки к игре (docs/01_concept.md, §2.3; docs/debugging.md D5;
 * D23 — debugging/s1.html, секция «Game Setup»): «Новая партия» 17sp/900,
 * «Глубина пары» + чипы 2/3/4 (выбранный — жёлтый), предупреждение для
 * глубины > 2, «Подобрать пару» / «Назад». Генерация — спиннер +
 * «Подбираем пару глубины N…»; ошибка — текст + «Повторить».
 */
@Composable
fun GameSetupScreen(
    navController: NavHostController,
    viewModel: GameSetupViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val depth by viewModel.selectedDepth.collectAsState()

    // Успех генерации — сразу к игре (критерий Этапа 4).
    LaunchedEffect(state) {
        val currentState = state
        if (currentState is UiState.Content) {
            navController.navigate(NavRoutes.game(currentState.value.session.sessionId)) {
                popUpTo(NavRoutes.GAME_SETUP) { inclusive = true }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        when (val currentState = state) {
            is UiState.Empty -> {
                Text(
                    text = stringResource(R.string.setup_title),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black,
                    color = Ink,
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.setup_depth_title),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                )
                Text(
                    text = stringResource(R.string.setup_depth_subtitle),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Muted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 3.dp),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.wrapContentWidth(Alignment.CenterHorizontally),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (option in SetupDepthPrefs.MIN_DEPTH..SetupDepthPrefs.MAX_DEPTH) {
                        NeoChip(
                            text = option.toString(),
                            selected = depth == option,
                            onClick = { viewModel.setDepth(option) },
                        )
                    }
                }
                if (depth > SetupDepthPrefs.MIN_DEPTH) {
                    val warning = if (BuildConfig.APP_MODE == "test") {
                        stringResource(R.string.setup_depth_test_limit)
                    } else {
                        stringResource(R.string.setup_depth_warning)
                    }
                    Text(
                        text = warning,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Muted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(16.dp))
                NeoButton(
                    text = stringResource(R.string.setup_start),
                    onClick = viewModel::start,
                    fullWidth = true,
                )
                Spacer(Modifier.height(8.dp))
                NeoOutlineButton(
                    text = stringResource(R.string.setup_back),
                    onClick = { navController.popBackStack() },
                    fullWidth = true,
                )
            }

            is UiState.Loading ->
                GeneratingState(depth)

            is UiState.Error ->
                NeoCenteredError(
                    text = currentState.text.resolve(),
                    actionLabel = stringResource(R.string.setup_retry),
                    onAction = viewModel::start,
                )

            // На миг между Content и pop-навигацией.
            is UiState.Content -> GeneratingState(depth)
        }
    }
}

/** «Подбираем пару глубины N…» (spec: кадр «генерация пары»). */
@Composable
private fun GeneratingState(depth: Int) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        NeoSpinner()
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.setup_generating_depth, depth),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Ink,
            textAlign = TextAlign.Center,
        )
    }
}

/** Ошибка генерации (spec: кадр «ошибка (NoValidPair)»). */
@Composable
private fun NeoCenteredError(text: String, actionLabel: String, onAction: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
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
        Spacer(Modifier.height(12.dp))
        NeoButton(text = actionLabel, onClick = onAction, small = true)
    }
}
