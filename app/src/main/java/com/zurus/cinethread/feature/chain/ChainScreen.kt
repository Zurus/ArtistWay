package com.zurus.cinethread.feature.chain

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.zurus.cinethread.R
import com.zurus.cinethread.core.ui.UiState
import com.zurus.cinethread.feature.error.ErrorType
import com.zurus.cinethread.feature.result.formatGameDuration
import com.zurus.cinethread.ui.components.ChainView
import com.zurus.cinethread.ui.components.NeoAppbar
import com.zurus.cinethread.ui.components.NeoStatChip
import com.zurus.cinethread.ui.components.UiStateView
import com.zurus.cinethread.ui.navigation.NavRoutes
import com.zurus.cinethread.ui.theme.Green
import com.zurus.cinethread.ui.theme.Ink
import com.zurus.cinethread.ui.theme.Muted
import com.zurus.cinethread.ui.theme.Yellow

/**
 * Экран просмотра цепочки (docs/01_concept.md, §2.10; D23 —
 * debugging/s1.html, секция «Chain»): шапка «← | Цепочка», полная
 * ChainView (для длинных — со сворачиванием «Показать всё»), метрики
 * «Шагов» / «Время» (`.mchip`), строка «Время: …» (11sp/700, muted).
 */
@Composable
fun ChainScreen(
    navController: NavHostController,
    sessionId: String,
    viewModel: ChainViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(sessionId) {
        viewModel.load(sessionId) {
            navController.navigate(NavRoutes.error(ErrorType.NOT_FOUND))
        }
    }

    Column(Modifier.fillMaxSize()) {
        NeoAppbar(
            title = stringResource(R.string.chain_title),
            onBack = { navController.popBackStack() },
            backDescription = stringResource(R.string.common_back),
        )
        UiStateView(
            state = state,
            modifier = Modifier.fillMaxSize(),
            onRetry = { viewModel.load(sessionId) },
        ) { content ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                // Для длинных цепочек — сворачивание (spec: «Свёрнуто:
                // показано N последних шагов» + «Показать всё»).
                ChainView(
                    chain = content.session.chain,
                    actors = content.chain.actors,
                    movies = content.chain.movies,
                    startActorId = content.session.startActor.tmdbId,
                    targetActorId = content.session.targetActor.tmdbId,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    NeoStatChip(
                        text = stringResource(R.string.result_steps, content.session.stepCount),
                        modifier = Modifier.weight(1f),
                        color = Yellow,
                        expand = true,
                    )
                    NeoStatChip(
                        text = stringResource(
                            R.string.result_time,
                            formatGameDuration(
                                content.session.startedAtMillis,
                                content.session.finishedAtMillis,
                            ),
                        ),
                        modifier = Modifier.weight(1f),
                        color = Green,
                        expand = true,
                    )
                }
                Text(
                    stringResource(R.string.result_time) + ": " +
                        formatGameDuration(
                            content.session.startedAtMillis,
                            content.session.finishedAtMillis,
                        ),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Muted,
                )
            }
        }
    }
}
