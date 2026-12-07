package by.jadjer.etcu.domain.util

import by.jadjer.etcu.domain.model.telemetry.TelemetryConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CircularHistoryBufferTest {

    private val _buffer = CircularHistoryBuffer<Int>()

    @Test
    fun `records are appended in order`() {
        _buffer.add(1, 0L)
        _buffer.add(2, 1_000L)
        _buffer.add(3, 2_000L)

        assertEquals(3, _buffer.size)
        assertEquals(listOf(1, 2, 3), _buffer.map { it.data })
        assertEquals(2_000L, _buffer.last().timestamp)
    }

    @Test
    fun `records older than retention window are dropped`() {
        _buffer.add(1, 0L)
        _buffer.add(2, 1_000L)

        val lateTimestamp = TelemetryConstants.HISTORY_DURATION_MS + 2_000L
        _buffer.add(3, lateTimestamp)

        assertEquals(1, _buffer.size)
        assertEquals(3, _buffer.first().data)
    }

    @Test
    fun `buffer stays bounded for continuous feed`() {
        val stepMs = 1_000L
        val recordsCount = (TelemetryConstants.HISTORY_DURATION_MS / stepMs).toInt() * 2

        repeat(recordsCount) { index -> _buffer.add(index, index * stepMs) }

        // Граница окна включительна: запись, попавшая ровно на `cutoff`, остаётся в буфере.
        val expectedMax = (TelemetryConstants.HISTORY_DURATION_MS / stepMs).toInt() + 1
        assertTrue(
            "Ожидалось не больше $expectedMax записей, получено ${_buffer.size}",
            _buffer.size <= expectedMax,
        )
    }

    @Test
    fun `empty buffer reports no records`() {
        assertTrue(_buffer.isEmpty())
        assertEquals(0, _buffer.size)
    }
}
