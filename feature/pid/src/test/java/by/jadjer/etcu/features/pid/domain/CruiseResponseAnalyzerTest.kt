package by.jadjer.etcu.features.pid.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.exp

/**
 * Метрики окна проверяются на синтетических откликах: апериодическом, колебательном
 * и с остаточной ошибкой. Живая машина для этого не нужна.
 */
class CruiseResponseAnalyzerTest {

    private val tolerance = 0.5f

    @Test
    fun `aperiodic response is considered tuned`() {
        val errors = List(WINDOW_SAMPLES) { index -> 10f * exp(-index / 5f) }

        val metrics = CruiseResponseAnalyzer.analyze(samples(errors), correctionLimit = 10f)

        assertTrue(metrics.hasData)
        assertTrue(metrics.steadyStateError < tolerance)
        assertEquals(0, metrics.zeroCrossings)
        assertTrue(metrics.isWithinTolerance)
    }

    @Test
    fun `constant offset is a steady state error`() {
        val errors = List(WINDOW_SAMPLES) { 5f }

        val metrics = CruiseResponseAnalyzer.analyze(samples(errors), correctionLimit = 10f)

        assertEquals(5f, metrics.steadyStateError, 0.01f)
        assertFalse(metrics.isWithinTolerance)
        assertFalse(metrics.isStillSettling)
    }

    @Test
    fun `slowly decaying oscillation is detected`() {
        val errors = List(WINDOW_SAMPLES) { index ->
            val sign = if (index % 2 == 0) 1f else -1f
            10f * exp(-index / 20f) * sign
        }

        val metrics = CruiseResponseAnalyzer.analyze(samples(errors), correctionLimit = 10f)

        assertTrue(metrics.zeroCrossings >= 4)
        assertFalse(metrics.isWithinTolerance)
    }

    @Test
    fun `growing oscillation is detected`() {
        val errors = List(WINDOW_SAMPLES) { index ->
            val sign = if (index % 2 == 0) 1f else -1f
            (2f + index) * sign
        }

        val metrics = CruiseResponseAnalyzer.analyze(samples(errors), correctionLimit = 10f)

        assertTrue(metrics.isOscillationGrowing)
    }

    @Test
    fun `saturated output is reported`() {
        val errors = List(WINDOW_SAMPLES) { 5f }
        val samples = errors.mapIndexed { index, error ->
            PidSample(
                timestampMs = index * SAMPLE_PERIOD_MS,
                targetSpeed = 80,
                currentSpeed = 75,
                error = error,
                correction = 10f,
            )
        }

        val metrics = CruiseResponseAnalyzer.analyze(samples, correctionLimit = 10f)

        assertTrue(metrics.saturationRate >= 0.3f)
        assertTrue(metrics.isSaturated)
    }

    @Test
    fun `too few samples give no metrics`() {
        val metrics = CruiseResponseAnalyzer.analyze(samples(List(3) { 1f }), correctionLimit = 10f)

        assertFalse(metrics.hasData)
        // Нет окна — нет и оценки: на экран и на диск должно уходить «нет данных», а не число.
        assertNull(metrics.score)
    }

    private fun samples(errors: List<Float>) = errors.mapIndexed { index, error ->
        PidSample(
            timestampMs = index * SAMPLE_PERIOD_MS,
            targetSpeed = 80,
            currentSpeed = (80 - error).toInt(),
            error = error,
            correction = 0f,
        )
    }

    private companion object {
        const val WINDOW_SAMPLES = 60
        const val SAMPLE_PERIOD_MS = 100L
    }
}
