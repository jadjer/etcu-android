package by.jadjer.etcu.features.device.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import by.jadjer.etcu.domain.model.system.SystemState
import by.jadjer.etcu.domain.model.telemetry.HistoryRecord
import by.jadjer.etcu.domain.model.telemetry.SystemTelemetry
import by.jadjer.etcu.domain.model.telemetry.TelemetryHistory
import by.jadjer.etcu.features.device.DeviceViewModel

/**
 * Описание страницы телеметрии: что показывать и в каком порядке.
 *
 * Экраны ЭБУ, серво и круиза отличались только наборами показателей, а код подписки
 * на `ViewModel` и передачи аргументов дублировался четыре раза. Набор вынесен в
 * константу, обвязка — в [TelemetryPageScreen].
 */
@Immutable
internal class TelemetryPage<T>(
    val metrics: List<Metric<T>>,
    val topFlags: List<FlagMetric<T>> = emptyList(),
    val bottomFlags: List<FlagMetric<T>> = emptyList(),
) {
    /** Главный показатель страницы — первый в списке. */
    val primaryMetric: Metric<T> get() = metrics.first()
}

/** Телеметрия ещё не пришла: показываем скелетоны, а не нули. */
internal val SystemTelemetry.isLoading: Boolean
    get() = status.systemState == SystemState.UNKNOWN

/**
 * Страница телеметрии одной подсистемы: подписка на состояние и передача его в [TelemetryScreen].
 *
 * @param data какой срез телеметрии показывать;
 * @param history откуда брать историю для графика.
 */
@Composable
internal fun <T> TelemetryPageScreen(
    viewModel: DeviceViewModel,
    page: TelemetryPage<T>,
    data: (SystemTelemetry) -> T,
    history: (TelemetryHistory) -> List<HistoryRecord<T>>,
) {
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val telemetryHistory by viewModel.telemetryHistory.collectAsStateWithLifecycle()

    TelemetryScreen(
        data = data(telemetry),
        history = history(telemetryHistory),
        lastUpdate = telemetryHistory.lastUpdate,
        isLoading = telemetry.isLoading,
        metrics = page.metrics,
        primaryMetric = page.primaryMetric,
        topFlags = page.topFlags,
        bottomFlags = page.bottomFlags,
    )
}

/** Страница с образцовыми данными — для превью экранов подсистем. */
@Composable
internal fun <T> PagePreview(page: TelemetryPage<T>, data: T) {
    TelemetryScreen(
        data = data,
        history = emptyList(),
        lastUpdate = 0L,
        isLoading = false,
        metrics = page.metrics,
        primaryMetric = page.primaryMetric,
        topFlags = page.topFlags,
        bottomFlags = page.bottomFlags,
    )
}
