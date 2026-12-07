package by.jadjer.etcu.features.device.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.domain.model.telemetry.HistoryRecord
import by.jadjer.etcu.features.history.ui.rememberTelemetryHistoryState
import by.jadjer.etcu.ui.component.AppList

/**
 * Готовый экран телеметрии: главный показатель, флаги, показатели с графиками по клику.
 *
 * Показатель, переданный в [primaryMetric], рисуется крупной карточкой и исключается
 * из списка — экранам достаточно указать, какой показатель главный. Сама отрисовка
 * разложена по компонентам: [MetricHero], [MetricCard], [FlagCard]; здесь остаётся
 * только порядок секций и связь клика с диалогом истории.
 */
@Composable
fun <T> TelemetryScreen(
    data: T,
    history: List<HistoryRecord<T>>,
    lastUpdate: Long,
    isLoading: Boolean,
    metrics: List<Metric<T>>,
    modifier: Modifier = Modifier,
    primaryMetric: Metric<T>? = null,
    topFlags: List<FlagMetric<T>> = emptyList(),
    bottomFlags: List<FlagMetric<T>> = emptyList(),
) {
    val historyState = rememberTelemetryHistoryState<T>()

    AppList(modifier = modifier, spacing = 8.dp) {
        item(key = "top_padding") { Spacer(Modifier.height(8.dp)) }

        if (primaryMetric != null) {
            item(key = "hero") {
                if (isLoading) {
                    MetricHeroPlaceholder()
                } else {
                    // Подпись и единица нужны клику: по ним диалог поймёт, что открывать.
                    val label = stringResource(primaryMetric.labelRes)
                    val unit = if (primaryMetric.unitRes != null) {
                        stringResource(primaryMetric.unitRes)
                    } else {
                        ""
                    }

                    MetricHero(
                        metric = primaryMetric,
                        data = data,
                    ) {
                        historyState.onValueClick(
                            label,
                            unit,
                            primaryMetric.range,
                            primaryMetric.value,
                        )
                    }
                }
            }
        }

        items(items = topFlags, key = { it.labelRes }) { flag ->
            FlagCard(flag = flag, data = data, isLoading = isLoading)
        }

        if (topFlags.isNotEmpty()) {
            item(key = "divider_top") { HorizontalDivider() }
        }

        items(
            items = metrics.filterNot { it == primaryMetric },
            key = { it.labelRes },
        ) { metric ->
            MetricCard(metric = metric, data = data, isLoading = isLoading) { label, unit ->
                historyState.onValueClick(label, unit, metric.range, metric.value)
            }
        }

        if (bottomFlags.isNotEmpty()) {
            item(key = "divider_bottom") { HorizontalDivider() }
            items(items = bottomFlags, key = { it.labelRes }) { flag ->
                FlagCard(flag = flag, data = data, isLoading = isLoading)
            }
        }

        item(key = "bottom_padding") { Spacer(Modifier.height(16.dp)) }
    }

    // Диалог истории живёт вне списка: список пересобирается на каждом пакете
    // телеметрии, а диалог должен пережить обновление данных.
    historyState.ShowDialog(
        historyProvider = { history },
        currentTelemetryProvider = { data },
    ) { lastUpdate }
}
