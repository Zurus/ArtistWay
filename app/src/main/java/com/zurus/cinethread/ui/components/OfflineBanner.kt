package com.zurus.cinethread.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zurus.cinethread.R
import com.zurus.cinethread.data.network.ConnectivityObserver
import dagger.hilt.EntryPoint
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Баннер офлайн-режима (docs/05_roadmap.md, Этап 5; docs/01_concept.md §6.2):
 * виден, пока устройство без сети — в этом состоянии репозитории
 * показывают устаревший Room-кэш, а не «нет данных».
 *
 * D23 (debugging/s1.html): жёлтый баннер `.banner` (2px рамка + тень 2px).
 */
@Composable
fun OfflineBanner(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val observer = EntryPointAccessors.fromApplication(
        context.applicationContext,
        ConnectivityEntryPoint::class.java,
    ).connectivityObserver
    val online by observer.online.collectAsStateWithLifecycle()
    if (!online) {
        NeoBanner(
            text = stringResource(R.string.offline_banner),
            modifier = modifier,
        )
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface ConnectivityEntryPoint {
    val connectivityObserver: ConnectivityObserver
}
