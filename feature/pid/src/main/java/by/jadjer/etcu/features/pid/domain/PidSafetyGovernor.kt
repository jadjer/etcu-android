package by.jadjer.etcu.features.pid.domain

import by.jadjer.etcu.domain.model.ble.ConnectionState
import by.jadjer.etcu.domain.model.control.PID
import by.jadjer.etcu.domain.model.control.PidAdaptationConstants
import by.jadjer.etcu.domain.model.telemetry.SystemTelemetry
import kotlin.math.abs

/** Причина, по которой подбор не пишет в устройство прямо сейчас. */
enum class FreezeReason {
    NOT_READY,
    CRUISE_INACTIVE,
    GUARD_ACTIVE,
    BRAKE_ENABLED,
    ACTIVE_ERRORS,
    SATURATED,
    NO_ECHO,
    MANUAL_OVERRIDE,
}

/**
 * Предохранители подбора: всё, что может испортить поведение машины, отсекается здесь,
 * до записи в контроллер.
 *
 * Класс намеренно не знает ни о корутинах, ни о UI: «можно ли писать», «как ограничить
 * предложенные коэффициенты» — чистые функции, которые проверяются тестом.
 */
object PidSafetyGovernor {

    /** `null` — писать можно; иначе состояние, в котором подбор обязан ждать. */
    fun freezeReason(
        connectionState: ConnectionState,
        telemetry: SystemTelemetry,
    ): FreezeReason? = when {
        !connectionState.isReady -> FreezeReason.NOT_READY
        !telemetry.cruise.isActivated -> FreezeReason.CRUISE_INACTIVE
        telemetry.status.isGuardActive -> FreezeReason.GUARD_ACTIVE
        telemetry.status.isBrakeEnabled -> FreezeReason.BRAKE_ENABLED
        telemetry.status.activeErrors.isNotEmpty() -> FreezeReason.ACTIVE_ERRORS
        else -> null
    }

    /** Не чаще одной записи в [PidAdaptationConstants.MIN_SEND_INTERVAL_MS]. */
    fun canSend(lastSentAtMs: Long, nowMs: Long): Boolean =
        lastSentAtMs <= 0L ||
            nowMs - lastSentAtMs >= PidAdaptationConstants.MIN_SEND_INTERVAL_MS

    /**
     * Приводит предложенную стратегией тройку к безопасной.
     *
     * Три ограничения по порядку: абсолютные границы, коридор вокруг исходных настроек
     * (дальше чем вчетверо от базы подбор не уходит) и предел шага за одну итерацию.
     */
    fun govern(current: PID, proposed: PID, baseline: PID): PID = PID(
        p = governChannel(
            current = current.p,
            proposed = proposed.p,
            baseline = baseline.p,
            min = PidAdaptationConstants.P_MIN,
            max = PidAdaptationConstants.P_MAX,
            seed = PidAdaptationConstants.P_MIN,
        ),
        i = governChannel(
            current = current.i,
            proposed = proposed.i,
            baseline = baseline.i,
            min = PidAdaptationConstants.I_MIN,
            max = PidAdaptationConstants.I_MAX,
            seed = PidAdaptationConstants.I_SEED,
        ),
        d = governChannel(
            current = current.d,
            proposed = proposed.d,
            baseline = baseline.d,
            min = PidAdaptationConstants.D_MIN,
            max = PidAdaptationConstants.D_MAX,
            seed = PidAdaptationConstants.D_SEED,
        ),
    )

    private fun governChannel(
        current: Float,
        proposed: Float,
        baseline: Float,
        min: Float,
        max: Float,
        seed: Float,
    ): Float {
        val bounded = proposed.coerceIn(min, max)

        val inCorridor = if (baseline > min) {
            bounded.coerceIn(
                baseline * PidAdaptationConstants.BASELINE_RATIO_MIN,
                baseline * PidAdaptationConstants.BASELINE_RATIO_MAX,
            ).coerceIn(min, max)
        } else {
            bounded
        }

        // Нулевой канал должен иметь возможность вырасти: шаг не может быть нулевым.
        val step = maxOf(abs(current) * PidAdaptationConstants.MAX_STEP_RATIO, seed)
        val low = (current - step).coerceAtLeast(min)
        val high = (current + step).coerceAtMost(max)

        return inCorridor.coerceIn(low, high)
    }
}
