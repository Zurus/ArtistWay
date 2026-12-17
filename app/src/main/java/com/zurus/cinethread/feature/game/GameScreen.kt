package com.zurus.cinethread.feature.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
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
import com.zurus.cinethread.domain.usecase.DeadEndStatus
import com.zurus.cinethread.domain.usecase.DeadEndStatus.DeadEnd
import com.zurus.cinethread.domain.usecase.DeadEndStatus.Ok
import com.zurus.cinethread.feature.error.ErrorType
import com.zurus.cinethread.ui.TestTags
import com.zurus.cinethread.ui.components.ChainView
import com.zurus.cinethread.ui.components.DeadEndDialog
import com.zurus.cinethread.ui.components.NeoAppbar
import com.zurus.cinethread.ui.components.NeoAvatar
import com.zurus.cinethread.ui.components.NeoBox
import com.zurus.cinethread.ui.components.NeoButton
import com.zurus.cinethread.ui.components.NeoDialog
import com.zurus.cinethread.ui.components.NeoHeaderCard
import com.zurus.cinethread.ui.components.NeoDialogButton
import com.zurus.cinethread.ui.components.NeoLabel
import com.zurus.cinethread.ui.components.NeoMark
import com.zurus.cinethread.ui.components.NeoNearChip
import com.zurus.cinethread.ui.components.NeoOutlineButton
import com.zurus.cinethread.ui.components.NeoTimerChip
import com.zurus.cinethread.ui.components.OfflineBanner
import com.zurus.cinethread.ui.components.UiStateView
import com.zurus.cinethread.ui.navigation.NavRoutes
import com.zurus.cinethread.ui.theme.Green
import com.zurus.cinethread.ui.theme.Ink
import com.zurus.cinethread.ui.theme.Muted
import com.zurus.cinethread.ui.theme.Pink
import com.zurus.cinethread.ui.theme.Purple
import com.zurus.cinethread.ui.theme.Yellow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Экран активной партии (docs/01_concept.md, §2.4; D23 — debugging/s1.html,
 * секция «Game»): шапка «КиноНить» + жёлтое действие «Сдаться»;
 * карточки «СТАРТ»/«ЦЕЛЬ» (вкладки-папки, аватары 100dp), карточка
 * «Текущий актёр» (аватар 96dp фиолетовый), «Шагов: N» + таймер-чип,
 * «Цель в шаге!» (лаймовый чип), «ЦЕПОЧКА», «Выбрать фильм» /
 * «Отменить шаг».
 *
 * При каждом появлении экрана партия перечитывается из Room
 * (после process death и после возврата из Transition).
 */
