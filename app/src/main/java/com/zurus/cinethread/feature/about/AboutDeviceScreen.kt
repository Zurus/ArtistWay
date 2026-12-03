package com.zurus.cinethread.feature.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.zurus.cinethread.R
import com.zurus.cinethread.core.ui.UiState
import com.zurus.cinethread.domain.model.DeviceInfo
import com.zurus.cinethread.domain.model.NetworkType
import com.zurus.cinethread.ui.components.EmptyState
import com.zurus.cinethread.ui.components.resolve
import com.zurus.cinethread.ui.navigation.NavRoutes
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * D14 (docs/debugging.md): экран «Об устройстве и пользователе».
 *
 * Отвечает на вопрос «что приложение знает о пользователе»: все данные,
 * доступные **без разрешений** (5 разделов) + открытый список того, что
 * приложение не собирает. Данные — [AboutDeviceViewModel] →
 * [com.zurus.cinethread.data.device.DeviceInfoProvider].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutDeviceScreen(
    navController: NavHostController,
    viewModel: AboutDeviceViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(Unit) { viewModel.load() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.about_title)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.about_back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.about_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            when (val currentState = state) {
                UiState.Loading -> AboutDeviceLoading()
                UiState.Empty -> Unit
                is UiState.Error ->
                    EmptyState(
                        text = currentState.text.resolve(),
                        actionLabel = stringResource(R.string.about_retry),
                        onAction = viewModel::load,
                        modifier = Modifier.fillMaxWidth(),
                    )
                is UiState.Content -> DeviceInfoContent(currentState.value)
            }
        }
    }
}

@Composable
private fun AboutDeviceLoading() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun DeviceInfoContent(info: DeviceInfo) {
    InfoSection(stringResource(R.string.about_section_identity)) {
        InfoRow(
            label = stringResource(R.string.about_row_android_id),
            value = info.androidId ?: "—",
            note = stringResource(R.string.about_row_android_id_note),
        )
        InfoRow(
            label = stringResource(R.string.about_row_app_uuid),
            value = info.appUuid,
            note = stringResource(R.string.about_row_app_uuid_note),
        )
        InfoRow(
            label = stringResource(R.string.about_row_first_launch),
            value = formatMillis(info.firstLaunchMillis),
        )
        InfoRow(
            label = stringResource(R.string.about_row_account),
            value = stringResource(R.string.about_value_no_account),
        )
    }
    InfoSection(stringResource(R.string.about_section_device)) {
        InfoRow(stringResource(R.string.about_row_manufacturer), info.manufacturer)
        InfoRow(stringResource(R.string.about_row_model), info.model)
        InfoRow(stringResource(R.string.about_row_android), info.androidVersion)
        InfoRow(stringResource(R.string.about_row_security_patch), info.securityPatch)
        InfoRow(stringResource(R.string.about_row_locale), info.locale)
        InfoRow(stringResource(R.string.about_row_timezone), info.timeZone)
        InfoRow(
            stringResource(R.string.about_row_screen),
            "${info.screenWidthPx}×${info.screenHeightPx} px, ${info.screenDpi} dpi",
        )
        InfoRow(stringResource(R.string.about_row_network), networkLabel(info.networkType))
        InfoRow(
            stringResource(R.string.about_row_battery),
            if (info.batteryLevel >= 0) {
                info.batteryLevel.toString() + " %"
            } else {
                stringResource(R.string.about_value_unknown)
            },
        )
    }
    InfoSection(stringResource(R.string.about_section_app)) {
        InfoRow(
            stringResource(R.string.about_row_app_version),
            "${info.appVersionName} (${info.appBuildNumber})",
        )
        InfoRow(stringResource(R.string.about_row_pair_source), info.pairSourceMode)
        InfoRow(
            stringResource(R.string.about_row_bank),
            if (info.bankVersion > 0) {
                "v" + info.bankVersion
            } else {
                stringResource(R.string.about_value_no_bank)
            },
        )
        InfoRow(stringResource(R.string.about_row_sessions), info.sessionCount.toString())
    }
    InfoSection(
        title = stringResource(R.string.about_section_permissions),
        footnote = stringResource(R.string.about_permissions_footnote),
    ) {
        InfoRow(
            stringResource(R.string.about_row_declared),
            if (info.declaredPermissions.isEmpty()) {
                stringResource(R.string.about_value_unknown)
            } else {
                info.declaredPermissions.joinToString(", ")
            },
        )
    }
    InfoSection(stringResource(R.string.about_section_not_collected)) {
        Text(
            stringResource(R.string.about_not_collected_text),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun networkLabel(type: NetworkType): String = when (type) {
    NetworkType.WIFI -> stringResource(R.string.about_network_wifi)
    NetworkType.MOBILE -> stringResource(R.string.about_network_mobile)
    NetworkType.ETHERNET -> stringResource(R.string.about_network_ethernet)
    NetworkType.NONE -> stringResource(R.string.about_network_none)
    NetworkType.UNKNOWN -> stringResource(R.string.about_value_unknown)
}

@Composable
private fun InfoSection(
    title: String,
    footnote: String? = null,
    content: @Composable () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
            )
            Column(
                Modifier.padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                content()
            }
            if (footnote != null) {
                Text(
                    footnote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun InfoRow(
    label: String,
    value: String,
    note: String? = null,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                textAlign = TextAlign.End,
            )
        }
        if (note != null) {
            Text(
                note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun formatMillis(millis: Long): String =
    SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(millis))
