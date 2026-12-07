package by.jadjer.etcu.features.device.domain

import by.jadjer.etcu.domain.model.control.ControlConstants
import by.jadjer.etcu.domain.model.control.ControlData
import by.jadjer.etcu.domain.repository.BLERepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * Редактор настроек управления: единственное место, где меняется [ControlData].
 *
 * Вынесен из `DeviceViewModel`, чтобы у ViewModel осталась одна задача — отдать
 * экрану состояние, — а логика «локальная правка → дебаунс → запись в устройство»
 * (плюс защита от эха устаревших значений) тестировалась отдельно, без Android и ViewModel.
 */
class ControlSettingsEditor(
    private val repository: BLERepository,
    private val scope: CoroutineScope,
    private val clock: () -> Long = System::currentTimeMillis,
) {

    private val _controlData = MutableStateFlow(ControlData())
    val controlData: StateFlow<ControlData> = _controlData.asStateFlow()

    private var updateJob: Job? = null
    private var lastLocalEditAt = 0L

    init {
        repository.controlData
            .onEach { incoming ->
                // Пока пользователь двигает ползунок, эхо старого значения от устройства
                // не должно откатывать локальные правки обратно.
                if (clock() - lastLocalEditAt > ECHO_GUARD_MS) {
                    _controlData.value = incoming
                }
            }
            .launchIn(scope)
    }

    /**
     * Единая точка изменения настроек: локальное состояние обновляется сразу,
     * а запись в устройство — с задержкой, чтобы не спамить GATT при перетаскивании.
     */
    fun update(transform: (ControlData) -> ControlData) {
        val updated = transform(_controlData.value)
        _controlData.value = updated
        lastLocalEditAt = clock()

        updateJob?.cancel()
        updateJob = scope.launch {
            delay(ControlConstants.UPDATE_DELAY_MS.milliseconds)
            repository.sendControlData(updated)
        }
    }

    private companion object {
        /** Окно, в течение которого эхо устройства игнорируется после локальной правки. */
        const val ECHO_GUARD_MS = ControlConstants.UPDATE_DELAY_MS * 3
    }
}
