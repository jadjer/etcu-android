package by.jadjer.etcu.features.device

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import by.jadjer.etcu.domain.model.control.ControlData
import by.jadjer.etcu.domain.model.control.OperatingMode
import by.jadjer.etcu.domain.model.control.PID
import by.jadjer.etcu.domain.repository.BLERepository
import by.jadjer.etcu.features.device.domain.ControlSettingsEditor
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Состояние экранов подсистем.
 *
 * ViewModel только отдаёт потоки экрану: телеметрию и историю — напрямую из репозитория,
 * настройки — через [ControlSettingsEditor], который отвечает за правки и запись в устройство.
 */
class DeviceViewModel(private val repository: BLERepository) : ViewModel() {

    val telemetry = repository.telemetry
    val systemInfo = repository.systemInfo
    val telemetryHistory = repository.history

    private val settingsEditor = ControlSettingsEditor(repository, viewModelScope)
    val controlData: StateFlow<ControlData> = settingsEditor.controlData

    val operatingMode: StateFlow<OperatingMode> = controlData
        .map { OperatingMode.fromServoMax(it.servoMax) }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = OperatingMode.CUSTOM,
        )

    val errorCount: StateFlow<Int> = telemetry
        .map { it.status.activeErrors.size }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0,
        )

    fun forgetDevice() = repository.forgetDevice()

    fun updateServoRange(min: Int, max: Int) =
        settingsEditor.update { it.copy(servoMin = min, servoMax = max) }

    fun updateAccRange(min: Int, max: Int) =
        settingsEditor.update { it.copy(acceleratorMin = min, acceleratorMax = max) }

    fun updateOperatingMode(mode: OperatingMode) {
        mode.servoMax?.let { max -> settingsEditor.update { it.copy(servoMax = max) } }
    }

    fun updateCruisePID(p: Float, i: Float, d: Float) =
        settingsEditor.update { it.copy(cruise = it.cruise.copy(pid = PID(p = p, i = i, d = d))) }

    fun updateCruiseRPMRange(min: Int, max: Int) =
        settingsEditor.update { it.copy(cruise = it.cruise.copy(rpmMin = min, rpmMax = max)) }

    fun updateCruiseSpeedRange(min: Int, max: Int) =
        settingsEditor.update { it.copy(cruise = it.cruise.copy(speedMin = min, speedMax = max)) }

    fun updateCruiseLimiterUp(value: Int) =
        settingsEditor.update { it.copy(cruise = it.cruise.copy(limiterUp = value)) }

    fun updateCruiseLimiterDown(value: Int) =
        settingsEditor.update { it.copy(cruise = it.cruise.copy(limiterDown = value)) }
}
