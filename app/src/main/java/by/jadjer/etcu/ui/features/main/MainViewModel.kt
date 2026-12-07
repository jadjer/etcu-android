package by.jadjer.etcu.ui.features.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import by.jadjer.etcu.domain.model.ble.ConnectionState
import by.jadjer.etcu.domain.repository.BLERepository
import by.jadjer.etcu.domain.repository.DemoModeController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class MainViewModel(
    private val _bleRepository: BLERepository,
    private val _demoMode: DemoModeController? = null,
) : ViewModel() {

    val connectionState: StateFlow<ConnectionState> = _bleRepository.connectionState
    val isManualForget: StateFlow<Boolean> = _bleRepository.isManualForget

    /** Включён ли демонстрационный источник данных. */
    val isDemoMode: StateFlow<Boolean> =
        _demoMode?.isDemoActive ?: MutableStateFlow(value = false).asStateFlow()

    /**
     * Признак сопряжённого устройства.
     *
     * Читается один раз при создании ViewModel (экран доступен только после выдачи
     * Bluetooth-разрешений) и пересчитывается при изменении состояния подключения —
     * Composition больше не дёргает `bondedDevices` на каждой рекомпозиции.
     */
    val isBonded: StateFlow<Boolean> = combine(
        _bleRepository.connectionState,
        _bleRepository.isManualForget
    ) { _, manualForget ->
        !manualForget && _bleRepository.isBonded()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = _bleRepository.isBonded(),
    )

    fun retryConnection() {
        _bleRepository.autoConnect()
    }

    fun forgetDevice() {
        _bleRepository.forgetDevice()
    }

    fun enterDemoMode() {
        _demoMode?.enterDemoMode()
    }

    fun exitDemoMode() {
        _demoMode?.exitDemoMode()
    }
}
