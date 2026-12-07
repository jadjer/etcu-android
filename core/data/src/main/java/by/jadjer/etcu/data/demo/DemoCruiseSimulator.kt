package by.jadjer.etcu.data.demo

import by.jadjer.etcu.domain.model.control.Cruise
import by.jadjer.etcu.domain.model.telemetry.CruiseTelemetry

/**
 * Имитация связки «PID-регулятор круиза + машина» для демо-режима.
 *
 * Регулятор считается здесь по тем же коэффициентам, что лежат в настройках, поэтому
 * автоподбор PID видно и без контроллера: меняются `P/I/D` — меняется отклик, а значит
 * и метрики, по которым подбор принимает решения.
 *
 * Модель — объект первого порядка с запаздыванием, нагруженный постоянным сопротивлением:
 * при штатных коэффициентах остаётся видимая установившаяся ошибка, которую подбор
 * устраняет интегральным каналом. Точность модели здесь не самоцель — важна реакция
 * на изменение настроек.
 */
class DemoCruiseSimulator {

    private var _speed = 0f
    private var _elapsedSeconds = 0.0
    private var _integral = 0f
    private var _lastError = 0f

    /** Возвращает симуляцию в начало: новый запуск демо начинается с нуля. */
    fun reset() {
        _speed = 0f
        _elapsedSeconds = 0.0
        _integral = 0f
        _lastError = 0f
    }

    /**
     * Один шаг симуляции.
     *
     * @param deltaSeconds шаг интегрирования — совпадает с периодом телеметрии демо-режима.
     */
    fun tick(deltaSeconds: Double, cruise: Cruise): CruiseTelemetry {
        _elapsedSeconds += deltaSeconds

        val target = targetSpeed(cruise)
        val error = target - _speed

        _integral = (_integral + error * deltaSeconds.toFloat())
            .coerceIn(-INTEGRAL_LIMIT, INTEGRAL_LIMIT)

        val derivative = if (deltaSeconds > 0.0) {
            ((error - _lastError) / deltaSeconds).toFloat()
        } else {
            0f
        }
        _lastError = error

        val rawCorrection = cruise.pid.p * error +
            cruise.pid.i * _integral +
            cruise.pid.d * derivative
        val correction = clampToLimits(rawCorrection, cruise)

        // Машина догоняет скорость, которую задаёт текущая коррекция, с запаздыванием.
        val steadySpeed = target - ROAD_LOAD + SPEED_PER_CORRECTION_UNIT * correction
        _speed += (steadySpeed - _speed) * (deltaSeconds / PLANT_TIME_CONSTANT_S).toFloat()
        _speed = _speed.coerceIn(0f, SPEED_MAX)

        val position = (BASE_POSITION + correction).coerceIn(0f, POSITION_MAX)

        return CruiseTelemetry(
            isEnabled = true,
            // В демо круиз «включается» через пару секунд после подключения, иначе
            // подбору не на чем было бы работать.
            isActivated = _elapsedSeconds >= ACTIVATION_DELAY_S,
            error = error,
            correction = correction,
            targetSpeed = target.toInt(),
            currentSpeed = _speed.toInt().coerceIn(0, 255),
            basePosition = BASE_POSITION.toInt(),
            currentPosition = position.toInt(),
        )
    }

    /** Уставка — середина разрешённого диапазона скоростей, как у настоящего круиза. */
    private fun targetSpeed(cruise: Cruise): Float {
        val hasRange = cruise.speedMax > cruise.speedMin
        return if (hasRange) {
            (cruise.speedMin + cruise.speedMax) / 2f
        } else {
            DEFAULT_TARGET_SPEED
        }
    }

    /** Коррекция ограничена теми же уставками, что заданы в настройках. */
    private fun clampToLimits(correction: Float, cruise: Cruise): Float {
        val upper = if (cruise.limiterUp > 0) cruise.limiterUp.toFloat() else CORRECTION_LIMIT
        val lower = if (cruise.limiterDown > 0) -cruise.limiterDown.toFloat() else -CORRECTION_LIMIT

        return correction.coerceIn(lower, upper)
    }

    private companion object {
        const val DEFAULT_TARGET_SPEED = 60f
        const val ROAD_LOAD = 4f
        const val SPEED_PER_CORRECTION_UNIT = 2f
        const val PLANT_TIME_CONSTANT_S = 1.8
        const val SPEED_MAX = 200f
        const val BASE_POSITION = 500f
        const val POSITION_MAX = 1000f
        const val CORRECTION_LIMIT = 10f
        const val INTEGRAL_LIMIT = 500f
        const val ACTIVATION_DELAY_S = 3.0
    }
}
