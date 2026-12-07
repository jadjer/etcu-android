package by.jadjer.etcu.features.history.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import by.jadjer.etcu.domain.model.telemetry.HistoryRecord
import by.jadjer.etcu.domain.model.telemetry.SystemTelemetry
import by.jadjer.etcu.ui.theme.ETCUTheme
import by.jadjer.etcu.ui.theme.LightDarkPreview

/**
 * Диалог истории показателя: открывается по тапу на строку телеметрии.
 *
 * Диалог держит только обвязку — разбор группы истории и запоминание селектора, —
 * а легенда ([StatusGraphStats]) и сама кривая ([StatusGraph]) лежат в своих файлах.
 */
@Composable
fun <T> StatusGraphDialog(
    title: String,
    unit: String,
    group: HistoryGroup<T>,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        // Селектор приходит лямбдой из ViewModel-слоя и на каждой рекомпозиции новый,
        // поэтому в запоминание уходит только сам group.selector.
        val selector = remember(group.selector) {
            { record: HistoryRecord<T> -> group.selector(record.data) }
        }

        StatusGraphDialogContent(
            title = title,
            value = "%.1f".format(group.currentValue),
            unit = unit,
            history = group.history,
            selector = selector,
            valueRange = group.valueRange,
            startTime = group.history.firstOrNull()?.timestamp ?: 0L,
            lastUpdate = group.lastUpdate,
            onDismiss = onDismiss,
        )
    }
}

/**
 * Содержимое диалога без [Dialog]-обёртки — его же использует preview и тесты.
 *
 * «ОК» оставлена текстовой кнопкой в правом нижнем углу: это inline-подтверждение
 * прочитанного, а не действие экрана, — полноширинная кнопка здесь раздувала бы диалог.
 */
@Composable
fun <T> StatusGraphDialogContent(
    title: String,
    value: String,
    unit: String,
    history: List<HistoryRecord<T>>,
    selector: (HistoryRecord<T>) -> Float,
    valueRange: ClosedFloatingPointRange<Float>? = null,
    startTime: Long = 0,
    lastUpdate: Long = 0,
    onDismiss: () -> Unit,
) {
    // Экстремумы пересчитываются на обновление истории, а не на каждую рекомпозицию.
    val minValue = remember(lastUpdate) { history.minOfOrNull(selector) ?: 0f }
    val maxValue = remember(lastUpdate) { history.maxOfOrNull(selector) ?: 0f }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StatusGraphHeader(title = title, startTime = startTime)

            Spacer(modifier = Modifier.height(8.dp))

            StatusGraphStats(
                minValue = minValue,
                value = value,
                unit = unit,
                maxValue = maxValue,
            )

            Spacer(modifier = Modifier.height(16.dp))

            StatusGraph(
                history = history,
                selector = selector,
                valueRange = valueRange,
                lastUpdate = lastUpdate,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
            )

            Spacer(modifier = Modifier.height(16.dp))

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.End),
            ) {
                Text(stringResource(android.R.string.ok))
            }
        }
    }
}

@LightDarkPreview
@Composable
private fun StatusGraphDialogPreview() {
    val now = System.currentTimeMillis()
    ETCUTheme {
        StatusGraphDialogContent(
            title = "Engine RPM",
            value = "2500",
            unit = "RPM",
            history = listOf(
                HistoryRecord(SystemTelemetry(), now),
                HistoryRecord(SystemTelemetry(), now + 1000),
                HistoryRecord(SystemTelemetry(), now + 2000),
            ),
            selector = { 2500f },
        ) {}
    }
}
