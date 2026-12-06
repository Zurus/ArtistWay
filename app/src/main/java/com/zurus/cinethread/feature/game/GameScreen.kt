package com.zurus.cinethread.feature.game

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.zurus.cinethread.R
import com.zurus.cinethread.core.ui.UiState
import com.zurus.cinethread.domain.model.Actor
import com.zurus.cinethread.domain.model.GameSession
import com.zurus.cinethread.domain.model.GameSessionStatus
import com.zurus.cinethread.domain.usecase.DeadEndStatus
import com.zurus.cinethread.domain.usecase.DeadEndStatus.DeadEnd
import com.zurus.cinethread.domain.usecase.DeadEndStatus.Ok
import com.zurus.cinethread.feature.error.ErrorType
import com.zurus.cinethread.ui.components.ActorPhoto
import com.zurus.cinethread.ui.components.ChainView
import com.zurus.cinethread.ui.components.DeadEndDialog
import com.zurus.cinethread.ui.components.OfflineBanner
import com.zurus.cinethread.ui.TestTags
import com.zurus.cinethread.ui.components.UiStateView
import com.zurus.cinethread.ui.navigation.NavRoutes
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Экран активной партии (docs/01_concept.md, §2.4, docs/05_roadmap.md, пункт 4):
 * старт, цель, текущий актёр, цепочка, число шагов, таймер;
 * кнопки «Выбрать фильм» и «Сдаться».
 *
 * При каждом появлении экрана партия перечитывается из Room
 * (после process death и после возврата из Transition).
 */
@OptIn(ExperimentalMaterial3Api::class)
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

    Scaffold(
        topBar = {
            TopAppBar(
                modifier = Modifier.testTag(TestTags.GAME_APP_BAR),
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    TextButton(onClick = { showSurrenderDialog = true }) {
                        Text(stringResource(R.string.game_surrender))
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize()) {
            OfflineBanner()
            UiStateView(
                state = state,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                onRetry = { viewModel.load(sessionId) },
            ) { content ->
                GameContent(
                    content = content,
                    onPickMovie = { navController.navigate(NavRoutes.moviePicker(sessionId)) },
                    onSurrender = { showSurrenderDialog = true },
                    onUndo = {
                        scope.launch(Dispatchers.Main) { viewModel.undo() }
                    },
                )
            }
        }
    }

    if (showSurrenderDialog) {
        AlertDialog(
            onDismissRequest = { showSurrenderDialog = false },
            title = { Text(stringResource(R.string.game_surrender_confirm_title)) },
            text = { Text(stringResource(R.string.game_surrender_confirm_text)) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch(Dispatchers.Main) {
                        if (viewModel.surrender()) {
                            showSurrenderDialog = false
                            navController.navigate(NavRoutes.resultNonWin(sessionId)) {
                                popUpTo(NavRoutes.HOME) { inclusive = true }
                            }
                        }
                    }
                }) {
                    Text(stringResource(R.string.game_surrender_confirm_yes))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSurrenderDialog = false }) {
                    Text(stringResource(R.string.game_surrender_confirm_no))
                }
            },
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
                            showDeadEndDialog = false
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
    onSurrender: () -> Unit,
    onUndo: () -> Unit,
) {
    val session = content.session
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActorHeader(
                label = stringResource(R.string.game_start_actor),
                actor = session.startActor,
                modifier = Modifier.weight(1f),
            )
            ActorHeader(
                label = stringResource(R.string.game_target_actor),
                actor = session.targetActor,
                modifier = Modifier.weight(1f),
            )
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text(
                    stringResource(R.string.game_current_actor),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // D21c: 96.dp (было 48 → 64 в D21b — «ещё увеличим, места много»)
                    ActorPhoto(session.currentActor.photoUrl, Modifier.size(96.dp), sizeDp = 96)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        session.currentActor.name,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.game_next_hint, session.stepCount + 1, session.currentActor.name),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                stringResource(R.string.game_steps_count, session.stepCount),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            GameTimer(startedAtMillis = session.startedAtMillis)
        }

        if (content.deadEndStatus is Ok && content.deadEndStatus.shortestRemaining == 1) {
            Text(
                stringResource(R.string.game_target_near),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }

        Text(
            stringResource(R.string.game_chain),
            style = MaterialTheme.typography.titleMedium,
        )
        if (session.chain.isEmpty()) {
            Text(
                stringResource(R.string.game_chain_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            ChainView(
                chain = session.chain,
                actors = content.chain.actors,
                movies = content.chain.movies,
                startActorId = session.startActor.tmdbId,
                targetActorId = session.targetActor.tmdbId,
                currentActorId = session.currentActor.tmdbId,
            )
        }

        Spacer(Modifier.height(8.dp))
        Button(
            onClick = onPickMovie,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            enabled = session.status == GameSessionStatus.IN_PROGRESS,
        ) {
            Text(stringResource(R.string.game_pick_movie))
        }
        OutlinedButton(
            onClick = onUndo,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            enabled = session.status == GameSessionStatus.IN_PROGRESS && session.chain.isNotEmpty(),
        ) {
            Text(stringResource(R.string.game_undo))
        }
        OutlinedButton(
            onClick = onSurrender,
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            Text(stringResource(R.string.game_surrender))
        }
    }
}

@Composable
private fun ActorHeader(label: String, actor: Actor, modifier: Modifier) {
    Card(modifier = modifier) {
        Column(
            Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(6.dp))
            // D21c: 100.dp (было 44 → 72 в D21b — «минимум 100»); карточка
            // weight(1f) ≈ 160dp, имя (2 строки, centered) влезает.
            ActorPhoto(actor.photoUrl, Modifier.size(100.dp), sizeDp = 100)
            Spacer(Modifier.height(6.dp))
            Text(
                actor.name,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Таймер партии: минуты:секунды от [GameSession.startedAtMillis]. */
@Composable
private fun GameTimer(startedAtMillis: Long) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAtMillis) {
        while (true) {
            delay(1_000L)
            nowMillis = System.currentTimeMillis()
        }
    }
    val totalSeconds = ((nowMillis - startedAtMillis) / 1000L).coerceAtLeast(0L)
    Text(
        text = "%02d:%02d".format(totalSeconds / 60, totalSeconds % 60),
        style = MaterialTheme.typography.bodyLarge,
        fontFamily = FontFamily.Monospace,
    )
}
