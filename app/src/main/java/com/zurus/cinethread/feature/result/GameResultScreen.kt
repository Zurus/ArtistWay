package com.zurus.cinethread.feature.result

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import com.zurus.cinethread.feature.error.ErrorType
import com.zurus.cinethread.ui.components.ChainView
import com.zurus.cinethread.ui.components.NeoAvatar
import com.zurus.cinethread.ui.components.NeoButton
import com.zurus.cinethread.ui.components.NeoChipShell
import com.zurus.cinethread.ui.components.NeoLabel
import com.zurus.cinethread.ui.components.NeoHeaderCard
import com.zurus.cinethread.ui.components.NeoOutlineButton
import com.zurus.cinethread.ui.components.NeoStatChip
import com.zurus.cinethread.ui.components.UiStateView
import com.zurus.cinethread.ui.navigation.NavRoutes
import com.zurus.cinethread.ui.theme.Green
import com.zurus.cinethread.ui.theme.Ink
import com.zurus.cinethread.ui.theme.Lime
import com.zurus.cinethread.ui.theme.Muted
import com.zurus.cinethread.ui.theme.Yellow

/**
 * Экран результата — победа (docs/01_concept.md, §2.8; D23 —
 * debugging/s1.html, секция «Result»): лаймовый чип «Цель достигнута!»
 * (15sp/900), карточки «СТАРТ»/«ЦЕЛЬ» (аватары 44dp), метрики
 * (`.mchip` жёлтый + зелёный), «ЦЕПОЧКА» + ChainView; кнопки
 * «Новая партия» / «Посмотреть цепочку» / «В меню».
 */
@Composable
fun GameResultScreen(
    navController: NavHostController,
    sessionId: String,
    viewModel: GameResultViewModel = hiltViewModel(),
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
            ResultWonTitle()
            ResultHeaderRow(content.session.startActor, content.session.targetActor)
            ResultMetrics(
                stepCount = content.session.stepCount,
                startedAtMillis = content.session.startedAtMillis,
                finishedAtMillis = content.session.finishedAtMillis,
            )
            NeoLabel(stringResource(R.string.game_chain))
            ChainView(
                chain = content.session.chain,
                actors = content.chain.actors,
                movies = content.chain.movies,
                startActorId = content.session.startActor.tmdbId,
                targetActorId = content.session.targetActor.tmdbId,
            )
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
                text = stringResource(R.string.result_view_chain),
                onClick = { navController.navigate(NavRoutes.chain(sessionId)) },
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

/**
 * Заголовок «Цель достигнута!» (spec: inline-block на лаймовом фоне,
 * 15sp/900, рамка 2dp, тень 2dp) — лаймовый чип.
 */
@Composable
private fun ColumnScope.ResultWonTitle() {
    NeoChipShell(
        background = Lime,
        radius = 8.dp,
        borderWidth = 2.dp,
        shadow = 2.dp,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
        modifier = Modifier.align(Alignment.CenterHorizontally),
    ) {
        Text(
            text = stringResource(R.string.result_won_title),
            fontSize = 15.sp,
            fontWeight = FontWeight.Black,
            color = Ink,
        )
    }
}

/** Карточки «СТАРТ»/«ЦЕЛЬ» с аватарами 44dp (spec result). */
@Composable
private fun ResultHeaderRow(start: Actor, target: Actor) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ResultHeaderCard(
            label = stringResource(R.string.game_start_actor),
            actor = start,
            tabColor = Yellow,
            avatarColor = Yellow,
            modifier = Modifier.weight(1f),
        )
        ResultHeaderCard(
            label = stringResource(R.string.game_target_actor),
            actor = target,
            tabColor = Green,
            avatarColor = Green,
            modifier = Modifier.weight(1f),
        )
    }
}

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
