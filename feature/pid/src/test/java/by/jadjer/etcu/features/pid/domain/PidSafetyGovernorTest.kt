package by.jadjer.etcu.features.pid.domain

import by.jadjer.etcu.domain.model.ble.ConnectionState
import by.jadjer.etcu.domain.model.control.PID
import by.jadjer.etcu.domain.model.control.PidAdaptationConstants
import by.jadjer.etcu.domain.model.system.SystemError
import by.jadjer.etcu.domain.model.telemetry.CruiseTelemetry
import by.jadjer.etcu.domain.model.telemetry.SystemStatusTelemetry
import by.jadjer.etcu.domain.model.telemetry.SystemTelemetry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PidSafetyGovernorTest {

    @Test
    fun `step per iteration is limited`() {
        val governed = PidSafetyGovernor.govern(
            current = PID(p = 1f, i = 0f, d = 0f),
            proposed = PID(p = 10f, i = 0f, d = 0f),
            baseline = PID(p = 1f, i = 0f, d = 0f),
        )

        assertEquals(1f * (1f + PidAdaptationConstants.MAX_STEP_RATIO), governed.p, 0.001f)
    }

    @Test
    fun `corridor around baseline is respected`() {
        val governed = PidSafetyGovernor.govern(
            current = PID(p = 4f, i = 0f, d = 0f),
            proposed = PID(p = 100f, i = 0f, d = 0f),
            baseline = PID(p = 1f, i = 0f, d = 0f),
        )

        assertTrue(governed.p <= 1f * PidAdaptationConstants.BASELINE_RATIO_MAX + 0.001f)
    }

    @Test
    fun `absolute bounds are respected`() {
        val governed = PidSafetyGovernor.govern(
            current = PID(p = 20f, i = 5f, d = 20f),
            proposed = PID(p = 500f, i = 500f, d = 500f),
            baseline = PID(p = 20f, i = 5f, d = 20f),
        )

        assertTrue(governed.p <= PidAdaptationConstants.P_MAX)
        assertTrue(governed.i <= PidAdaptationConstants.I_MAX)
        assertTrue(governed.d <= PidAdaptationConstants.D_MAX)
    }

    @Test
    fun `zero integral can grow from seed`() {
        val governed = PidSafetyGovernor.govern(
            current = PID(p = 1f, i = 0f, d = 0f),
            proposed = PID(p = 1f, i = 0.5f, d = 0f),
            baseline = PID(p = 1f, i = 0f, d = 0f),
        )

        assertEquals(PidAdaptationConstants.I_SEED, governed.i, 0.0001f)
    }

    @Test
    fun `writes are throttled`() {
        assertFalse(PidSafetyGovernor.canSend(lastSentAtMs = 1_000L, nowMs = 4_000L))
        assertTrue(PidSafetyGovernor.canSend(lastSentAtMs = 1_000L, nowMs = 7_000L))
        assertTrue(PidSafetyGovernor.canSend(lastSentAtMs = 0L, nowMs = 100L))
    }

    @Test
    fun `freeze reasons follow the order of severity`() {
        assertEquals(
            FreezeReason.NOT_READY,
            PidSafetyGovernor.freezeReason(ConnectionState.Disconnected, activeTelemetry()),
        )
        assertEquals(
            FreezeReason.CRUISE_INACTIVE,
            PidSafetyGovernor.freezeReason(
                ConnectionState.Ready,
                activeTelemetry().copy(cruise = CruiseTelemetry()),
            ),
        )
        assertEquals(
            FreezeReason.GUARD_ACTIVE,
            PidSafetyGovernor.freezeReason(
                ConnectionState.Ready,
                activeTelemetry().copy(status = SystemStatusTelemetry(isGuardActive = true)),
            ),
        )
        assertEquals(
            FreezeReason.BRAKE_ENABLED,
            PidSafetyGovernor.freezeReason(
                ConnectionState.Ready,
                activeTelemetry().copy(status = SystemStatusTelemetry(isBrakeEnabled = true)),
            ),
        )
        assertEquals(
            FreezeReason.ACTIVE_ERRORS,
            PidSafetyGovernor.freezeReason(
                ConnectionState.Ready,
                activeTelemetry().copy(
                    status = SystemStatusTelemetry(activeErrors = listOf(SystemError.GUARD_LOCKED)),
                ),
            ),
        )
        assertNull(PidSafetyGovernor.freezeReason(ConnectionState.Ready, activeTelemetry()))
    }

    private fun activeTelemetry() = SystemTelemetry(
        cruise = CruiseTelemetry(isEnabled = true, isActivated = true),
    )
}
