package com.zurus.cinethread.feature.about

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zurus.cinethread.R
import com.zurus.cinethread.core.common.IoDispatcher
import com.zurus.cinethread.core.ui.UiState
import com.zurus.cinethread.core.ui.UiText
import com.zurus.cinethread.data.device.DeviceInfoProvider
import com.zurus.cinethread.domain.model.DeviceInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * D14 (docs/debugging.md): экран «О пользователе» — одна загрузка данных
 * из [DeviceInfoProvider]; при ошибке — «Повторить».
 */
@HiltViewModel
class AboutDeviceViewModel @Inject constructor(
    private val deviceInfoProvider: DeviceInfoProvider,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<DeviceInfo>>(UiState.Loading)
    val uiState: StateFlow<UiState<DeviceInfo>> = _uiState.asStateFlow()

    /** Загружает информацию; повторный вызов в состоянии Content игнорируется. */
    fun load() {
        if (_uiState.value is UiState.Content) return
        _uiState.value = UiState.Loading
        viewModelScope.launch {
            _uiState.value = withContext(ioDispatcher) {
                runCatching { deviceInfoProvider.getDeviceInfo() }
                    .fold(
                        onSuccess = { UiState.Content(it) },
                        onFailure = {
                            UiState.Error(UiText.Resource(R.string.about_load_error))
                        },
                    )
            }
        }
    }
}
