package by.jadjer.etcu.data.ble

import android.annotation.SuppressLint
import android.app.Application
import by.jadjer.etcu.core.resources.R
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
import by.jadjer.etcu.domain.repository.CalibrationSafetyStore
import by.jadjer.etcu.domain.util.UiMessage
import by.jadjer.etcu.features.history.data.TelemetryHistoryRecorder
import by.jadjer.etcu.util.AppLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Фасад BLE-слоя: жизненный цикл соединения (скан, сопряжение, переподключение)
 * и поверхность репозитория. Работа с протоколом — в [GattRouter],
 * с платформенным стеком — в [PlatformBle].
 */
@SuppressLint("MissingPermission")
class BLEManager(
    app: Application,
    private val _calibrationSafety: CalibrationSafetyStore,
) : BLERepository, PlatformBle.Listener {

    private val _tag = "BLEManager"
    private val _scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val _historyRecorder = TelemetryHistoryRecorder(_scope)
    private val _scanner = BLEScanner(_scope)
    private val _ble = PlatformBle(app, this)
    private val _router = GattRouter(_ble, ::publishState)
    private val _parser = BLEDataParser()

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Initializing)
    private val _isManualForget = MutableStateFlow(value = false)

    private var _reconnectJob: Job? = null
    private var _scanTimeoutJob: Job? = null
    private var _reconnectAttempts = 0
    private var _reconnectDelay = MIN_RECONNECT_DELAY

    init {
        _historyRecorder.consume(_router.telemetry)

        _scope.launch {
            _connectionState.collect { state -> if (state.isReady) restoreServoLimitsIfNeeded() }
        }
    }

    override val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()
    override val isManualForget: StateFlow<Boolean> = _isManualForget.asStateFlow()
    override val controlData: StateFlow<ControlData> = _router.controlData
    override val calibrationData: StateFlow<CalibrationData> = _router.calibrationData
    override val telemetry: StateFlow<SystemTelemetry> = _router.telemetry
    override val systemInfo: StateFlow<SystemInfo> = _router.systemInfo
    override val history: StateFlow<TelemetryHistory> = _historyRecorder.history
    override val discoveredDevices: StateFlow<List<DiscoveredDevice>> = _scanner.discoveredDevices
    override val isScanning: StateFlow<Boolean> = _scanner.isScanning
    override val otaFeedback: Flow<OTAStatus> = _router.otaFeedback

    // ------------------------------------------------------------------ сканирование

    override fun startScan() {
        if (!_ble.isBluetoothEnabled || _scanner.isScanning.value) return

        _scanner.onScanStarted()
        _ble.startScan()

        _scanTimeoutJob?.cancel()
        _scanTimeoutJob = _scope.launch {
            delay(SCAN_TIMEOUT)
            stopScan()
        }
    }

    override fun stopScan() {
        if (!_scanner.isScanning.value) return

        _ble.stopScan()
        _scanner.onScanStopped()
        _scanTimeoutJob?.cancel()
    }

    // ------------------------------------------------------------------ соединение

    override fun connect(macAddress: String) {
        if (!_ble.isBluetoothEnabled) return

        // Скан больше не нужен: адрес уже известен (важно обновить и флаг isScanning).
        stopScan()
        _reconnectJob?.cancel()
        resetReconnectBackoff()
        _isManualForget.value = false
        publishState(ConnectionState.Connecting)

        if (!_ble.connect(macAddress)) {
            publishState(ConnectionState.Failed(UiMessage(R.string.ble_state_invalid_mac)))
        }
    }

    override fun autoConnect() {
        val current = _connectionState.value
        if ((!_ble.isBluetoothEnabled) || current.isReady || (current is ConnectionState.Connecting)) return

        _isManualForget.value = false
        publishState(ConnectionState.Initializing)

        val connected = _ble.connectedEtcuDevices().firstOrNull { _ble.isEtcu(it) }
        if (connected != null) {
            AppLogger.i(_tag) { "Using existing connection: ${connected.address}" }
            connect(connected.address)
            return
        }

        startScan()
        _scope.launch {
            delay(SCAN_TIMEOUT + SCAN_GRACE)
            if (_connectionState.value == ConnectionState.Initializing) {
                publishState(ConnectionState.Disconnected)
                startAutoReconnectIfNeeded()
            }
        }
    }

    override fun forgetDevice() {
        _isManualForget.value = true
        _reconnectJob?.cancel()
        resetReconnectBackoff()

        _ble.disconnect()
        _ble.bondedEtcuDevices().forEach { device ->
            _ble.removeBond(device.address)
            AppLogger.i(_tag) { "Bond removed for ${device.address}" }
        }

        publishState(ConnectionState.Disconnected)
    }

    override fun isBonded(): Boolean = _ble.bondedEtcuDevices().isNotEmpty()

    // ------------------------------------------------------------------ запись

    override fun sendControlData(data: ControlData) =
        write(BLEConstants.CONTROL_UUID, _parser.serializeControlData(data))

    override fun sendCalibrationData(data: CalibrationData) =
        write(BLEConstants.CALIBRATION_UUID, _parser.serializeCalibrationData(data))

    override fun sendOtaChunk(chunk: OTAChunk) {
        val mtu = _router.negotiatedMtu
        if (BLEConstants.OTA_PACKAGE_SIZE > (mtu - BLEConstants.BLE_HEADER_SIZE)) {
            publishState(ConnectionState.Failed(UiMessage(R.string.ble_error_ota_mtu, listOf(mtu))))
            return
        }

        write(BLEConstants.OTA_UUID, _parser.serializeOtaChunk(chunk))
    }

    private fun write(characteristic: UUID, value: ByteArray) {
        // До завершения рукопожатия устройство ещё не готово принимать команды.
        if (!_connectionState.value.isReady) return
        _ble.write(characteristic, value)
    }

    // ------------------------------------------------------------------ колбэки транспорта

    override fun onDeviceFound(address: String, name: String?, rssi: Int, isBonded: Boolean) {
        _scanner.onDiscovered(address, name, rssi, isBonded)

        // Сопряжённый контроллер подхватываем сразу, не дожидаясь выбора пользователя.
        if (
            !_isManualForget.value &&
            (_connectionState.value == ConnectionState.Initializing) &&
            isBonded &&
            (name?.contains(ETCU_NAME, ignoreCase = true) == true)
        ) {
            AppLogger.i(_tag) { "Auto-connecting during scan: $address" }
            connect(address)
        }
    }

    override fun onConnected() {
        AppLogger.i(_tag) { "Connected" }
        resetReconnectBackoff()
        publishState(ConnectionState.Handshake(ConnectionState.Handshake.Step.DiscoveringServices))

        if (!_ble.discoverServices()) {
            publishState(ConnectionState.Failed(UiMessage(R.string.ble_error_generic)))
        }
    }

    override fun onDisconnected(status: Int) {
        AppLogger.i(_tag) { "Disconnected ($status)" }
        publishState(ConnectionState.Disconnected)
        startAutoReconnectIfNeeded()
    }

    override fun onServicesDiscovered(status: Int) = _router.onServicesDiscovered(status)

    override fun onMtuChanged(mtu: Int, status: Int) = _router.onMtuChanged(mtu, status)

    override fun onDescriptorWrite(characteristic: UUID, status: Int) =
        _router.onDescriptorWrite(characteristic, status)

    override fun onNotification(characteristic: UUID, status: Int, value: ByteArray) =
        _router.onNotification(characteristic, status, value)

    override fun onRead(characteristic: UUID, status: Int, value: ByteArray) =
        _router.onRead(characteristic, status, value)

    override fun onWrite(characteristic: UUID, status: Int, value: ByteArray) =
        _router.onWrite(characteristic, status, value)

    // ------------------------------------------------------------------ служебное

    private fun publishState(state: ConnectionState) {
        _connectionState.value = state
    }

    /**
     * Если приложение было убито во время калибровки, сервопривод остался без лимитов.
     * Восстанавливаем их при первом же успешном подключении.
     */
    private fun restoreServoLimitsIfNeeded() {
        // Пока экран калибровки открыт, лимиты должны оставаться разомкнутыми:
        // иначе восстановление после реконнекта сорвёт замер диапазона.
        if (_calibrationSafety.isCalibrationSessionActive) return

        val (min, max) = _calibrationSafety.consumeUnlockState() ?: return
        sendControlData(_router.controlData.value.copy(servoMin = min, servoMax = max))
    }

    private fun resetReconnectBackoff() {
        _reconnectJob?.cancel()
        _reconnectDelay = MIN_RECONNECT_DELAY
        _reconnectAttempts = 0
    }

    /** Ограниченное по числу попыток переподключение, чтобы не жечь батарею впустую. */
    private fun startAutoReconnectIfNeeded() {
        if (_isManualForget.value) return
        if (_connectionState.value == ConnectionState.BluetoothOff) return

        if (_reconnectAttempts >= MAX_RECONNECT_ATTEMPTS) {
            AppLogger.i(_tag) { "Reconnect attempts exhausted, giving up" }
            return
        }

        _reconnectJob?.cancel()
        _reconnectJob = _scope.launch {
            delay(_reconnectDelay)
            if (!_connectionState.value.isReady) {
                _reconnectAttempts++
                _reconnectDelay = (_reconnectDelay * 2).coerceAtMost(MAX_RECONNECT_DELAY)
                autoConnect()
            }
        }
    }

    private companion object {
        const val ETCU_NAME = "ETCU"
        const val MAX_RECONNECT_ATTEMPTS = 8

        val SCAN_TIMEOUT = 5.seconds
        val SCAN_GRACE = 500.milliseconds
        val MIN_RECONNECT_DELAY: Duration = 3.seconds
        val MAX_RECONNECT_DELAY: Duration = 30.seconds
    }
}
