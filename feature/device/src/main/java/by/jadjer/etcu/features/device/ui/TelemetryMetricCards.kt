package by.jadjer.etcu.features.device.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import by.jadjer.etcu.ui.component.StatusIndicator
import by.jadjer.etcu.ui.component.StatusIndicatorPlaceholder
import by.jadjer.etcu.ui.component.StatusRow
import by.jadjer.etcu.ui.component.StatusRowPlaceholder

/**
 * Показатель в списке: подпись, значение и единица измерения.
 *
 * Клик по строке открывает историю этого показателя, поэтому жесты здесь те же,
 * что у остальных строк приложения — [StatusRow] на общей карточке.
 */
@Composable
fun <T> MetricCard(
    metric: Metric<T>,
    data: T,
    isLoading: Boolean,
    onClick: (label: String, unit: String) -> Unit,
) {
    if (isLoading) {
        StatusRowPlaceholder()
        return
    }

    val label = stringResource(metric.labelRes)
    val unit = if (metric.unitRes != null) stringResource(metric.unitRes) else ""

    StatusRow(
        label = label,
        value = metric.format(metric.value(data)),
        unit = unit,
        icon = metric.icon,
    ) { onClick(label, unit) }
}

/**
 * Флаг состояния подсистемы: «подключено», «включено», «нейтраль».
 *
 * Пока телеметрия не пришла, вместо флага показывается скелетон той же высоты —
 * список не прыгает, а «выключено» не мелькает до первого пакета.
 */
@Composable
fun <T> FlagCard(flag: FlagMetric<T>, data: T, isLoading: Boolean) {
    if (isLoading) {
        StatusIndicatorPlaceholder()
        return
    }

    StatusIndicator(
        label = stringResource(flag.labelRes),
        isActive = flag.value(data),
        activeText = stringResource(flag.activeTextRes),
        inactiveText = stringResource(flag.inactiveTextRes),
        icon = flag.icon,
    )
}
