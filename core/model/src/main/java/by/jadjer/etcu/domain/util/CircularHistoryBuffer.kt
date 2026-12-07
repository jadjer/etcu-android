package by.jadjer.etcu.domain.util

import by.jadjer.etcu.domain.model.telemetry.HistoryRecord
import by.jadjer.etcu.domain.model.telemetry.TelemetryConstants

/**
 * Скользящее окно истории: хранит записи за [TelemetryConstants.HISTORY_DURATION_MS].
 *
 * Списочные операции достались от [AbstractList] — раньше здесь было пятнадцать
 * `@Synchronized`-переопределений `List`, из которых нужны были только `size` и `get`.
 */
class CircularHistoryBuffer<T> : AbstractList<HistoryRecord<T>>(), RandomAccess {

    private val _records = ArrayDeque<HistoryRecord<T>>()
    private val _lock = Any()

    fun add(data: T, timestamp: Long) {
        synchronized(_lock) {
            val cutoff = timestamp - TelemetryConstants.HISTORY_DURATION_MS

            while (_records.isNotEmpty() && (_records.first().timestamp < cutoff)) {
                _records.removeFirst()
            }

            _records.addLast(HistoryRecord(data, timestamp))
        }
    }

    override val size: Int
        get() = synchronized(_lock) { _records.size }

    override fun get(index: Int): HistoryRecord<T> =
        synchronized(_lock) { _records[index] }
}
