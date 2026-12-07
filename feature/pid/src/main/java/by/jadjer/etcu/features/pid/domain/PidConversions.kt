package by.jadjer.etcu.features.pid.domain

import by.jadjer.etcu.domain.model.control.PID
import by.jadjer.etcu.domain.model.control.PidAdaptationConstants
import by.jadjer.etcu.domain.model.telemetry.CruiseTelemetry
import kotlin.math.abs

/**
 * Совпадают ли коэффициенты.
 *
 * Сравнение с допуском, а не через `==`: значения прошли через `Float`-сериализацию
 * в BLE и вернулись эхом, поэтому точного равенства после round-trip ждать нельзя.
 */
fun PID.matches(other: PID): Boolean =
    abs(p - other.p) <= PidAdaptationConstants.PID_EPSILON &&
        abs(i - other.i) <= PidAdaptationConstants.PID_EPSILON &&
        abs(d - other.d) <= PidAdaptationConstants.PID_EPSILON

/** Замер окна из пакета телеметрии круиза. */
fun CruiseTelemetry.toSample(timestampMs: Long): PidSample = PidSample(
    timestampMs = timestampMs,
    targetSpeed = targetSpeed,
    currentSpeed = currentSpeed,
    error = error,
    correction = correction,
)
