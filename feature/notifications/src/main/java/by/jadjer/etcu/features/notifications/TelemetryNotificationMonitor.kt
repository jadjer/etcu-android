package by.jadjer.etcu.features.notifications

import android.content.Context
import androidx.annotation.StringRes
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.domain.model.ble.ConnectionState
import by.jadjer.etcu.domain.model.system.SystemWarning
import by.jadjer.etcu.domain.model.telemetry.SystemTelemetry
import by.jadjer.etcu.domain.repository.BLERepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlin.math.roundToInt

/**
 * Следит за телеметрией и показывает предупреждения.
 *
 * Раньше на каждый алерт было отдельное поле `lastXxx` и своя копия логики
 * «порог → уведомление → гистерезис». Теперь это набор [Alarm]-условий:
 * новый алерт — одна строка в объявлении.
 */
class TelemetryNotificationMonitor(
    private val _context: Context,
    repository: BLERepository,
) {
    private val _scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val _notifications = NotificationHelper(_context)

    private val _ecuLink = Alarm(
        id = NotificationHelper.NOTIF_ID_ECU_DISCONNECT,
        titleRes = R.string.notif_ecu_disconnected,
        textRes = R.string.notif_ecu_disconnected_desc,
        enter = { !it.ecu.isConnected },
        exit = { it.ecu.isConnected },
    )

    private val _servoLink = Alarm(
        id = NotificationHelper.NOTIF_ID_SERVO_DISCONNECT,
        titleRes = R.string.notif_servo_disconnected,
        textRes = R.string.notif_servo_disconnected_desc,
        enter = { !it.servo.isConnected },
        exit = { it.servo.isConnected },
    )

    private val _engineOverheat = Alarm(
        id = NotificationHelper.NOTIF_ID_ENGINE_TEMP,
        titleRes = R.string.notif_engine_overheat,
        textRes = R.string.notif_engine_overheat_desc,
        arg = { it.ecu.coolantTemp },
        enter = { it.ecu.coolantTemp > ENGINE_OVERHEAT },
        exit = { it.ecu.coolantTemp < ENGINE_RECOVERY },
    )

    private val _servoOverheat = Alarm(
        id = NotificationHelper.NOTIF_ID_SERVO_TEMP,
        titleRes = R.string.notif_servo_overheat,
        textRes = R.string.notif_servo_overheat_desc,
        arg = { it.servo.temperature },
        enter = { it.servo.temperature > SERVO_OVERHEAT },
        exit = { it.servo.temperature < SERVO_RECOVERY },
    )

    // Оба «напряженческих» алерта делят один id: условия взаимоисключающие.
    private val _voltageLow = Alarm(
        id = NotificationHelper.NOTIF_ID_VOLTAGE,
        titleRes = R.string.notif_voltage_low,
        textRes = R.string.notif_voltage_low_desc,
        arg = { it.ecu.battery.displayed() },
        enter = { it.ecu.battery < VOLTAGE_LOW },
        exit = { it.ecu.battery in (VOLTAGE_RECOVERY_LOW..VOLTAGE_RECOVERY_HIGH) },
    )

    private val _voltageHigh = Alarm(
        id = NotificationHelper.NOTIF_ID_VOLTAGE,
        titleRes = R.string.notif_voltage_high,
        textRes = R.string.notif_voltage_high_desc,
        arg = { it.ecu.battery.displayed() },
        enter = { it.ecu.battery > VOLTAGE_HIGH },
        exit = { it.ecu.battery in (VOLTAGE_RECOVERY_LOW..VOLTAGE_RECOVERY_HIGH) },
    )

    private val _cruiseOn = Alarm(
        id = NotificationHelper.NOTIF_ID_CRUISE,
        channel = NotificationHelper.CHANNEL_CRUISE,
        titleRes = R.string.notif_cruise_on,
        enter = { it.cruise.isActivated },
        exit = { !it.cruise.isActivated },
    )

    private val _alarms = listOf(
        _ecuLink, _servoLink, _engineOverheat, _servoOverheat,
        _voltageLow, _voltageHigh, _cruiseOn,
    )

    private val _ecuOnlyAlarms = listOf(_engineOverheat, _voltageLow, _voltageHigh, _cruiseOn)

    private var _lastFailReason: String? = null

    init {
        repository.telemetry
            .combine(repository.connectionState) { telemetry, state -> telemetry to state }
            .conflate()
            .onEach { [telemetry, state] -> check(telemetry, state) }
            .launchIn(_scope)
    }

    private fun check(telemetry: SystemTelemetry, state: ConnectionState) {
        // Пока BLE-соединение не готово, внутренние алерты устройства не имеют смысла.
        if (!state.isReady) {
            _alarms.forEach(Alarm::reset)
            ALL_NOTIFICATION_IDS.forEach(_notifications::cancelNotification)
            _lastFailReason = null
            return
        }

        _ecuLink.update(telemetry)
        if (telemetry.ecu.isConnected) {
            _engineOverheat.update(telemetry)
            _voltageLow.update(telemetry)
            _voltageHigh.update(telemetry)
            checkCruiseFailure(telemetry)
        } else {
            _ecuOnlyAlarms.forEach(Alarm::reset)
            clearCruiseFailure()
        }

        _servoLink.update(telemetry)
        if (telemetry.servo.isConnected) {
            _servoOverheat.update(telemetry)
        } else {
            _servoOverheat.reset()
        }
    }

    private fun checkCruiseFailure(telemetry: SystemTelemetry) {
        val failReason = telemetry.status.activeWarnings.firstOrNull()
            ?.let { warningText(it, telemetry) }

        if (failReason == _lastFailReason) return

        if (failReason == null) {
            clearCruiseFailure()
        } else {
            _notifications.showNotification(
                NotificationHelper.NOTIF_ID_CRUISE_FAIL,
                NotificationHelper.CHANNEL_CRUISE,
                _context.getString(R.string.notif_cruise_failed),
                failReason,
            )
        }

        _lastFailReason = failReason
    }

    private fun clearCruiseFailure() {
        _notifications.cancelNotification(NotificationHelper.NOTIF_ID_CRUISE_FAIL)
        _lastFailReason = null
    }

    private fun warningText(warning: SystemWarning, telemetry: SystemTelemetry): String =
        when (warning) {
            SystemWarning.SPEED_LOW_FOR_CRUISE ->
                _context.getString(R.string.notif_cruise_failed_speed_low, telemetry.ecu.speed)

            SystemWarning.SPEED_FAST_FOR_CRUISE ->
                _context.getString(R.string.notif_cruise_failed_speed_high, telemetry.ecu.speed)

            SystemWarning.RPM_LOW_FOR_CRUISE ->
                _context.getString(R.string.notif_cruise_failed_rpm_low, telemetry.ecu.rpm)

            SystemWarning.RPM_FAST_FOR_CRUISE ->
                _context.getString(R.string.notif_cruise_failed_rpm_high, telemetry.ecu.rpm)

            SystemWarning.CRUISE_NOT_SET -> _context.getString(R.string.notif_cruise_failed_not_set)
            SystemWarning.SAFETY_ENABLE -> _context.getString(R.string.notif_cruise_failed_safety)
        }

    /**
     * Уведомление с гистерезисом: пока не выполнилось `exit`, повторно не показывается.
     */
    private inner class Alarm(
        private val id: Int,
        private val channel: String = NotificationHelper.CHANNEL_ALERTS,
        @StringRes private val titleRes: Int,
        @StringRes private val textRes: Int? = null,
        private val arg: (SystemTelemetry) -> Any? = { null },
        private val enter: (SystemTelemetry) -> Boolean,
        private val exit: (SystemTelemetry) -> Boolean,
    ) {
        private var _isFiring = false

        fun update(telemetry: SystemTelemetry) {
            when {
                !_isFiring && enter(telemetry) -> {
                    _isFiring = true
                    notify(telemetry)
                }

                _isFiring && exit(telemetry) -> reset()
            }
        }

        fun reset() {
            if (!_isFiring) return
            _isFiring = false
            _notifications.cancelNotification(id)
        }

        private fun notify(telemetry: SystemTelemetry) {
            val text = when {
                textRes == null -> ""
                arg(telemetry) == null -> _context.getString(textRes)
                else -> _context.getString(textRes, arg(telemetry))
            }

            _notifications.showNotification(id, channel, _context.getString(titleRes), text)
        }
    }

    private companion object {
        const val ENGINE_OVERHEAT = 106
        const val ENGINE_RECOVERY = 95
        const val SERVO_OVERHEAT = 70
        const val SERVO_RECOVERY = 65
        const val VOLTAGE_LOW = 11.0f
        const val VOLTAGE_HIGH = 14.8f
        const val VOLTAGE_RECOVERY_LOW = 12.0f
        const val VOLTAGE_RECOVERY_HIGH = 14.5f

        val ALL_NOTIFICATION_IDS = listOf(
            NotificationHelper.NOTIF_ID_ENGINE_TEMP,
            NotificationHelper.NOTIF_ID_SERVO_TEMP,
            NotificationHelper.NOTIF_ID_VOLTAGE,
            NotificationHelper.NOTIF_ID_CRUISE,
            NotificationHelper.NOTIF_ID_CRUISE_FAIL,
            NotificationHelper.NOTIF_ID_ECU_DISCONNECT,
            NotificationHelper.NOTIF_ID_SERVO_DISCONNECT,
        )

        /** Округление до одного знака, чтобы уведомление было стабильным. */
        fun Float.displayed(): Float = (this * 10).roundToInt() / 10f
    }
}
