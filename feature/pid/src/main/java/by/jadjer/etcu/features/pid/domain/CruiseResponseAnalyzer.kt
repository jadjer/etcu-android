package by.jadjer.etcu.features.pid.domain

import by.jadjer.etcu.domain.model.control.PidAdaptationConstants
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sign

/**
 * Свёртка переходного процесса в числа, по которым принимается решение.
 *
 * Ошибка регулятора знако-независима: устройство уже посчитало её само, поэтому метрики
 * работают с модулями и переходами через ноль, а не с направлением «больше/меньше».
 */
data class ResponseMetrics(
    val steadyStateError: Float = 0f,
    val overshootPercent: Float = 0f,
    val oscillationAmplitude: Float = 0f,
    val zeroCrossings: Int = 0,
    val saturationRate: Float = 0f,
    val isOscillationGrowing: Boolean = false,
    val isStillSettling: Boolean = false,
    val targetSpeed: Float = 0f,
    val hasData: Boolean = false,
) {

    /**
     * Одна величина «чем меньше, тем лучше».
     *
     * Нужна не для управления, а для сравнения найденных наборов коэффициентов между
     * собой: подбор ищет не «правильные» P/I/D, а те, что дают лучший переходный процесс.
     *
     * `null` — окно не набрано, оценивать нечего. Именно `null`, а не `Float.MAX_VALUE`:
     * это значение попадает на экран и на диск, а «бесконечность» там выглядит как число
     * на сорок знаков.
     */
    val score: Float?
        get() {
            if (!hasData) return null

            val reference = max(1f, targetSpeed)
            return PidAdaptationConstants.SCORE_STEADY_WEIGHT * (abs(steadyStateError) / reference) +
                PidAdaptationConstants.SCORE_OVERSHOOT_WEIGHT * (overshootPercent / 100f) +
                PidAdaptationConstants.SCORE_OSCILLATION_WEIGHT * (oscillationAmplitude / reference)
        }

    /** Регулятор отработал окно без остаточной ошибки, перерегулирования и колебаний. */
    val isWithinTolerance: Boolean
        get() = hasData &&
            abs(steadyStateError) <= PidAdaptationConstants.STEADY_ERROR_TOLERANCE &&
            overshootPercent <= PidAdaptationConstants.OVERSHOOT_TOLERANCE &&
            zeroCrossings < PidAdaptationConstants.OSCILLATION_ZERO_CROSSINGS

    /** Выход регулятора упирается в ограничитель: дальше измерять нечего. */
    val isSaturated: Boolean
        get() = hasData && saturationRate >= PidAdaptationConstants.SATURATION_LIMIT
}

/**
 * Считает метрики окна: установившуюся ошибку, перерегулирование, колебания и насыщение.
 *
 * Намеренно чистая функция от списка замеров, без состояния и без Android: подбор
 * проверяется на синтетических откликах, а не только на живой машине.
 */
object CruiseResponseAnalyzer {

    /** Меньше замеров — статистика ещё не имеет смысла. */
    const val MIN_SAMPLES = 10

    /** Доля окна, по которой считается «установившееся» значение. */
    private const val TAIL_SHARE = 0.3

    /** Порог, ниже которого изменение ошибки считается шумом квантования датчика. */
    private const val DEADBAND = 0.5f

    /** Наклон ошибки, после которого отклик считается незавершённым. */
    private const val SETTLING_TREND = 0.05f

    /**
     * @param correctionLimit ограничитель выхода, в единицах `correction`; `<= 0` — без ограничителя.
     */
    fun analyze(samples: List<PidSample>, correctionLimit: Float): ResponseMetrics {
        if (samples.size < MIN_SAMPLES) return ResponseMetrics()

        val target = samples.map { it.targetSpeed.toFloat() }.average().toFloat()
        val reference = max(1f, abs(target))
        val errors = samples.map { it.error }

        val tail = errors.takeLast(max(1, (errors.size * TAIL_SHARE).toInt()))
        val steadyStateError = tail.average().toFloat()

        val head = errors.take(max(1, (errors.size * TAIL_SHARE).toInt()))
        val trend = abs(tail.average().toFloat() - head.average().toFloat()) / reference

        val zeroCrossings = errors.countCrossings()
        val overshootPercent = overshoot(errors)
        val firstHalf = errors.take(errors.size / 2)
        val secondHalf = errors.drop(errors.size / 2)
        val amplitude = secondHalf.maxOfOrNull { abs(it) } ?: 0f
        val firstAmplitude = firstHalf.maxOfOrNull { abs(it) } ?: 0f

        return ResponseMetrics(
            steadyStateError = steadyStateError,
            overshootPercent = overshootPercent,
            oscillationAmplitude = amplitude,
            zeroCrossings = zeroCrossings,
            saturationRate = saturationRate(samples, correctionLimit),
            isOscillationGrowing = firstAmplitude > DEADBAND &&
                amplitude > firstAmplitude * PidAdaptationConstants.OSCILLATION_GROWTH_RATIO,
            isStillSettling = trend > SETTLING_TREND,
            targetSpeed = target,
            hasData = true,
        )
    }

    /**
     * Перерегулирование в процентах: насколько ошибка «выстрелила» на другой стороне
     * уставки после первого прохода через ноль, относительно исходного отклонения.
     */
    private fun overshoot(errors: List<Float>): Float {
        val initial = abs(errors.first())
        if (initial <= DEADBAND) return 0f

        var crossed = false
        var peakAfterCrossing = 0f

        errors.forEach { error ->
            if (!crossed && sign(error) != sign(errors.first()) && abs(error) > DEADBAND) {
                crossed = true
            }
            if (crossed) peakAfterCrossing = max(peakAfterCrossing, abs(error))
        }

        return (peakAfterCrossing / initial * 100f).coerceAtMost(MAX_OVERSHOOT_PERCENT)
    }

    /** Переходы через ноль с учётом мёртвой зоны — без неё шум даёт «вечные колебания». */
    private fun List<Float>.countCrossings(): Int {
        var crossings = 0
        var previousSign = 0

        forEach { error ->
            if (abs(error) <= DEADBAND) return@forEach

            val currentSign = if (error > 0f) 1 else -1
            if (previousSign != 0 && currentSign != previousSign) crossings++
            previousSign = currentSign
        }

        return crossings
    }

    private fun saturationRate(samples: List<PidSample>, correctionLimit: Float): Float {
        if (correctionLimit <= 0f) return 0f

        val saturated = samples.count { abs(it.correction) >= correctionLimit - SATURATION_EPSILON }
        return saturated.toFloat() / samples.size
    }

    private const val MAX_OVERSHOOT_PERCENT = 200f
    private const val SATURATION_EPSILON = 0.5f
}
