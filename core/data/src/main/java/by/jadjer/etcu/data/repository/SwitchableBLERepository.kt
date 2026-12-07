package by.jadjer.etcu.data.repository

import by.jadjer.etcu.data.demo.DemoBleRepository
import by.jadjer.etcu.domain.model.ble.ConnectionState
import by.jadjer.etcu.domain.model.ble.DiscoveredDevice
import by.jadjer.etcu.domain.model.calibration.CalibrationData
import by.jadjer.etcu.domain.model.control.ControlData
import by.jadjer.etcu.domain.model.ota.OTAChunk
import by.jadjer.etcu.domain.model.ota.OTAStatus
import by.jadjer.etcu.domain.model.system.SystemInfo
import by.jadjer.etcu.domain.model.telemetry.SystemTelemetry
import by.jadjer.etcu.domain.model.telemetry.TelemetryHistory
import by.jadjer.etcu.domain.repository.BLERepository
import by.jadjer.etcu.domain.repository.DemoModeController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Репозиторий, который можно переключить между реальным контроллером и демо-источником.
 *
 * ViewModel'ям передаётся именно этот объект, поэтому переключение режима не требует
 * их пересоздания: все потоки подписаны на прокси, а тот переподписывается на активный
 * источник через [flatMapLatest].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SwitchableBLERepository(
    private val _real: BLERepository,
    private val _demoFactory: () -> DemoBleRepository,
    private val _scope: CoroutineScope
) : BLERepository, DemoModeController {

    private val _active = MutableStateFlow(_real)
    private var _demo: DemoBleRepository? = null

    override val isDemoActive: StateFlow<Boolean> = _active
        .map { it is DemoBleRepository }
        .stateIn(_scope, SharingStarted.Eagerly, false)

    override val connectionState: StateFlow<ConnectionState> =
        switchable({ it.connectionState }, _real.connectionState.value)

    override val isManualForget: StateFlow<Boolean> =
        switchable({ it.isManualForget }, _real.isManualForget.value)

    override val controlData: StateFlow<ControlData> =
        switchable({ it.controlData }, _real.controlData.value)

    override val calibrationData: StateFlow<CalibrationData> =
        switchable({ it.calibrationData }, _real.calibrationData.value)

    override val telemetry: StateFlow<SystemTelemetry> =
        switchable({ it.telemetry }, _real.telemetry.value)

    override val history: StateFlow<TelemetryHistory> =
        switchable({ it.history }, _real.history.value)

    override val systemInfo: StateFlow<SystemInfo> =
        switchable({ it.systemInfo }, _real.systemInfo.value)

    override val discoveredDevices: StateFlow<List<DiscoveredDevice>> =
        switchable({ it.discoveredDevices }, _real.discoveredDevices.value)

    override val isScanning: StateFlow<Boolean> =
        switchable({ it.isScanning }, _real.isScanning.value)

    override val otaFeedback: Flow<OTAStatus> = _active.flatMapLatest { it.otaFeedback }

    // ------------------------------------------------------------------ BLERepository

    override fun startScan() = _active.value.startScan()

    override fun stopScan() = _active.value.stopScan()

    override fun connect(macAddress: String) = _active.value.connect(macAddress)

    override fun autoConnect() = _active.value.autoConnect()

    override fun forgetDevice() = _active.value.forgetDevice()

    override fun isBonded(): Boolean = _active.value.isBonded()

    override fun sendControlData(data: ControlData) = _active.value.sendControlData(data)

    override fun sendCalibrationData(data: CalibrationData) =
        _active.value.sendCalibrationData(data)

    override fun sendOtaChunk(chunk: OTAChunk) = _active.value.sendOtaChunk(chunk)

    // ------------------------------------------------------------------ DemoModeController

    override fun enterDemoMode() {
        if (_demo != null) return

        val demo = _demoFactory()
        _demo = demo
        _active.value = demo
    }

    override fun exitDemoMode() {
        val demo = _demo ?: return

        _active.value = _real
        _demo = null
        demo.dispose()
    }

    /** Поток активного источника: при переключении режима подписка переносится автоматически. */
    private fun <T> switchable(
        selector: (BLERepository) -> StateFlow<T>,
        initial: T
    ): StateFlow<T> = _active
        .flatMapLatest(selector)
        .stateIn(_scope, SharingStarted.Eagerly, initial)
}
