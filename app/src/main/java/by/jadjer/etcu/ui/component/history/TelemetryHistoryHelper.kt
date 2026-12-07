package by.jadjer.etcu.ui.component.history

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import by.jadjer.etcu.domain.model.telemetry.HistoryRecord

data class HistoryGroup<T>(
    val history: List<HistoryRecord<T>>,
    val selector: (T) -> Float,
    val currentValue: Float,
    val valueRange: ClosedFloatingPointRange<Float>? = null,
    val lastUpdate: Long = 0L,
)

/** Состояние диалога с графиком истории: чем открыли и что показывать. */
data class DialogInfo<T>(
    val label: String,
    val unit: String,
    val range: ClosedFloatingPointRange<Float>?,
    val selector: (T) -> Float,
)

@Stable
class TelemetryHistoryState<T> {

    var dialogInfo by mutableStateOf<DialogInfo<T>?>(null)
        private set

    fun onValueClick(
        label: String,
        unit: String,
        range: ClosedFloatingPointRange<Float>?,
        selector: (T) -> Float,
    ) {
        dialogInfo = DialogInfo(label, unit, range, selector)
    }

    fun dismissDialog() {
        dialogInfo = null
    }

    @Composable
    fun ShowDialog(
        historyProvider: () -> List<HistoryRecord<T>>,
        currentTelemetryProvider: () -> T,
        lastUpdateProvider: () -> Long,
    ) {
        val info = dialogInfo ?: return

        StatusGraphDialog(
            title = info.label,
            unit = info.unit,
            group = HistoryGroup(
                history = historyProvider(),
                selector = info.selector,
                currentValue = info.selector(currentTelemetryProvider()),
                valueRange = info.range,
                lastUpdate = lastUpdateProvider(),
            ),
        ) { dismissDialog() }
    }
}

@Composable
fun <T> rememberTelemetryHistoryState(): TelemetryHistoryState<T> = remember { TelemetryHistoryState() }