@Composable
fun GameScreen(
    navController: NavHostController,
    sessionId: String,
    viewModel: GameViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(sessionId) {
        viewModel.load(sessionId) {
            // Партия не найдена (очистка данных, неверный id) — экран ошибки,
            // повтор запроса бессмыслен (docs/01_concept.md §6.17).
            navController.navigate(NavRoutes.error(ErrorType.NOT_FOUND))
        }
    }
    var showSurrenderDialog by remember { mutableStateOf(false) }
    var showDeadEndDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // Тупик — валидное состояние (docs/04_algorithms.md §4.3): при каждом
    // появлении экрана с подтверждённым тупиком показываем диалог действий.
    LaunchedEffect(state) {
        val deadEnd = (state as? UiState.Content)?.value?.deadEndStatus
        if (deadEnd is DeadEnd) {
            showDeadEndDialog = true
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
    ) {
        NeoAppbar(
            title = stringResource(R.string.app_name),
            modifier = Modifier.testTag(TestTags.GAME_APP_BAR),
            action = stringResource(R.string.game_surrender),
            onAction = { showSurrenderDialog = true },
        )
        OfflineBanner()
        UiStateView(
            state = state,
            modifier = Modifier.fillMaxSize(),
            onRetry = { viewModel.load(sessionId) },
        ) { content ->
            GameContent(
                content = content,
                onPickMovie = { navController.navigate(NavRoutes.moviePicker(sessionId)) },
                onUndo = { scope.launch(Dispatchers.Main) { viewModel.undo() } },
            )
        }
    }

    if (showSurrenderDialog) {
        // spec «game · сдача»: «Продолжить» белая, «Сдаться» розовая.
        NeoDialog(
            title = stringResource(R.string.game_surrender_confirm_title),
            message = stringResource(R.string.game_surrender_confirm_text),
            onDismiss = { showSurrenderDialog = false },
            buttons = listOf(
                NeoDialogButton(
                    label = stringResource(R.string.game_surrender_confirm_no),
                    onClick = { showSurrenderDialog = false },
                ),
                NeoDialogButton(
                    label = stringResource(R.string.game_surrender_confirm_yes),
                    onClick = {
                        scope.launch(Dispatchers.Main) {
                            if (viewModel.surrender()) {
                                showSurrenderDialog = false
                                navController.navigate(NavRoutes.resultNonWin(sessionId)) {
                                    popUpTo(NavRoutes.HOME) { inclusive = true }
                                }
                            }
                        }
                    },
                    background = Pink,
                    textColor = Color.White,
                ),
            ),
        )
    }

    if (showDeadEndDialog) {
        val content = (state as? UiState.Content)?.value
        val deadEnd = content?.deadEndStatus
        if (content != null && deadEnd is DeadEnd) {
            DeadEndDialog(
                status = deadEnd,
                canUndo = content.session.chain.isNotEmpty(),
                onUndo = {
                    showDeadEndDialog = false
                    scope.launch(Dispatchers.Main) { viewModel.undo() }
                },
                onSurrender = {
                    scope.launch(Dispatchers.Main) {
                        if (viewModel.surrender()) {
                            showSurrenderDialog = false
                            navController.navigate(NavRoutes.resultNonWin(sessionId)) {
                                popUpTo(NavRoutes.HOME) { inclusive = true }
                            }
                        }
                    }
                },
                onNewGame = {
                    showDeadEndDialog = false
                    navController.navigate(NavRoutes.GAME_SETUP) {
                        popUpTo(NavRoutes.HOME) { inclusive = true }
                    }
                },
                onDismiss = { showDeadEndDialog = false },
            )
        }
    }
}

@Composable
private fun GameContent(
    content: GameUiState,
    onPickMovie: () -> Unit,
    onUndo: () -> Unit,
) {
    val session = content.session
    val inProgress = session.status == GameSessionStatus.IN_PROGRESS
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 4.dp),
        ) {
            GameHeaderCard(
                label = stringResource(R.string.game_start_actor),
                actor = session.startActor,
                tabColor = Yellow,
                avatarColor = Yellow,
                modifier = Modifier.weight(1f),
            )
            GameHeaderCard(
                label = stringResource(R.string.game_target_actor),
                actor = session.targetActor,
                tabColor = Green,
                avatarColor = Green,
                modifier = Modifier.weight(1f),
            )
        }

        NeoBox(modifier = Modifier.fillMaxWidth()) {
            Column(
                Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                NeoLabel(stringResource(R.string.game_current_actor))
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // D21c: 96.dp (D23: neo-аватар, фиолетовый placeholder).
                    NeoAvatar(
                        photoUrl = session.currentActor.photoUrl,
                        modifier = Modifier.size(96.dp),
                        size = 96.dp,
                        color = Purple,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        session.currentActor.name,
                        fontSize = (12.5).sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Ink,
                        modifier = Modifier.weight(1f),
                        maxLines = 3,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(R.string.game_next_hint, session.stepCount + 1, session.currentActor.name),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Muted,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                stringResource(R.string.game_steps_count, session.stepCount),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Ink,
                modifier = Modifier.weight(1f),
            )
            GameTimerChip(startedAtMillis = session.startedAtMillis)
        }

        if (content.deadEndStatus is Ok && content.deadEndStatus.shortestRemaining == 1) {
            NeoNearChip(stringResource(R.string.game_target_near))
        }

        NeoLabel(stringResource(R.string.game_chain))
        if (session.chain.isEmpty()) {
            Text(
                stringResource(R.string.game_chain_empty),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Muted,
            )
        } else {
            ChainView(
                chain = session.chain,
                actors = content.chain.actors,
                movies = content.chain.movies,
                startActorId = session.startActor.tmdbId,
                targetActorId = session.targetActor.tmdbId,
            )
        }

        Spacer(Modifier.weight(1f))
        NeoButton(
            text = stringResource(R.string.game_pick_movie),
            onClick = onPickMovie,
            enabled = inProgress,
            fullWidth = true,
        )
        Spacer(Modifier.height(6.dp))
        NeoOutlineButton(
            text = stringResource(R.string.game_undo),
            onClick = onUndo,
            enabled = inProgress && session.chain.isNotEmpty(),
            fullWidth = true,
        )
    }
}

/** Карточка «СТАРТ»/«ЦЕЛЬ» (spec `.hdr-card`): вкладка + аватар 100dp + имя. */
@Composable
private fun GameHeaderCard(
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
        contentPadding = PaddingValues(horizontal = 5.dp, vertical = 8.dp),
    ) {
        NeoAvatar(
            photoUrl = actor.photoUrl,
            modifier = Modifier.size(100.dp),
            size = 100.dp,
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

/** Таймер партии в чипе (spec `.timer`): мс:сс от [startedAtMillis]. */
@Composable
private fun GameTimerChip(startedAtMillis: Long) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAtMillis) {
        while (true) {
            delay(1_000L)
            nowMillis = System.currentTimeMillis()
        }
    }
    val totalSeconds = ((nowMillis - startedAtMillis) / 1000L).coerceAtLeast(0L)
    NeoTimerChip("%02d:%02d".format(totalSeconds / 60, totalSeconds % 60))
}
