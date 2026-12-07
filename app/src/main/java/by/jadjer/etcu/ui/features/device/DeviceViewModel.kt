package by.jadjer.etcu.ui.features.device

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import by.jadjer.etcu.domain.model.control.ControlConstants
import by.jadjer.etcu.domain.model.control.ControlData
import by.jadjer.etcu.domain.model.control.OperatingMode
import by.jadjer.etcu.domain.model.control.PID
import by.jadjer.etcu.domain.model.telemetry.SystemTelemetry
import by.jadjer.etcu.domain.repository.BLERepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class DeviceViewModel(private val _repository: BLERepository) : ViewModel() {

    val telemetry: StateFlow<SystemTelemetry> = _repository.telemetry

    private val _controlData = MutableStateFlow(ControlData())
    val controlData = _controlData.asStateFlow()

    val systemInfo = _repository.systemInfo
    val telemetryHistory = _repository.history

    val operatingMode: StateFlow<OperatingMode> = _controlData
        .map { OperatingMode.fromServoMax(it.servoMax) }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = OperatingMode.CUSTOM,
        )

    val errorCount: StateFlow<Int> = telemetry
        .map { it.status.activeErrors.size }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0,
        )

    private var _updateJob: Job? = null
    private var _lastLocalEditAt = 0L

    init {
        _repository.controlData
            .onEach { incoming ->
                // Пока пользователь двигает ползунок, эхо старого значения от устройства
                // не должно откатывать локальные правки обратно.
                if (System.currentTimeMillis() - _lastLocalEditAt > ECHO_GUARD_MS) {
                    _controlData.value = incoming
                }
            }
            .launchIn(viewModelScope)
    }

    fun forgetDevice() {
        _repository.forgetDevice()
    }

    fun updateServoRange(min: Int, max: Int) =
        updateControl { it.copy(servoMin = min, servoMax = max) }

    fun updateOperatingMode(mode: OperatingMode) {
        mode.servoMax?.let { max -> updateControl { it.copy(servoMax = max) } }
    }

    fun updateAccRange(min: Int, max: Int) =
        updateControl { it.copy(acceleratorMin = min, acceleratorMax = max) }

    fun updateCruisePID(p: Float, i: Float, d: Float) =
        updateControl { it.copy(cruise = it.cruise.copy(pid = PID(p = p, i = i, d = d))) }

    fun updateCruiseRPMRange(min: Int, max: Int) =
        updateControl { it.copy(cruise = it.cruise.copy(rpmMin = min, rpmMax = max)) }

    fun updateCruiseSpeedRange(min: Int, max: Int) =
        updateControl { it.copy(cruise = it.cruise.copy(speedMin = min, speedMax = max)) }

    fun updateCruiseLimiterUp(value: Int) =
        updateControl { it.copy(cruise = it.cruise.copy(limiterUp = value)) }

    fun updateCruiseLimiterDown(value: Int) =
        updateControl { it.copy(cruise = it.cruise.copy(limiterDown = value)) }

    /**
     * Единая точка изменения настроек: локальное состояние обновляется сразу,
     * а запись в устройство — с задержкой, чтобы не спамить GATT при перетаскивании.
     */
    private fun updateControl(transform: (ControlData) -> ControlData) {
        val updated = transform(_controlData.value)
        _controlData.value = updated
        _lastLocalEditAt = System.currentTimeMillis()

        _updateJob?.cancel()
        _updateJob = viewModelScope.launch {
            delay(ControlConstants.UPDATE_DELAY_MS.milliseconds)
            _repository.sendControlData(updated)
        }
    }

    private companion object {
        /** Окно, в течение которого эхо устройства игнорируется после локальной правки. */
        const val ECHO_GUARD_MS = ControlConstants.UPDATE_DELAY_MS * 3
    }
}
