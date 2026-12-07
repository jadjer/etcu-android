package by.jadjer.etcu.data.demo

import by.jadjer.etcu.features.history.data.TelemetryHistoryRecorder
import by.jadjer.etcu.domain.model.ble.ConnectionState
import by.jadjer.etcu.domain.model.ble.DiscoveredDevice
import by.jadjer.etcu.domain.model.calibration.CalibrationData
import by.jadjer.etcu.domain.model.calibration.CalibrationRange
import by.jadjer.etcu.domain.model.control.ControlData
import by.jadjer.etcu.domain.model.control.Cruise
import by.jadjer.etcu.domain.model.control.PID
import by.jadjer.etcu.domain.model.ota.OTAChunk
import by.jadjer.etcu.domain.model.ota.OTAStatus
import by.jadjer.etcu.domain.model.system.SystemInfo
import by.jadjer.etcu.domain.model.system.SystemState
import by.jadjer.etcu.domain.model.telemetry.AcceleratorTelemetry
import by.jadjer.etcu.domain.model.telemetry.ECUTelemetry
import by.jadjer.etcu.domain.model.telemetry.ServoTelemetry
import by.jadjer.etcu.domain.model.telemetry.SystemStatusTelemetry
import by.jadjer.etcu.domain.model.telemetry.SystemTelemetry
import by.jadjer.etcu.domain.model.telemetry.TelemetryHistory
import by.jadjer.etcu.domain.repository.BLERepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.sin
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Демонстрационный источник данных: тот же контракт, что у [BLERepository],
 * но вместо GATT — симуляция.
 *
 * Повторяет и рукопожатие (со всеми шагами), и запись настроек, и передачу OTA,
 * поэтому демо-режим проверяет реальные экраны и реальные ViewModel, а не заглушки.
 * Показания реагируют на настройки: поменяли диапазон акселерометра — изменились
 * и положения заслонки.
 */
