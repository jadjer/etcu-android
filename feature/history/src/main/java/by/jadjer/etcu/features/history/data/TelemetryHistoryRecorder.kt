package by.jadjer.etcu.features.history.data

import by.jadjer.etcu.domain.model.telemetry.SystemTelemetry
import by.jadjer.etcu.domain.model.telemetry.TelemetryHistory
import by.jadjer.etcu.features.history.domain.TelemetryHistoryManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.sample
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Копит телеметрию для графиков, не завися от Android-классов (легко тестируется).
 */
@OptIn(FlowPreview::class)
class TelemetryHistoryRecorder(
    private val _scope: CoroutineScope,
    private val _manager: TelemetryHistoryManager = TelemetryHistoryManager(),
    private val _sampleInterval: Duration = DEFAULT_SAMPLE_INTERVAL,
) {
    private val _history = MutableStateFlow(TelemetryHistory())
    val history: StateFlow<TelemetryHistory> = _history.asStateFlow()

    fun consume(telemetry: Flow<SystemTelemetry>) {
        telemetry
            // 5 Гц достаточно для графика за час и вдвое снижает объём истории.
            .sample(_sampleInterval)
            .onEach { measurement ->
                // Мутация выполняется до записи в StateFlow: лямбда `update` может быть
                // вызвана повторно при конкурентном изменении, а запись не идемпотентна.
                _history.value = _manager.record(_history.value, measurement)
            }
            .launchIn(_scope)
    }

    private companion object {
        val DEFAULT_SAMPLE_INTERVAL = 200.milliseconds
    }
}
