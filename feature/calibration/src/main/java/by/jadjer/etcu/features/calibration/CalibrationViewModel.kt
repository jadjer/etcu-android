package by.jadjer.etcu.features.calibration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import by.jadjer.etcu.domain.model.calibration.CalibrationData
import by.jadjer.etcu.domain.model.calibration.CalibrationRange
import by.jadjer.etcu.domain.model.control.ControlConstants
import by.jadjer.etcu.domain.repository.BLERepository
import by.jadjer.etcu.domain.repository.CalibrationSafetyStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class CalibrationUiState(
    val currentCalibration: CalibrationData = CalibrationData(),
    val editingCalibration: CalibrationData = CalibrationData(),
    val detectedHallA: CalibrationRange = CalibrationRange(min = HALL_MAX, max = 0),
    val detectedHallB: CalibrationRange = CalibrationRange(min = HALL_MAX, max = 0),
    val hallA: Int = 0,
    val hallB: Int = 0,
    val servoPosition: Int = 0,
)

class CalibrationViewModel(
    private val _repository: BLERepository,
    private val _calibrationSafety: CalibrationSafetyStore,
) : ViewModel() {

    private val _detectedHallA = MutableStateFlow(CalibrationRange(min = HALL_MAX, max = 0))
    private val _detectedHallB = MutableStateFlow(CalibrationRange(min = HALL_MAX, max = 0))
    private val _editingCalibration = MutableStateFlow(CalibrationData())

    private val _originalControlData = _repository.controlData.value

    val uiState: StateFlow<CalibrationUiState> = combine(
        _repository.calibrationData,
        _editingCalibration,
        _detectedHallA,
        _detectedHallB,
        _repository.telemetry,
    ) { current, editing, detA, detB, telemetry ->
        CalibrationUiState(
            currentCalibration = current,
            editingCalibration = editing,
            detectedHallA = detA,
            detectedHallB = detB,
            hallA = telemetry.accelerator.hallA,
            hallB = telemetry.accelerator.hallB,
            servoPosition = telemetry.servo.position,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CalibrationUiState(),
    )

    init {
        _repository.calibrationData
            .onEach { _editingCalibration.value = it }
            .launchIn(viewModelScope)

        _repository.telemetry
            .onEach { t -> trackDetectedHallRange(t.accelerator.hallA, t.accelerator.hallB) }
            .launchIn(viewModelScope)

        _calibrationSafety.isCalibrationSessionActive = true
        unlockServoLimits()

        // После переподключения лимиты могли быть восстановлены устройством/сервисом —
        // размыкаем их снова, пока экран калибровки открыт.
        _repository.connectionState
            .onEach { state -> if (state.isReady) unlockServoLimits() }
            .launchIn(viewModelScope)
    }

    override fun onCleared() {
        _calibrationSafety.isCalibrationSessionActive = false
        _repository.sendControlData(_originalControlData)
        _calibrationSafety.lockServo()
    }

    private fun unlockServoLimits() {
        // Сначала фиксируем «страховку» на диске, и только потом размыкаем лимиты:
        // если процесс умрёт между этими шагами, лимиты восстановятся при следующем
        // подключении (см. BLERepositoryImpl.restoreServoLimitsIfNeeded).
        _calibrationSafety.unlockServo(
            CalibrationRange(
                min = _originalControlData.servoMin,
                max = _originalControlData.servoMax,
            )
        )

        _repository.sendControlData(
            _originalControlData.copy(
                servoMin = ControlConstants.MIN_VALUE.toInt(),
                servoMax = ControlConstants.MAX_VALUE.toInt(),
            )
        )
    }

    private fun trackDetectedHallRange(hallA: Int, hallB: Int) {
        if (hallA > 0) {
            _detectedHallA.update { current ->
                CalibrationRange(
                    min = if (hallA < current.min) hallA else current.min,
                    max = if (hallA > current.max) hallA else current.max,
                )
            }
        }

        if (hallB > 0) {
            _detectedHallB.update { current ->
                CalibrationRange(
                    min = if (hallB < current.min) hallB else current.min,
                    max = if (hallB > current.max) hallB else current.max,
                )
            }
        }
    }

    fun resetDetection() {
        _detectedHallA.value = CalibrationRange(min = HALL_MAX, max = 0)
        _detectedHallB.value = CalibrationRange(min = HALL_MAX, max = 0)
    }

    fun applyDetected() {
        val finalA = calculateSafeRange(_detectedHallA.value)
        val finalB = calculateSafeRange(_detectedHallB.value)

        _editingCalibration.update {
            it.copy(hallA = finalA, hallB = finalB)
        }
    }

    fun updateHallA(min: Int, max: Int) {
        _editingCalibration.update { it.copy(hallA = CalibrationRange(min, max)) }
    }

    fun updateHallB(min: Int, max: Int) {
        _editingCalibration.update { it.copy(hallB = CalibrationRange(min, max)) }
    }

    fun updateServo(min: Int, max: Int) {
        _editingCalibration.update { it.copy(servo = CalibrationRange(min, max)) }
    }

    fun saveCalibration() {
        _repository.sendCalibrationData(_editingCalibration.value)
    }

    private fun calculateSafeRange(detected: CalibrationRange): CalibrationRange {
        val hasValidRange = detected.max > detected.min

        val calculatedMin = if (hasValidRange) detected.min + SAFE_RANGE_MARGIN else detected.min
        val calculatedMax = if (hasValidRange) detected.max - SAFE_RANGE_MARGIN else detected.max

        return CalibrationRange(
            min = calculatedMin,
            max = calculatedMax.coerceAtLeast(calculatedMin),
        )
    }
}

/** Максимальное значение 12-битного датчика Холла. */
/** Верхняя граница сырого значения датчика Холла. */
const val HALL_MAX = 4095

/** Отступ от краёв измеренного диапазона, чтобы не упереться в шум датчика. */
private const val SAFE_RANGE_MARGIN = 50
