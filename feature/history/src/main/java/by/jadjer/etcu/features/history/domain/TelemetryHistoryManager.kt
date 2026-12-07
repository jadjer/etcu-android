package by.jadjer.etcu.features.history.domain

import by.jadjer.etcu.domain.model.telemetry.SystemTelemetry
import by.jadjer.etcu.domain.model.telemetry.TelemetryHistory

/**
 * Переносит замер телеметрии в историю.
 *
 * Метод возвращает новый снимок [TelemetryHistory] и не полагается на побочные эффекты
 * внутри лямбды `StateFlow.update` (иначе при CAS-retry запись добавлялась бы дважды).
 */
class TelemetryHistoryManager(private val clock: () -> Long = System::currentTimeMillis) {

    fun record(currentHistory: TelemetryHistory, newTelemetry: SystemTelemetry): TelemetryHistory {
        val timestamp = clock()

        currentHistory.status.add(newTelemetry.status, timestamp)
        currentHistory.ecu.add(newTelemetry.ecu, timestamp)
        currentHistory.servo.add(newTelemetry.servo, timestamp)
        currentHistory.cruise.add(newTelemetry.cruise, timestamp)
        currentHistory.accelerator.add(newTelemetry.accelerator, timestamp)

        return currentHistory.copy(lastUpdate = timestamp)
    }
}
