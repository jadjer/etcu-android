package by.jadjer.etcu.features.history.data

import by.jadjer.etcu.domain.model.telemetry.SystemStatusTelemetry
import by.jadjer.etcu.domain.model.telemetry.SystemTelemetry
import by.jadjer.etcu.features.history.domain.TelemetryHistoryManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class TelemetryHistoryRecorderTest {

    private fun recorder(scope: kotlinx.coroutines.CoroutineScope) =
        TelemetryHistoryRecorder(scope, TelemetryHistoryManager(), SAMPLE_INTERVAL)

    @Test
    fun `records sampled telemetry into history`() = runTest {
        val source = MutableStateFlow(SystemTelemetry())
        val recorder = recorder(backgroundScope)
        recorder.consume(source)

        source.value = SystemTelemetry(status = SystemStatusTelemetry(isGuardActive = true))
        advanceTimeBy(SAMPLE_INTERVAL + 50.milliseconds)

        val history = recorder.history.value
        assertEquals(1, history.status.size)
        assertEquals(true, history.status.first().data.isGuardActive)
    }

    @Test
    fun `several updates within one interval produce a single record`() = runTest {
        val source = MutableStateFlow(SystemTelemetry())
        val recorder = recorder(backgroundScope)
        recorder.consume(source)

        repeat(10) { index ->
            source.value = SystemTelemetry(status = SystemStatusTelemetry(throttlePosition = index))
        }
        advanceTimeBy(SAMPLE_INTERVAL + 50.milliseconds)

        assertEquals(1, recorder.history.value.status.size)
    }

    @Test
    fun `history is empty until the first sample interval`() = runTest {
        val source = MutableStateFlow(SystemTelemetry())
        val recorder = recorder(backgroundScope)
        recorder.consume(source)

        source.value = SystemTelemetry(status = SystemStatusTelemetry(isGuardActive = true))

        assertEquals(0, recorder.history.value.status.size)
    }

    private companion object {
        val SAMPLE_INTERVAL = 100.milliseconds
    }
}
