package com.zurus.cinethread.feature.about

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.zurus.cinethread.R
import com.zurus.cinethread.core.ui.UiState
import com.zurus.cinethread.domain.model.DeviceInfo
import com.zurus.cinethread.domain.model.NetworkType
import com.zurus.cinethread.ui.components.NeoAppbar
import com.zurus.cinethread.ui.components.NeoBox
import com.zurus.cinethread.ui.components.NeoButton
import com.zurus.cinethread.ui.components.NeoSpinner
import com.zurus.cinethread.ui.components.resolve
import com.zurus.cinethread.ui.theme.Ink
import com.zurus.cinethread.ui.theme.Muted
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
 * D23 — neo-типографика: разделы в карточках .card (1px/ink, 10dp, 2dp
 * тень), метки 11sp/700 (muted), значения 11.5sp/700.
 */
@Composable
fun AboutDeviceScreen(
    navController: NavHostController,
    viewModel: AboutDeviceViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(Unit) { viewModel.load() }

    Column(Modifier.fillMaxSize()) {
        NeoAppbar(
            title = stringResource(R.string.about_title),
            onBack = { navController.popBackStack() },
            backDescription = stringResource(R.string.about_back),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Text(
                stringResource(R.string.about_subtitle),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Muted,
            )
            when (val currentState = state) {
                UiState.Loading -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        NeoSpinner()
                    }
                }

                UiState.Empty -> Unit
                is UiState.Error ->
                    ErrorContent(
                        text = currentState.text.resolve(),
                        onRetry = viewModel::load,
                    )

                is UiState.Content -> DeviceInfoContent(currentState.value)
            }
        }
    }
}

@Composable
private fun ErrorContent(text: String, onRetry: () -> Unit) {
    NeoBox(modifier = Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = Muted,
            )
            NeoButton(
                text = stringResource(R.string.about_retry),
                onClick = onRetry,
                fullWidth = true,
                small = true,
            )
        }
    }
}

@Composable
private fun DeviceInfoContent(info: DeviceInfo) {
    InfoSection(title = stringResource(R.string.about_section_identity)) {
        InfoRow(
            label = stringResource(R.string.about_row_android_id),
            value = info.androidId ?: stringResource(R.string.about_value_unknown),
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
    InfoSection(title = stringResource(R.string.about_section_device)) {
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
    InfoSection(title = stringResource(R.string.about_section_app)) {
        InfoRow(
            stringResource(R.string.about_row_app_version),
            "${info.appVersionName} (${info.appBuildNumber})",
        )
        InfoRow(stringResource(R.string.about_row_pair_source), info.pairSourceMode)
        InfoRow(
            stringResource(R.string.about_row_app_mode),
            if (info.appMode == "test") {
                stringResource(R.string.about_app_mode_test)
            } else {
                stringResource(R.string.about_app_mode_prod)
            },
        )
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
    InfoSection(title = stringResource(R.string.about_section_not_collected)) {
        Text(
            stringResource(R.string.about_not_collected_text),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = Muted,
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

/** Раздел-карточка: заголовок 12sp/800 + строки. */
@Composable
private fun InfoSection(
    title: String,
    footnote: String? = null,
    content: @Composable () -> Unit,
) {
    NeoBox(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                title,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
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
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Muted,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

/** Строка «метка — значение»: 11sp (метка muted, значение ink). */
@Composable
private fun InfoRow(
    label: String,
    value: String,
    note: String? = null,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            Text(
                label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Muted,
                modifier = Modifier.weight(1f),
            )
            Text(
                value,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
                maxLines = 2,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f),
            )
        }
        if (note != null) {
            Text(
                note,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Muted,
            )
        }
    }
}

private fun formatMillis(millis: Long): String =
    SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(millis))
