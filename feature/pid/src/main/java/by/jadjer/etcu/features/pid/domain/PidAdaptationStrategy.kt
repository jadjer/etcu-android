package by.jadjer.etcu.features.pid.domain

import by.jadjer.etcu.domain.model.control.PID
import by.jadjer.etcu.domain.model.control.PidAdaptationConstants
import kotlin.math.abs

/** Почему подбор изменил коэффициенты — эта же причина показывается на экране. */
enum class AdaptationReason {
    DAMP_OSCILLATION,
    REDUCE_OVERSHOOT,
    INTEGRAL,
    SPEED_UP,
}

/** Новая тройка вместе с причиной, по которой она отличается от текущей. */
data class PidDecision(
    val pid: PID,
    val reason: AdaptationReason,
)

/**
 * Правила подстройки: по метрикам окна решает, какой канал двигать и на сколько.
 *
 * Шаг мультипликативный и маленький (10–15 %), потому что цена ошибки — рывок машины.
 * Ноль в интегральном или дифференциальном канале «засеивается»: умножение оставило бы
 * его нулём навсегда.
 *
 * `null` означает «в этом окне менять нечего» — по нему подбор считает окна сходимости.
 */
object PidAdaptationStrategy {

    fun decide(current: PID, metrics: ResponseMetrics): PidDecision? {
        if (!metrics.hasData || metrics.isSaturated) return null

        val oscillates =
            metrics.zeroCrossings >= PidAdaptationConstants.OSCILLATION_ZERO_CROSSINGS
        val overshoots = metrics.overshootPercent > PidAdaptationConstants.OVERSHOOT_TOLERANCE
        val hasSteadyError =
            abs(metrics.steadyStateError) > PidAdaptationConstants.STEADY_ERROR_TOLERANCE

        return when {
            // Растущие колебания — единственный случай, когда шаг большой: гасим быстро.
            metrics.isOscillationGrowing -> PidDecision(
                current.scaled(p = 1f - PidAdaptationConstants.P_EMERGENCY_STEP),
                AdaptationReason.DAMP_OSCILLATION,
            )

            oscillates -> PidDecision(
                current
                    .scaled(
                        p = 1f - PidAdaptationConstants.P_STEP,
                        d = 1f + PidAdaptationConstants.D_STEP,
                    )
                    .withSeededDerivative(),
                AdaptationReason.DAMP_OSCILLATION,
            )

            overshoots -> PidDecision(
                current
                    .scaled(
                        p = 1f - PidAdaptationConstants.P_STEP,
                        d = 1f + PidAdaptationConstants.D_STEP,
                    )
                    .withSeededDerivative(),
                AdaptationReason.REDUCE_OVERSHOOT,
            )

            // Ошибка ещё убывает — быстрее её снимет пропорциональный канал.
            hasSteadyError && metrics.isStillSettling -> PidDecision(
                current.scaled(p = 1f + PidAdaptationConstants.P_STEP),
                AdaptationReason.SPEED_UP,
            )

            // Ошибка «встала» — это смещение нагрузки, его убирает только интеграл.
            hasSteadyError -> PidDecision(
                current
                    .scaled(i = 1f + PidAdaptationConstants.I_STEP)
                    .withSeededIntegral(),
                AdaptationReason.INTEGRAL,
            )

            else -> null
        }
    }

    private fun PID.scaled(p: Float = 1f, i: Float = 1f, d: Float = 1f) = PID(
        p = (this.p * p).coerceIn(PidAdaptationConstants.P_MIN, PidAdaptationConstants.P_MAX),
        i = (this.i * i).coerceIn(PidAdaptationConstants.I_MIN, PidAdaptationConstants.I_MAX),
        d = (this.d * d).coerceIn(PidAdaptationConstants.D_MIN, PidAdaptationConstants.D_MAX),
    )

    private fun PID.withSeededIntegral() =
        if (i <= PidAdaptationConstants.I_MIN) copy(i = PidAdaptationConstants.I_SEED) else this

    private fun PID.withSeededDerivative() =
        if (d <= PidAdaptationConstants.D_MIN) copy(d = PidAdaptationConstants.D_SEED) else this
}
