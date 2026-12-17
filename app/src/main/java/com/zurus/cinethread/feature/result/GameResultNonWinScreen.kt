package com.zurus.cinethread.feature.result

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.zurus.cinethread.R
import com.zurus.cinethread.core.ui.UiState
import com.zurus.cinethread.domain.model.Actor
import com.zurus.cinethread.domain.model.GameSessionStatus
import com.zurus.cinethread.feature.error.ErrorType
import com.zurus.cinethread.ui.components.ChainView
import com.zurus.cinethread.ui.components.NeoAvatar
import com.zurus.cinethread.ui.components.NeoButton
import com.zurus.cinethread.ui.components.NeoHeaderCard
import com.zurus.cinethread.ui.components.NeoOutlineButton
import com.zurus.cinethread.ui.components.NeoLabel
import com.zurus.cinethread.ui.components.UiStateView
import com.zurus.cinethread.ui.navigation.NavRoutes
import com.zurus.cinethread.ui.theme.Green
import com.zurus.cinethread.ui.theme.Ink
import com.zurus.cinethread.ui.theme.Muted
import com.zurus.cinethread.ui.theme.Yellow

/**
 * Экран результата — не-победа (docs/01_concept.md, §2.9; D23 —
 * debugging/s1.html, кадр «result_non_win»): «Партия завершена» 15sp/900,
 * причина 11sp/700 (muted), карточки «СТАРТ»/«ЦЕЛЬ» (44dp), метрики,
 * «ВАША ЦЕПОЧКА» + ChainView (или «Шаги не были сделаны.»), кнопки
 * «Новая партия» / «В меню».
 */
@Composable
fun GameResultNonWinScreen(
    navController: NavHostController,
    sessionId: String,
    viewModel: GameResultNonWinViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(sessionId) {
        viewModel.load(sessionId) {
            navController.navigate(NavRoutes.error(ErrorType.NOT_FOUND))
        }
    }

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
            Text(
                stringResource(R.string.result_nonwin_title),
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                color = Ink,
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(nonWinReasonTextId(content.session.status)),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Muted,
                textAlign = TextAlign.Center,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ResultHeaderCard(
                    label = stringResource(R.string.game_start_actor),
                    actor = content.session.startActor,
                    tabColor = Yellow,
                    avatarColor = Yellow,
                    modifier = Modifier.weight(1f),
                )
                ResultHeaderCard(
                    label = stringResource(R.string.game_target_actor),
                    actor = content.session.targetActor,
                    tabColor = Green,
                    avatarColor = Green,
                    modifier = Modifier.weight(1f),
                )
            }
            ResultMetrics(
                stepCount = content.session.stepCount,
                startedAtMillis = content.session.startedAtMillis,
                finishedAtMillis = content.session.finishedAtMillis,
            )
            if (content.session.chain.isEmpty()) {
                Text(
                    stringResource(R.string.result_nonwin_empty_chain),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                NeoLabel(stringResource(R.string.result_nonwin_partial_chain))
                ChainView(
                    chain = content.session.chain,
                    actors = content.chain.actors,
                    movies = content.chain.movies,
                    startActorId = content.session.startActor.tmdbId,
                    targetActorId = content.session.targetActor.tmdbId,
                )
            }
            Spacer(Modifier.weight(1f))
            NeoButton(
                text = stringResource(R.string.result_new_game),
                onClick = {
                    navController.navigate(NavRoutes.GAME_SETUP) {
                        popUpTo(NavRoutes.HOME) { inclusive = true }
                    }
                },
                fullWidth = true,
            )
            Spacer(Modifier.height(8.dp))
            NeoOutlineButton(
                text = stringResource(R.string.result_menu),
                onClick = {
                    navController.navigate(NavRoutes.HOME) {
                        popUpTo(NavRoutes.HOME) { inclusive = true }
                    }
                },
                fullWidth = true,
            )
        }
    }
}

private fun nonWinReasonTextId(status: GameSessionStatus): Int = when (status) {
    GameSessionStatus.SURRENDERED -> R.string.result_nonwin_surrender
    GameSessionStatus.DEAD_END -> R.string.result_nonwin_dead_end
    GameSessionStatus.ERROR -> R.string.result_nonwin_error
    else -> R.string.result_nonwin_unknown
}

/** Карточки «СТАРТ»/«ЦЕЛЬ» с аватарами 44dp (spec result). */
@Composable
private fun ResultHeaderCard(
    label: String,
    actor: Actor,
    tabColor: Color,
    avatarColor: Color,
    modifier: Modifier,
) {
    NeoHeaderCard(
        label = label,
        tabColor = tabColor,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 5.dp, vertical = 7.dp),
    ) {
        NeoAvatar(
            photoUrl = actor.photoUrl,
            modifier = Modifier.size(44.dp),
            size = 44.dp,
            color = avatarColor,
        )
        Text(
            actor.name,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Ink,
            maxLines = 2,
            textAlign = TextAlign.Center,
        )
    }
}
