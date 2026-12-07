package by.jadjer.etcu.fakes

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
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * Ручная реализация репозитория для тестов — без мок-библиотек.
 * Состояния и записанные команды доступны напрямую.
 */
class FakeBLERepository : BLERepository {

    override val connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    override val isManualForget = MutableStateFlow(value = false)
    override val controlData = MutableStateFlow(ControlData())
    override val calibrationData = MutableStateFlow(CalibrationData())
    override val telemetry = MutableStateFlow(SystemTelemetry())
    override val systemInfo = MutableStateFlow(SystemInfo())
    override val history = MutableStateFlow(TelemetryHistory())
    override val discoveredDevices = MutableStateFlow<List<DiscoveredDevice>>(emptyList())
    override val isScanning = MutableStateFlow(value = false)

    private val _otaFeedback = Channel<OTAStatus>(Channel.BUFFERED)
    override val otaFeedback: Flow<OTAStatus> = _otaFeedback.receiveAsFlow()

    val sentControlData = mutableListOf<ControlData>()
    val sentCalibrationData = mutableListOf<CalibrationData>()
    val sentChunks = mutableListOf<OTAChunk>()

    var isBondedValue = false
    var forgetCalls = 0
    var autoConnectCalls = 0
    var connectCalls = 0

    override fun startScan() {
        isScanning.value = true
    }

    override fun stopScan() {
        isScanning.value = false
    }

    override fun connect(macAddress: String) {
        connectCalls++
    }

    override fun autoConnect() {
        autoConnectCalls++
    }

    override fun forgetDevice() {
        forgetCalls++
    }

    override fun isBonded(): Boolean = isBondedValue

    override fun sendControlData(data: ControlData) {
        sentControlData += data
        // Устройство возвращает записанное значение — так же поступаем и в фейке,
        // иначе цикл подбора не смог бы дождаться подтверждения записи.
        controlData.value = data
    }

    override fun sendCalibrationData(data: CalibrationData) {
        sentCalibrationData += data
    }

    override fun sendOtaChunk(chunk: OTAChunk) {
        sentChunks += chunk
    }

    /** Отправить подтверждение OTA так, как это сделало бы устройство. */
    suspend fun ack(status: OTAStatus) {
        _otaFeedback.send(status)
    }
}
