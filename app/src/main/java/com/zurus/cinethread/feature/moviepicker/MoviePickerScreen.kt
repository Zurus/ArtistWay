package com.zurus.cinethread.feature.moviepicker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import com.zurus.cinethread.ui.components.MovieCard
import com.zurus.cinethread.ui.components.NeoAppbar
import com.zurus.cinethread.ui.components.OfflineBanner
import com.zurus.cinethread.ui.components.UiStateView
import com.zurus.cinethread.ui.navigation.NavRoutes
import com.zurus.cinethread.ui.theme.Muted

/**
 * Экран выбора фильма (docs/01_concept.md, §2.5; D23 — debugging/s1.html,
 * секция «Movie Picker»): шапка «← | Выберите фильм», подзаголовок
 * «с участием X» (11sp/700, muted), карточки постеров 72×108dp.
 */
@Composable
fun MoviePickerScreen(
    navController: NavHostController,
    sessionId: String,
    viewModel: MoviePickerViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(sessionId) {
        viewModel.load(sessionId) {
            navController.navigate(NavRoutes.error(ErrorType.NOT_FOUND))
        }
    }

    Column(Modifier.fillMaxSize()) {
        NeoAppbar(
            title = stringResource(R.string.movie_picker_title),
            onBack = { navController.popBackStack() },
            backDescription = stringResource(R.string.common_back),
        )
        OfflineBanner()
        UiStateView(
            state = state,
            modifier = Modifier.fillMaxSize(),
            onRetry = { viewModel.load(sessionId) },
            // docs/01_concept.md §6.5: конкретный текст + действие «Назад».
            emptyText = stringResource(R.string.movie_picker_empty),
            emptyHint = stringResource(R.string.movie_picker_empty_hint),
            emptyActionLabel = stringResource(R.string.common_back),
            onEmptyAction = { navController.popBackStack() },
            // docs/01_concept.md §6.12: заголовок над текстом ошибки.
            errorTitle = stringResource(R.string.movie_picker_load_error),
        ) { content ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
            ) {
                item {
                    Text(
                        stringResource(R.string.movie_picker_subtitle, content.currentActor.name),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Muted,
                        modifier = Modifier.padding(bottom = 2.dp),
                    )
                }
                itemsIndexed(content.movies, key = { _, m -> m.tmdbId }) { index, movie ->
                    MovieCard(
                        movie = movie,
                        index = index,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            navController.navigate(NavRoutes.actorPicker(sessionId, movie.tmdbId))
                        },
                    )
                }
            }
        }
    }
}
