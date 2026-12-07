package by.jadjer.etcu.ui.component

import androidx.annotation.StringRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.R
import by.jadjer.etcu.domain.model.telemetry.HistoryRecord
import by.jadjer.etcu.ui.component.history.rememberTelemetryHistoryState
import by.jadjer.etcu.ui.util.shimmer

/** Формат по умолчанию: целое число. */
val INTEGER_FORMAT: (Float) -> String = { it.toInt().toString() }

/** Один знак после запятой (напряжение, ток). */
val DECIMAL_FORMAT: (Float) -> String = { "%.1f".format(it) }

/** Два знака после запятой (ошибка и коррекция круиз-контроля). */
val DECIMAL2_FORMAT: (Float) -> String = { "%.2f".format(it) }

/**
 * Описание одного показателя: всё, что нужно и для строки на экране, и для графика истории.
 */
@Immutable
data class Metric<T>(
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    val value: (T) -> Float,
    @StringRes val unitRes: Int? = null,
    val range: ClosedFloatingPointRange<Float>? = null,
    val format: (Float) -> String = INTEGER_FORMAT,
)

/** Показатель-флаг: рисуется карточкой статуса. */
@Immutable
data class FlagMetric<T>(
    @StringRes val labelRes: Int,
    val value: (T) -> Boolean,
    @StringRes val activeTextRes: Int = R.string.common_active,
    @StringRes val inactiveTextRes: Int = R.string.common_inactive,
    val icon: ImageVector? = null,
)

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

/** Заголовок экрана: один стиль на всё приложение. */
@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineMedium,
        modifier = modifier,
    )
}

/** Заголовок секции внутри экрана. */
@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier,
    )
}

/**
 * Главный показатель экрана: крупное значение, единица и выразительная шкала.
 *
 * Шкала анимируется пружиной, поэтому стрелка «догоняет» реальные значения плавно,
 * а не скачет на каждом пакете телеметрии. Карточка намеренно на `primaryContainer`:
 * это единственный цветовой акцент на экране.
 */
@Composable
fun <T> MetricHero(
    metric: Metric<T>,
    data: T,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val value = metric.value(data)
    val range = metric.range

    val fraction = if ((range == null) || (range.endInclusive == range.start)) {
        0f
    } else {
        ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
    }

    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "heroFraction"
    )

    val contentColor = MaterialTheme.colorScheme.onPrimaryContainer

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = metric.icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = contentColor,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(metric.labelRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = contentColor,
                )
            }

            Spacer(Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = metric.format(value),
                    style = MaterialTheme.typography.displaySmall,
                    color = contentColor,
                )

                metric.unitRes?.let { unitRes ->
                    Text(
                        text = stringResource(unitRes),
                        style = MaterialTheme.typography.labelLarge,
                        color = contentColor.copy(alpha = 0.7f),
                        modifier = Modifier.padding(start = 6.dp, bottom = 6.dp),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(contentColor.copy(alpha = 0.18f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedFraction)
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(contentColor),
                )
            }
        }
    }
}

@Composable
private fun MetricHeroPlaceholder() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(16.dp)
                    .clip(MaterialTheme.shapes.small)
                    .shimmer(),
            )
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .width(160.dp)
                    .height(36.dp)
                    .clip(MaterialTheme.shapes.small)
                    .shimmer(),
            )
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .shimmer(),
            )
        }
    }
}

/**
 * Готовый экран телеметрии: главный показатель, флаги, показатели с графиками по клику.
 *
 * Показатель, переданный в [primaryMetric], рисуется крупной карточкой и исключается
 * из списка — экранам достаточно указать, какой показатель главный.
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

    historyState.ShowDialog(
        historyProvider = { history },
        currentTelemetryProvider = { data },
    ) { lastUpdate }
}
