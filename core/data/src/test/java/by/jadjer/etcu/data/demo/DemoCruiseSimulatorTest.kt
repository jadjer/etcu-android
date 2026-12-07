package by.jadjer.etcu.data.demo

import by.jadjer.etcu.domain.model.control.Cruise
import by.jadjer.etcu.domain.model.control.PID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class DemoCruiseSimulatorTest {

    private val cruise = Cruise(
        pid = PID(p = 1.2f, i = 0.3f, d = 0.05f),
        speedMin = 40,
        speedMax = 120,
        limiterUp = 5,
        limiterDown = 10,
    )

    @Test
    fun `speed follows the middle of the allowed range`() {
        val simulator = DemoCruiseSimulator()

        var telemetry = simulator.tick(STEP_SECONDS, cruise)
        repeat(300) { telemetry = simulator.tick(STEP_SECONDS, cruise) }

        assertEquals(80, telemetry.targetSpeed)
        assertTrue(telemetry.currentSpeed in 60..90)
    }

    @Test
    fun `cruise activates after a delay`() {
        val simulator = DemoCruiseSimulator()

        assertFalse(simulator.tick(STEP_SECONDS, cruise).isActivated)

        var telemetry = simulator.tick(STEP_SECONDS, cruise)
        repeat(40) { telemetry = simulator.tick(STEP_SECONDS, cruise) }

        assertTrue(telemetry.isActivated)
    }

    @Test
    fun `correction is limited by the settings`() {
        val simulator = DemoCruiseSimulator()
        val aggressive = cruise.copy(pid = PID(p = 50f, i = 0f, d = 0f))

        var telemetry = simulator.tick(STEP_SECONDS, aggressive)
        repeat(50) { telemetry = simulator.tick(STEP_SECONDS, aggressive) }

        assertTrue(telemetry.correction <= 5f + EPSILON)
        assertTrue(telemetry.correction >= -10f - EPSILON)
    }

    @Test
    fun `integral removes the steady state error`() {
        val simulator = DemoCruiseSimulator()
        val tuned = cruise.copy(pid = PID(p = 1.5f, i = 2f, d = 0.1f))

        repeat(2_000) { simulator.tick(STEP_SECONDS, tuned) }

        assertTrue(abs(simulator.tick(STEP_SECONDS, tuned).error) < 1.5f)
    }

    private companion object {
        const val STEP_SECONDS = 0.1
        const val EPSILON = 0.001f
    }
}
