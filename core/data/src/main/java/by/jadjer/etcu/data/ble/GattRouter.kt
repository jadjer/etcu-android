package by.jadjer.etcu.data.ble

import android.bluetooth.BluetoothGatt
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.domain.model.ble.ConnectionState
import by.jadjer.etcu.domain.model.calibration.CalibrationData
import by.jadjer.etcu.domain.model.control.ControlData
import by.jadjer.etcu.domain.model.ota.OTAStatus
import by.jadjer.etcu.domain.model.system.SystemInfo
import by.jadjer.etcu.domain.model.telemetry.SystemTelemetry
import by.jadjer.etcu.domain.util.UiMessage
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

/**
 * Маршрутизация GATT-протокола контроллера: превращает колбэки характеристик
 * в доменные данные и переходы состояния рукопожатия.
 *
 * Класс намеренно ничего не знает о сканировании, сопряжении и переподключении —
 * это забота [BLEManager]. Здесь только «что читать/подписать дальше».
 */
class GattRouter(
    private val _transport: Transport,
    private val _onState: (ConnectionState) -> Unit,
    private val _parser: BLEDataParser = BLEDataParser(),
) {

    /** То, что роутеру нужно от транспорта. */
    interface Transport {
        fun requestMtu(mtu: Int)
        fun enableNotifications(characteristic: UUID)
        fun read(characteristic: UUID)
    }

    private val _controlData = MutableStateFlow(ControlData())
    private val _calibrationData = MutableStateFlow(CalibrationData())
    private val _telemetry = MutableStateFlow(SystemTelemetry())
    private val _systemInfo = MutableStateFlow(SystemInfo())

    private val _otaFeedback = Channel<OTAStatus>(Channel.BUFFERED)

    val controlData: StateFlow<ControlData> = _controlData.asStateFlow()
    val calibrationData: StateFlow<CalibrationData> = _calibrationData.asStateFlow()
    val telemetry: StateFlow<SystemTelemetry> = _telemetry.asStateFlow()
    val systemInfo: StateFlow<SystemInfo> = _systemInfo.asStateFlow()
    val otaFeedback: Flow<OTAStatus> = _otaFeedback.receiveAsFlow()

    /** Согласованный MTU — по нему BLEManager понимает, влезает ли OTA-блок. */
    var negotiatedMtu: Int = BLEConstants.DEFAULT_MTU
        private set

    fun onServicesDiscovered(status: Int) {
        if (status != BluetoothGatt.GATT_SUCCESS) {
            fail(R.string.ble_error_generic)
            return
        }

        _onState(ConnectionState.Handshake(ConnectionState.Handshake.Step.ServicesDiscovered))
        _transport.requestMtu(BLEConstants.REQUESTED_MTU)
    }

    fun onMtuChanged(mtu: Int, status: Int) {
        if (status != BluetoothGatt.GATT_SUCCESS) {
            fail(R.string.ble_error_mtu, status)
            return
        }

        negotiatedMtu = mtu
        _onState(ConnectionState.Handshake(ConnectionState.Handshake.Step.OtaSetup))
        _transport.enableNotifications(BLEConstants.TELEMETRY_UUID)
    }

    fun onDescriptorWrite(characteristic: UUID, status: Int) {
        if (status != BluetoothGatt.GATT_SUCCESS) {
            fail(R.string.ble_error_descriptor_write, status)
            return
        }

        when (characteristic) {
            BLEConstants.TELEMETRY_UUID -> _transport.enableNotifications(BLEConstants.WARNING_UUID)
            BLEConstants.WARNING_UUID -> _transport.enableNotifications(BLEConstants.OTA_UUID)
            BLEConstants.OTA_UUID -> _transport.enableNotifications(BLEConstants.CONTROL_UUID)

            BLEConstants.CONTROL_UUID -> {
                _onState(ConnectionState.Handshake(ConnectionState.Handshake.Step.ReadingInfo))
                _transport.read(BLEConstants.SYSTEM_INFO_UUID)
            }
        }
    }

    fun onRead(characteristic: UUID, status: Int, value: ByteArray) {
        if (status != BluetoothGatt.GATT_SUCCESS) {
            fail(R.string.ble_error_read_char, status)
            return
        }

        when (characteristic) {
            BLEConstants.SYSTEM_INFO_UUID -> {
                _systemInfo.value = _parser.parseSystemInfo(value)
                _onState(ConnectionState.Handshake(ConnectionState.Handshake.Step.ReadingSettings))
                _transport.read(BLEConstants.CONTROL_UUID)
            }

            BLEConstants.CONTROL_UUID -> {
                _controlData.value = _parser.parseControlData(value)
                _transport.read(BLEConstants.CALIBRATION_UUID)
            }

            BLEConstants.CALIBRATION_UUID -> {
                _calibrationData.value = _parser.parseCalibrationData(value)
                _onState(ConnectionState.Ready)
            }
        }
    }

    fun onWrite(characteristic: UUID, status: Int, value: ByteArray) {
        if (status != BluetoothGatt.GATT_SUCCESS) {
            fail(R.string.ble_error_write_char, status)
            return
        }

        // Устройство возвращает записанное значение — принимаем его как подтверждение.
        when (characteristic) {
            BLEConstants.CONTROL_UUID -> _controlData.value = _parser.parseControlData(value)
            BLEConstants.CALIBRATION_UUID ->
                _calibrationData.value = _parser.parseCalibrationData(value)
        }
    }

    fun onNotification(characteristic: UUID, status: Int, value: ByteArray) {
        if (status != BluetoothGatt.GATT_SUCCESS) {
            fail(R.string.ble_error_descriptor_write, status)
            return
        }

        when (characteristic) {
            // Телеметрия и предупреждения приходят на разных потоках, поэтому склейка
            // выполняется атомарно: иначе пакеты затирали бы друг друга.
            BLEConstants.TELEMETRY_UUID -> {
                val parsed = _parser.parseSystemTelemetry(value)
                _telemetry.update { current ->
                    parsed.copy(
                        status = parsed.status.copy(
                            activeWarnings = current.status.activeWarnings,
                        ),
                    )
                }
            }

            BLEConstants.WARNING_UUID -> {
                val warnings = _parser.parseWarnings(value)
                _telemetry.update { current ->
                    current.copy(status = current.status.copy(activeWarnings = warnings))
                }
            }

            BLEConstants.OTA_UUID -> _otaFeedback.trySend(_parser.parseOtaFeedback(value))
        }
    }

    private fun fail(messageRes: Int) {
        _onState(ConnectionState.Failed(UiMessage(messageRes)))
    }

    private fun fail(messageRes: Int, code: Int) {
        _onState(ConnectionState.Failed(UiMessage(messageRes, listOf(code))))
    }
}
