package by.jadjer.etcu.features.pid.domain

import by.jadjer.etcu.domain.model.control.PID
import by.jadjer.etcu.domain.model.control.PidAdaptationConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PidAdaptationStrategyTest {

    private val current = PID(p = 2f, i = 0.5f, d = 0.1f)

    @Test
    fun `growing oscillation cuts proportional hard`() {
        val decision = PidAdaptationStrategy.decide(current, metrics(growing = true, crossings = 8))

        assertEquals(AdaptationReason.DAMP_OSCILLATION, decision?.reason)
        assertTrue(decision!!.pid.p < current.p)
        assertEquals(current.i, decision.pid.i, 0.0001f)
    }

    @Test
    fun `long oscillation lowers p and raises d`() {
        val decision = PidAdaptationStrategy.decide(current, metrics(crossings = 5))

        assertEquals(AdaptationReason.DAMP_OSCILLATION, decision?.reason)
        assertTrue(decision!!.pid.p < current.p)
        assertTrue(decision.pid.d > current.d)
    }

    @Test
    fun `overshoot lowers p and raises d`() {
        val decision = PidAdaptationStrategy.decide(current, metrics(overshoot = 25f, crossings = 2))

        assertEquals(AdaptationReason.REDUCE_OVERSHOOT, decision?.reason)
        assertTrue(decision!!.pid.p < current.p)
        assertTrue(decision.pid.d > current.d)
    }

    @Test
    fun `steady error while settling raises p`() {
        val decision = PidAdaptationStrategy.decide(
            current,
            metrics(steadyError = 3f, settling = true),
        )

        assertEquals(AdaptationReason.SPEED_UP, decision?.reason)
        assertTrue(decision!!.pid.p > current.p)
    }

    @Test
    fun `steady error that stopped moving raises i`() {
        val decision = PidAdaptationStrategy.decide(current, metrics(steadyError = 3f))

        assertEquals(AdaptationReason.INTEGRAL, decision?.reason)
        assertTrue(decision!!.pid.i > current.i)
    }

    @Test
    fun `zero integral is seeded instead of multiplied`() {
        val decision = PidAdaptationStrategy.decide(PID(p = 1f, i = 0f, d = 0f), metrics(steadyError = 3f))

        assertEquals(PidAdaptationConstants.I_SEED, decision!!.pid.i, 0.0001f)
    }

    @Test
    fun `tuned response needs no change`() {
        assertNull(PidAdaptationStrategy.decide(current, metrics()))
    }

    @Test
    fun `saturated output needs no change`() {
        assertNull(PidAdaptationStrategy.decide(current, metrics(steadyError = 3f, saturated = true)))
    }

    private fun metrics(
        steadyError: Float = 0f,
        overshoot: Float = 0f,
        crossings: Int = 0,
        growing: Boolean = false,
        settling: Boolean = false,
        saturated: Boolean = false,
    ) = ResponseMetrics(
        steadyStateError = steadyError,
        overshootPercent = overshoot,
        oscillationAmplitude = 0f,
        zeroCrossings = crossings,
        saturationRate = if (saturated) 1f else 0f,
        isOscillationGrowing = growing,
        isStillSettling = settling,
        targetSpeed = 80f,
        hasData = true,
    )
}
