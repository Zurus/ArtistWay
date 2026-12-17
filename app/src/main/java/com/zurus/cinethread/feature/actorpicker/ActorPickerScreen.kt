package com.zurus.cinethread.feature.actorpicker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.zurus.cinethread.ui.components.ActorCard
import com.zurus.cinethread.ui.components.NeoAppbar
import com.zurus.cinethread.ui.components.NeoVcard
import com.zurus.cinethread.ui.components.OfflineBanner
import com.zurus.cinethread.ui.components.UiStateView
import com.zurus.cinethread.ui.navigation.NavRoutes
import com.zurus.cinethread.ui.theme.Muted

/**
 * Экран выбора актёра (docs/01_concept.md, §2.6; D23 — debugging/s1.html,
 * секция «Actor Picker»): шапка «← | Кого выберете», подзаголовок
 * «из фильма «X»» (11sp/700, muted), карточки актёров 72dp; если цель в
 * касте — жёлтая карточка с бейджем «Цель»; если цель не найдена —
 * розовый vcard-баннер над списком.
 */
@Composable
fun ActorPickerScreen(
    navController: NavHostController,
    sessionId: String,
    movieId: Int,
    viewModel: ActorPickerViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(sessionId, movieId) {
        viewModel.load(sessionId, movieId) {
            navController.navigate(NavRoutes.error(ErrorType.NOT_FOUND))
        }
    }

    Column(Modifier.fillMaxSize()) {
        NeoAppbar(
            title = stringResource(R.string.actor_picker_title),
            onBack = { navController.popBackStack() },
            backDescription = stringResource(R.string.common_back),
        )
        OfflineBanner()
        UiStateView(
            state = state,
            modifier = Modifier.fillMaxSize(),
            onRetry = { viewModel.load(sessionId, movieId) },
            // docs/01_concept.md §6.6: конкретный текст + действие «Назад».
            emptyText = stringResource(R.string.actor_picker_empty),
            emptyHint = stringResource(R.string.actor_picker_empty_hint),
            emptyActionLabel = stringResource(R.string.common_back),
            onEmptyAction = { navController.popBackStack() },
            // docs/01_concept.md §6.11: заголовок над текстом ошибки.
            errorTitle = stringResource(R.string.actor_picker_load_error),
        ) { content ->
            val targetInCast = content.actors.any { it.tmdbId == content.targetActor.tmdbId }
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
            ) {
                item {
                    content.movie?.let { movie ->
                        Text(
                            stringResource(R.string.actor_picker_subtitle, movie.title),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Muted,
                            modifier = Modifier.padding(bottom = 2.dp),
                        )
                    }
                }
                // docs/01_concept.md §6.7: цель может отсутствовать в касте —
                // показываем сообщение (spec: vcard), игрок выбирает
                // другого актёра/фильм.
                if (!targetInCast) {
                    item {
                        NeoVcard(
                            text = stringResource(R.string.actor_picker_target_not_found),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                items(content.actors, key = { it.tmdbId }) { actor ->
                    val isTarget = actor.tmdbId == content.targetActor.tmdbId
                    ActorCard(
                        actor = actor,
                        isTarget = isTarget,
                        badge = if (isTarget) {
                            stringResource(R.string.actor_picker_target_badge)
                        } else {
                            null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            navController.navigate(NavRoutes.transition(sessionId, movieId, actor.tmdbId))
                        },
                    )
                }
            }
        }
    }
}
