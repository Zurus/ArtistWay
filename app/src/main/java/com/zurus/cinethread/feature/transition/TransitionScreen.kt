package com.zurus.cinethread.feature.transition

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.rememberCoroutineScope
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
import com.zurus.cinethread.domain.util.ChainInvalidReason
import com.zurus.cinethread.feature.error.ErrorType
import com.zurus.cinethread.ui.components.ChainView
import com.zurus.cinethread.ui.components.NeoAppbar
import com.zurus.cinethread.ui.components.NeoAvatar
import com.zurus.cinethread.ui.components.NeoBadge
import com.zurus.cinethread.ui.components.NeoBox
import com.zurus.cinethread.ui.components.NeoButton
import com.zurus.cinethread.ui.components.NeoOutlineButton
import com.zurus.cinethread.ui.components.NeoPoster
import com.zurus.cinethread.ui.components.NeoVcard
import com.zurus.cinethread.ui.components.UiStateView
import com.zurus.cinethread.ui.navigation.NavRoutes
import com.zurus.cinethread.ui.theme.Green
import com.zurus.cinethread.ui.theme.Ink
import com.zurus.cinethread.ui.theme.Pink
import com.zurus.cinethread.ui.theme.Purple
import com.zurus.cinethread.ui.theme.Yellow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Экран подтверждения перехода (docs/01_concept.md, §2.7; D23 —
 * debugging/s1.html, секция «Transition»): шапка «← | Подтвердите переход»,
 * превью-карточка `.vprev` (аватар → постер → аватар, «↓» между, у цели —
 * розовый бейдж «ЦЕЛЬ»), «НОВАЯ ЦЕПОЧКА» + ChainView с кандидатом,
 * при невалидном переходе — vcard-причина, «✓ Подтвердить» / «Отменить».
 *
 * Отмена не фиксирует шаг; победа проверяется после фиксации.
 */
@Composable
fun TransitionScreen(
    navController: NavHostController,
    sessionId: String,
    movieId: Int,
    toActorId: Int,
    viewModel: TransitionViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(sessionId, movieId, toActorId) {
        viewModel.load(sessionId, movieId, toActorId) {
            navController.navigate(NavRoutes.error(ErrorType.NOT_FOUND))
        }
    }
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize()) {
        NeoAppbar(
            title = stringResource(R.string.transition_title),
            onBack = { navController.popBackStack() },
            backDescription = stringResource(R.string.common_back),
        )
        UiStateView(
            state = state,
            modifier = Modifier.fillMaxSize(),
            onRetry = { viewModel.load(sessionId, movieId, toActorId) },
        ) { content ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                TransitionPreviewCard(content)

                Text(
                    stringResource(R.string.transition_new_chain),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                )
                val newChain = content.session.chain + content.candidateStep
                val chainActors = content.chain.actors + (content.toActor.tmdbId to content.toActor)
                val chainMovies = content.movie?.let {
                    content.chain.movies + (content.candidateStep.movieId to it)
                } ?: content.chain.movies
                ChainView(
                    chain = newChain,
                    actors = chainActors,
                    movies = chainMovies,
                    startActorId = content.session.startActor.tmdbId,
                    targetActorId = content.session.targetActor.tmdbId,
                )

                if (content.validation is ResultValidation.Invalid) {
                    NeoVcard(
                        text = invalidReasonText((content.validation as ResultValidation.Invalid).reason),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(Modifier.weight(1f))
                if (content.validation is ResultValidation.Valid) {
                    NeoButton(
                        text = stringResource(R.string.transition_confirm),
                        icon = "✓",
                        onClick = {
                            scope.launch(Dispatchers.Main) {
                                when (viewModel.confirm()) {
                                    ConfirmOutcome.Win ->
                                        navController.navigate(NavRoutes.resultWon(sessionId)) {
                                            popUpTo(NavRoutes.HOME) { inclusive = true }
                                        }
                                    // docs/01_concept.md §2.7: подтверждённый переход
                                    // возвращает к экрану партии.
                                    ConfirmOutcome.Ok ->
                                        navController.popBackStack(route = NavRoutes.GAME, inclusive = false)
                                    ConfirmOutcome.Failure -> Unit
                                }
                            }
                        },
                        fullWidth = true,
                    )
                    Spacer(Modifier.height(8.dp))
                }
                NeoOutlineButton(
                    text = stringResource(R.string.transition_cancel),
                    onClick = { navController.popBackStack(route = NavRoutes.GAME, inclusive = false) },
                    fullWidth = true,
                )
            }
        }
    }
}

/** Превью `A → M → B` (spec `.vprev`): вертикальная карточка, аватары 100dp. */
@Composable
private fun TransitionPreviewCard(content: TransitionUiState) {
    NeoBox(modifier = Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            PreviewActorNode(content.fromActor, placeholderColor = Yellow, isTarget = false)
            DownArrow()
            content.movie?.let { movie ->
                NeoPoster(
                    posterUrl = movie.posterUrl,
                    modifier = Modifier,
                    width = 64.dp,
                    height = 96.dp,
                    color = Purple,
                    placeholderGlyphSize = 20f,
                )
                PreviewName(movie.title)
            }
            DownArrow()
            PreviewActorNode(
                actor = content.toActor,
                placeholderColor = Green,
                isTarget = content.toActor.tmdbId == content.session.targetActor.tmdbId,
            )
        }
    }
}

@Composable
private fun PreviewActorNode(actor: Actor, placeholderColor: Color, isTarget: Boolean) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        // D21c/D23: 100dp — вертикальная компоновка, «места много — вниз».
        NeoAvatar(
            photoUrl = actor.photoUrl,
            modifier = Modifier.size(100.dp),
            size = 100.dp,
            color = placeholderColor,
        )
        PreviewName(actor.name)
        if (isTarget) {
            NeoBadge(text = stringResource(R.string.actor_picker_target_badge), color = Pink)
        }
    }
}

@Composable
private fun PreviewName(name: String) {
    Text(
        text = name,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = Ink,
        textAlign = TextAlign.Center,
        maxLines = 2,
    )
}

/** Стрелка «↓» (spec `.down`): 16sp/800, ink. */
@Composable
private fun DownArrow() {
    Text(
        text = "↓",
        fontSize = 16.sp,
        fontWeight = FontWeight.ExtraBold,
        color = Ink,
        modifier = Modifier.padding(vertical = 2.dp),
    )
}

@Composable
private fun invalidReasonText(reason: ChainInvalidReason): String = when (reason) {
    ChainInvalidReason.CHAIN_BREAK -> stringResource(R.string.chain_break)
    ChainInvalidReason.ACTOR_REPEAT -> stringResource(R.string.chain_actor_repeat)
    ChainInvalidReason.MOVIE_REPEAT -> stringResource(R.string.chain_movie_repeat)
    ChainInvalidReason.ACTOR_NOT_IN_CAST -> stringResource(R.string.chain_actor_not_in_cast)
    ChainInvalidReason.INVALID_IDS -> stringResource(R.string.chain_invalid_ids)
}