class DemoBleRepository(
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : BLERepository {

    private val _scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val _historyRecorder = TelemetryHistoryRecorder(_scope)

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Connecting)
    private val _isManualForget = MutableStateFlow(value = false)
    private val _controlData = MutableStateFlow(DEMO_CONTROL)
    private val _calibrationData = MutableStateFlow(DEMO_CALIBRATION)
    private val _telemetry = MutableStateFlow(SystemTelemetry())
    private val _systemInfo = MutableStateFlow(DEMO_INFO)
    private val _discoveredDevices = MutableStateFlow<List<DiscoveredDevice>>(emptyList())
    private val _isScanning = MutableStateFlow(value = false)
    private val _otaFeedback = Channel<OTAStatus>(Channel.BUFFERED)

    private var _simulationJob: Job? = null
    private var _tick = 0
    private val _cruiseSimulator = DemoCruiseSimulator()

    init {
        _historyRecorder.consume(_telemetry)
        _scope.launch { runHandshake() }
    }

    override val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()
    override val isManualForget: StateFlow<Boolean> = _isManualForget.asStateFlow()
    override val controlData: StateFlow<ControlData> = _controlData.asStateFlow()
    override val calibrationData: StateFlow<CalibrationData> = _calibrationData.asStateFlow()
    override val telemetry: StateFlow<SystemTelemetry> = _telemetry.asStateFlow()
    override val systemInfo: StateFlow<SystemInfo> = _systemInfo.asStateFlow()
    override val history: StateFlow<TelemetryHistory> = _historyRecorder.history
    override val discoveredDevices: StateFlow<List<DiscoveredDevice>> =
        _discoveredDevices.asStateFlow()
    override val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()
    override val otaFeedback: Flow<OTAStatus> = _otaFeedback.receiveAsFlow()

    // ------------------------------------------------------------------ сканирование

    override fun startScan() {
        if (_isScanning.value) return

        _isScanning.value = true
        _discoveredDevices.value = DEMO_DEVICES

        _scope.launch {
            delay(SCAN_DURATION)
            _isScanning.value = false
        }
    }

    override fun stopScan() {
        _isScanning.value = false
    }

    override fun connect(macAddress: String) {
        stopScan()
        if (_connectionState.value.isReady) return

        _connectionState.value = ConnectionState.Connecting
        _scope.launch { runHandshake() }
    }

    override fun autoConnect() = connect("")

    override fun forgetDevice() {
        // «Сброс» в демо-режиме — повторное сопряжение, иначе демо нечем продолжить.
        _isManualForget.value = true
        stopScan()
        _connectionState.value = ConnectionState.Connecting

        _scope.launch {
            delay(SCAN_DURATION / 2)
            _isManualForget.value = false
            runHandshake()
        }
    }

    override fun isBonded(): Boolean = true

    // ------------------------------------------------------------------ запись в «устройство»

    override fun sendControlData(data: ControlData) {
        _controlData.value = data
    }

    override fun sendCalibrationData(data: CalibrationData) {
        _calibrationData.value = data
    }

    override fun sendOtaChunk(chunk: OTAChunk) {
        _scope.launch {
            delay(OTA_ACK_DELAY)
            val isLast = (chunk.chunkIndex + 1) >= chunk.totalChunks
            _otaFeedback.send(if (isLast) OTAStatus.COMPLETED else OTAStatus.READY_FOR_NEXT)
        }
    }

    /** Освобождает ресурсы при выходе из демо-режима. */
    fun dispose() {
        _scope.cancel()
    }

    // ------------------------------------------------------------------ симуляция

    private suspend fun runHandshake() {
        _simulationJob?.cancel()

        HANDSHAKE_STEPS.forEach { step ->
            delay(HANDSHAKE_STEP)
            _connectionState.value = if (step == null) {
                ConnectionState.Ready
            } else {
                ConnectionState.Handshake(step)
            }
        }

        startSimulation()
    }

    private fun startSimulation() {
        _tick = 0
        _cruiseSimulator.reset()

        _simulationJob = _scope.launch {
            while (isActive && _connectionState.value.isReady) {
                val seconds = (_tick * TELEMETRY_INTERVAL.inWholeMilliseconds) / 1000.0
                _telemetry.value = simulate(seconds)
                _tick++
                delay(TELEMETRY_INTERVAL)
            }
        }
    }

    /**
     * Плавная «поездка»: положения педали и заслонки связаны с настройками,
     * скорость и обороты — производные, температуры выходят на рабочий режим.
     */
    private fun simulate(seconds: Double): SystemTelemetry {
        val control = _controlData.value

        val throttle = (((sin(seconds * 0.7) + 1) / 2) * 1000).toInt().coerceIn(0, 1000)

        val accRange = control.acceleratorMax - control.acceleratorMin
        val position = if (accRange > 0) {
            control.acceleratorMin + ((throttle * accRange) / 1000)
        } else {
            throttle
        }

        val speed = (throttle * 14) / 100
        val rpm = 850 + (throttle * 8)
        val coolant = (60 + min(30.0, seconds / 2)).toInt()

        return SystemTelemetry(
            status = SystemStatusTelemetry(
                isGuardActive = true,
                isBrakeEnabled = false,
                throttlePosition = throttle,
                systemState = SystemState.NORMAL,
            ),
            ecu = ECUTelemetry(
                isConnected = true,
                isStarted = rpm > 0,
                isNeutral = speed == 0,
                rpm = rpm,
                speed = speed,
                map = 30 + ((throttle * 7) / 100),
                tps = throttle,
                battery = 13.6f + (sin(seconds * 0.4) * 0.3).toFloat(),
                airTemp = 28,
                coolantTemp = coolant,
            ),
            servo = ServoTelemetry(
                isConnected = true,
                isEnabled = true,
                isMoved = position != 0,
                current = 150 + (position / 2),
                voltage = 5.0f,
                position = position,
                temperature = 36 + (position / 50),
            ),
            accelerator = AcceleratorTelemetry(
                hallA = 240 + ((position * 520) / 1000),
                hallB = 410 - ((position * 130) / 1000),
                position = position,
            ),
            cruise = _cruiseSimulator.tick(
                deltaSeconds = TELEMETRY_INTERVAL.inWholeMilliseconds / 1000.0,
                cruise = control.cruise,
            ),
        )
    }

    private companion object {
        val TELEMETRY_INTERVAL: Duration = 100.milliseconds
        val HANDSHAKE_STEP: Duration = 350.milliseconds
        val SCAN_DURATION: Duration = 2.seconds
        val OTA_ACK_DELAY: Duration = 60.milliseconds

        /** Шаги рукопожатия; `null` — конец цепочки, состояние Ready. */
        val HANDSHAKE_STEPS = listOf(
            ConnectionState.Handshake.Step.ServicesDiscovered,
            ConnectionState.Handshake.Step.OtaSetup,
            ConnectionState.Handshake.Step.ReadingInfo,
            ConnectionState.Handshake.Step.ReadingSettings,
            null,
        )

        val DEMO_INFO = SystemInfo(
            buildDate = "2026-02-14",
            boardVersion = "rev. C (demo)",
            firmwareVersion = "1.2.9",
        )

        val DEMO_CONTROL = ControlData(
            cruise = Cruise(
                pid = PID(1.2f, 0.3f, 0.05f),
                rpmMin = 1800,
                rpmMax = 6000,
                speedMin = 40,
                speedMax = 120,
                limiterUp = 5,
                limiterDown = 10
            ),
            servoMin = 150,
            servoMax = 850,
            acceleratorMin = 200,
            acceleratorMax = 800,
        )

        val DEMO_CALIBRATION = CalibrationData(
            hallA = CalibrationRange(min = 240, max = 760),
            hallB = CalibrationRange(min = 280, max = 410),
            servo = CalibrationRange(min = 150, max = 850),
        )

        val DEMO_DEVICES = listOf(
            DiscoveredDevice(
                name = "ETCU-DEMO",
                macAddress = "00:00:00:00:00:01",
                rssi = -48,
                isPaired = true
            ),
            DiscoveredDevice(
                name = "ETCU-DEMO-2",
                macAddress = "00:00:00:00:00:02",
                rssi = -73,
                isPaired = false,
            ),
        )
    }
}
