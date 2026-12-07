package by.jadjer.etcu.features.history.domain

import by.jadjer.etcu.domain.model.telemetry.SystemTelemetry
import by.jadjer.etcu.domain.model.telemetry.TelemetryHistory
import org.junit.Assert.assertEquals
import org.junit.Test

class TelemetryHistoryManagerTest {

    @Test
    fun `record returns new snapshot with last update`() {
        val manager = TelemetryHistoryManager { 42_000L }
        val history = TelemetryHistory()

        val updated = manager.record(history, SystemTelemetry())

        assertEquals(42_000L, updated.lastUpdate)
        assertEquals(1, updated.ecu.size)
        assertEquals(1, updated.servo.size)
        assertEquals(1, updated.cruise.size)
        assertEquals(1, updated.accelerator.size)
        assertEquals(1, updated.status.size)
    }

    @Test
    fun `record is not idempotent and appends one record per call`() {
        var now = 0L
        val manager = TelemetryHistoryManager(clock = { now })

        var history = TelemetryHistory()
        history = manager.record(history, SystemTelemetry())
        now = 200L
        history = manager.record(history, SystemTelemetry())

        assertEquals(2, history.ecu.size)
        assertEquals(200L, history.lastUpdate)
    }

    @Test
    fun `record preserves previous records`() {
        var now = 0L
        val manager = TelemetryHistoryManager(clock = { now })

        var history = TelemetryHistory()
        history = manager.record(history, SystemTelemetry(ecu = SystemTelemetry().ecu.copy(rpm = 1_000)))
        now = 200L
        history = manager.record(history, SystemTelemetry(ecu = SystemTelemetry().ecu.copy(rpm = 2_000)))

        assertEquals(listOf(1_000, 2_000), history.ecu.map { it.data.rpm })
    }
}
